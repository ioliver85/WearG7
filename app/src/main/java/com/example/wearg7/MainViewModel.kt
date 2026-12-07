package com.example.wearg7
import com.example.wearg7.logging.*
import android.content.Context
import com.example.wearg7.service.*
import androidx.lifecycle.*
import com.example.wearg7.bluetooth.*
import com.example.wearg7.protocol.*
import com.example.wearg7.storage.*
import com.example.wearg7.ui.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal fun stoppedFollowupAction(reason: Recovery, storage: StorageStatus, issue: Recovery?): Recovery? {
    if (storage in listOf(StorageStatus.Recovering, StorageStatus.Active, StorageStatus.Pending, StorageStatus.Unresolved)) return null
    val action = issue ?: when (reason) {
        Recovery.None, Recovery.EditCode -> reason
        else -> Recovery.Retry
    }
    return action.takeUnless { it == Recovery.None }
}

class MainViewModel(scanner: CandidateScanner, connector: GattConnector, private val writer: CredentialWriter,
    machine:G7StateMachine? = null,
    private val now: () -> Long = { android.os.SystemClock.elapsedRealtime() },
    private val sessions: FollowupSessionStore = FollowupSessionStore(),
    private val launchFollowup: ((String) -> Unit)? = null,
    initialMachineFactory: ((CandidateScanner) -> G7StateMachine)? = null,
    private val launchRestore: (() -> Unit)? = null,
    private val clearReadingDelivery: () -> Unit = {},
) : ViewModel() {
    private val tracker = FollowupTargetTracker(scanner)
    private val machine = machine ?: initialMachineFactory?.invoke(tracker) ?: G7StateMachine(tracker,connector,writer,now=now)
    private val handoff = FollowupGate()
    private val mutableGeneration = MutableStateFlow(0L)
    val readingGeneration = mutableGeneration.asStateFlow()
    val periodic = sessions.state
    val storageStatus = writer.status
    internal val sensorForgetState = sessions.sensorForgetState
    private var pendingFollowupCode: String? = null
    private var missingTargetReading: Pair<Long,com.example.wearg7.glucose.ValidatedReading>? = null
    private fun followupBusy() = sessions.busy || sessions.blocksEntry
    private fun invalidateHandoff() {
        handoff.invalidate()
        pendingFollowupCode = null
        missingTargetReading = null
        mutableGeneration.value = handoff.generation
    }
    fun firstReadingPresented(generation: Long, reading: com.example.wearg7.glucose.ValidatedReading) {
        if (sessions.blocksEntry) return
        val ack = PresentationAck(generation,reading.attemptId,reading.sensorMeasurementSeconds,reading.sequence)
        handoff.presented(ack)
        val missing = missingTargetReading
        if (hostVisible && generation == handoff.generation && missing?.first == generation && ack.matches(missing.second)) {
            sessions.publishStopped(generation, reading, "No se pudo conservar el sensor para el seguimiento. Vuelve a conectar.")
            pendingFollowupCode = null
            missingTargetReading = null
        }
        tryFollowup()
    }
    private fun tryFollowup() {
        if (sessions.blocksEntry) return
        val seed = handoff.take(hostVisible) ?: return
        val code = pendingFollowupCode ?: return
        pendingFollowupCode = null
        val id = sessions.offer(seed, code) ?: return
        dismissSearchNotice()
        try {
            checkNotNull(launchFollowup)(id)
        } catch (failure: FollowupPlatformFailure) {
            sessions.fail(id, failure.detail, failure.recovery)
        } catch (_: RuntimeException) {
            sessions.fail(id, "No se pudo activar el seguimiento. Vuelve a intentarlo.")
        }
    }
    fun stopFollowup() {
        invalidateHandoff()
        sessions.forget()
    }
    internal fun forgetSensor() {
        sessions.forgetSensor(cancelForeground = {
            invalidateHandoff()
            tracker.begin(handoff.generation)
            dismissSearchNotice()
            deferredHostStop?.cancel()
            deferredHostStop = null
            pendingPermission = false
            permissionOrigin = null
            pin.value = ""
            machine.cancel()
            clearReadingDelivery()
            attempt?.cancelAndJoin()
            machine.edit()
        }, clearCredentials = writer::forgetSensor)
    }

    fun pauseFollowup() {
        val reading = (state.value as? G7ConnectionState.Glucose)?.presentation?.latestReading
        sessions.pause(reading, tracker.target(handoff.generation)?.endpointKey, writer::confirmedSensor) {
            invalidateHandoff()
            dismissSearchNotice()
            pendingPermission = false
            permissionOrigin = null
            machine.cancel()
            attempt?.cancelAndJoin()
        }
    }

    fun resumeFollowup() {
        if (!hostVisible || !sessions.canResume) return
        dismissSearchNotice()
        invalidateHandoff()
        sessions.resume(handoff.generation, endpoint = {
            val endpoint = writer.confirmedEndpoint()
            if (writer.status.value in listOf(StorageStatus.Active, StorageStatus.Pending, StorageStatus.Unresolved)) {
                throw FollowupPlatformFailure("El almacenamiento requiere intervención. Vuelve a intentarlo.", Recovery.Retry)
            }
            endpoint
        }) { id ->
            if (!hostVisible) throw FollowupPlatformFailure(FollowupSessionStore.START_FAILED, Recovery.Retry)
            checkNotNull(launchFollowup)(id)
        }
    }

    fun editFollowupPairing() = sessions.editPairingWhilePaused(::edit)

    private val pin=MutableStateFlow("")
    private val prerequisites=MutableStateFlow(ConnectionPrerequisites())
    private var attempt: Job? = null
    private var pendingPermission=false
    private var permissionOrigin: G7ConnectionState? = null
    private val mutableSearchNoticeVisible = MutableStateFlow(false)
    val searchNoticeVisible = mutableSearchNoticeVisible.asStateFlow()

    fun dismissSearchNotice() {
        mutableSearchNoticeVisible.value = false
    }

    fun confirmSearch(checks: ConnectionPrerequisites): Recovery? {
        if (!mutableSearchNoticeVisible.compareAndSet(true, false)) return null
        return handleManualAction(checks, confirmed = true)
    }

    private fun setPrerequisiteFailure(failure: ConnectionFailure) {
        if (failure.recovery == Recovery.RequestPermissions && permissionOrigin == null) {
            permissionOrigin = state.value
        }
        machine.setFailure(failure)
    }
    private var hostVisible=true
    private var deferredHostStop: Job? = null
    private fun recordRejection(reason: Reason) {
        val request=G7Logger.root.journey()
        request.emit(Event.JOURNEY_REQUEST,Phase.ADMISSION)
        request.end(Event.JOURNEY_ADMISSION,Phase.ADMISSION,Outcome.REJECTED,reason)
    }
    val state=this.machine.state
    val uiState=combine(state,pin,prerequisites,writer.status) { value,code,checks,storage -> value.toUiState(code,checks.granted,storage) }
        .stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),G7ConnectionState.Idle.toUiState("",false,writer.status.value))
    fun onPinChanged(value:String) {
        if (!followupBusy() && attempt?.isActive != true && PairingCode.isEditable(value) && pin.value != value) {
            dismissSearchNotice()
            pendingPermission = false
            permissionOrigin = null
            sessions.dismissSensorForgetResult()
            pin.value = value
        }
    }
    fun refresh(checks:ConnectionPrerequisites) {
        prerequisites.value=checks
        machine.refresh(checks)
    }
    fun needsPermissionRequest():Boolean {
        if (followupBusy()) return false
        if (writer.status.value in listOf(StorageStatus.Recovering, StorageStatus.Pending, StorageStatus.Unresolved, StorageStatus.Active)) return false
        if(!PairingCode.isValid(pin.value)) { startDiscovery(); return false }
        if(attempt?.isActive == true) return false
        val failure=prerequisites.value.failure()
        if(failure?.recovery == Recovery.RequestPermissions) { pendingPermission=true; setPrerequisiteFailure(failure); return true }
        return false
    }
    fun permissionResult(checks:ConnectionPrerequisites) {
        refresh(checks)
        val requested = pendingPermission
        val origin = permissionOrigin
        pendingPermission = false
        permissionOrigin = null
        if (followupBusy() || sensorForgetState.value == SensorForgetState.Done) return
        if (requested && checks.granted) {
            machine.restoreAfterPermissionGrant(origin ?: G7ConnectionState.Idle)
            primaryAction(checks)
        } else {
            checks.failure()?.let(machine::setFailure)
        }
    }
    fun startDiscovery() {
        if (followupBusy()) { recordRejection(Reason.BUSY); return }
        val request=G7Logger.root.journey()
        request.emit(Event.JOURNEY_REQUEST,Phase.ADMISSION)
        if (writer.status.value in listOf(StorageStatus.Recovering, StorageStatus.Pending, StorageStatus.Unresolved, StorageStatus.Active)) { request.end(Event.JOURNEY_ADMISSION,Phase.ADMISSION,Outcome.REJECTED,Reason.STORAGE_BLOCKED);return }
        if(attempt != null && attempt?.isCompleted != true) { request.end(Event.JOURNEY_ADMISSION,Phase.ADMISSION,Outcome.REJECTED,Reason.BUSY);return }
        val code=pin.value; val checks=prerequisites.value
        val generation = handoff.begin()
        mutableGeneration.value = generation
        tracker.begin(generation)
        pendingFollowupCode = code
        missingTargetReading = null
        sessions.clearStopped()
        attempt=viewModelScope.launch(start=CoroutineStart.LAZY) {
            machine.startDiscovery(code,checks,request)
            val reading = (machine.state.value as? G7ConnectionState.Glucose)?.presentation
                ?.takeIf { it.phase == GlucosePhase.Received }?.latestReading
            if (reading != null && generation == handoff.generation) {
                val target = tracker.target(generation)
                if (target != null) {
                    handoff.completed(FollowupSeed(generation,target,reading))
                    tryFollowup()
                } else {
                    missingTargetReading = generation to reading
                    if (handoff.wasPresented(generation,reading)) firstReadingPresented(generation,reading)
                }
            } else if (generation == handoff.generation) pendingFollowupCode = null
        }
        attempt?.start()
    }
    /** Returns only effects that the Activity must execute. */
    fun primaryAction(checks: ConnectionPrerequisites): Recovery? =
        handleManualAction(checks, confirmed = false)

    private fun handleManualAction(checks: ConnectionPrerequisites, confirmed: Boolean): Recovery? {
        if (followupBusy()) { recordRejection(Reason.BUSY); return null }
        if (writer.status.value in listOf(StorageStatus.Recovering, StorageStatus.Pending, StorageStatus.Unresolved, StorageStatus.Active)) { recordRejection(Reason.STORAGE_BLOCKED); return null }
        refresh(checks)
        if(attempt != null && attempt?.isCompleted != true) { recordRejection(Reason.BUSY); return null }
        if((state.value as? G7ConnectionState.Error)?.recovery == Recovery.EditCode || (state.value as? G7ConnectionState.Recovering)?.presentation?.recovery == Recovery.EditCode) {
            edit()
            return null
        }
        if(!PairingCode.isValid(pin.value)) {
            sessions.clearStopped()
            recordRejection(Reason.INVALID_INPUT)
            machine.setFailure(ConnectionFailure(ConnectionStage.Input,FailureCategory.InvalidCode,Recovery.EditCode))
            return null
        }
        val receiveRecovery=(state.value as? G7ConnectionState.Glucose)?.presentation?.recovery
        if(receiveRecovery==Recovery.ApplicationSettings && checks.failure()!=null) return Recovery.ApplicationSettings
        val failure=checks.failure()
        if(failure != null) {
            recordRejection(failure.diagnosticReason())
            val visible=state.value as? G7ConnectionState.Error
            val recovering=(state.value as? G7ConnectionState.Recovering)?.presentation
            val explained=(visible?.message == failure.userMessage && visible.recovery == failure.recovery) ||
                (recovering?.detail == failure.userMessage && recovering.recovery == failure.recovery)
            setPrerequisiteFailure(failure)
            if(!explained) return null
            return when(failure.recovery) {
                Recovery.RequestPermissions -> { pendingPermission=true; Recovery.RequestPermissions }
                Recovery.ApplicationSettings, Recovery.BluetoothSettings, Recovery.LocationSettings -> failure.recovery
                else -> { edit(); null }
            }
        }
        if (confirmed) startDiscovery() else mutableSearchNoticeVisible.value = true
        return null
    }
    fun stoppedAction(issue: Recovery?): Recovery? {
        val stopped = periodic.value?.takeIf { it.phase == PeriodicPhase.Stopped } ?: return null
        return stoppedFollowupAction(stopped.recovery, storageStatus.value, issue)
    }

    fun restoreFollowup(retry: Boolean = false): Boolean {
        if (!hostVisible || launchRestore == null || !sessions.canRestore || attempt?.isActive == true) return false
        val stopped = periodic.value?.takeIf { it.phase == PeriodicPhase.Stopped }
        if (stopped?.recovery == Recovery.EditCode || (!retry && stopped?.recovery == Recovery.Retry)) return false
        dismissSearchNotice()
        try {
            launchRestore.invoke()
        } catch (failure: FollowupPlatformFailure) {
            sessions.restoreFailed(failure.detail, failure.recovery)
        } catch (_: RuntimeException) {
            sessions.restoreFailed(FollowupSessionStore.START_FAILED, Recovery.Retry)
        }
        return true
    }

    fun retry() { if (!restoreFollowup(retry = true)) primaryAction(prerequisites.value) }
    fun edit() {
        if (followupBusy()) return
        invalidateHandoff()
        dismissSearchNotice()
        pendingPermission = false
        permissionOrigin = null
        sessions.forget {
            sessions.clearStopped()
            machine.edit()
        }
    }
    fun onHostStarted() {
        hostVisible=true
        if(deferredHostStop?.isActive == true)
            G7Logger.root.emit(Event.SYSTEM_UI_HANDOFF,Phase.LIFECYCLE,Outcome.COMPLETED)
        deferredHostStop?.cancel(); deferredHostStop=null
        tryFollowup()
    }
    fun onHostStopped() {
        hostVisible=false
        deferredHostStop?.cancel(); deferredHostStop=null
        if (searchNoticeVisible.value || state.value == G7ConnectionState.Scanning) return
        if ((state.value as? G7ConnectionState.Recovering)?.presentation?.busy == true) return
        if(!machine.awaitingSystemPairing()) { suspendHost(); return }
        G7Logger.root.emit(Event.SYSTEM_UI_HANDOFF,Phase.LIFECYCLE,Outcome.PENDING)
        deferredHostStop=viewModelScope.launch(start=CoroutineStart.UNDISPATCHED) {
            state.first { !machine.awaitingSystemPairing() }
            delay(1_000) // allow the system dialog to return to the existing Activity
            if(!hostVisible) {
                G7Logger.root.emit(Event.SYSTEM_UI_HANDOFF,Phase.LIFECYCLE,Outcome.CANCELLED)
                suspendHost()
            }
        }
    }
    private fun suspendHost() {
        if (!followupBusy() && pendingFollowupCode != null) {
            val reading = (state.value as? G7ConnectionState.Glucose)?.presentation
                ?.takeIf { it.phase == GlucosePhase.Received }?.latestReading
            if (reading != null) sessions.publishStopped(handoff.generation, reading,
                "El seguimiento quedó sin iniciar. Vuelve a conectar para activarlo.")
        }
        invalidateHandoff()
        machine.cancel(); attempt?.cancel()
    }
    fun stop() {
        stopFollowup()
        onHostFinished()
    }
    fun onHostFinished() {
        hostVisible = false
        dismissSearchNotice()
        invalidateHandoff()
        deferredHostStop?.cancel(); deferredHostStop=null
        machine.cancel(); attempt?.cancel(); machine.discardReading()
    }
    fun cancel() {
        stopFollowup()
        deferredHostStop?.cancel(); deferredHostStop=null
        dismissSearchNotice()
        pendingPermission = false
        permissionOrigin = null
        machine.cancel(); attempt?.cancel()
    }
    override fun onCleared() {
        onHostFinished()
        super.onCleared()
    }

    class Factory(private val context: Context, private var failPromotion: Boolean = false) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val app = context.applicationContext
            val requirements = FollowupPrerequisites(app)
            val connector = G7GattClient(app)
            val credentials = AuthenticationProcessProvider.get(app)
            val sessions = FollowupSessionStore.process(app)
            val publisher = com.example.wearg7.nightscout.NightscoutProcess.get(app).publisher
            return MainViewModel(G7Scanner(app), connector, credentials,
                initialMachineFactory = { scanner ->
                    G7StateMachine(scanner, connector, credentials, now = android.os.SystemClock::elapsedRealtime,
                        onReadingAdmitted = { endpoint, reading, admittedAt ->
                            if (!sessions.blocksEntry) publisher.admit(endpoint, reading, admittedAt, background = false)
                        })
                },
                sessions = sessions,
                clearReadingDelivery = {
                    publisher.forgetReading()
                    runCatching { MissedReadingNotification.clear(app) }
                },
                launchRestore = {
                    requirements.issue(allowRadioOff = true)?.let { throw FollowupPlatformFailure(it.message, it.recovery) }
                    G7ConnectionService.requestRestore(app)
                },
                launchFollowup = { id ->
                    requirements.issue()?.let { throw FollowupPlatformFailure(it.message, it.recovery) }
                    val simulate = failPromotion
                    failPromotion = false
                    G7ConnectionService.requestStart(app, id, simulate)
                }) as T
        }
    }
}
