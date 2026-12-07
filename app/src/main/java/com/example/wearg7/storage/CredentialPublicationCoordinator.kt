package com.example.wearg7.storage

import com.example.wearg7.logging.*
import com.example.wearg7.protocol.AuthenticationAttempt
import com.example.wearg7.protocol.AuthenticationTerminal
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import java.util.UUID
import kotlin.coroutines.resume

/** Propietario de proceso. Abandonar publish no cancela el trabajador final. */
internal class CredentialPublicationCoordinator(
    private val backend: CredentialPublicationBackend,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val lock = Any()
    private var initialized = false
    private var blocked = true
    private var active: UUID? = null
    private var control: PublicationControl? = null
    private var selectedReference: String? = null
    private val mutableResolution = MutableStateFlow(PublicationResolution.Unresolved)
    val resolution = mutableResolution.asStateFlow()
    val canAdmit: Boolean get() = synchronized(lock) { initialized && !blocked && active == null }

    fun confirmedReference(): String? = synchronized(lock) {
        selectedReference.takeIf { initialized && !blocked && active == null }
    }

    /** Recuperación anterior a toda admisión. No llamar sobre un trabajador pendiente. */
    fun recover(trace: TraceContext = TraceContext.None): PublicationRecovery {
        trace.emit(Event.STORAGE_STATE,Phase.STORAGE,Outcome.STARTED)
        synchronized(lock) { check(!initialized && active == null); initialized = true }
        val recovered = try { backend.recover() } catch (_: Exception) { PublicationRecovery(RecoveryOutcome.Unresolved) }
        synchronized(lock) {
            control = recovered.control
            selectedReference = if (recovered.outcome == RecoveryOutcome.PreviousRecovered) recovered.control?.previous else recovered.control?.current
            blocked = recovered.outcome == RecoveryOutcome.Unresolved
            mutableResolution.value = if (blocked) PublicationResolution.Unresolved else PublicationResolution.Prepared
        }
        trace.end(Event.STORAGE_STATE,Phase.STORAGE,if(recovered.outcome == RecoveryOutcome.Unresolved) Outcome.UNRESOLVED else Outcome.COMPLETED)
        return recovered
    }

    suspend fun publish(candidate: PreparedCredentialCandidate, attempt: AuthenticationAttempt, trace: TraceContext = TraceContext.None): PublicationWaitOutcome {
        trace.emit(Event.STORAGE_STATE,Phase.STORAGE,Outcome.STARTED)
        var started = false
        try {
            currentCoroutineContext().ensureActive()
            synchronized(lock) { check(initialized && !blocked && active == null) { "Guardado anterior sin resolver" } }
            val remaining = attempt.persistenceWaitMs()
            if (remaining == 0L) {
                attempt.cancel()
                candidate.close()
                val outcome=attempt.waitOutcome()
                trace.end(Event.STORAGE_STATE,Phase.STORAGE,Outcome.CANCELLED)
                return outcome
            }
            withTimeoutOrNull(remaining) {
                suspendCancellableCoroutine<Unit> { continuation ->
                    // Instalar antes del inicio lógico, no esperar al dispatch del catch.
                    continuation.invokeOnCancellation { attempt.cancel() }
                    synchronized(lock) {
                        check(initialized && !blocked && active == null) { "Guardado anterior sin resolver" }
                        require(candidate.attemptId == attempt.attemptId)
                        val sequence = control?.sequence ?: 0L
                        check(sequence < Long.MAX_VALUE)
                        val next = PublicationControl(sequence+1,candidate.slot.storageName,selectedReference,UUID.randomUUID())
                        if (!attempt.beginFinalPublication(next.operation)) {
                            continuation.resume(Unit)
                            return@synchronized
                        }
                        started = true
                        active = next.operation
                        blocked = true
                        mutableResolution.value = PublicationResolution.FinalWriteInFlight
                        scope.launch {
                            val receipt = try { backend.publish(next) } catch (_: Exception) { null }
                            candidate.close()
                            synchronized(lock) {
                                if (receipt != null && receipt.control.matches(next)) {
                                    control = next
                                    selectedReference = next.current
                                    attempt.publishSuccess(receipt)
                                    mutableResolution.value = PublicationResolution.Confirmed
                                    active = null
                                    blocked = false
                                } else {
                                    attempt.markStoragePending()
                                    mutableResolution.value = PublicationResolution.Unresolved
                                }
                            }
                            trace.end(Event.STORAGE_STATE,Phase.STORAGE,if(receipt != null && receipt.control.matches(next)) Outcome.COMPLETED else Outcome.UNRESOLVED)
                            continuation.resume(Unit)
                        }
                    }
                }
            }
            val outcome=attempt.waitOutcome()
            if(outcome == PublicationWaitOutcome.StoragePending) trace.emit(Event.STORAGE_STATE,Phase.STORAGE,Outcome.PENDING)
            return outcome
        } catch (cancelled: CancellationException) {
            attempt.cancel()
            trace.emit(Event.STORAGE_STATE,Phase.STORAGE,if(started) Outcome.PENDING else Outcome.CANCELLED)
            if (!started) candidate.close()
            throw cancelled
        } catch (failure: Exception) {
            trace.emit(Event.STORAGE_STATE,Phase.STORAGE,Outcome.FAILED,Reason.STORAGE)
            if (!started) candidate.close()
            throw failure
        }
    }

    /** Se ejecuta con la admisión reservada por el propietario de almacenamiento. */
    suspend fun forget(): Boolean {
        resolution.first { it != PublicationResolution.FinalWriteInFlight }
        val committed = runCatching { backend.forget() }.getOrDefault(false)
        synchronized(lock) {
            active = null
            selectedReference = null
            blocked = !committed
            if (committed) control = null
            mutableResolution.value = if (committed) PublicationResolution.Prepared else PublicationResolution.Unresolved
        }
        return committed
    }

    private fun AuthenticationAttempt.waitOutcome(): PublicationWaitOutcome = when (terminal) {
        AuthenticationTerminal.Succeeded -> PublicationWaitOutcome.Completed
        AuthenticationTerminal.Cancelled -> PublicationWaitOutcome.Cancelled
        AuthenticationTerminal.StoragePending -> PublicationWaitOutcome.StoragePending
        else -> PublicationWaitOutcome.Failed
    }
}
