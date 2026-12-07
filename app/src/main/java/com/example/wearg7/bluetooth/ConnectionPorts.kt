package com.example.wearg7.bluetooth

import com.example.wearg7.logging.*
import com.example.wearg7.protocol.*
import kotlinx.coroutines.Deferred
interface CandidateScanner {
    suspend fun findInitialSensor(budget: ManualSearchBudget, trace: TraceContext): ScanOutcome = findInitialSensor(budget)
    suspend fun findSensor(trace: TraceContext): ScanOutcome = findSensor()
    suspend fun findSensor(target: RecoveryTarget, trace: TraceContext): ScanOutcome = findSensor(target)
    suspend fun awaitSensor(target: RecoveryTarget, trace: TraceContext): ScanOutcome = search(target, trace)
    /** Búsqueda acotada por el recorrido de alta tras una verificación fallida. */
    suspend fun findEnrollmentRetry(previous: RecoveryTarget, trace: TraceContext): ScanOutcome =
        awaitSensor(previous, trace)
    suspend fun findInitialSensor(budget: ManualSearchBudget): ScanOutcome
    suspend fun findSensor(): ScanOutcome
    /** Sin implementación dirigida no es seguro reutilizar la selección libre. */
    suspend fun findSensor(target: RecoveryTarget): ScanOutcome = throw ConnectionFailure(ConnectionStage.Scanning, FailureCategory.Incompatible)
}
interface GattConnector {
    suspend fun connect(candidate: SensorCandidate, trace: TraceContext, progress: (ConnectionStage) -> Unit): SessionConnection = connect(candidate, progress)
    suspend fun connect(candidate: SensorCandidate, progress: (ConnectionStage) -> Unit): SessionConnection

    /** Devuelve null si falta un dispositivo vinculado para el objetivo. */
    suspend fun connectBonded(
        target: RecoveryTarget, deadlineElapsedMs: Long, autoConnect: Boolean, trace: TraceContext,
        progress: (ConnectionStage) -> Unit,
    ): SessionConnection? = null
}
/** Solo los adaptadores que implementan contexto por llamada optan por esta ruta.
 * Evita que la delegación Kotlin de sobrecargas omita overrides de puertos antiguos. */
interface DiagnosticCandidateScanner : CandidateScanner
suspend fun CandidateScanner.searchInitial(budget: ManualSearchBudget, trace: TraceContext): ScanOutcome =
    if(this is DiagnosticCandidateScanner) findInitialSensor(budget,trace) else findInitialSensor(budget)
suspend fun CandidateScanner.search(trace: TraceContext): ScanOutcome =
    if(this is DiagnosticCandidateScanner) findSensor(trace) else findSensor()
suspend fun CandidateScanner.search(target: RecoveryTarget, trace: TraceContext): ScanOutcome =
    if(this is DiagnosticCandidateScanner) findSensor(target,trace) else findSensor(target)
interface SessionConnection : G7Transport, ConfigurableG7Transport {
    val diagnostic: TraceContext get() = TraceContext.None
    fun diagnosticOperation(trace: TraceContext?) {}
    val bondController: BondController? get() = null
    val deviceAddress: String? get() = null
    val deviceName: String? get() = null
    val disconnected: Deferred<ConnectionFailure>
    fun authenticationBudget(attempt: AuthenticationAttempt) {}
    fun glucoseBudget(attempt: FirstGlucoseAttempt) {}
    suspend fun prepareGlucose() { throw ConnectionFailure(ConnectionStage.PreparingGlucose, FailureCategory.Incompatible) }
    suspend fun prepareAuthentication()
    fun close()
    suspend fun closeAndAwait() = close()
}

