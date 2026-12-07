package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.*
import com.example.wearg7.logging.*
import com.example.wearg7.storage.*
import com.example.wearg7.ui.PairingCode
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal data class BondedReconnect(val target: RecoveryTarget, val deadlineElapsedMs: Long, val autoConnect: Boolean)

internal class SessionAttempt(
    private val scanner: CandidateScanner,
    private val connector: GattConnector,
    private val credentialStore: CredentialWriter,
    private val timeouts: ConnectionTimeouts = ConnectionTimeouts(),
    private val now: () -> Long = { System.nanoTime()/1_000_000 },
    private val pair: suspend (SessionConnection,String,AuthenticationAttempt,(G7ConnectionState)->Unit)->AuthenticatedSessionResult = { session,pin,attempt,change ->
        authenticateWithSavedCredentials(session,pin,attempt,credentialStore,change)
    },
    private val receiveGlucose: Boolean = true,
    private val discoveryMode: DiscoveryMode = DiscoveryMode.ManualInitial,
    private val trace: TraceContext = TraceContext.None,
    private val savedOnly: Boolean = false,
    private val bondedReconnect: BondedReconnect? = null,
) {
    var lastFailure: ConnectionFailure? = null; private set
    var unbondedVerificationMismatch: Boolean = false; private set
    var failureObservedAt: Long? = null; private set
    private fun remember(failure: ConnectionFailure) { if(lastFailure == null) { lastFailure=failure; failureObservedAt=now() } }
    @Volatile private var glucoseAttempt: FirstGlucoseAttempt? = null
    private var router: SessionNotificationRouter? = null
    private val running=AtomicBoolean(false)
    private val generation=AtomicLong(0)
    private val session=AtomicReference<SessionConnection?>(null)
    private val _state=MutableStateFlow<G7ConnectionState>(G7ConnectionState.Idle)
    val state: StateFlow<G7ConnectionState> = _state.asStateFlow()
    private var currentJob: Job? = null
    @Volatile private var authentication: AuthenticationAttempt? = null
    private val manualCancellation=AtomicBoolean(false)
    private val interruption=AtomicReference<ConnectionFailure?>(null)
    var initialOutcome: InitialOutcome? = null; private set
    var completion: AttemptCompletion? = null; private set
    fun awaitingSystemPairing(): Boolean {
        val auth = authentication ?: return false
        val progress = _state.value as? G7ConnectionState.AuthenticationProgress ?: return false
        return running.get() && auth.terminal == null &&
            (progress.stage == ConnectionStage.CertificateChallenge || progress.stage == ConnectionStage.Bonding ||
                session.get()?.bondController?.state?.value == BondState.Bonding)
    }
    fun cancel(failure: ConnectionFailure? = null) {
        if(!running.get()) return
        glucoseAttempt?.finish(if(failure==null) GlucoseTerminal.Cancelled else GlucoseTerminal.Failed)
        if (failure == null) authentication?.cancel() else authentication?.fail()
        if (authentication?.terminal == AuthenticationTerminal.StoragePending) {
            completion = AttemptCompletion.StoragePending
            _state.value = G7ConnectionState.StoragePending
        }
        if(failure == null) manualCancellation.set(true)
        interruption.compareAndSet(null,failure)
        session.get()?.close()
        currentJob?.cancel()
    }
    suspend fun startDiscovery(pin: String, prerequisites: ConnectionPrerequisites) {
        if(!running.compareAndSet(false,true)) return
        val attemptId=nextSession.incrementAndGet()
        generation.set(attemptId)
        trace.emit(Event.ATTEMPT_START, Phase.ADMISSION)
        var deadline: InitialDeadline? = if(discoveryMode == DiscoveryMode.Recovery) InitialDeadline(now,timeouts.initialMs) else null
        fun finishInitial(value: InitialOutcome) {
            deadline?.finish(value) ?: run { if(initialOutcome == null) initialOutcome=value }
        }
        interruption.set(null); manualCancellation.set(false); initialOutcome=null; completion=null; glucoseAttempt=null
        unbondedVerificationMismatch = false
        var activeStage=ConnectionStage.Input
        var acquired = false
        try {
            if(!savedOnly && !PairingCode.isValid(pin)) throw ConnectionFailure(ConnectionStage.Input,FailureCategory.InvalidCode,Recovery.EditCode)
            prerequisites.failure()?.let { throw it }
            acquired = credentialStore.acquire()
            if (!acquired) { _state.value = G7ConnectionState.AdmissionBlocked; return }
            coroutineScope {
                currentJob=currentCoroutineContext().job
                fun startWatchdog(): Job = launch {
                    delay(checkNotNull(deadline).remainingMs())
                    if(checkNotNull(deadline).expire()) {
                        interruption.compareAndSet(null,ConnectionFailure(activeStage,FailureCategory.InitialDeadline))
                        session.get()?.close(); currentJob?.cancel()
                    }
                }
                var watchdog: Job? = if(deadline != null) startWatchdog() else null
                var authWatchdog: Job? = null
                try {
                    suspend fun ensureAttemptActive() {
                        currentCoroutineContext().ensureActive()
                        if (manualCancellation.get() || interruption.get() != null || generation.get() != attemptId) {
                            throw CancellationException("Recorrido cancelado")
                        }
                    }

                    val progress: (ConnectionStage) -> Unit = progress@{ stage ->
                        if (generation.get() != attemptId || !running.get()) return@progress
                        activeStage = stage
                        _state.value = if (stage == ConnectionStage.Connecting) G7ConnectionState.Connecting
                            else G7ConnectionState.DiscoveringServices
                    }
                    val rawConnection = bondedReconnect?.takeIf { now() < it.deadlineElapsedMs }?.let {
                        ensureAttemptActive()
                        activeStage = ConnectionStage.Connecting
                        connector.connectBonded(it.target, it.deadlineElapsedMs, it.autoConnect, trace, progress)
                    } ?: run {
                        activeStage=ConnectionStage.Scanning
                        _state.value=G7ConnectionState.Scanning
                        val scanResult = if(discoveryMode == DiscoveryMode.ManualInitial) {
                            val budget=ManualSearchBudget(now,timeouts.manualScanMs)
                            searchWithinBudget(budget) { scanner.searchInitial(budget,trace) }
                        } else scanner.search(trace)
                        trace.emit(Event.SCAN_RESULT, Phase.SEARCH, when(scanResult) { is ScanOutcome.Unique -> Outcome.COMPLETED; else -> Outcome.REJECTED }, when(scanResult) { ScanOutcome.NotFound -> Reason.NOT_FOUND; ScanOutcome.Ambiguous -> Reason.AMBIGUOUS; else -> null })
                        val candidate=when(val scan=scanResult) {
                            ScanOutcome.NotFound -> throw ConnectionFailure(ConnectionStage.Scanning,FailureCategory.NotFound)
                            ScanOutcome.Ambiguous -> throw ConnectionFailure(ConnectionStage.Scanning,FailureCategory.Ambiguous)
                            is ScanOutcome.Unique -> scan.candidate
                        }
                        ensureAttemptActive()
                        if(deadline == null) {
                            deadline=InitialDeadline(now,timeouts.initialMs)
                            watchdog=startWatchdog()
                        }
                        connector.connect(candidate, trace, progress)
                    }
                    val route=if(receiveGlucose) SessionNotificationRouter(rawConnection.notifications,this,trace) else null
                    router=route
                    val connection=if(route==null) rawConnection else object:SessionConnection by rawConnection {
                        override val notifications=route.authenticationMessages
                    }
                    session.set(connection)
                    val routeWatcher=route?.let { r -> launch {
                        r.failure.filterNotNull().first().let { error -> interruption.compareAndSet(null,error);currentJob?.cancel() }
                    } }
                    currentCoroutineContext().ensureActive()
                    val disconnectWatcher=launch(start=CoroutineStart.UNDISPATCHED) {
                        val received=connection.disconnected.await()
                        val failure=if(received.stage in listOf(ConnectionStage.Preparing,ConnectionStage.Authentication))
                            ConnectionFailure(activeStage,received.category,received.recovery,received.evidence)
                            else received
                        if(!manualCancellation.get()) { remember(failure); interruption.compareAndSet(null,failure) }
                        currentJob?.cancel()
                    }
                    try {
                        _state.value=G7ConnectionState.DexcomServicesReady(null, "")
                        activeStage=ConnectionStage.Preparing
                        connection.prepareAuthentication()
                        if(!checkNotNull(deadline).authenticate()) throw ConnectionFailure(activeStage,FailureCategory.InitialDeadline)
                        watchdog?.cancelAndJoin()
                        activeStage=ConnectionStage.Authentication
                        val auth = AuthenticationAttempt(nextAuthentication.incrementAndGet(), now, durationMs = timeouts.authenticationMs, persistenceMs = timeouts.persistenceMs)
                        authentication = auth
                        connection.authenticationBudget(auth)
                        _state.value = G7ConnectionState.StartingJPake
                        authWatchdog = launch {
                            delay(timeouts.authenticationMs)
                            if (auth.terminal == null) {
                                auth.fail()
                                interruption.compareAndSet(null, ConnectionFailure(auth.phase, FailureCategory.AuthenticationTimeout))
                                session.get()?.close(); currentJob?.cancel()
                            }
                        }
                        val result=pair(connection,pin,auth) change@{ value ->
                            if(generation.get()!=attemptId || !running.get()) return@change
                            activeStage=when(value) {
                                G7ConnectionState.JPakeRound1 -> ConnectionStage.Round1
                                G7ConnectionState.JPakeRound2 -> ConnectionStage.Round2
                                G7ConnectionState.JPakeRound3, G7ConnectionState.DerivingSharedKey -> ConnectionStage.Round3
                                is G7ConnectionState.AuthenticationProgress -> value.stage
                                else -> activeStage
                            }
                            currentJob?.ensureActive()
                            auth.enter(activeStage)
                            _state.value=value
                        }
                        try {
                            currentCoroutineContext().ensureActive()
                            auth.remainingMs(timeouts.authenticationMs)
                            if (result.attemptId != auth.attemptId) throw ConnectionFailure(activeStage, FailureCategory.UnexpectedMessage)
                            _state.value=G7ConnectionState.RemoteAccepted
                            activeStage=ConnectionStage.Persisting
                            _state.value=G7ConnectionState.Persisting
                            route?.publication()
                            credentialStore.publish(ConfirmedPublication(result, auth, trace.operation()))
                            when (auth.terminal) {
                                AuthenticationTerminal.Succeeded -> {
                                    completion=AttemptCompletion.AuthenticationAccepted
                                    if(route==null) _state.value=G7ConnectionState.Authenticated
                                    else {
                                        currentCoroutineContext().ensureActive()
                                        check(!manualCancellation.get() && interruption.get()==null)
                                        authWatchdog?.cancel()
                                        val readingAttempt=FirstGlucoseAttempt(attemptId,now)
                                        glucoseAttempt=readingAttempt
                                        activeStage=ConnectionStage.ReceivingGlucose
                                        val resultState=FirstGlucoseReceiver(now,trace).receive(connection,route,readingAttempt) { value ->
                                            _state.value=G7ConnectionState.Glucose(value)
                                        }
                                        _state.value=G7ConnectionState.Glucose(resultState)
                                    }
                                }
                                AuthenticationTerminal.StoragePending -> { completion=AttemptCompletion.StoragePending; _state.value=G7ConnectionState.StoragePending }
                                AuthenticationTerminal.Cancelled -> { completion=AttemptCompletion.Cancelled; _state.value=G7ConnectionState.Idle }
                                else -> throw ConnectionFailure(activeStage, FailureCategory.StorageFailure)
                            }
                        } finally { result.close() }
                    } finally { disconnectWatcher.cancel();routeWatcher?.cancel();route?.close() }
                } finally { withContext(NonCancellable) { watchdog?.cancelAndJoin(); authWatchdog?.cancelAndJoin() } }
            }
        } catch(e: CancellationException) {
            // También para cancelación externa por deadline global: una publicación
            // final iniciada sigue siendo incierta aunque el writer no haya vuelto.
            authentication?.cancel()
            val failure=interruption.get()
            failure?.let(::remember)
            if (glucoseAttempt != null) {
                val a=glucoseAttempt!!
                val phase=when(a.terminal) {
                    GlucoseTerminal.Received -> com.example.wearg7.ui.GlucosePhase.Received
                    GlucoseTerminal.TimedOut -> com.example.wearg7.ui.GlucosePhase.TimedOut
                    else -> if(failure==null) com.example.wearg7.ui.GlucosePhase.Cancelled else com.example.wearg7.ui.GlucosePhase.Failed
                }
                if(phase!=com.example.wearg7.ui.GlucosePhase.Received) _state.value=G7ConnectionState.Glucose(com.example.wearg7.ui.FirstGlucosePresentation(phase,sensorAvailability=failure?.userMessage?:"",recovery=failure?.recovery?:Recovery.Retry))
            } else if (authentication?.terminal == AuthenticationTerminal.StoragePending) {
                completion=AttemptCompletion.StoragePending; _state.value=G7ConnectionState.StoragePending
            } else if (authentication?.terminal == AuthenticationTerminal.Succeeded) {
                completion=AttemptCompletion.AuthenticationAccepted; _state.value=G7ConnectionState.Authenticated
            } else if(failure != null) {
                finishInitial(InitialOutcome.Failed); completion=AttemptCompletion.Failed
                _state.value=G7ConnectionState.Error(failure)
            } else {
                finishInitial(InitialOutcome.Cancelled); completion=AttemptCompletion.Cancelled
                _state.value=G7ConnectionState.Idle
            }
            throw e
        } catch(e: Exception) {
            authentication?.fail()
            remember(if(e is ConnectionFailure) e else ConnectionFailure(activeStage,if(e is SecurityException) FailureCategory.Permissions else FailureCategory.Platform,if(e is SecurityException) Recovery.ApplicationSettings else Recovery.Retry))
            if(glucoseAttempt!=null) {
                val a=glucoseAttempt!!
                if(a.terminal!=GlucoseTerminal.Received) {
                    a.finish(GlucoseTerminal.Failed)
                    val error=if(e is ConnectionFailure)e else ConnectionFailure(ConnectionStage.ReceivingGlucose,if(e is SecurityException)FailureCategory.Permissions else FailureCategory.Platform,if(e is SecurityException)Recovery.ApplicationSettings else Recovery.Retry)
                    _state.value=G7ConnectionState.Glucose(com.example.wearg7.ui.FirstGlucosePresentation(if(a.terminal==GlucoseTerminal.TimedOut)com.example.wearg7.ui.GlucosePhase.TimedOut else com.example.wearg7.ui.GlucosePhase.Failed,sensorAvailability=error.userMessage,recovery=error.recovery))
                }
                return
            }
            if (authentication?.terminal == AuthenticationTerminal.StoragePending) {
                completion=AttemptCompletion.StoragePending; _state.value=G7ConnectionState.StoragePending
                return
            }
            if(manualCancellation.get() && interruption.get() == null) {
                finishInitial(InitialOutcome.Cancelled)
                completion=AttemptCompletion.Cancelled
                _state.value=G7ConnectionState.Idle
                throw CancellationException("Conexión cancelada por el usuario")
            }
            val failure=if(e is ConnectionFailure) e else ConnectionFailure(activeStage,if(e is SecurityException) FailureCategory.Permissions else FailureCategory.Platform,if(e is SecurityException) Recovery.ApplicationSettings else Recovery.Retry)
            unbondedVerificationMismatch = PairingRecoveryPolicy.isLocalVerificationMismatch(failure) &&
                session.get()?.bondController?.state?.value == BondState.None
            finishInitial(InitialOutcome.Failed); completion=AttemptCompletion.Failed
            _state.value=G7ConnectionState.Error(failure)
        } finally {
            if((_state.value as? G7ConnectionState.Glucose)?.presentation?.phase != com.example.wearg7.ui.GlucosePhase.Received) com.example.wearg7.glucose.GlucoseEvidence.sink?.clear()
            router?.close();router=null
            session.getAndSet(null)?.let { withContext(NonCancellable) { it.closeAndAwait() } }
            if (acquired) credentialStore.release()
            authentication = null
            initialOutcome=deadline?.outcome() ?: initialOutcome
            currentJob=null
            running.set(false)
            val reason = lastFailure?.diagnosticReason()
            val reading = (_state.value as? G7ConnectionState.Glucose)?.presentation?.phase
            val outcome = when {
                reason == Reason.TIMEOUT || reading == com.example.wearg7.ui.GlucosePhase.TimedOut -> Outcome.TIMEOUT
                reason != null || reading == com.example.wearg7.ui.GlucosePhase.Failed -> Outcome.FAILED
                manualCancellation.get() || completion == AttemptCompletion.Cancelled -> Outcome.CANCELLED
                _state.value == G7ConnectionState.StoragePending -> Outcome.PENDING
                else -> Outcome.COMPLETED
            }
            trace.end(Event.ATTEMPT_END, activeStage.diagnosticPhase(), outcome, reason)
        }
    }
    private companion object {
        val nextAuthentication = AtomicLong()
        val nextSession = AtomicLong()
    }
}

