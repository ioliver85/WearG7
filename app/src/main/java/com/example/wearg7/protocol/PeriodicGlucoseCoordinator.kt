package com.example.wearg7.protocol

import android.util.Log
import com.example.wearg7.BuildConfig
import com.example.wearg7.bluetooth.SensorCandidate
import com.example.wearg7.glucose.PeriodicGlucoseLatency
import com.example.wearg7.glucose.PeriodicReadingPolicy
import com.example.wearg7.ui.PeriodicGlucosePresentation
import com.example.wearg7.ui.PeriodicPhase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.selects.select

class FollowupPlatformFailure(val detail: String, val recovery: Recovery) : RuntimeException(detail)

data class AdvertisementWake(val candidate: SensorCandidate, val dueElapsedMs: Long)

class PeriodicGlucoseCoordinator(
    val seed: FollowupSeed,
    private val runner: FollowupSessionPort,
    private val now: () -> Long,
    private val checks: () -> ConnectionPrerequisites,
    private val awaitDue: suspend (Long) -> Unit = { delay((it - now()).coerceAtLeast(0)) },
    private val withAwake: suspend (Long, suspend () -> FollowupResult) -> FollowupResult = { _, read -> read() },
    private val firstMeasurementFloor: Long? = null,
    private val onReadingAdmitted: (String, com.example.wearg7.glucose.ValidatedReading, Long) -> Unit = { _, _, _ -> },
    private val awaitAdvertisement: (suspend (windowDue: (observed: Long, delivered: Long) -> Long?) -> AdvertisementWake?)? = null,
    private val awaitFallback: suspend (Long) -> Unit = awaitDue,
    private val onReadingMissed: () -> Unit = {},
) {
    private val policy = PeriodicReadingPolicy()
    private val mutable = MutableStateFlow(PeriodicGlucosePresentation(seed.generation,
        if (seed.recovering) PeriodicPhase.Recovering else PeriodicPhase.Waiting,
        seed.firstReading, seed.firstReading?.let(policy::nextDue)))
    val state = mutable.asStateFlow()
    private var stopped = false
    private var owner: Job? = null
    private var started = false

    fun stop(detail: String = "Recepción detenida", recovery: Recovery = Recovery.Retry) {
        if (stopped) return
        stopped = true
        if (BuildConfig.DEBUG) mutable.value.latestReading?.let(PeriodicGlucoseLatency.debug::clear)
        mutable.value = mutable.value.copy(phase = PeriodicPhase.Stopped, nextDueElapsedMs = null,
            detail = detail, recovery = recovery, pendingWindowClosesElapsedMs = null)
        owner?.cancel()
    }

    suspend fun run(code: String) {
        if (started || stopped) return
        started = true
        owner = currentCoroutineContext().job
        var recovering = seed.recovering
        var due = seed.firstReading?.let { policy.nextWindowAtOrAfter(it, now() - WINDOW_TAIL_MS + 1) } ?: now()
        try {
            while (!stopped) {
                val reference = mutable.value.latestReading
                val phase = if (recovering) PeriodicPhase.Recovering else PeriodicPhase.Waiting
                mutable.value = mutable.value.copy(phase = phase, nextDueElapsedMs = due,
                    pendingWindowClosesElapsedMs = reference?.let { due + WINDOW_TAIL_MS })
                val wake = if (reference == null) {
                    awaitDue(due)
                    null
                } else {
                    val earliestDue = due
                    awaitWindow(earliestDue) { observed, delivered ->
                        // Una alarma diferida puede dejar esta espera activa durante varios ciclos.
                        val nominal = policy.nextWindowAtOrAfter(reference, maxOf(earliestDue, observed - WINDOW_TAIL_MS + 1))
                        nominal.takeIf { observed >= it - WINDOW_LEAD_MS && delivered < it + WINDOW_TAIL_MS }
                    }
                }
                val skippedWindows = wake != null && wake.dueElapsedMs > due
                if (wake != null) due = wake.dueElapsedMs
                currentCoroutineContext().ensureActive()

                val prerequisites = checks()
                prerequisites.failure()?.let { stopForFailure(it); return }
                if (skippedWindows) onReadingMissed()
                val start = now()
                val scanBudget = reference?.let { due + WINDOW_TAIL_MS - start }
                if (scanBudget != null && scanBudget <= 0) {
                    if (BuildConfig.DEBUG) Log.d(LOG_TAG, "window_skipped_late_ms=${-scanBudget}")
                    reportWindow("El reloj despertó fuera de la ventana")
                    onReadingMissed()
                    recovering = true
                    due = policy.nextWindowAtOrAfter(checkNotNull(reference), start - WINDOW_TAIL_MS + 1)
                    continue
                }
                val directBondedFallback = reference != null && awaitAdvertisement != null && wake == null
                if (BuildConfig.DEBUG) {
                    val wakeSource = when {
                        wake != null -> "advertisement"
                        directBondedFallback -> "alarm"
                        reference == null -> "bootstrap"
                        else -> "scheduled"
                    }
                    Log.d(LOG_TAG, "attempt_elapsed_ms=$start scan_budget_ms=${scanBudget ?: BOOTSTRAP_SCAN_MS} wake_source=$wakeSource")
                }
                mutable.value = mutable.value.copy(
                    phase = if (phase == PeriodicPhase.Waiting) PeriodicPhase.Acquiring else phase,
                    pendingWindowClosesElapsedMs = null, nextDueElapsedMs = null,
                )
                val result = withTimeoutOrNull(MAX_ATTEMPT_MS) {
                    withAwake(MAX_ATTEMPT_MS) {
                        runner.runWindow(seed.target, code, prerequisites, seed.generation, MAX_ATTEMPT_MS,
                            candidate = wake?.candidate, scanBudgetMs = scanBudget ?: BOOTSTRAP_SCAN_MS,
                            directBondedFallback = directBondedFallback)
                    }
                } ?: FollowupResult.NoProgress

                currentCoroutineContext().ensureActive()
                if (stopped) return
                if (result == FollowupResult.StoragePending || runner.uncertainStorage) {
                    reportWindow("Guardado de autenticación pendiente")
                    stop("El almacenamiento requiere intervención. Revisa el estado antes de reintentar.")
                    return
                }
                val completed = now()
                checks().failure()?.let { stopForFailure(it); return }
                val previousReading = mutable.value.latestReading
                if (result is FollowupResult.Candidate && policy.accepts(previousReading, result.reading, completed) &&
                    (firstMeasurementFloor == null || !recovering ||
                        policy.measuredAfter(result.reading, firstMeasurementFloor))) {
                    recovering = false
                    due = policy.nextWindowAtOrAfter(result.reading, completed - WINDOW_TAIL_MS + 1)
                    val previousGlucose = previousReading?.glucoseMgDl
                    val currentGlucose = result.reading.glucoseMgDl
                    val changeMgDl = if (currentGlucose != null && previousGlucose != null) {
                        currentGlucose - previousGlucose
                    } else null
                    mutable.value = PeriodicGlucosePresentation(
                        seed.generation, PeriodicPhase.Waiting, result.reading, due,
                        changeMgDl = changeMgDl, lastWindowResult = "Lectura recibida",
                    )
                    onReadingAdmitted(seed.target.endpointKey, result.reading, completed)
                    if (BuildConfig.DEBUG) {
                        PeriodicGlucoseLatency.debug.admitted(result.reading, completed)
                        Log.d(LOG_TAG, "reading_admitted_elapsed_ms=$completed")
                    }
                    continue
                }

                if (result == FollowupResult.Cancelled) { stop(); return }
                val failed = result as? FollowupResult.Failed
                val failure = failed?.failure
                reportWindow(when {
                    failed?.attemptTimedOut == true -> "Intento agotado sin lectura nueva"
                    failure != null -> windowFailure(failure)
                    result is FollowupResult.Candidate -> "Lectura repetida o fuera de plazo"
                    else -> "Intento agotado sin lectura nueva"
                })
                if (reference != null) onReadingMissed()
                if (failure != null && (seed.recovering && failure.recovery == Recovery.EditCode ||
                        !RecoveryPolicy.retryable(failure) && !PairingRecoveryPolicy.retryable(failure))) {
                    stop(failure.userMessage, failure.recovery)
                    return
                }

                recovering = true
                due = if (reference == null) completed + UNKNOWN_WINDOW_RETRY_MS else
                    policy.nextWindowAtOrAfter(reference, maxOf(due + 1, completed - WINDOW_TAIL_MS + 1))
            }
        } catch (failure: FollowupPlatformFailure) {
            reportWindow(failure.detail)
            stop(failure.detail, failure.recovery)
        } finally {
            owner = null
            if (!stopped) stop()
        }
    }

    private suspend fun awaitWindow(
        due: Long,
        windowDue: (observed: Long, delivered: Long) -> Long?,
    ): AdvertisementWake? {
        val listen = awaitAdvertisement
        if (listen == null) {
            awaitDue(due - WINDOW_LEAD_MS)
            return null
        }
        return coroutineScope {
            val advertisement = async(start = CoroutineStart.UNDISPATCHED) { listen(windowDue) }
            val fallback = async { awaitFallback(due + FALLBACK_DELAY_MS) }
            try {
                select {
                    advertisement.onAwait { wake ->
                        if (wake == null) fallback.await()
                        wake
                    }
                    fallback.onAwait { null }
                }
            } finally {
                advertisement.cancel()
                fallback.cancel()
            }
        }
    }

    private fun reportWindow(detail: String) {
        mutable.value = mutable.value.copy(lastWindowResult = detail, pendingWindowClosesElapsedMs = null)
    }

    private fun stopForFailure(failure: ConnectionFailure) {
        reportWindow(windowFailure(failure))
        stop(failure.userMessage, failure.recovery)
    }

    private fun windowFailure(failure: ConnectionFailure): String = when {
        failure.stage == ConnectionStage.Prerequisites -> failure.userMessage
        failure.stage == ConnectionStage.Scanning && failure.category == FailureCategory.NotFound ->
            "Sensor no detectado"
        failure.category == FailureCategory.Disconnected -> "Desconexión durante ${failure.stage.label()}"
        failure.category in listOf(FailureCategory.Timeout, FailureCategory.AuthenticationTimeout, FailureCategory.StorageTimeout) ->
            "Tiempo agotado durante ${failure.stage.label()}"
        else -> "Fallo durante ${failure.stage.label()}"
    }

    private companion object {
        const val LOG_TAG = "WearG7Followup"
        const val MAX_ATTEMPT_MS = 120_000L
        const val WINDOW_LEAD_MS = 15_000L
        const val WINDOW_TAIL_MS = 30_000L
        const val FALLBACK_DELAY_MS = 10_000L
        const val BOOTSTRAP_SCAN_MS = 45_000L
        // Sin referencia, desplazar el escaneo para que no repita la misma fase del sensor.
        const val UNKNOWN_WINDOW_RETRY_MS = 17_000L
    }
}
