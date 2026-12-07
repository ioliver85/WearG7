package com.example.wearg7.storage

import android.app.Activity
import android.system.OsConstants
import android.os.FileObserver
import java.util.concurrent.atomic.AtomicBoolean
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Process
import android.os.SystemClock
import android.system.Os
import android.util.Log
import android.widget.TextView
import com.example.wearg7.protocol.AuthenticationAttempt
import com.example.wearg7.protocol.AuthenticationTerminal
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.io.File
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Exclusivamente debug y almacenamiento DP sintético. No recibe rutas ni secretos
 * del Intent, no toca preferencias CE de la aplicación y no usa un backend falso.
 */
class CredentialPublicationFaultProbe : Activity() {
    private var namespaceToken = "manual"
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val text = TextView(this).apply { text = "Comprobando almacenamiento sintético aislado…" }
        setContentView(text)
        val token = intent.getStringExtra("probe_run")
        if (token != null && runCatching { UUID.fromString(token).toString() == token }.getOrDefault(false).not()) { finish(); return }
        val namespace = intent.getStringExtra("probe_namespace")
        if (namespace != null && runCatching { UUID.fromString(namespace).toString() == namespace }.getOrDefault(false).not()) { finish(); return }
        namespaceToken = namespace ?: "manual"
        runToken = token?.let { "$it:" } ?: ""
        val mode = intent.getStringExtra("fault_case") ?: ""
        val recovering = intent.getBooleanExtra("recover", false)
        if (mode !in Modes) { finish(); return }
        Thread({
            try {
                runBlocking { execute(mode, recovering) }
                runOnUiThread { text.text = "Sonda terminada; resultado estructural en NEXT02_FAULT_PROBE." }
            } catch (_: Exception) {
                report(mode, "EXECUTION", false)
                runOnUiThread { text.text = "No se pudo completar la sonda aislada." }
            }
        }, "WearG7-fault-probe").start()
    }

    private suspend fun execute(mode: String, recovering: Boolean) {
        val native = applicationContext.createDeviceProtectedStorageContext()
        val context = FaultContext(native, mode, namespaceToken)
        val backend = EncryptedCredentialPublicationBackend(context)
        val candidates = EncryptedCredentialCandidateBackend(context)

        if (recovering) {
            if (mode == "legacy") {
                report(mode, "RESTART", CredentialStore(context).loadRecord()?.trust == CredentialTrust.LegacyUnconfirmed &&
                    backend.recover().outcome == RecoveryOutcome.Empty)
                return
            }
            val result = backend.recover()
            val expected = if (mode in setOf("after_commit", "wait_local", "cancel_wait")) 0x22 else 0x11
            val correct = if (mode == "empty") result.outcome == RecoveryOutcome.Empty else {
                val record = result.record
                val sequence = File(context.filesDir, "expected-sequence").readText().toLong()
                result.outcome == RecoveryOutcome.ConfirmedHistorical && result.control?.sequence == sequence && record != null &&
                    record.credentials.sharedKey.all { (it.toInt() and 255) == expected }
            }
            report(mode, "RESTART", correct)
            result.record?.credentials?.sharedKey?.fill(0)
            return
        }
        if (mode == "empty") {
            check(backend.recover().outcome == RecoveryOutcome.Empty)
            val orphan = candidate(candidates, 1, 0x22)
            orphan.close()
            report(mode, "PREPARED_NOT_SELECTED", backend.recover().outcome == RecoveryOutcome.Empty)
            return
        }
        if (mode == "legacy") {
            val legacy = CredentialStore(context)
            val credentials = G7Credentials(ByteArray(16) { 0x11 }, null, null)
            try { legacy.save(credentials) } finally { credentials.sharedKey.fill(0) }
            check(context.getSharedPreferences("wearg7_credentials", MODE_PRIVATE).edit().commit())
            report(mode, "LEGACY_NOT_ELEVATED", legacy.loadRecord()?.trust == CredentialTrust.LegacyUnconfirmed &&
                backend.recover().outcome == RecoveryOutcome.Empty)
            return
        }
        val seed = CredentialPublicationCoordinator(backend)
        check(seed.recover().outcome != RecoveryOutcome.Unresolved)
        val preparedSeed = candidate(candidates, 1, 0x11)
        val seedAttempt = AuthenticationAttempt(1)
        seedAttempt.beginPersistence()
        check(seed.publish(preparedSeed, seedAttempt) == PublicationWaitOutcome.Completed)
        report(mode, "SEED", true)

        val selected = checkNotNull(backend.recover().control)
        val expectedSequence = selected.sequence + if (mode in setOf("after_commit", "wait_local", "cancel_wait")) 1 else 0
        java.io.FileOutputStream(File(context.filesDir, "expected-sequence")).use {
            it.write(expectedSequence.toString().toByteArray(Charsets.US_ASCII))
            it.fd.sync()
        } // Solo oráculo debug de secuencia durable, nunca lo lee el backend.
        val next = candidate(candidates, 2, 0x22)
        val attempt = AuthenticationAttempt(2)
        attempt.beginPersistence()

        if (mode == "cancel_before") {
            context.armed = mode
            attempt.cancel()
            val result = seed.publish(next, attempt)
            report(mode, "NO_FINAL_WRITE", result == PublicationWaitOutcome.Cancelled &&
                context.actualCommit == null && seed.canAdmit &&
                backend.recover().control?.matches(selected) == true)
            return
        }
        if (mode == "disk_failure") {
            // Verificar antes de chmod que todo el directorio DP es de esta sonda.
            // No se borra ni restaura contenido; el control válido debe sobrevivir solo.
            val directory = context.controlFile.parentFile!!
            check(directory.canonicalFile == File(native.dataDir, "shared_prefs").canonicalFile)
            check(directory.listFiles()!!.all { it.isFile && it.name.startsWith("wearg7_next02_fault_") })
            val previousMode = Os.stat(directory.path).st_mode and 0x1ff
            context.armed = mode
            try {
                Os.chmod(directory.path, 0x140) //0500: lectura/ejecución; sin rename/create.
                val result = seed.publish(next, attempt)
                report(mode, "ACTUAL_COMMIT_FALSE", context.actualCommit == false)
                report(mode, "PENDING_BLOCKED", result == PublicationWaitOutcome.StoragePending &&
                    !seed.canAdmit && backend.recover().outcome == RecoveryOutcome.Unresolved)
            } finally { Os.chmod(directory.path, previousMode) }
            report(mode, "PERMISSIONS_RESTORED", Os.stat(directory.path).st_mode and 0x1ff == previousMode)
            return
        }
        if (mode == "wait_local" || mode == "cancel_wait") {
            val entered = CountDownLatch(1)
            val release = CountDownLatch(1)
            context.entered = entered
            context.release = release
            context.armed = mode
            val owner = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            val started = SystemClock.elapsedRealtime()
            val waiter = owner.async { seed.publish(next, attempt) }
            try {
                check(entered.await(10, TimeUnit.SECONDS))
                report(mode, "ADMISSION_BLOCKED", !seed.canAdmit)
                if (mode == "cancel_wait") {
                    val at = SystemClock.elapsedRealtime()
                    waiter.cancelAndJoin()
                    val elapsed = SystemClock.elapsedRealtime() - at
                    report(mode, "CANCEL_WITHIN_2S", elapsed <= 2_000 &&
                        attempt.terminal == AuthenticationTerminal.StoragePending && !seed.canAdmit)
                    metric(mode, "CANCEL_MS", elapsed)
                } else {
                    check(withTimeout(10_000) { waiter.await() } == PublicationWaitOutcome.StoragePending)
                    metric(mode, "WAIT_MS", SystemClock.elapsedRealtime() - started)
                    report(mode, "LOCAL_DEADLINE_PENDING", !seed.canAdmit &&
                        attempt.terminal == AuthenticationTerminal.StoragePending)
                }
            } finally {
                release.countDown()
                owner.cancel()
            }
            withTimeout(10_000) { seed.resolution.first { it == PublicationResolution.Confirmed } }
            report(mode, "LATE_HISTORICAL_ONLY", seed.canAdmit &&
                attempt.terminal == AuthenticationTerminal.StoragePending)
            return
        }

        var observer: FileObserver? = null
        if (mode == "during_write") {
            val stopped = AtomicBoolean()
            observer = object : FileObserver(context.controlFile.parentFile!!, MODIFY) {
                override fun onEvent(event: Int, path: String?) {
                    if (path != context.controlFile.name || !context.inCommit.get()) return
                    val size = context.controlFile.length()
                    if (size <= 0 || size >= BallastBytes || !stopped.compareAndSet(false,true)) return
                    metric(mode,"PARTIAL_BYTES_OBSERVED",size)
                    report(mode,"STOP_REQUESTED",true)
                    Process.sendSignal(Process.myPid(), OsConstants.SIGSTOP)
                }
            }
            observer.startWatching()
        }
        context.armed = mode
        try {
            seed.publish(next, attempt)
            if (mode == "during_write") {
                // El límite de espera no equivale a fin de E/S (contrato B).
                val until = SystemClock.elapsedRealtime()+60_000
                while (seed.resolution.value == PublicationResolution.FinalWriteInFlight &&
                    SystemClock.elapsedRealtime()<until) delay(20)
                report(mode,"WINDOW_MISSED",false)
            }
        } finally { observer?.stopWatching() }
    }

    private fun candidate(backend: EncryptedCredentialCandidateBackend, id: Long, fill: Int): PreparedCredentialCandidate {
        val record = CredentialRecord.decode(G7Credentials(ByteArray(16) { fill.toByte() }, null, null), 2, "RemoteAccepted")
        val slot = try { backend.stage(record) } finally { record.credentials.sharedKey.fill(0) }
        return PreparedCredentialCandidate(id, slot, backend::abandon)
    }

    private class FaultContext(base: Context, mode: String, namespaceToken: String) : ContextWrapper(base) {
        private val namespace = "wearg7_next02_fault_" + namespaceToken + "_" + mode
        @Volatile var armed: String? = null
        @Volatile var actualCommit: Boolean? = null
        var entered: CountDownLatch? = null
        var release: CountDownLatch? = null
        val inCommit = AtomicBoolean()
        val controlFile get() = File(baseContext.dataDir, "shared_prefs/${namespace}_wearg7_publication_control.xml")

        override fun getApplicationContext(): Context = this
        override fun getFilesDir(): File = File(baseContext.filesDir, namespace).apply { check(isDirectory || mkdirs()) }
        override fun deleteSharedPreferences(name: String): Boolean {
            check(PreparedCandidateCatalog.validName(name))
            return baseContext.deleteSharedPreferences("${namespace}_$name")
        }
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
            check(name == "wearg7_credentials" || name == "wearg7_publication_control" || PreparedCandidateCatalog.validName(name))
            val source = baseContext.getSharedPreferences("${namespace}_$name", mode)
            if (name != "wearg7_publication_control") return source
            return object : SharedPreferences by source {
                override fun edit(): SharedPreferences.Editor {
                    val editor = source.edit()
                    return object : SharedPreferences.Editor by editor {
                        override fun putString(key: String?, value: String?): SharedPreferences.Editor {
                            editor.putString(key, value)
                            return this
                        }
                        override fun commit(): Boolean {
                            val fault = armed ?: return editor.commit()
                            if (fault == "during_write") editor.putString("debug_ballast", "x".repeat(BallastBytes))
                            if (fault == "before_commit") {
                                report(fault, "BEFORE_NATIVE_COMMIT", true)
                                Process.killProcess(Process.myPid())
                            }
                            entered?.countDown()
                            release?.let { check(it.await(20, TimeUnit.SECONDS)) }
                            if (fault == "during_write") {
                                Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
                                report(fault,"NATIVE_COMMIT_ENTER",true)
                            }
                            inCommit.set(true)
                            val committed = try { editor.commit() } finally { inCommit.set(false) }
                            actualCommit = committed
                            if (fault == "after_commit") {
                                report(fault, "COMMITTED_BEFORE_RECEIPT", committed)
                                Process.killProcess(Process.myPid())
                            }
                            return committed
                        }
                    }
                }
            }
        }
    }

    private companion object {
        @Volatile var runToken = ""
        const val BallastBytes = 32 * 1024 * 1024
        val Modes = setOf("disk_failure", "before_commit", "during_write", "after_commit",
            "empty", "legacy", "cancel_before", "wait_local", "cancel_wait")
        fun report(case: String, step: String, pass: Boolean) {
            Log.i("NEXT02_FAULT_PROBE", "${runToken}${case}_${step}=${if(pass) "PASS" else "FAIL"}")
        }
        fun metric(case: String, step: String, value: Long) {
            Log.i("NEXT02_FAULT_PROBE", "${runToken}${case}_${step}=$value")
        }
    }
}
