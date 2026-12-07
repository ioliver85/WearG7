package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.*
import com.example.wearg7.glucose.ValidatedReading
import com.example.wearg7.storage.*
import com.example.wearg7.logging.*
import com.example.wearg7.ui.GlucosePhase
import kotlinx.coroutines.*

sealed interface FollowupResult {
    class Candidate(val reading: ValidatedReading): FollowupResult
    class Failed(val failure: ConnectionFailure, internal val attemptTimedOut: Boolean = false): FollowupResult
    data object NoProgress: FollowupResult
    data object StoragePending: FollowupResult
    data object Cancelled: FollowupResult
}
fun interface FollowupSessionPort {
    val uncertainStorage: Boolean get() = false
    suspend fun run(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
                    generation: Long, remainingBudgetMs: Long): FollowupResult
    suspend fun runWindow(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
                          generation: Long, remainingBudgetMs: Long, candidate: SensorCandidate?,
                          scanBudgetMs: Long?, directBondedFallback: Boolean = false): FollowupResult =
        run(target, code, prerequisites, generation, remainingBudgetMs)
    suspend fun recover(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
                        generation: Long): FollowupResult = run(target, code, prerequisites, generation, 120_000)
}

/** Una sesión nueva; conserva sin cambios la autenticación y recepción existentes. */
class FollowupSessionRunner(
    private val scanner: CandidateScanner,
    private val connector: GattConnector,
    private val writer: CredentialWriter,
    private val now: () -> Long,
    private val pair: suspend (SessionConnection, String, AuthenticationAttempt, (G7ConnectionState) -> Unit) -> AuthenticatedSessionResult = { session, pin, attempt, change ->
        authenticateWithSavedCredentials(session,pin,attempt,writer,change)
    },
    private val savedOnly: Boolean = false,
    private val onCredentialRenewed: suspend () -> Unit = {},
    private val acceptsSavedSensor: suspend () -> Boolean = { true },
): FollowupSessionPort {
    override val uncertainStorage: Boolean get() = storagePending()
    private fun storagePending() = writer.status.value in listOf(StorageStatus.Pending, StorageStatus.Unresolved)
    override suspend fun run(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
        generation: Long, remainingBudgetMs: Long): FollowupResult =
        runSession(target, code, prerequisites, generation, remainingBudgetMs)

    override suspend fun recover(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
        generation: Long): FollowupResult = runSession(target, code, prerequisites, generation, null)

    override suspend fun runWindow(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
        generation: Long, remainingBudgetMs: Long, candidate: SensorCandidate?, scanBudgetMs: Long?,
        directBondedFallback: Boolean): FollowupResult =
        runSession(target, code, prerequisites, generation, remainingBudgetMs, candidate, scanBudgetMs, directBondedFallback)

    private suspend fun runSession(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
        generation: Long, remainingBudgetMs: Long?, candidate: SensorCandidate? = null,
        scanBudgetMs: Long? = null, directBondedFallback: Boolean = false): FollowupResult {
        if (storagePending()) return FollowupResult.StoragePending
        if (target.createdInJourney != generation) return FollowupResult.Cancelled
        val scanDeadline = scanBudgetMs?.let { now() + it }
        val trace = G7Logger.root.journey().attempt()
        var acquired = false
        var engine: SessionAttempt? = null
        try {
            suspend fun attemptOnce(): FollowupResult {
                prerequisites.failure()?.let { return FollowupResult.Failed(it) }
                acquired = writer.acquire(trace)
                if (!acquired) return FollowupResult.Failed(
                    ConnectionFailure(ConnectionStage.Persisting, FailureCategory.StorageFailure))
                if (savedOnly && !acceptsSavedSensor()) return FollowupResult.Failed(
                    ConnectionFailure(ConnectionStage.Authentication, FailureCategory.RemoteRejected, Recovery.EditCode))
                val reserved = object: CredentialWriter {
                    override val status get() = writer.status
                    override suspend fun resume(endpoint: String)=writer.resume(endpoint)
                    override fun invalidateResume(endpoint: String)=writer.invalidateResume(endpoint)
                    override suspend fun publish(publication: ConfirmedPublication) {
                        writer.publish(publication)
                        if (publication.attempt.terminal == AuthenticationTerminal.Succeeded) onCredentialRenewed()
                    }
                }
                val directed = object: DiagnosticCandidateScanner {
                    override suspend fun findInitialSensor(budget: ManualSearchBudget): ScanOutcome = error("Solo búsqueda dirigida")
                    override suspend fun findSensor() = findSensor(trace)
                    override suspend fun findSensor(trace: TraceContext): ScanOutcome {
                        val outcome = when {
                            scanDeadline != null && now() >= scanDeadline -> ScanOutcome.NotFound
                            candidate != null -> ScanOutcome.Unique(candidate)
                            scanDeadline != null -> withTimeoutOrNull(scanDeadline - now()) {
                                scanner.awaitSensor(target, trace)
                            } ?: ScanOutcome.NotFound
                            remainingBudgetMs == null -> scanner.awaitSensor(target, trace)
                            else -> scanner.search(target, trace)
                        }
                        if (outcome is ScanOutcome.Unique && outcome.candidate.key != target.endpointKey)
                            throw ConnectionFailure(ConnectionStage.Scanning, FailureCategory.Ambiguous)
                        return outcome
                    }
                }
                val attempt = SessionAttempt(directed, connector, reserved, now = now, pair = if (!savedOnly) pair else { session, _, attempt, change ->
                        authenticateWithSavedCredentials(session, "", attempt, reserved, change, savedOnly = true)
                    },
                    discoveryMode = if (remainingBudgetMs == null) DiscoveryMode.ContinuousRecovery
                        else DiscoveryMode.Recovery, trace = trace, savedOnly = savedOnly,
                    bondedReconnect = scanDeadline?.takeIf { candidate == null }?.let {
                        BondedReconnect(target, it, autoConnect = !directBondedFallback)
                    })
                engine = attempt
                supervisorScope {
                    val job = async { attempt.startDiscovery(code, prerequisites) }
                    try { job.await() } catch (e: CancellationException) { currentCoroutineContext().ensureActive() }
                }
                return when (val value = attempt.state.value) {
                    G7ConnectionState.StoragePending -> FollowupResult.StoragePending
                    is G7ConnectionState.Glucose -> when {
                        value.presentation.phase == GlucosePhase.Received && value.presentation.latestReading != null ->
                            FollowupResult.Candidate(value.presentation.latestReading)
                        attempt.lastFailure != null -> FollowupResult.Failed(attempt.lastFailure!!)
                        value.presentation.phase == GlucosePhase.TimedOut -> FollowupResult.NoProgress
                        else -> FollowupResult.Cancelled
                    }
                    else -> attempt.lastFailure?.let { FollowupResult.Failed(it) } ?: FollowupResult.Cancelled
                }
            }
            val result = if (remainingBudgetMs == null) attemptOnce()
                else withTimeoutOrNull(remainingBudgetMs.coerceIn(1, 120000)) { attemptOnce() }
            return if (storagePending() || engine?.state?.value == G7ConnectionState.StoragePending) FollowupResult.StoragePending
                else result ?: FollowupResult.Failed(
                    ConnectionFailure(ConnectionStage.ReceivingGlucose, FailureCategory.Timeout), attemptTimedOut = true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return if (storagePending()) FollowupResult.StoragePending else FollowupResult.Failed(
                e as? ConnectionFailure ?: ConnectionFailure(ConnectionStage.ReceivingGlucose, FailureCategory.Platform))
        } finally {
            // El scope estructurado ya esperó todos los finally de SessionAttempt.
            if (acquired) writer.release()
        }
    }
}
