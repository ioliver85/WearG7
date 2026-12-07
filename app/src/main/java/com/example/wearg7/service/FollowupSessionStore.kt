package com.example.wearg7.service

import android.content.Context
import android.util.Log
import com.example.wearg7.BuildConfig
import com.example.wearg7.bluetooth.RecoveryTarget
import com.example.wearg7.storage.ConfirmedSensor
import com.example.wearg7.storage.FollowupIntent
import com.example.wearg7.storage.FollowupMode
import com.example.wearg7.storage.FollowupPausePreference
import com.example.wearg7.glucose.ValidatedReading
import com.example.wearg7.protocol.FollowupPlatformFailure
import com.example.wearg7.protocol.FollowupSeed
import com.example.wearg7.protocol.PeriodicGlucoseCoordinator
import com.example.wearg7.protocol.Recovery
import com.example.wearg7.ui.PeriodicGlucosePresentation
import com.example.wearg7.ui.PeriodicPhase
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal enum class SensorForgetState { Idle, Working, Failed, Done }

/** Todos los comandos se ejecutan en el hilo principal, incluidos los callbacks del servicio. */
class FollowupSessionStore(
    initiallyPaused: Boolean = false,
    private val savePaused: suspend (Boolean) -> Boolean = { true },
    scope: CoroutineScope? = null,
) {
    internal enum class Origin { Initial, Resume, Restore }

    internal class Delivery(
        val id: String,
        val seed: FollowupSeed,
        val code: String,
        val origin: Origin = Origin.Initial,
    )

    private var persistIntent: (suspend (FollowupIntent) -> Boolean)? = null
    private var intent = FollowupIntent(FollowupMode.Inactive)
    private val writes = Mutex()
    private var restoreGeneration = 0L
    internal val wantsRestore: Boolean get() = intent.mode == FollowupMode.Active && !blocksEntry
    internal val canRestore: Boolean get() = wantsRestore && !busy

    internal fun attachIntent(initial: FollowupIntent, save: suspend (FollowupIntent) -> Boolean) {
        intent = initial
        persistIntent = save
    }

    private suspend fun write(mode: FollowupMode, reference: String? = null): Boolean {
        val persist = persistIntent ?: return savePaused(mode == FollowupMode.Paused)
        val updated = FollowupIntent(mode, reference)
        if (!persist(updated)) return false
        intent = updated
        return true
    }

    internal fun matchesRestore(sensor: ConfirmedSensor): Boolean = wantsRestore && intent.matches(sensor)

    internal fun claimRestore(closed: Deferred<Unit>): String? {
        if (!canRestore) return null
        val id = UUID.randomUUID().toString()
        activeId = id
        serviceClosed = closed
        show(PeriodicPhase.Recovering)
        return id
    }

    internal fun restoreDelivery(id: String, sensor: ConfirmedSensor): Delivery? {
        if (!owns(id) || !matchesRestore(sensor)) return null
        val retained = mutable.value?.latestReading.takeIf { activeEndpoint == sensor.endpoint }
        activeEndpoint = sensor.endpoint
        val generation = --restoreGeneration
        return Delivery(id, FollowupSeed(generation, RecoveryTarget(sensor.endpoint, generation),
            retained, recovering = true), "", Origin.Restore)
    }

    internal fun owns(id: String): Boolean = activeId == id

    internal suspend fun bindActive(delivery: Delivery, sensor: ConfirmedSensor): Boolean =
        withContext(NonCancellable) {
            writes.withLock {
                if (!owns(delivery.id) || blocksEntry || sensor.endpoint != delivery.seed.target.endpointKey) {
                    return@withLock false
                }
                if (intent.mode == FollowupMode.Active && intent.matches(sensor)) return@withLock true
                write(FollowupMode.Active, sensor.reference)
            }
        }

    internal fun forget(onReady: () -> Unit = {}) {
        if (blocksEntry) return
        if (intent.mode != FollowupMode.Active && (persistIntent == null || !busy)) {
            stopCurrent()
            onReady()
            return
        }
        transition = true
        stopCurrent()
        transitionScope.launch {
            val saved = writes.withLock { write(FollowupMode.Inactive) }
            serviceClosed?.await()
            transition = false
            if (saved) { clearStopped(); onReady() }
            else show(PeriodicPhase.Stopped, "No se pudo desactivar el seguimiento. Vuelve a intentarlo.")
        }
    }

    private val mutableSensorForgetState = MutableStateFlow(SensorForgetState.Idle)
    internal val sensorForgetState = mutableSensorForgetState.asStateFlow()
    internal val canForgetSensor: Boolean get() = !transition && sensorForgetState.value != SensorForgetState.Working
    private val forgettingSensor: Boolean get() =
        sensorForgetState.value.let { it == SensorForgetState.Working || it == SensorForgetState.Failed }

    internal fun forgetSensor(cancelForeground: suspend () -> Unit, clearCredentials: suspend () -> Boolean) {
        if (!canForgetSensor) return
        mutableSensorForgetState.value = SensorForgetState.Working
        val service = serviceClosed
        stopCurrent()
        mutable.value = null
        transitionScope.launch(start = CoroutineStart.UNDISPATCHED) {
            val cleared = try {
                cancelForeground()
                service?.await()
                writes.withLock { write(FollowupMode.Inactive) } && clearCredentials()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                false
            }
            if (cleared) {
                paused = false
                pausedEndpoint = null
                activeEndpoint = null
                serviceClosed = null
            }
            mutableSensorForgetState.value = if (cleared) SensorForgetState.Done else SensorForgetState.Failed
        }
    }

    internal fun dismissSensorForgetResult() {
        mutableSensorForgetState.compareAndSet(SensorForgetState.Done, SensorForgetState.Idle)
    }

    private val transitionScope by lazy { scope ?: CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    private var paused = initiallyPaused
    private var transition = false
    private var pausedEndpoint: String? = null
    private var activeEndpoint: String? = null
    private var serviceClosed: Deferred<Unit>? = null
    private val mutable = MutableStateFlow<PeriodicGlucosePresentation?>(
        if (paused) PeriodicGlucosePresentation(0, PeriodicPhase.Paused, null) else null
    )
    val blocksEntry: Boolean get() = paused || transition || forgettingSensor
    internal val canResume: Boolean get() = paused && !transition && !forgettingSensor && !busy

    private fun show(phase: PeriodicPhase, detail: String = "", recovery: Recovery = Recovery.None) {
        val previous = mutable.value ?: PeriodicGlucosePresentation(0, phase, null)
        mutable.value = previous.copy(phase = phase, detail = detail, recovery = recovery,
            nextDueElapsedMs = null, pendingWindowClosesElapsedMs = null)
    }

    internal fun pause(
        reading: ValidatedReading? = null,
        endpoint: String? = null,
        confirmedSensor: suspend () -> ConfirmedSensor? = { null },
        cancelForeground: suspend () -> Unit,
    ) {
        if (blocksEntry) return
        transition = true
        pausedEndpoint = activeEndpoint ?: endpoint
        if (mutable.value == null && reading != null) {
            mutable.value = PeriodicGlucosePresentation(0, PeriodicPhase.Pausing, reading)
        }
        val service = serviceClosed
        show(PeriodicPhase.Pausing)
        stopCurrent()
        transitionScope.launch(start = CoroutineStart.UNDISPATCHED) {
            val persisted = async {
                writes.withLock {
                    val reference = intent.reference ?: confirmedSensor()
                        ?.takeIf { it.endpoint == pausedEndpoint }?.reference
                    write(FollowupMode.Paused, reference)
                }
            }
            cancelForeground()
            service?.await()
            paused = persisted.await()
            transition = false
            if (paused) {
                show(PeriodicPhase.Paused)
                if (BuildConfig.DEBUG) Log.d("WearG7Followup", "pause_confirmed")
            } else show(PeriodicPhase.PauseFailed, "No se pudo guardar la pausa. Vuelve a intentarlo.")
        }
    }

    internal fun resume(generation: Long, endpoint: suspend () -> String?, launch: (String) -> Unit) {
        if (!canResume) return
        transition = true
        show(PeriodicPhase.Resuming)
        transitionScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                val target = endpoint()
                if (target == null) {
                    resumeFailed("El emparejamiento guardado no está disponible.", Recovery.EditCode)
                    return@launch
                }
                val previous = mutable.value
                val sameSensor = target == pausedEndpoint
                val seed = FollowupSeed(generation, RecoveryTarget(target, generation),
                    previous?.latestReading.takeIf { sameSensor }, recovering = true)
                val delivery = Delivery(UUID.randomUUID().toString(), seed, "", Origin.Resume)
                pending = delivery
                activeEndpoint = target
                mutable.value = PeriodicGlucosePresentation(generation, PeriodicPhase.Resuming,
                    seed.firstReading, changeMgDl = previous?.changeMgDl.takeIf { sameSensor })
                launch(delivery.id)
                delay(15_000)
                if (pending?.id == delivery.id) resumeFailed(START_FAILED)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: FollowupPlatformFailure) {
                resumeFailed(failure.detail, failure.recovery)
            } catch (_: RuntimeException) {
                resumeFailed(START_FAILED)
            }
        }
    }

    internal suspend fun confirmResume(
        delivery: Delivery,
        sensor: ConfirmedSensor? = null,
        stillRunning: () -> Boolean = { true },
    ): Boolean {
        if (activeId != delivery.id || !transition || !paused) return false
        return withContext(NonCancellable) {
            writes.withLock {
                val previousReference = intent.reference
                if (!owns(delivery.id) || !stillRunning()) return@withLock false
                if (persistIntent != null && (sensor == null || sensor.endpoint != delivery.seed.target.endpointKey ||
                        previousReference != null && previousReference != sensor.reference)) return@withLock false
                if (!write(FollowupMode.Active, sensor?.reference)) return@withLock false
                if (!stillRunning()) {
                    write(FollowupMode.Paused, previousReference)
                    return@withLock false
                }
                paused = false
                transition = false
                true
            }
        }
    }

    internal fun acceptsResume(sensor: ConfirmedSensor): Boolean =
        paused && (intent.reference == null || intent.matches(sensor))

    internal fun abandonResume(id: String) {
        if (owns(id) && paused && transition) resumeFailed(START_FAILED)
    }

    internal fun resumeFailed(detail: String, recovery: Recovery = Recovery.None) {
        pending = null
        activeId = null
        transition = false
        show(PeriodicPhase.Paused, detail, recovery)
    }

    internal fun editPairingWhilePaused(onReady: () -> Unit) {
        if (!paused || transition || busy || mutable.value?.recovery != Recovery.EditCode) return
        transition = true
        show(PeriodicPhase.Resuming)
        transitionScope.launch(start = CoroutineStart.UNDISPATCHED) {
            if (writes.withLock { write(FollowupMode.Inactive) }) {
                paused = false
                transition = false
                mutable.value = null
                onReady()
            } else {
                resumeFailed("No se pudo guardar la reanudación.", Recovery.EditCode)
            }
        }
    }
    val state = mutable.asStateFlow()
    private var pending: Delivery? = null
    private var activeId: String? = null
    private var coordinator: PeriodicGlucoseCoordinator? = null
    val busy: Boolean get() = pending != null || activeId != null || serviceClosed?.isCompleted == false

    internal fun offer(seed: FollowupSeed, code: String): String? {
        if (busy || blocksEntry) return null
        val id = UUID.randomUUID().toString()
        pending = Delivery(id, seed, code)
        activeEndpoint = seed.target.endpointKey
        mutable.value = PeriodicGlucosePresentation(seed.generation, PeriodicPhase.Starting, seed.firstReading)
        return id
    }

    internal fun claim(id: String, closed: Deferred<Unit>? = null): Delivery? {
        val delivery = pending?.takeIf { it.id == id } ?: return null
        pending = null
        activeId = id
        serviceClosed = closed
        return delivery
    }

    internal fun publishStopped(generation: Long, reading: com.example.wearg7.glucose.ValidatedReading,
                                detail: String, recovery: Recovery = Recovery.Retry) {
        if (blocksEntry) return
        mutable.value = PeriodicGlucosePresentation(generation, PeriodicPhase.Stopped, reading,
            detail = detail, recovery = recovery)
    }

    internal fun fail(id: String, detail: String, recovery: Recovery = Recovery.Retry) {
        if (id != pending?.id && id != activeId) return
        val current = mutable.value
        pending = null
        activeId = null
        if (current != null && !blocksEntry) mutable.value = current.copy(
            phase = PeriodicPhase.Stopped, nextDueElapsedMs = null, detail = detail, recovery = recovery,
            pendingWindowClosesElapsedMs = null
        )
    }

    internal suspend fun run(delivery: Delivery, active: PeriodicGlucoseCoordinator, retainOwner: Boolean = false) {
        if (activeId != delivery.id) return
        coordinator = active
        val retained = mutable.value
        fun presentation(value: PeriodicGlucosePresentation): PeriodicGlucosePresentation =
            if (value.latestReading === retained?.latestReading) value.copy(changeMgDl = retained?.changeMgDl) else value
        if (!blocksEntry) mutable.value = presentation(active.state.value)
        try {
            coroutineScope {
                val forward = launch(start = CoroutineStart.UNDISPATCHED) {
                    active.state.collect { if (!blocksEntry) mutable.value = whileCleaning(presentation(it)) }
                }
                val worker = launch { active.run(delivery.code) }
                try {
                    worker.join()
                } finally {
                    forward.cancel()
                }
            }
        } finally {
            active.stop()
            if (!blocksEntry) mutable.value = presentation(active.state.value)
            coordinator = null
            if (!retainOwner) activeId = null
        }
    }

    internal fun release(id: String) {
        if (owns(id)) activeId = null
    }

    internal fun restoreFailed(detail: String, recovery: Recovery) {
        if (canRestore) show(PeriodicPhase.Stopped, detail, recovery)
    }

    internal fun waitingForBluetooth() {
        if (!blocksEntry) show(PeriodicPhase.Recovering, "Bluetooth desactivado", Recovery.BluetoothSettings)
    }

    internal var cancelService: (() -> Unit)? = null

    fun stopCurrent() {
        (pending?.id ?: activeId)?.let { stop(it) }
        cancelService?.invoke()
    }

    internal fun stop(id: String, detail: String = "Recepción detenida", recovery: Recovery = Recovery.Retry) {
        if (id == pending?.id || (id == activeId && coordinator == null)) {
            fail(id, detail, recovery)
        } else if (id == activeId) {
            coordinator?.let {
                it.stop(detail, recovery)
                if (!blocksEntry) mutable.value = whileCleaning(it.state.value)
            }
        }
    }

    private fun whileCleaning(state: PeriodicGlucosePresentation): PeriodicGlucosePresentation =
        if (state.phase == PeriodicPhase.Stopped) state.copy(phase = PeriodicPhase.Stopping) else state

    internal fun clearStopped() {
        if (!busy && !blocksEntry) mutable.value = null
    }

    companion object {
        internal const val START_FAILED = "No se pudo activar el seguimiento. Vuelve a intentarlo."
        private var instance: FollowupSessionStore? = null

        internal fun process(context: Context): FollowupSessionStore =
            instance ?: FollowupPausePreference(context.applicationContext).let { preference ->
                val intent = preference.read()
                if (BuildConfig.DEBUG) Log.d("WearG7Followup", "intent_loaded mode=${intent.mode}")
                FollowupSessionStore(intent.mode == FollowupMode.Paused).also {
                    it.attachIntent(intent, preference::save)
                    instance = it
                }
            }
    }
}
