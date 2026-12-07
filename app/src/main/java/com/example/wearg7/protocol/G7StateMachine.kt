package com.example.wearg7.protocol

import com.example.wearg7.logging.*
import com.example.wearg7.bluetooth.*
import com.example.wearg7.storage.*
import com.example.wearg7.ui.*
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/** Propietario del recorrido; cada SessionAttempt posee únicamente una conexión. */
class G7StateMachine(
    private val scanner: CandidateScanner,
    private val connector: GattConnector,
    private val credentialStore: CredentialWriter,
    private val timeouts: ConnectionTimeouts = ConnectionTimeouts(),
    private val now: () -> Long = { System.nanoTime()/1_000_000 },
    private val pair: suspend (SessionConnection,String,AuthenticationAttempt,(G7ConnectionState)->Unit)->AuthenticatedSessionResult = { session,pin,attempt,change ->
        authenticateWithSavedCredentials(session,pin,attempt,credentialStore,change)
    },
    private val receiveGlucose: Boolean = true,
    // Solo para pruebas de la sesión aislada; producción siempre habilita recuperación.
    private val automaticRecovery: Boolean = receiveGlucose,
    private val diagnostics: TraceContext = G7Logger.root,
    private val onReadingAdmitted: (String, com.example.wearg7.glucose.ValidatedReading, Long) -> Unit = { _, _, _ -> },
) {
    private val gate = Any()
    private val running = AtomicBoolean(false)
    private val generation = AtomicLong()
    private val mutableState = MutableStateFlow<G7ConnectionState>(G7ConnectionState.Idle)
    val state = mutableState.asStateFlow()
    @Volatile private var owner: Job? = null
    @Volatile private var active: SessionAttempt? = null
    @Volatile private var checks = ConnectionPrerequisites()
    @Volatile private var stopped = false
    @Volatile private var discardOnFinish = false
    @Volatile private var stopFailure: ConnectionFailure? = null
    @Volatile private var cycle: RecoveryCycle? = null
    @Volatile private var journeyTrace: TraceContext = TraceContext.None
    @Volatile private var recoveryTrace: TraceContext = TraceContext.None
    var initialOutcome: InitialOutcome? = null; private set
    var completion: AttemptCompletion? = null; private set
    fun awaitingSystemPairing(): Boolean = running.get() && active?.awaitingSystemPairing() == true

    fun refresh(prerequisites: ConnectionPrerequisites) {
        checks = prerequisites
        if(running.get()) prerequisites.failure()?.let(::cancel)
    }
    fun setFailure(failure: ConnectionFailure): Unit = synchronized(gate) { if(!running.get()) mutableState.value=G7ConnectionState.Error(failure) }
    internal fun restoreAfterPermissionGrant(origin: G7ConnectionState) = synchronized(gate) {
        val error = mutableState.value as? G7ConnectionState.Error
        if (!running.get() && error?.category == FailureCategory.Permissions) {
            mutableState.value = origin
        }
    }
    fun edit(): Unit = synchronized(gate) { if(!running.get()) { discardReading(); mutableState.value=G7ConnectionState.Idle } }
    fun discardReading() {
        com.example.wearg7.glucose.GlucoseEvidence.sink?.clear()
        synchronized(gate) {
            if(running.get()) discardOnFinish=true
            val value=mutableState.value as? G7ConnectionState.Glucose
            if(value != null && (!running.get() || value.presentation.phase==GlucosePhase.Received)) mutableState.value=if(value.presentation.phase==GlucosePhase.Received) G7ConnectionState.Idle else value.copy(presentation=value.presentation.copy(latestReading=null))
        }
    }
    fun cancel(failure: ConnectionFailure? = null): Unit = synchronized(gate) {
        if(!running.get()) return
        stopped=true; stopFailure=failure
        generation.incrementAndGet()
        active?.cancel(failure)
        if(active?.state?.value == G7ConnectionState.StoragePending) mutableState.value=G7ConnectionState.StoragePending
        else if(cycle != null && cycle?.terminal != RecoveryTerminal.Recovered) {
            cycle?.finish(if(failure==null) RecoveryTerminal.Cancelled else RecoveryTerminal.InterventionRequired,now())
            mutableState.value=recoveryState(if(failure==null) RecoveryPhase.Cancelled else RecoveryPhase.InterventionRequired,failure?.userMessage ?: "",failure?.recovery ?: Recovery.Retry)
        }
        owner?.cancel()
    }
    private fun publish(value: G7ConnectionState) = synchronized(gate) {
        if(!stopped) mutableState.value=value
    }
    private fun recoveryState(phase: RecoveryPhase, detail: String="", recovery: Recovery=Recovery.Retry): G7ConnectionState.Recovering {
        val c=checkNotNull(cycle)
        val index=if(phase==RecoveryPhase.Waiting) c.attemptsStarted+1 else c.attemptsStarted.coerceAtLeast(1)
        return G7ConnectionState.Recovering(RecoveryPresentation(phase,index.coerceIn(1,3),if(phase==RecoveryPhase.Waiting)c.nextAttemptAtElapsedMs else null,detail,recovery,c.bounded))
    }

    suspend fun startDiscovery(pin: String, prerequisites: ConnectionPrerequisites, requestedTrace: TraceContext? = null) {
        val trace = requestedTrace ?: diagnostics.journey()
        if(requestedTrace == null) trace.emit(Event.JOURNEY_REQUEST,Phase.ADMISSION)
        val journey=synchronized(gate) {
            if(!running.compareAndSet(false,true)) null else {
            checks=prerequisites; stopped=false; discardOnFinish=false;stopFailure=null; cycle=null; initialOutcome=null;completion=null
            generation.incrementAndGet()
            }
        } ?: run { trace.end(Event.JOURNEY_ADMISSION,Phase.ADMISSION,Outcome.REJECTED,Reason.BUSY); return }
        journeyTrace=trace
        recoveryTrace=TraceContext.None
        var acquired=false
        var target:RecoveryTarget?=null
        var enrollmentRetryUsed = false
        var enrollmentConfirmed = false
        var pendingEnrollmentRetry: RecoveryTarget? = null
        try {
            coroutineScope {
                owner=currentCoroutineContext().job
                if(stopped) throw CancellationException("Recorrido cancelado")
                if(!PairingCode.isValid(pin)) { setVisibleFailure(ConnectionFailure(ConnectionStage.Input,FailureCategory.InvalidCode,Recovery.EditCode));return@coroutineScope }
                checks.failure()?.let {setVisibleFailure(it);return@coroutineScope}
                acquired=credentialStore.acquire(trace)
                if(!acquired) {trace.emit(Event.JOURNEY_ADMISSION,Phase.ADMISSION,Outcome.REJECTED,Reason.STORAGE_BLOCKED);publish(G7ConnectionState.AdmissionBlocked);return@coroutineScope}
                trace.emit(Event.JOURNEY_ADMISSION,Phase.ADMISSION,Outcome.COMPLETED)
                // La sesión conserva el contrato publish; la reserva pertenece al recorrido.
                val reservedWriter=object:CredentialWriter {
                    override val status get()=credentialStore.status
                    override suspend fun resume(endpoint: String)=credentialStore.resume(endpoint)
                    override fun invalidateResume(endpoint: String)=credentialStore.invalidateResume(endpoint)
                    override suspend fun publish(publication:ConfirmedPublication)=credentialStore.publish(publication)
                }
                while(true) {
                    currentCoroutineContext().ensureActive()
                    checks.failure()?.let { throw it }
                    val enrollmentRetry = pendingEnrollmentRetry
                    pendingEnrollmentRetry = null
                    val c=cycle
                    if(c != null) {
                        val pause=(c.nextAttemptAtElapsedMs-now()).coerceAtLeast(0)
                        recoveryTrace.emit(Event.RECOVERY_WAIT,Phase.RECOVERY,waitMs=pause,
                            retry=if(c.bounded) c.attemptsStarted+1 else null)
                        publish(recoveryState(RecoveryPhase.Waiting))
                        val remaining=(c.deadlineElapsedMs-now()).coerceAtLeast(0)
                        delay(minOf(pause,remaining))
                        currentCoroutineContext().ensureActive()
                        checks.failure()?.let { throw it }
                        if(!c.canStart(now())) { exhaust();break }
                        c.start(now())
                        publish(recoveryState(RecoveryPhase.Attempting,"Buscando sensor…"))
                    }
                    val currentTrace=(if(c == null) trace else recoveryTrace).attempt()
                    val directed=object:CandidateScanner {
                        override suspend fun findInitialSensor(budget: ManualSearchBudget): ScanOutcome {
                            val result = if (enrollmentRetry == null) scanner.searchInitial(budget, currentTrace)
                                else scanner.findEnrollmentRetry(enrollmentRetry, currentTrace)
                            currentCoroutineContext().ensureActive()
                            synchronized(gate) {
                                if(stopped || generation.get()!=journey) throw CancellationException("Recorrido cancelado")
                                if(result is ScanOutcome.Unique) target=RecoveryTarget(result.candidate.key,journey)
                            }
                            return result
                        }
                        override suspend fun findSensor():ScanOutcome {
                            val fixed = checkNotNull(target)
                            val result = if (c?.bounded == false) scanner.awaitSensor(fixed, currentTrace)
                                else scanner.search(fixed, currentTrace)
                            if(result is ScanOutcome.Unique) {
                                if(result.candidate.key != fixed.endpointKey) throw ConnectionFailure(ConnectionStage.Scanning,FailureCategory.Ambiguous)
                            }
                            return result
                        }
                    }
                    val attemptTimeouts = if (enrollmentRetry == null) timeouts else timeouts.copy(
                        manualScanMs = minOf(timeouts.manualScanMs ?: ENROLLMENT_RETRY_SCAN_MS, ENROLLMENT_RETRY_SCAN_MS),
                    )
                    val engine=SessionAttempt(directed,connector,reservedWriter,attemptTimeouts,now,pair,receiveGlucose,
                        when {
                            c == null -> DiscoveryMode.ManualInitial
                            c.bounded -> DiscoveryMode.Recovery
                            else -> DiscoveryMode.ContinuousRecovery
                        },currentTrace)
                    active=engine
                    val result = if(c == null || !c.bounded) execute(engine,pin,journey)
                    else withTimeoutOrNull((c.deadlineElapsedMs-now()).coerceAtLeast(1)) {execute(engine,pin,journey)}
                    active=null
                    if (engine.completion == AttemptCompletion.AuthenticationAccepted) enrollmentConfirmed = true
                    currentCoroutineContext().ensureActive()
                    if(result==null) {
                        if(engine.state.value==G7ConnectionState.StoragePending) {mutableState.value=G7ConnectionState.StoragePending;c?.finish(RecoveryTerminal.InterventionRequired,now())}
                        else exhaust()
                        break
                    }
                    when(result) {
                        is SessionAttemptResult.ReadingReceived -> {
                            synchronized(gate) {
                                if(!stopped) {
                                    if(c==null || c.finish(RecoveryTerminal.Recovered,now())) {
                                        val admittedAt = now()
                                        mutableState.value = G7ConnectionState.Glucose(result.presentation)
                                        val endpoint = target?.endpointKey
                                        val reading = result.presentation.latestReading
                                        if (endpoint != null && reading != null) onReadingAdmitted(endpoint, reading, admittedAt)
                                    }
                                    else exhaust()
                                }
                            }
                            break
                        }
                        SessionAttemptResult.StoragePending -> { c?.finish(RecoveryTerminal.InterventionRequired,now());mutableState.value=G7ConnectionState.StoragePending;break }
                        SessionAttemptResult.Cancelled, SessionAttemptResult.AdmissionBlocked, SessionAttemptResult.AuthenticationOnly -> break
                        is SessionAttemptResult.Failed -> {
                            val f=result.failure
                            if(!automaticRecovery) break
                            val unbondedMismatch = !enrollmentConfirmed && engine.unbondedVerificationMismatch &&
                                PairingRecoveryPolicy.isLocalVerificationMismatch(f)
                            val alternateCouldNotVerify = enrollmentRetry != null &&
                                f.stage in ConnectionStage.Scanning..ConnectionStage.VerifyingRemoteKey &&
                                (RecoveryPolicy.retryable(f) || f.category == FailureCategory.AuthenticationTimeout)
                            if (alternateCouldNotVerify || unbondedMismatch && enrollmentRetryUsed) {
                                c?.finish(RecoveryTerminal.InterventionRequired, now())
                                publish(G7ConnectionState.Error(
                                    "Comprueba el código o acerca el reloj a tu sensor",
                                    Recovery.EditCode, f.stage, f.category, f.evidence,
                                ))
                                break
                            }
                            if (unbondedMismatch && target != null) {
                                enrollmentRetryUsed = true
                                pendingEnrollmentRetry = target
                                if (c != null) {
                                    c.finish(RecoveryTerminal.InterventionRequired, now())
                                    recoveryTrace.end(Event.RECOVERY_END, Phase.RECOVERY, Outcome.FAILED, f.diagnosticReason())
                                    recoveryTrace = TraceContext.None
                                    cycle = null
                                }
                                continue
                            }
                            val initialAuthenticationTimeout = c == null &&
                                f.category == FailureCategory.AuthenticationTimeout &&
                                f.stage in ConnectionStage.Authentication..ConnectionStage.Bonding
                            val retryable = initialAuthenticationTimeout ||
                                RecoveryPolicy.retryable(f) || PairingRecoveryPolicy.retryable(f)
                            if(c==null) {
                                val selected=target
                                if(!retryable || selected==null ||
                                    (f.stage == ConnectionStage.ReceivingGlucose && f.category == FailureCategory.Timeout)) break
                                cycle=RecoveryCycle(journey,selected,result.observedElapsedMs,timeouts.recoveryLimitMs)
                                recoveryTrace=trace.cycle()
                                recoveryTrace.emit(Event.RECOVERY_START,Phase.RECOVERY,reason=f.diagnosticReason())
                            }
                            val current=checkNotNull(cycle)
                            val terminal = when {
                                !retryable -> RecoveryTerminal.InterventionRequired
                                current.bounded && current.attemptsStarted >= 3 -> RecoveryTerminal.Exhausted
                                else -> null
                            }
                            if(terminal!=null) {
                                current.finish(terminal,now())
                                if(terminal==RecoveryTerminal.Exhausted) exhaust()
                                else publish(recoveryState(RecoveryPhase.InterventionRequired,f.userMessage,f.recovery))
                                break
                            }
                            if(now()>=current.deadlineElapsedMs) {exhaust();break}
                            if(current.attemptsStarted>0) current.scheduleNext(now())
                        }
                    }
                }
            }
        } catch(cancelled: CancellationException) {
            active?.cancel(stopFailure)
            if(active?.state?.value==G7ConnectionState.StoragePending || credentialStore.status.value in listOf(StorageStatus.Pending,StorageStatus.Unresolved)) mutableState.value=G7ConnectionState.StoragePending
            else if(cycle!=null && cycle?.terminal!=RecoveryTerminal.Recovered) mutableState.value=recoveryState(if(stopFailure==null) RecoveryPhase.Cancelled else RecoveryPhase.InterventionRequired,stopFailure?.userMessage ?: "",stopFailure?.recovery ?: Recovery.Retry)
            else active?.let {mutableState.value=it.state.value}
            throw cancelled
        } catch(failure: Exception) {
            val f=if(failure is ConnectionFailure) failure else ConnectionFailure(ConnectionStage.Prerequisites,FailureCategory.Platform)
            if(cycle==null) setVisibleFailure(f)
            else {cycle?.finish(RecoveryTerminal.InterventionRequired,now());publish(recoveryState(RecoveryPhase.InterventionRequired,f.userMessage,f.recovery))}
        } finally {
            val terminalOutcome = when(val value=mutableState.value) {
                is G7ConnectionState.Error -> if(value.category == FailureCategory.Timeout) Outcome.TIMEOUT else Outcome.FAILED
                G7ConnectionState.StoragePending -> Outcome.PENDING
                G7ConnectionState.AdmissionBlocked -> Outcome.REJECTED
                is G7ConnectionState.Recovering -> when(value.presentation.phase) { RecoveryPhase.Cancelled -> Outcome.CANCELLED; RecoveryPhase.Exhausted -> Outcome.TIMEOUT; else -> Outcome.FAILED }
                is G7ConnectionState.Glucose -> when(value.presentation.phase) { GlucosePhase.Received -> Outcome.COMPLETED; GlucosePhase.TimedOut -> Outcome.TIMEOUT; GlucosePhase.Cancelled -> Outcome.CANCELLED; else -> Outcome.FAILED }
                else -> if(stopped) Outcome.CANCELLED else Outcome.COMPLETED
            }
            recoveryTrace.end(Event.RECOVERY_END,Phase.RECOVERY,terminalOutcome)
            val error=mutableState.value as? G7ConnectionState.Error
            val endReason = error?.category?.let { ConnectionFailure(error.stage ?: ConnectionStage.Prerequisites,it,evidence=error.evidence).diagnosticReason() }
                ?: stopFailure?.diagnosticReason() ?: if(stopped) Reason.USER_CANCELLED else if(cycle?.terminal == RecoveryTerminal.Exhausted) Reason.EXHAUSTED else null
            trace.end(Event.JOURNEY_END,error?.stage?.diagnosticPhase() ?: Phase.ADMISSION,terminalOutcome,endReason)
            synchronized(gate) {
            active=null;owner=null
            if(acquired) credentialStore.release()
            if(discardOnFinish) {
                val value=mutableState.value as? G7ConnectionState.Glucose
                if(value!=null) mutableState.value=if(value.presentation.phase==GlucosePhase.Received) G7ConnectionState.Idle else value.copy(presentation=value.presentation.copy(latestReading=null))
            }
            cycle=null
            running.set(false)
            }
        }
    }
    private companion object {
        const val ENROLLMENT_RETRY_SCAN_MS = 360_000L
    }

    private fun setVisibleFailure(f:ConnectionFailure) {
        journeyTrace.emit(Event.JOURNEY_ADMISSION,f.stage.diagnosticPhase(),Outcome.REJECTED,f.diagnosticReason())
        publish(G7ConnectionState.Error(f));completion=AttemptCompletion.Failed
    }
    private fun exhaust(): Unit = synchronized(gate) {
        if(stopped) return
        val c=checkNotNull(cycle)
        c.finish(RecoveryTerminal.Exhausted,now())
        mutableState.value=recoveryState(RecoveryPhase.Exhausted,if(now()>=c.deadlineElapsedMs)"Se han agotado los diez minutos de recuperación." else "Se han agotado los tres intentos automáticos.")
    }
    private suspend fun execute(engine:SessionAttempt,pin:String,journey:Long):SessionAttemptResult=supervisorScope {
        if(stopped) throw CancellationException("Recorrido cancelado")
        val forwarding=launch(start=CoroutineStart.UNDISPATCHED) {
            engine.state.collect { value ->
                synchronized(gate) {
                if(!stopped && generation.get()==journey) {
                    if(cycle==null) mutableState.value=value
                    else if(value is G7ConnectionState.Glucose && value.presentation.busy) mutableState.value=recoveryState(RecoveryPhase.WaitingReading,value.presentation.sensorAvailability)
                    else if(value !is G7ConnectionState.Glucose && value !is G7ConnectionState.Error && value !in listOf(G7ConnectionState.StoragePending,G7ConnectionState.Authenticated,G7ConnectionState.Idle))
                        mutableState.value=recoveryState(RecoveryPhase.Attempting,value.toUiState("",true).body)
                    // Los terminales solo se publican tras cleanup y arbitraje global.
                }
                }
            }
        }
        val job=async {engine.startDiscovery(pin,checks)}
        try {
            try {job.await()} catch(e:CancellationException) {currentCoroutineContext().ensureActive()}
        } finally {
            withContext(NonCancellable) {
                job.join()
                forwarding.cancelAndJoin()
                initialOutcome=engine.initialOutcome;completion=engine.completion
            }
        }
        synchronized(gate) {
            if(!stopped && generation.get()==journey && cycle==null) mutableState.value=engine.state.value
        }
        val value=engine.state.value
        when {
            value==G7ConnectionState.StoragePending -> SessionAttemptResult.StoragePending
            value is G7ConnectionState.Glucose && value.presentation.phase==GlucosePhase.Received -> SessionAttemptResult.ReadingReceived(value.presentation)
            value==G7ConnectionState.AdmissionBlocked -> SessionAttemptResult.AdmissionBlocked
            engine.lastFailure!=null -> SessionAttemptResult.Failed(engine.lastFailure!!,engine.failureObservedAt ?: now())
            value==G7ConnectionState.Authenticated -> SessionAttemptResult.AuthenticationOnly
            value is G7ConnectionState.Glucose && value.presentation.phase==GlucosePhase.TimedOut -> SessionAttemptResult.Failed(ConnectionFailure(ConnectionStage.ReceivingGlucose,FailureCategory.Timeout),now())
            else -> SessionAttemptResult.Cancelled
        }
    }
}
