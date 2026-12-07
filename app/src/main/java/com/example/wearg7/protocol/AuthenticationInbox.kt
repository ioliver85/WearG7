package com.example.wearg7.protocol

import java.util.UUID
import com.example.wearg7.logging.*
import com.example.wearg7.bluetooth.G7GattUuids
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Un receptor por sesión, sin pérdida silenciosa ni crecimiento ilimitado. */
internal class AuthenticationInbox(notifications: Flow<G7Notification>, scope: CoroutineScope, private val trace: TraceContext = TraceContext.None) {
    private val channel = Channel<G7Notification>(32)
    private val gate = Any()
    private var failure: ConnectionFailure? = null
    private var stage = ConnectionStage.Authentication
    private var expected: UUID? = null
    private var closed = false
    private var certificateWindow = false
    private var responsePending = false
    private var responseBoundary: Long? = null
    private data class Rejection(val expected: DiagnosticChannel, val received: DiagnosticChannel)
    private var rejection: Rejection? = null
    private var reported = false
    private val controls=RoundControlPolicy()
    private fun snapshot(expected: UUID?, received: UUID) = Rejection(
        if(expected == null) DiagnosticChannel.NONE else expected.diagnosticChannel() ?: DiagnosticChannel.UNKNOWN,
        received.diagnosticChannel() ?: DiagnosticChannel.UNKNOWN)

    /** Lee solo enums bajo el cerrojo y emite fuera; nunca retiene el mensaje rechazado. */
    fun reportFailure(error: ConnectionFailure, trace: TraceContext) {
        val observed = synchronized(gate) {
            if(reported) return
            reported = true
            rejection
        }
        trace.emit(Event.AUTH_FAILURE,error.stage.diagnosticPhase(),Outcome.FAILED,error.diagnosticReason(),
            evidence=error.evidence,expectedChannel=observed?.expected,receivedChannel=observed?.received)
    }
    private val job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
        notifications.collect {
            var observation: RoundControlObservation? = null
            var observedStage = ConnectionStage.Authentication
            synchronized(gate) {
                if (!closed && failure == null) {
                    if(expected==G7GattUuids.CryptoData && it.characteristic==G7GattUuids.Authentication &&
                        stage in listOf(ConnectionStage.Round1,ConnectionStage.Round2,ConnectionStage.Round3)) {
                        observation=controls.classify(it.payload,stage)
                        observedStage=stage
                    }
                    val error = when {
                        expected == null -> ConnectionFailure(stage, FailureCategory.UnexpectedMessage, evidence = FailureEvidence.OutsideReceiveWindow)
                        observation != null -> observation?.failure?.let { category -> ConnectionFailure(stage,category,evidence=FailureEvidence.WrongChannel) }
                        it.characteristic != expected && !(certificateWindow && it.characteristic == G7GattUuids.Authentication) -> ConnectionFailure(stage, FailureCategory.UnexpectedMessage, evidence = FailureEvidence.WrongChannel)
                        responsePending || (responseBoundary != null && it.sequence <= responseBoundary!!) ->
                            ConnectionFailure(stage, FailureCategory.UnexpectedMessage, evidence = FailureEvidence.OutsideReceiveWindow)
                        channel.trySend(it.copy(payload = it.payload.copyOf())).isFailure ->
                            ConnectionFailure(stage, FailureCategory.ReceiveOverflow, evidence = FailureEvidence.ReceiveQueueFull)
                        else -> null
                    }
                    if (error != null) { rejection = snapshot(expected,it.characteristic); failure = error; channel.close(error) }
                }
            }
            observation?.let { control ->
                val outcome=when { control.failure!=null -> Outcome.REJECTED; control.deferred -> Outcome.PENDING; else -> Outcome.COMPLETED }
                trace.emit(Event.AUTH_CONTROL,observedStage.diagnosticPhase(),outcome,
                    control.failure?.let { category -> ConnectionFailure(observedStage,category).diagnosticReason() },
                    status=control.status,channel=DiagnosticChannel.AUTHENTICATION,
                    controlType=control.type,opcode=control.opcode,messageLength=control.length)
            }
        }
    }

    /** Abrir antes del comando permite callbacks síncronos; se cierra antes del envío local. */
    fun beginReceive(at: ConnectionStage, characteristic: UUID) = synchronized(gate) {
        checkHealthy()
        check(expected == null && !closed)
        stage = at
        expected = characteristic
    }

    fun checkHealthy() = synchronized(gate) { failure?.let { throw it } }

    /** Caller must cancel/join the acceptance reader before transferring ownership. */
    fun beginCertificates() = synchronized(gate) {
        checkHealthy()
        check(expected == G7GattUuids.Authentication && !responsePending && !closed)
        stage = ConnectionStage.Certificates
        expected = G7GattUuids.CryptoData
        certificateWindow = true
    }

    suspend fun receiveCertificate(): G7Notification {
        checkHealthy()
        val value = channel.receive()
        synchronized(gate) { checkHealthy(); check(certificateWindow) }
        return value
    }

    fun certificateStage(at: ConnectionStage) = synchronized(gate) {
        checkHealthy(); check(certificateWindow)
        require(at == ConnectionStage.CertificateChallenge)
        stage = at
    }

    fun resumeAcceptance() = synchronized(gate) {
        checkHealthy()
        check(certificateWindow)
        certificateWindow = false
        stage = ConnectionStage.Confirming
        expected = G7GattUuids.Authentication
    }

    fun awaitResponseCompletion() = synchronized(gate) {
        ensureRoundBoundary(ConnectionStage.VerifyingRemoteKey)
        stage = ConnectionStage.Confirming
        expected = G7GattUuids.Authentication
        responsePending = true
    }

    fun responseCompleted(sequence: Long, proof: RemoteKeyProof): ResponseCompletion = synchronized(gate) {
        checkHealthy()
        check(responsePending && !closed)
        if (sequence <= 0) throw ConnectionFailure(ConnectionStage.Confirming, FailureCategory.UnexpectedMessage)
        responsePending = false
        responseBoundary = sequence
        ResponseCompletion.afterWrite(proof)
    }

    suspend fun receive(characteristic: UUID): G7Notification {
        checkHealthy()
        val notification = channel.receive()
        synchronized(gate) {
            checkHealthy()
            check(expected == characteristic)
        }
        return notification
    }

    /** Al completar160 bytes no hay una siguiente ronda autorizada aún. */
    fun ensureRoundBoundary(stage: ConnectionStage) = synchronized(gate) {
        checkHealthy()
        check(this.stage == stage)
        val expectedBeforeClose = expected
        expected = null
        val pending = channel.tryReceive().getOrNull()
        if (pending != null) {
            rejection = snapshot(expectedBeforeClose,pending.characteristic)
            val error = ConnectionFailure(stage,
                if (pending.characteristic == G7GattUuids.CryptoData) FailureCategory.InvalidMessage else FailureCategory.UnexpectedMessage,
                evidence = FailureEvidence.ExcessRoundData)
            failure = error
            channel.close(error)
            throw error
        }
    }

    fun close() {
        synchronized(gate) { closed = true; expected = null }
        job.cancel(); channel.cancel()
    }
}
