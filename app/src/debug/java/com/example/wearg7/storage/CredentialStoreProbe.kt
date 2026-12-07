package com.example.wearg7.storage

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.widget.TextView
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.wearg7.bluetooth.BondState
import com.example.wearg7.protocol.AuthPhase
import com.example.wearg7.protocol.AuthMessage
import com.example.wearg7.protocol.AuthenticatedSessionResult
import com.example.wearg7.protocol.AuthenticationAttempt
import com.example.wearg7.protocol.RemoteAcceptance
import com.example.wearg7.protocol.RemoteKeyProof
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import java.util.UUID

/** Candidato negativo check-generation+commit, nunca un writer habilitable.
 * CredentialStore real con preferencias redirigidas a un espacio sintético.
 * No recibe secretos por Intent ni abre preferencias personales.
 */
class CredentialStoreProbe : Activity() {
    private var runToken = ""
    private var namespaceToken = "manual"
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val token = intent.getStringExtra("probe_run")
        if (token != null && runCatching { UUID.fromString(token).toString() == token }.getOrDefault(false).not()) { finish(); return }
        val namespace = intent.getStringExtra("probe_namespace")
        if (namespace != null && runCatching { UUID.fromString(namespace).toString() == namespace }.getOrDefault(false).not()) { finish(); return }
        namespaceToken = namespace ?: "manual"
        runToken = token?.let { "$it:" } ?: ""
        val text = TextView(this).apply { text = "Comprobando almacenamiento sintético…" }
        setContentView(text)
        val recovering = intent.getBooleanExtra("recover", false)
        val preparationOnly = intent.getBooleanExtra("prepare_only", false)
        Thread({
            try {
                val publicationCase = intent.getStringExtra("publication_case")
                if (publicationCase != null) {
                    checkPublication(publicationCase, intent.getBooleanExtra("publication_recover", false))
                    runOnUiThread { text.text = "Sonda de publicación terminada; resultados estructurales en NEXT02_STORAGE_PROBE." }
                    return@Thread
                }
                val context = ProbeContext(applicationContext)
                val store = CredentialStore(context)
                if (recovering) {
                    // Invocar después de force-stop, desde otro proceso Android.
                    report(if (preparationOnly) "PREPARED_RESTART_IGNORED" else "RESTART_PRESERVES_NEXT", isRecord(store, if (preparationOnly) 1 else 3))
                    if (preparationOnly) {
                        val recovered = EncryptedCredentialCandidateBackend(context).recoverAbandoned()
                        report("CATALOG_RESTART_CLEANUP", recovered.removed >= 1 && recovered.failed == 0)
                        report("CATALOG_RESTART_PRESERVES_PREVIOUS", isRecord(store, 1))
                    }
                } else {
                    val prefs = encrypted(context)
                    check(prefs.edit().clear().commit())
                    report("EMPTY", store.loadRecord() == null)
                    store.save(credentials(1))
                    check(prefs.edit().commit()) // Espera los apply pendientes.
                    report("LEGACY_UNCONFIRMED", store.loadRecord()?.trust == CredentialTrust.LegacyUnconfirmed)
                    check(write(prefs, 1))
                    report("CONFIRMED_RELOAD", isRecord(store, 1))
                    check(write(encrypted(ProbeContext(applicationContext, "wearg7_next02_probe_candidate")), 2))
                    report("ISOLATED_PREPARATION", isRecord(store, 1))
                    checkNewPreparation(context, store)
                    if (!preparationOnly) {
                        runCase("CANCEL", store, prefs, 0, 5_000, false)
                        runCase("LOCAL_TIMEOUT", store, prefs, 0, 5_000, true)
                        runCase("GLOBAL_TIMEOUT", store, prefs, 119_000, 120_000, true)
                    }
                }
                runOnUiThread { text.text = "Sonda terminada. Resultado estructural en NEXT02_STORAGE_PROBE; gate pendiente." }
            } catch (_: Exception) {
                // No imprimir excepciones de proveedores: pueden incluir rutas/material.
                report("PROBE_EXECUTION", false)
                runOnUiThread { text.text = "No se pudo completar la sonda aislada." }
            }
        }, "WearG7-storage-probe").start()
    }

    private fun runCase(name: String, store: CredentialStore, prefs: SharedPreferences, start: Long, deadline: Long, expires: Boolean) {
        check(write(prefs, 1))
        val generation = AtomicLong(1)
        val clock = AtomicLong(start)
        val fenced = CountDownLatch(1)
        val release = CountDownLatch(1)
        val done = CountDownLatch(1)
        val receipt = AtomicReference<Boolean?>(null)
        val failure = AtomicReference<Throwable?>(null)
        val worker = Thread({
            try {
                val allowed = generation.get() == 1L && clock.get() < deadline
                fenced.countDown()
                check(release.await(10, TimeUnit.SECONDS))
                // La comprobación anterior NO constituye CAS durable con esta E/S.
                val durable = allowed && write(prefs, 2)
                receipt.set(durable && generation.get() == 1L && clock.get() < deadline)
            } catch (error: Throwable) { failure.set(error) }
            finally { done.countDown() }
        }, "WearG7-retained-probe-writer")
        try {
            worker.start()
            check(fenced.await(10, TimeUnit.SECONDS))
            if (expires) clock.set(deadline) else generation.incrementAndGet()
            check(write(prefs, 3)) // Nuevo intento mientras el anterior sigue retenido.
            report("${name}_BEFORE_RELEASE", isRecord(store, 3))
            release.countDown()
            check(done.await(10, TimeUnit.SECONDS))
            check(failure.get() == null)
            report("${name}_RECEIPT_REJECTED", receipt.get() == false)
            // FAIL esperado del candidato inseguro: NO permite cerrar el gate.
            report("${name}_PRESERVES_NEXT", isRecord(store, 3))
        } finally {
            release.countDown()
            worker.join(10_000)
        }
    }

    private fun checkNewPreparation(context: Context, store: CredentialStore) = runBlocking {
        // Todo es sintético: ni este estado de vínculo ni esta aceptación vienen de sensor.
        val key = ByteArray(16) { it.toByte() }
        val token = ByteArray(8) { (it + 16).toByte() }
        val hash = byteArrayOf(0xda.toByte(), 0x7f, 0x3d, 0xf3.toByte(), 0x89.toByte(), 0x3d, 0xa7.toByte(), 0xc0.toByte())
        val proof = RemoteKeyProof.verify(41, key, token, hash) { 0 }
        val result = AuthenticatedSessionResult.confirm(
            G7Credentials(key, null, null),
            proof,
            RemoteAcceptance.receive(41, AuthMessage.Status(1, 1), AuthPhase.Acceptance, com.example.wearg7.protocol.ResponseCompletion.afterWrite(proof)), BondState.Bonded,
        )
        val attempt = AuthenticationAttempt(41)
        val backend = EncryptedCredentialCandidateBackend(context)
        val prepared = CredentialCandidateStager(backend).stage(result, attempt)
        try {
        val prefs = encrypted(context, prepared.slot.storageName)
        report("STAGER_PREVIOUS_PRESERVED", isRecord(store, 1))
        report("STAGER_PREPARED_STATE", prefs.getString("candidate_state", null) == "prepared")
        report("STAGER_NO_SUCCESS", attempt.terminal == null)
        val loaded = prefs.getString("shared_key", null)?.let { Base64.decode(it, Base64.NO_WRAP) }
        report("STAGER_ENCRYPTED_RELOAD", loaded?.contentEquals(key) == true)
        loaded?.fill(0)
        } finally { prepared.close() }
        val recovery = backend.recoverAbandoned()
        report("STAGER_ABANDONED_REMOVED", recovery.removed >= 1 && recovery.failed == 0)
        report("STAGER_CLEANUP_PRESERVES_PREVIOUS", isRecord(store, 1))
        // Dejar otro fichero prepared para el ensayo de proceso nuevo; la limpieza
        // anterior no debe convertir PREPARED_RESTART_IGNORED en una prueba vacía.
        val restartRecord = CredentialRecord.decode(G7Credentials(key, null, null), 2, CredentialTrust.RemoteAccepted.name)
        try {
            val restartSlot = backend.stage(restartRecord)
            backend.abandon(restartSlot)
            report("CATALOG_RESTART_CANDIDATE_PREPARED", true)
        } finally { restartRecord.credentials.sharedKey.fill(0) }
        key.fill(0)
        token.fill(0)
    }

    private fun checkPublication(case: String, recovering: Boolean) = runBlocking {
        check(case in setOf("positive", "cancel", "local", "global", "corrupt_new", "corrupt_control", "return_lost"))
        val context = ProbeContext(applicationContext, "wearg7_next02_publication_" + namespaceToken + "_" + case)
        val backend = EncryptedCredentialPublicationBackend(context)
        if (recovering) {
            val recovery = backend.recover()
            val expected = when (case) {
                "corrupt_control" -> RecoveryOutcome.Unresolved
                "corrupt_new" -> RecoveryOutcome.PreviousRecovered
                else -> RecoveryOutcome.ConfirmedHistorical
            }
            report("B_${case}_NEW_PROCESS_RECOVERY", recovery.outcome == expected)
            return@runBlocking
        }
        val coordinator = CredentialPublicationCoordinator(backend)
        val initial = coordinator.recover()
        if (initial.outcome == RecoveryOutcome.Unresolved) {
            report("B_${case}_INITIAL_RECOVERY", false)
            return@runBlocking
        }
        val candidates = EncryptedCredentialCandidateBackend(context)
        fun candidate(id: Long): PreparedCredentialCandidate {
            val record = CredentialRecord.decode(G7Credentials(ByteArray(16) { it.toByte() },null,null),2,"RemoteAccepted")
            val slot = try { candidates.stage(record) } finally { record.credentials.sharedKey.fill(0) }
            return PreparedCredentialCandidate(id,slot,candidates::abandon)
        }
        val seedAttempt = AuthenticationAttempt(1)
        seedAttempt.beginPersistence()
        check(coordinator.publish(candidate(1),seedAttempt) == PublicationWaitOutcome.Completed)
        report("B_${case}_SEED", true)
        if (case == "positive") return@runBlocking
        if (case == "corrupt_control") {
            check(encrypted(context,"wearg7_publication_control").edit().putString("control","invalid").commit())
            report("B_CORRUPT_CONTROL_PREPARED",true)
            return@runBlocking
        }
        if (case == "corrupt_new") {
            val current = checkNotNull(backend.recover().control).current
            val next = AuthenticationAttempt(2); next.beginPersistence()
            check(coordinator.publish(candidate(2),next) == PublicationWaitOutcome.Completed)
            val newest = checkNotNull(backend.recover().control).current
            check(current != newest)
            check(encrypted(context,newest).edit().remove("shared_key").commit())
            report("B_CORRUPT_NEW_PREPARED",true)
            return@runBlocking
        }
        val entered = CountDownLatch(1); val release = CountDownLatch(1)
        val retainedBackend = object : CredentialPublicationBackend {
            override fun recover() = backend.recover()
            override fun publish(control: PublicationControl): PublicationReceipt? {
                entered.countDown()
                check(release.await(10,TimeUnit.SECONDS))
                val receipt = backend.publish(control)
                return if (case == "return_lost") null else receipt
            }
        }
        val retained = CredentialPublicationCoordinator(retainedBackend)
        check(retained.recover().outcome == RecoveryOutcome.ConfirmedHistorical)
        val clock = AtomicLong(if(case == "global") 119_000 else 0)
        val attempt = AuthenticationAttempt(2,now=clock::get,startedAtMs=0); attempt.beginPersistence()
        val prepared = candidate(2)
        val waiter = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob()+kotlinx.coroutines.Dispatchers.Default)
            .async { retained.publish(prepared,attempt) }
        try {
            check(entered.await(10,TimeUnit.SECONDS))
            report("B_${case}_ADMISSION_BLOCKED",!retained.canAdmit)
            if (case == "cancel") attempt.cancel()
            if (case == "local") clock.set(5_000)
            if (case == "global") clock.set(120_000)
            release.countDown()
            val result = kotlinx.coroutines.withTimeout(10_000) { waiter.await() }
            report("B_${case}_PENDING",result == PublicationWaitOutcome.StoragePending)
            report("B_${case}_RESOLUTION", if(case=="return_lost") !retained.canAdmit else retained.canAdmit)
        } finally { release.countDown() }
    }

    private fun encrypted(context: Context, name: String = "wearg7_credentials"): SharedPreferences = EncryptedSharedPreferences.create(
        context, name,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )
    private fun write(prefs: SharedPreferences, value: Int): Boolean = prefs.edit()
        .putString("shared_key", Base64.encodeToString(ByteArray(16) { value.toByte() }, Base64.NO_WRAP))
        .putInt("credential_schema", 2).putString("credential_trust", "RemoteAccepted")
        .remove("device_address").remove("device_name").commit()
    private fun credentials(value: Int) = G7Credentials(ByteArray(16) { value.toByte() }, null, null)
    private fun isRecord(store: CredentialStore, value: Int): Boolean {
        val record = store.loadRecord() ?: return false
        return record.trust == CredentialTrust.RemoteAccepted && record.credentials.sharedKey.contentEquals(credentials(value).sharedKey)
    }
    private fun report(case: String, passed: Boolean) { Log.i("NEXT02_STORAGE_PROBE", "${runToken}$case=${if (passed) "PASS" else "FAIL"}") }
    private class ProbeContext(base: Context, private val isolatedName: String = "wearg7_next02_probe_active") : ContextWrapper(base) {
        override fun getApplicationContext(): Context = this
        override fun getFilesDir(): java.io.File = java.io.File(baseContext.filesDir, isolatedName)
        override fun deleteSharedPreferences(name: String): Boolean {
            check(PreparedCandidateCatalog.validName(name))
            return baseContext.deleteSharedPreferences("${isolatedName}_$name")
        }
        override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
            val suffix = name.removePrefix("wearg7_prepared_")
            val candidate = name.startsWith("wearg7_prepared_") && runCatching { UUID.fromString(suffix).toString() == suffix }.getOrDefault(false)
            check(name == "wearg7_credentials" || name == "wearg7_publication_control" || candidate) { "Preferencias fuera del espacio de prueba" }
            val actualName = when {
                candidate -> "${isolatedName}_$name"
                name == "wearg7_publication_control" -> "${isolatedName}_control"
                else -> isolatedName
            }
            return baseContext.getSharedPreferences(actualName, mode)
        }
    }
}
