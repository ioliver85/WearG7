package com.example.wearg7.storage

import com.example.wearg7.logging.*
import com.example.wearg7.protocol.AuthenticatedSessionResult
import com.example.wearg7.protocol.AuthenticationAttempt
import com.example.wearg7.protocol.ConnectionFailure
import com.example.wearg7.protocol.ConnectionStage
import com.example.wearg7.protocol.FailureCategory
import com.example.wearg7.protocol.SessionPreparation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/** Solo prepara un espacio aislado. No puede publicar ni emitir un recibo de éxito. */
internal fun interface CredentialCandidateBackend {
    fun stage(record: CredentialRecord): CredentialCandidateSlot
    /** Solo libera propiedad en memoria; no debe bloquear ni realizar E/S. */
    fun abandon(slot: CredentialCandidateSlot) {}
}

internal class CredentialCandidateSlot internal constructor(internal val storageName: String) {
    override fun toString() = "CredentialCandidateSlot(redactado)"
}

/** No es un recibo de publicación ni autoriza AuthenticationTerminal.Succeeded. */
internal class PreparedCredentialCandidate internal constructor(
    internal val attemptId: Long,
    internal val slot: CredentialCandidateSlot,
    private val release: (CredentialCandidateSlot) -> Unit,
) : AutoCloseable {
    private val closed = AtomicBoolean(false)
    override fun close() { if (closed.compareAndSet(false, true)) release(slot) }
    override fun toString() = "PreparedCredentialCandidate(redactado)"
}

internal class CredentialCandidateStager(
    private val backend: CredentialCandidateBackend,
    private val worker: SessionPreparation = storageWorker,
) {
    suspend fun stage(result: AuthenticatedSessionResult, attempt: AuthenticationAttempt, trace: TraceContext = TraceContext.None): PreparedCredentialCandidate {
        if (result.attemptId != attempt.attemptId) throw ConnectionFailure(ConnectionStage.Persisting, FailureCategory.UnexpectedMessage)
        trace.emit(Event.STORAGE_STATE,Phase.PREPARING,Outcome.STARTED)
        val pending = AtomicReference<CredentialCandidateSlot?>(null)
        fun abandonPending() { pending.getAndSet(null)?.let(backend::abandon) }
        try {
            currentCoroutineContext().ensureActive()
            attempt.remainingMs(5_000)
            attempt.beginPersistence()
            val slot = withTimeoutOrNull(attempt.remainingMs(5_000)) {
                worker.compute(onDiscard = { _: CredentialCandidateSlot -> abandonPending() }) {
                    // El trabajador posee sus copias hasta acabar la E/S, incluso si
                    // el llamador abandona la espera. Nunca recibe el almacén activo.
                    val credentials = result.copyCredentials()
                    var record: CredentialRecord? = null
                    try {
                        val snapshot = CredentialRecord.decode(credentials, 2, CredentialTrust.RemoteAccepted.name)
                        record = snapshot
                        backend.stage(snapshot).also { pending.set(it) }
                    } finally {
                        credentials.sharedKey.fill(0)
                        record?.credentials?.sharedKey?.fill(0)
                    }
                }
            }
            if (slot == null) {
                // Prioridad del plazo global frente al local, si el reloj ya venció.
                attempt.remainingMs(5_000)
                throw ConnectionFailure(ConnectionStage.Persisting, FailureCategory.StorageTimeout)
            }
            currentCoroutineContext().ensureActive()
            attempt.remainingMs(5_000)
            val prepared = PreparedCredentialCandidate(attempt.attemptId, slot, backend::abandon)
            check(pending.compareAndSet(slot, null))
            trace.emit(Event.STORAGE_STATE,Phase.PREPARING,Outcome.COMPLETED)
            return prepared
        } catch (cancelled: CancellationException) {
            trace.emit(Event.STORAGE_STATE,Phase.PREPARING,Outcome.FAILED,Reason.STORAGE)
            abandonPending()
            attempt.cancel()
            throw cancelled
        } catch (failure: ConnectionFailure) {
            trace.emit(Event.STORAGE_STATE,Phase.PREPARING,Outcome.FAILED,Reason.STORAGE)
            abandonPending()
            attempt.fail()
            val category = when (failure.category) {
                FailureCategory.AuthenticationTimeout, FailureCategory.StorageTimeout -> failure.category
                else -> FailureCategory.StorageFailure
            }
            throw ConnectionFailure(ConnectionStage.Persisting, category)
        } catch (_: Exception) {
            trace.emit(Event.STORAGE_STATE,Phase.PREPARING,Outcome.FAILED,Reason.STORAGE)
            abandonPending()
            attempt.fail()
            throw ConnectionFailure(ConnectionStage.Persisting, FailureCategory.StorageFailure)
        }
    }

    private companion object { val storageWorker = SessionPreparation() }
}
