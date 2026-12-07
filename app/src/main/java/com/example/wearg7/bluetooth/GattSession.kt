package com.example.wearg7.bluetooth

import com.example.wearg7.logging.*
import com.example.wearg7.protocol.*
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Owns the platform from construction until one terminal transition. */
class GattSession(private val platform: GattPlatform, private val timeouts: ConnectionTimeouts = ConnectionTimeouts(), override val deviceAddress: String? = null, override val deviceName: String? = null, override val bondController: BondController? = null, override val diagnostic: TraceContext = TraceContext.None) : SessionConnection, GattEvents {
    private data class Pending(val trace: TraceContext, val kind: String, val characteristic: UUID?, val descriptor: UUID?, val result: CompletableDeferred<Unit>, val completed: (Long) -> Unit)
    @Volatile private var logicalTrace: TraceContext? = null
    private val observedCallbacks = mutableSetOf<String>()
    private val reportedAmbiguities = mutableSetOf<String>()
    private val rejectedNotifications = mutableSetOf<Reason>()
    private val physicalWrites = java.util.concurrent.atomic.AtomicInteger()
    private val callbackTrace = diagnostic.withoutOperation()
    override fun diagnosticOperation(trace: TraceContext?) { logicalTrace=trace }
    private val gate = Any()
    private val operations = Mutex()
    private var closed = false
    private val released = CompletableDeferred<Unit>()
    private var linkConnected = false
    private var pending: Pending? = null
    private var stage = ConnectionStage.Connecting
    private var eventSequence = 0L
    private var attempt: AuthenticationAttempt? = null
    private var glucoseAttempt: FirstGlucoseAttempt? = null
    override fun glucoseBudget(attempt: FirstGlucoseAttempt) { this.attempt = null; glucoseAttempt = attempt }
    override suspend fun prepareGlucose() {
        operation("descriptor", G7GattUuids.ControlData, Cccd, timeouts.operationMs, ConnectionStage.PreparingGlucose) { platform.subscribe(G7GattUuids.ControlData) }
    }
    override fun authenticationBudget(attempt: AuthenticationAttempt) { this.attempt = attempt }
    override val disconnected = CompletableDeferred<ConnectionFailure>()
    private val messages = MutableSharedFlow<G7Notification>(extraBufferCapacity = 32)
    override val notifications: Flow<G7Notification> = messages.asSharedFlow()
    override val payloadSize = 20
    init { platform.events = this }

    suspend fun open(progress: (ConnectionStage) -> Unit) {
        progress(ConnectionStage.Connecting)
        operation("connect", null, null, timeouts.connectMs, ConnectionStage.Connecting, start = platform::connect)
        progress(ConnectionStage.Services)
        operation("discover", null, null, timeouts.servicesMs, ConnectionStage.Services, start = platform::discover)
    }
    override suspend fun prepareAuthentication() {
        for (uuid in listOf(G7GattUuids.CryptoData, G7GattUuids.Authentication)) {
            operation("descriptor", uuid, Cccd, timeouts.operationMs, ConnectionStage.Preparing) { platform.subscribe(uuid) }
        }
    }
    override suspend fun write(characteristic: UUID, data: ByteArray) {
        operation("write", characteristic, null, timeouts.operationMs, if(glucoseAttempt != null) ConnectionStage.ReceivingGlucose else ConnectionStage.Authentication) { platform.write(characteristic, data.copyOf()) }
    }
    override suspend fun writeWithCompletion(characteristic: UUID, data: ByteArray, completed: (Long) -> Unit) {
        operation("write", characteristic, null, timeouts.operationMs, if(glucoseAttempt != null) ConnectionStage.ReceivingGlucose else ConnectionStage.Authentication, completed) { platform.write(characteristic, data.copyOf()) }
    }
    override suspend fun writeFirstCertificateRequest(data: ByteArray) {
        operation("write", G7GattUuids.Authentication, null, timeouts.operationMs,
            ConnectionStage.Certificates, retryRejected = true) {
            platform.writeFirstCertificateRequest(data.copyOf())
        }
    }

