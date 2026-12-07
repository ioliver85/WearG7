package com.example.wearg7.service

import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.wearg7.BuildConfig
import com.example.wearg7.bluetooth.G7GattClient
import com.example.wearg7.bluetooth.G7Scanner
import com.example.wearg7.nightscout.NightscoutProcess
import com.example.wearg7.protocol.FollowupPlatformFailure
import com.example.wearg7.protocol.FollowupSeed
import com.example.wearg7.protocol.FollowupSessionRunner
import com.example.wearg7.protocol.PeriodicGlucoseCoordinator
import com.example.wearg7.protocol.Recovery
import com.example.wearg7.service.FollowupSessionStore.Origin
import com.example.wearg7.storage.AuthenticationProcessProvider
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

class G7ConnectionService : Service() {
    private val sessions by lazy { FollowupSessionStore.process(applicationContext) }
    private val credentials by lazy { AuthenticationProcessProvider.get(applicationContext) }
    private val prerequisites by lazy { FollowupPrerequisites(applicationContext) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val radioOn by lazy { MutableStateFlow(prerequisites.bluetooth().enabled) }
    private var closed: CompletableDeferred<Unit>? = null
    private var worker: Job? = null
    private var coordinator: PeriodicGlucoseCoordinator? = null
    private var interruptedByRadio = false
    private var destroyed = false

    private val bluetoothChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != BluetoothAdapter.ACTION_STATE_CHANGED) return
            val enabled = prerequisites.bluetooth().enabled
            radioOn.value = enabled
            if (!enabled) {
                coordinator?.let {
                    interruptedByRadio = true
                    it.stop("Bluetooth desactivado", Recovery.BluetoothSettings)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(this, bluetoothChanges,
            IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED), ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (closed != null) return START_STICKY
        val completion = CompletableDeferred<Unit>()
        val delivery = if (intent?.action == START) {
            intent.data?.lastPathSegment?.let { sessions.claim(it, completion) }
        } else null
        val restore = intent == null || intent.action == RESTORE || intent.action == BOOT_RESTORE
        val id = delivery?.id ?: if (restore) sessions.claimRestore(completion) else null

        // Un arranque solicitado con startForegroundService exige promoción incluso si
        // la pausa ya invalidó la entrega antes de que llegara al servicio.
        val boot = intent?.action == BOOT_RESTORE
        if (id == null && !boot) {
            stopSelfResult(startId)
            return START_NOT_STICKY
        }
        val simulated = BuildConfig.DEBUG && intent?.getBooleanExtra(DEBUG_FAIL_PROMOTION, false) == true
        try {
            check(!simulated)
            ServiceCompat.startForeground(this, FollowupNotification.ID, FollowupNotification.create(this),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        } catch (_: RuntimeException) {
            val issue = prerequisites.issue()
            if (id != null) {
                if (delivery?.origin == Origin.Resume) {
                    sessions.resumeFailed(issue?.message ?: FollowupSessionStore.START_FAILED,
                        issue?.recovery ?: Recovery.Retry)
                } else {
                    sessions.fail(id, issue?.message ?: FollowupSessionStore.START_FAILED,
                        issue?.recovery ?: Recovery.Retry)
                }
                completion.complete(Unit)
            }
            stopSelfResult(startId)
            return START_NOT_STICKY
        }
        if (id == null) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        closed = completion
        sessions.cancelService = { worker?.cancel() }
        worker = scope.launch {
            try {
                val sensor = withTimeoutOrNull(10_000) { credentials.confirmedSensor() }
                if (!sessions.owns(id)) return@launch
                val resolved = delivery ?: sensor?.let { sessions.restoreDelivery(id, it) }
                if (resolved == null || sensor == null || sensor.endpoint != resolved.seed.target.endpointKey) {
                    val message = "El emparejamiento guardado no está disponible."
                    if (delivery?.origin == Origin.Resume) sessions.resumeFailed(message, Recovery.EditCode)
                    else sessions.fail(id, message, Recovery.EditCode)
                    return@launch
                }
                val issue = prerequisites.issue(allowRadioOff = resolved.origin != Origin.Resume)
                if (issue != null) {
                    if (resolved.origin == Origin.Resume) sessions.resumeFailed(issue.message, issue.recovery)
                    else sessions.fail(id, issue.message, issue.recovery)
                    return@launch
                }
                when (resolved.origin) {
                    Origin.Initial -> if (!sessions.bindActive(resolved, sensor)) {
                        sessions.fail(id, "No se pudo guardar el seguimiento.")
                        return@launch
                    }
                    Origin.Resume -> {
                        if (!sessions.acceptsResume(sensor)) {
                            sessions.resumeFailed("El emparejamiento guardado ha cambiado.", Recovery.EditCode)
                            return@launch
                        }
                        if (!sessions.confirmResume(resolved, sensor) { !destroyed }) {
                            sessions.resumeFailed("No se pudo guardar la reanudación.")
                            return@launch
                        }
                    }
                    Origin.Restore -> Unit
                }
                follow(resolved)
            } finally {
                if (delivery?.origin == Origin.Resume) sessions.abandonResume(id)
                sessions.cancelService = null
                sessions.release(id)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private suspend fun follow(delivery: FollowupSessionStore.Delivery) {
        val context = applicationContext
        val scheduler = FollowupWakeScheduler(context)
        var seed = delivery.seed
        var requireNewReading = delivery.origin == Origin.Restore
        while (sessions.owns(delivery.id) && !sessions.blocksEntry) {
            prerequisites.issue(allowRadioOff = true)?.let {
                sessions.fail(delivery.id, it.message, it.recovery)
                return
            }
            if (!prerequisites.bluetooth().enabled) {
                radioOn.value = prerequisites.bluetooth().enabled
                sessions.waitingForBluetooth()
                if (BuildConfig.DEBUG) Log.d("WearG7Followup", "bluetooth_wait_started")
                radioOn.first { it }
                if (BuildConfig.DEBUG) Log.d("WearG7Followup", "bluetooth_wait_ended")
                val sensor = credentials.confirmedSensor()
                if (sensor == null || !sessions.matchesRestore(sensor)) {
                    sessions.fail(delivery.id, "El emparejamiento guardado no está disponible.", Recovery.EditCode)
                    return
                }
                continue
            }
            interruptedByRadio = false
            val runner = FollowupSessionRunner(G7Scanner(context), G7GattClient(context), credentials,
                SystemClock::elapsedRealtime, savedOnly = seed.recovering,
                onCredentialRenewed = {
                    val renewed = credentials.confirmedSensor()
                    if (renewed == null || !sessions.bindActive(delivery, renewed)) {
                        throw FollowupPlatformFailure("No se pudo conservar el emparejamiento del seguimiento.", Recovery.Retry)
                    }
                },
                acceptsSavedSensor = { credentials.confirmedSensor()?.let(sessions::matchesRestore) == true })
            val active = PeriodicGlucoseCoordinator(
                seed, runner, SystemClock::elapsedRealtime,
                checks = {
                    prerequisites.issue()?.let { throw FollowupPlatformFailure(it.message, it.recovery) }
                    prerequisites.bluetooth()
                },
                awaitDue = scheduler::await,
                awaitFallback = scheduler::awaitFallback,
                awaitAdvertisement = FollowupAdvertisement(context, seed.target)::await,
                withAwake = scheduler::acquire,
                onReadingAdmitted = { endpoint, reading, admittedAt ->
                    if (sessions.owns(delivery.id) && !sessions.blocksEntry) {
                        NightscoutProcess.get(context).publisher.admit(endpoint, reading, admittedAt, background = true)
                    }
                },
                onReadingMissed = {
                    if (sessions.owns(delivery.id) && !sessions.blocksEntry) {
                        MissedReadingNotification.post(context)
                    }
                },
                firstMeasurementFloor = SystemClock.elapsedRealtime().takeIf { requireNewReading },
            )
            coordinator = active
            if (BuildConfig.DEBUG) Log.d("WearG7Followup", "acquisition_started generation=${seed.generation}")
            try {
                sessions.run(delivery, active, retainOwner = true)
            } finally {
                coordinator = null
                if (BuildConfig.DEBUG) Log.d("WearG7Followup", "acquisition_ended generation=${seed.generation}")
            }
            if (!interruptedByRadio && active.state.value.recovery != Recovery.BluetoothSettings) return
            seed = FollowupSeed(seed.generation, seed.target, active.state.value.latestReading, recovering = true)
            requireNewReading = true
        }
    }

    override fun onDestroy() {
        unregisterReceiver(bluetoothChanges)
        destroyed = true
        scope.cancel()
        val completion = closed
        val running = worker
        if (running == null) completion?.complete(Unit)
        else running.invokeOnCompletion { completion?.complete(Unit) }
        super.onDestroy()
    }

    companion object {
        internal const val START = "com.example.wearg7.followup.START"
        internal const val DEBUG_FAIL_PROMOTION = "debug_fail_followup_promotion"
        private const val RESTORE = "com.example.wearg7.followup.RESTORE"
        private const val BOOT_RESTORE = "com.example.wearg7.followup.BOOT_RESTORE"

        internal fun requestStart(context: Context, id: String, failPromotion: Boolean) {
            val intent = Intent(context, G7ConnectionService::class.java).apply {
                action = START
                data = android.net.Uri.Builder().scheme("wearg7").authority("followup").appendPath(id).build()
                if (BuildConfig.DEBUG && failPromotion) putExtra(DEBUG_FAIL_PROMOTION, true)
            }
            checkNotNull(context.startService(intent))
        }

        internal fun requestRestore(context: Context, fromBoot: Boolean = false) {
            val intent = Intent(context, G7ConnectionService::class.java)
                .setAction(if (fromBoot) BOOT_RESTORE else RESTORE)
            if (fromBoot) ContextCompat.startForegroundService(context, intent)
            else checkNotNull(context.startService(intent))
        }
    }
}