    private suspend fun operation(kind: String, uuid: UUID?, descriptor: UUID?, ms: Long, at: ConnectionStage,
        completed: (Long) -> Unit = {}, retryRejected: Boolean = false, start: () -> Boolean) = operations.withLock {
        val op = if(kind == "write") logicalTrace ?: diagnostic else diagnostic.operation()
        if(kind == "write") physicalWrites.incrementAndGet()
        val value = Pending(op,kind, uuid, descriptor, CompletableDeferred(), completed)
        synchronized(gate) {
            if (closed) throw ConnectionFailure(at, FailureCategory.Disconnected)
            stage = at
            check(pending == null)
            pending = value
        }
        if(kind != "write") op.emit(Event.OPERATION_START,at.diagnosticPhase(),Outcome.STARTED,channel=uuid?.diagnosticChannel())
        var result=Outcome.COMPLETED
        var reason: Reason?=null
        try {
            val budget=glucoseAttempt?.remainingMs(ms)?.also { if(it==0L) throw ConnectionFailure(at,FailureCategory.Timeout) } ?: attempt?.remainingMs(ms) ?: ms
            bounded(budget, at) {
                var retry = 0
                while (true) {
                    if (retryRejected) {
                        currentCoroutineContext().ensureActive()
                        if (!synchronized(gate) { !closed && linkConnected }) {
                            throw ConnectionFailure(at, FailureCategory.Disconnected)
                        }
                        attempt?.remainingMs(ms)
                    }
                    if (start()) break
                    op.emit(Event.PLATFORM_RESULT, at.diagnosticPhase(), Outcome.REJECTED, Reason.PLATFORM,
                        opcode = if (retryRejected) 0x0b else null,
                        retry = if (retryRejected) retry else null)
                    if (!retryRejected || retry == CERTIFICATE_RETRIES) {
                        throw ConnectionFailure(at, FailureCategory.Platform)
                    }
                    delay(CERTIFICATE_RETRY_MS)
                    retry++
                    physicalWrites.incrementAndGet()
                }
                value.result.await()
            }
        } catch (e: CancellationException) {
            result=Outcome.CANCELLED; reason=Reason.USER_CANCELLED
            terminate(ConnectionFailure(at, FailureCategory.Disconnected)); throw e
        } catch (e: Exception) {
            val failure = if(e is ConnectionFailure) e else ConnectionFailure(at, if(e is SecurityException) FailureCategory.Permissions else FailureCategory.Platform, if(e is SecurityException) Recovery.ApplicationSettings else Recovery.Retry)
            result=if(failure.diagnosticReason()==Reason.TIMEOUT) Outcome.TIMEOUT else Outcome.FAILED; reason=failure.diagnosticReason()
            terminate(failure); throw failure
        } finally {
            synchronized(gate) { if (pending === value) pending = null }
            if(kind != "write") op.end(Event.OPERATION_END,at.diagnosticPhase(),result,reason)
            else if(result != Outcome.COMPLETED) op.emit(Event.PLATFORM_RESULT,at.diagnosticPhase(),result,reason)
        }
    }
    override fun connected() {
        synchronized(gate) { if (!closed) linkConnected = true }
        completed("connect", null, null, true)
    }
    override fun discovered(valid: Boolean) {
        if(valid) completed("discover", null, null, true)
        else terminate(ConnectionFailure(ConnectionStage.Services, FailureCategory.Incompatible))
    }
    override fun completed(kind: String, characteristic: UUID?, descriptor: UUID?, success: Boolean) {
        val discardedReason = synchronized(gate) {
            val repeated = !observedCallbacks.add(kind+":"+characteristic+":"+descriptor)
            val item = pending
            val matches = item != null && item.kind == kind && item.characteristic == characteristic && item.descriptor == descriptor
            val reason = if(closed || item == null) Reason.LATE_CALLBACK else if(!matches) Reason.UNEXPECTED_MESSAGE else if(repeated) Reason.AMBIGUOUS_ORIGIN else null
            reason?.takeIf { reportedAmbiguities.add(kind+":"+it.name) }
        }
        val value = synchronized(gate) {
            val item = pending
            if(closed || item == null || item.kind != kind || item.characteristic != characteristic || item.descriptor != descriptor) null
            else {
                pending = null
                if (success) {
                    try { item.completed(++eventSequence) }
                    catch (error: Exception) { item.result.completeExceptionally(error); return }
                }
                item
            }
        }
        if(discardedReason != null) callbackTrace.emit(
            if(value == null) Event.CALLBACK_DISCARDED else Event.CALLBACK_OBSERVED,
            stage.diagnosticPhase(),
            if(value == null) Outcome.DISCARDED else if(success) Outcome.COMPLETED else Outcome.FAILED,
            discardedReason)
        if(value == null) return
        if(success) value.result.complete(Unit)
        else {
            val failure = ConnectionFailure(stage, FailureCategory.Platform)
            value.result.completeExceptionally(failure)
            terminate(failure)
        }
    }
    override fun notification(characteristic: UUID, value: ByteArray) {
        if(characteristic==G7GattUuids.ControlData && value.size!=19) {
            val report=synchronized(gate) { rejectedNotifications.add(Reason.INVALID_MESSAGE) }
            if(report) diagnostic.emit(Event.READING_STATE,Phase.READING,Outcome.REJECTED,Reason.INVALID_MESSAGE)
            return
        }
        if(value.size>160) { terminate(ConnectionFailure(stage,FailureCategory.ReceiveOverflow));return }
        val receivedElapsed=android.os.SystemClock.elapsedRealtime()
        val receivedAt=java.time.Instant.now()
        if(characteristic==G7GattUuids.ControlData) com.example.wearg7.glucose.GlucoseEvidence.sink?.packet(value,receivedElapsed)
        val overflow = synchronized(gate) {
            !closed && (messages.subscriptionCount.value == 0 || !messages.tryEmit(G7Notification(characteristic, value.copyOf(), ++eventSequence, receivedElapsed, receivedAt)))
        }
        if (overflow) terminate(ConnectionFailure(stage, FailureCategory.ReceiveOverflow))
    }
    override fun failed(failure: ConnectionFailure?) = terminate(failure ?: ConnectionFailure(stage, FailureCategory.Disconnected))
    override fun close() = terminate(ConnectionFailure(stage, FailureCategory.Disconnected))
    override suspend fun closeAndAwait() {
        close()
        released.await()
    }

    private fun terminate(failure: ConnectionFailure) {
        val value: Pending?
        synchronized(gate) {
            if(closed) return
            closed = true
            value = pending
            pending = null
            platform.events = null
        }
        value?.result?.completeExceptionally(failure)
        disconnected.complete(failure)
        diagnostic.emit(Event.DIAGNOSTIC_SUMMARY,Phase.CLEANUP,count=physicalWrites.get())
        diagnostic.emit(Event.RESOURCE_CLOSE,Phase.CLEANUP,Outcome.STARTED)
        try { platform.disconnect() } catch (_: Exception) { diagnostic.emit(Event.RESOURCE_CLOSE,Phase.CLEANUP,Outcome.FAILED,Reason.PLATFORM) }
        finally {
            try { platform.close(); diagnostic.emit(Event.RESOURCE_CLOSE,Phase.CLEANUP,Outcome.COMPLETED) } catch (_: Exception) { diagnostic.emit(Event.RESOURCE_CLOSE,Phase.CLEANUP,Outcome.FAILED,Reason.PLATFORM) }
            finally {
                try { bondController?.close() } catch (_: Exception) { }
                finally { released.complete(Unit) }
            }
        }
    }
    internal val pendingCount: Int get() = synchronized(gate) { if(pending == null) 0 else 1 }
    companion object {
        val Cccd: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        private const val CERTIFICATE_RETRIES = 3
        private const val CERTIFICATE_RETRY_MS = 20L
    }
}


