package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.G7GattUuids
import com.example.wearg7.crypto.G7JPake
import com.example.wearg7.crypto.P256
import com.example.wearg7.crypto.SharedKeyDeriver
import com.example.wearg7.logging.*
import com.example.wearg7.storage.G7Credentials
import com.example.wearg7.bluetooth.BondController
import com.example.wearg7.bluetooth.BondState
import com.example.wearg7.crypto.AesChallenge
import com.example.wearg7.crypto.G7CertificateIdentity
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import java.util.UUID
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class G7PairingEngine(
    private val receiveTimeout: Duration = 20.seconds,
    private val createSession: () -> G7JPake.Session = { G7JPake.createSession() },
    private val preparation: SessionPreparation = SessionPreparation.shared,
    private val random: java.security.SecureRandom = java.security.SecureRandom(),
    private val trace: TraceContext = TraceContext.None,
    private val certificateIdentity: (() -> G7CertificateIdentity)? = {
        G7CertificateIdentity.reference()
    },
) {
    /** Derivación aislada para regresiones criptográficas; no es autenticación ni se persiste. */
    internal suspend fun pair(
        transport: G7Transport, pin: String, deviceAddress: String?, deviceName: String?,
        onStateChange: (G7ConnectionState) -> Unit,
    ): G7Credentials = exchange(transport, pin, deviceAddress, deviceName, nextAttempt.incrementAndGet(), onStateChange) { _, credentials ->
        credentials.copy(sharedKey = credentials.sharedKey.copyOf())
    }

    suspend fun authenticate(
        transport: G7Transport, pin: String, deviceAddress: String?, deviceName: String?,
        attempt: AuthenticationAttempt, bond: BondController?,
        onStateChange: (G7ConnectionState) -> Unit,
        savedCredentials: G7Credentials? = null,
        savedOnly: Boolean = false,
    ): AuthenticatedSessionResult {
        trace.emit(Event.BOND_STATE,Phase.BONDING,when(bond?.state?.value) {
            null -> Outcome.SKIPPED
            BondState.Bonded -> Outcome.COMPLETED
            else -> Outcome.PENDING
        })
        val phases=DiagnosticPhases(trace) { (transport as? com.example.wearg7.bluetooth.SessionConnection)?.diagnosticOperation(it) }
        val changed: (G7ConnectionState)->Unit = { value ->
            val phase=when(value) {
                G7ConnectionState.StartingJPake -> Phase.PREPARING
                G7ConnectionState.JPakeRound1 -> Phase.AUTH_ROUND1
                G7ConnectionState.JPakeRound2 -> Phase.AUTH_ROUND2
                G7ConnectionState.JPakeRound3 -> Phase.AUTH_ROUND3
                G7ConnectionState.DerivingSharedKey -> Phase.DERIVING
                is G7ConnectionState.AuthenticationProgress -> value.stage.diagnosticPhase()
                else -> null
            }
            phase?.let(phases::enter)
            onStateChange(value)
        }
        try {
            val saved = savedCredentials?.takeIf {
                deviceAddress != null && it.deviceAddress == deviceAddress && it.sharedKey.size == 16 && bond?.state?.value == BondState.Bonded
            }
            if (savedOnly && saved == null) {
                throw ConnectionFailure(ConnectionStage.Input, FailureCategory.InvalidCode, Recovery.EditCode)
            }
            val result=withTimeoutOrNull(attempt.remainingMs(120_000)) {
                val identity = try { certificateIdentity?.let { preparation.compute(block = it) } }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { null } // Solo se exige en la ruta de certificados.
                if (saved != null) return@withTimeoutOrNull coroutineScope {
                    trace.emit(Event.AUTH_RESUME,Phase.AUTHENTICATION,Outcome.STARTED)
                    val credentials = saved.copy(sharedKey=saved.sharedKey.copyOf())
                    val inbox = AuthenticationInbox(transport.notifications,this,trace)
                    try { authenticateKey(transport,inbox,credentials,attempt,bond,identity,changed) }
                    catch (failure: ConnectionFailure) {
                        if (failure.stage == ConnectionStage.Confirming && failure.category == FailureCategory.RemoteRejected)
                            throw ConnectionFailure(failure.stage,failure.category,failure.recovery,FailureEvidence.SavedCredentialRejected)
                        throw failure
                    }
                    finally { inbox.close(); credentials.sharedKey.fill(0) }
                }
                exchange(transport,pin,deviceAddress,deviceName,attempt.attemptId,changed) { inbox, credentials ->
                    authenticateKey(transport,inbox,credentials,attempt,bond,identity,changed)
                }
            } ?: throw ConnectionFailure(attempt.phase,FailureCategory.AuthenticationTimeout)
            phases.enter(Phase.REMOTE_ACCEPTED)
            phases.finish(Outcome.COMPLETED)
            return result
        } catch(e: Exception) {
            val reason=(e as? ConnectionFailure)?.diagnosticReason()
            phases.finish(if(e is CancellationException) Outcome.CANCELLED else if(reason==Reason.TIMEOUT) Outcome.TIMEOUT else Outcome.FAILED,reason)
            throw e
        }
    }

    private suspend fun <T> exchange(
        transport: G7Transport,
        pin: String,
        deviceAddress: String?,
        deviceName: String?,
        attemptId: Long,
        onStateChange: (G7ConnectionState) -> Unit,
        finish: suspend (AuthenticationInbox, G7Credentials) -> T,
    ): T = coroutineScope {
        onStateChange(G7ConnectionState.StartingJPake)
        val session = preparation.compute { createSession() }
        val material = ProvisionalSessionMaterial(session, attemptId)
        val inbox = AuthenticationInbox(transport.notifications, this,trace)
        val receivedPackets = mutableListOf<ByteArray>()
        try {
            onStateChange(G7ConnectionState.JPakeRound1)
            val sensorRound1 = requestRound(
                transport = transport,
                inbox = inbox,
                startCommand = G7Commands.StartRound1,
                ownPacket = session.round1.packet.toByteArray(),
                logEvent = "JPAKE_R1",
                round = 1,
                base = P256.generator,
                receivedPackets = receivedPackets,
                material = material,
            )

            onStateChange(G7ConnectionState.JPakeRound2)
            val sensorRound2 = requestRound(
                transport = transport,
                inbox = inbox,
                startCommand = G7Commands.StartRound2,
                ownPacket = session.round2.packet.toByteArray(),
                logEvent = "JPAKE_R2",
                round = 2,
                base = P256.generator,
                receivedPackets = receivedPackets,
                material = material,
            )

            onStateChange(G7ConnectionState.JPakeRound3)
            val sensorRound3 = receiveRound(
                transport = transport,
                inbox = inbox,
                startCommand = G7Commands.StartRound3,
                logEvent = "JPAKE_R3",
                round = 3,
                base = P256.add(session.round1.packet.publicPoint, P256.add(session.round2.packet.publicPoint, sensorRound1.publicPoint)),
                receivedPackets = receivedPackets,
                material = material,
            )

            onStateChange(G7ConnectionState.DerivingSharedKey)
            val sharedKey = computeAt(ConnectionStage.Round3, onDiscard = { it: ByteArray -> it.fill(0) }) {
                val sharedPoint = G7JPake.deriveSharedPoint(
                peerRound3Public = sensorRound3.publicPoint,
                peerRound2Public = sensorRound2.publicPoint,
                localRound2Private = session.round2.privateScalar,
                pin = pin,
                )
                SharedKeyDeriver.deriveAes128Key(sharedPoint)
            }
            try { material.installKey(sharedKey) }
            finally { sharedKey.fill(0) }

            val round3Packet = computeAt(ConnectionStage.Round3) { G7JPake.createDexcomRound3Packet(
                localRound1Public = session.round1.packet.publicPoint,
                peerRound1Public = sensorRound1.publicPoint,
                peerRound2Public = sensorRound2.publicPoint,
                round2PrivateScalar = session.round2.privateScalar,
                pin = pin,
            ) }
            writePacket(transport, inbox, ConnectionStage.Round3, G7GattUuids.CryptoData, round3Packet.toByteArray())

            val credentials = G7Credentials(
                sharedKey = material.copyKey(),
                deviceAddress = deviceAddress,
                deviceName = deviceName,
            )
            try { finish(inbox, credentials) } finally { credentials.sharedKey.fill(0) }
        } catch(failure: ConnectionFailure) {
            inbox.reportFailure(failure,trace)
            throw failure
        } finally {
            inbox.close()
            material.close()
            receivedPackets.forEach { it.fill(0) }
            receivedPackets.clear()
        }
    }

    private sealed interface AcceptanceEvent {
        class Message(val notification: G7Notification) : AcceptanceEvent
        data object Bonded : AcceptanceEvent
    }

    private suspend fun authenticateKey(
        transport: G7Transport, inbox: AuthenticationInbox, credentials: G7Credentials,
        attempt: AuthenticationAttempt, bond: BondController?, identity: G7CertificateIdentity?,
        change: (G7ConnectionState) -> Unit,
    ): AuthenticatedSessionResult = coroutineScope {
        fun phase(at: ConnectionStage) { attempt.enter(at); change(G7ConnectionState.AuthenticationProgress(at)) }
        phase(ConnectionStage.VerifyingRemoteKey)
        val token = ByteArray(8).also(random::nextBytes)
        var proof: RemoteKeyProof? = null
        var completion: ResponseCompletion? = null
        try {
            inbox.beginReceive(ConnectionStage.VerifyingRemoteKey, G7GattUuids.Authentication)
            trace.emit(Event.AUTH_REQUEST_STARTED,Phase.VERIFYING,Outcome.STARTED,
                channel=DiagnosticChannel.AUTHENTICATION,opcode=2,messageLength=10)
            transport.write(G7GattUuids.Authentication, G7Commands.requestAuthentication(token))
            trace.emit(Event.AUTH_REQUEST_COMPLETED,Phase.VERIFYING,Outcome.COMPLETED,
                channel=DiagnosticChannel.AUTHENTICATION,opcode=2,messageLength=10)
            val bytes = withTimeoutOrNull(attempt.remainingMs(receiveTimeout.inWholeMilliseconds)) { inbox.receive(G7GattUuids.Authentication).payload }
                ?: throw ConnectionFailure(attempt.phase, FailureCategory.Timeout)
            trace.emit(Event.AUTH_CHALLENGE_RECEIVED,Phase.VERIFYING,Outcome.COMPLETED,
                channel=DiagnosticChannel.AUTHENTICATION,opcode=bytes.firstOrNull()?.toInt()?.and(255),messageLength=bytes.size)
            val challenge = AuthMessageCodec.parse(bytes, AuthPhase.Challenge) as AuthMessage.Challenge
            val hash = challenge.copyTokenHash()
            try {
                proof = RemoteKeyProof.verify(attempt.attemptId, credentials.sharedKey, token, hash, ::monotonicMs)
                trace.emit(Event.AUTH_TOKEN_CHECK,Phase.VERIFYING,Outcome.COMPLETED,channel=DiagnosticChannel.AUTHENTICATION)
            }
            catch (failure: Exception) {
                trace.emit(Event.AUTH_TOKEN_CHECK,Phase.VERIFYING,Outcome.FAILED,
                    (failure as? ConnectionFailure)?.diagnosticReason(),channel=DiagnosticChannel.AUTHENTICATION,
                    evidence=(failure as? ConnectionFailure)?.evidence)
                challenge.close(); throw failure
            }
            finally { hash.fill(0); bytes.fill(0) }
            val remote = challenge.copyChallenge()
            val answer = try { preparation.compute(onDiscard = { value: ByteArray -> value.fill(0) }) { AesChallenge.response(credentials.sharedKey, remote) } }
                finally { remote.fill(0); challenge.close() }
            try {
                inbox.awaitResponseCompletion()
                transport.writeWithCompletion(G7GattUuids.Authentication, G7Commands.answerChallenge(answer)) {
                    completion = inbox.responseCompleted(it, checkNotNull(proof))
                }
                inbox.checkHealthy()
            } finally { answer.fill(0) }
            phase(ConnectionStage.Confirming)
            val events = Channel<AcceptanceEvent>(Channel.RENDEZVOUS)
            fun receiveAcceptance() = launch(start = CoroutineStart.UNDISPATCHED) {
                while (true) events.send(AcceptanceEvent.Message(inbox.receive(G7GattUuids.Authentication)))
            }
            var receiver = receiveAcceptance()
            var certificatesCompleted = false
            var certificateReceipt: CertificateCompletion? = null
            var bonding: Job? = null
            var acceptance: RemoteAcceptance? = null
            var acceptanceReceivedMs: Long? = null
            // El reloj del intento determina límites absolutos; no renovar por cada mensaje.
            val phaseBudget = attempt.remainingMs(receiveTimeout.inWholeMilliseconds)
            val phaseStarted = attempt.remainingMs(120_000)
            fun ensureBond() {
                val controller = bond ?: throw ConnectionFailure(ConnectionStage.Bonding, FailureCategory.BondFailed)
                if (bonding != null) return
                phase(ConnectionStage.Bonding)
                bonding = launch(start = CoroutineStart.UNDISPATCHED) { controller.ensureBonded(); events.send(AcceptanceEvent.Bonded) }
            }
            try {
                while (true) {
                    val used = phaseStarted - attempt.remainingMs(120_000)
                    val limit = if (certificatesCompleted || bonding?.isActive == true) attempt.remainingMs(120_000)
                        else minOf(attempt.remainingMs(120_000), (phaseBudget - used).coerceAtLeast(0))
                    val event = if (limit > 0) withTimeoutOrNull(limit) { events.receive() } else null
                    if (event == null) throw ConnectionFailure(attempt.phase, FailureCategory.Timeout)
                    when (event) {
                        is AcceptanceEvent.Message -> {
                            val payload = event.notification.payload
                            val opcode = payload.firstOrNull()?.toInt()?.and(255)
                            val isStatus = opcode == 5 && payload.size == 3
                            trace.emit(Event.AUTH_CONTROL,Phase.CONFIRMING,Outcome.PENDING,
                                channel=DiagnosticChannel.AUTHENTICATION,
                                expectedChannel=DiagnosticChannel.AUTHENTICATION,
                                receivedChannel=DiagnosticChannel.AUTHENTICATION,
                                opcode=opcode,messageLength=payload.size,
                                controlType=when(opcode) {
                                    5 -> ControlType.AUTH_STATUS
                                    6,255 -> ControlType.BOND_READY
                                    3 -> ControlType.CHALLENGE
                                    null -> ControlType.EMPTY
                                    else -> ControlType.UNKNOWN
                                },
                                authStatus=if(isStatus) payload[1].toInt().and(255) else null,
                                bondStatus=if(isStatus) payload[2].toInt().and(255) else null)
                            val message = try { AuthMessageCodec.parse(payload, AuthPhase.Acceptance) } finally { payload.fill(0) }
                            when (message) {
                                AuthMessage.BondReady -> ensureBond()
                                is AuthMessage.Status -> {
                                    if (acceptance != null && (acceptance.authStatus != message.auth || acceptance.bondStatus != message.bond) &&
                                        !(certificatesCompleted && acceptance.authStatus in 1..2 && acceptance.bondStatus == 2 && message.auth == 1 && message.bond == 1))
                                        throw ConnectionFailure(ConnectionStage.Confirming, FailureCategory.UnexpectedMessage)
                                    acceptance = RemoteAcceptance.receive(attempt.attemptId, message, AuthPhase.Acceptance, checkNotNull(completion))
                                    acceptanceReceivedMs = event.notification.receivedElapsedMs
                                    certificateReceipt?.let { acceptance = acceptance!!.withCertificates(it) }
                                }
                                else -> throw ConnectionFailure(ConnectionStage.Confirming, FailureCategory.UnexpectedMessage)
                            }
                        }
                        AcceptanceEvent.Bonded -> Unit
                    }
                    var accepted = acceptance ?: continue
                    if (RemoteAcceptancePolicy.requiresCertificates(accepted.authStatus, accepted.bondStatus, bond?.state?.value ?: BondState.None) && !certificatesCompleted) {
                        val prepared = identity ?: throw ConnectionFailure(ConnectionStage.Certificates, FailureCategory.UnsupportedAuthenticationPath)
                        receiver.cancelAndJoin()
                        val receipt = CertificateExchange(prepared, trace, random, receiveTimeout.inWholeMilliseconds)
                            .run(transport, inbox, checkNotNull(completion), acceptanceReceivedMs, ::phase)
                        certificateReceipt = receipt
                        accepted = accepted.withCertificates(receipt)
                        acceptance = accepted
                        certificatesCompleted = true
                        receiver = receiveAcceptance()
                        ensureBond()
                    }
                    if (certificatesCompleted && bond?.state?.value != BondState.Bonded) continue
                    when (RemoteAcceptancePolicy.evaluate(accepted.authStatus, accepted.bondStatus, bond?.state?.value ?: BondState.None, true, completion != null,
                        certificatesVerified=accepted.certificates?.response === completion && completion != null)) {
                        AcceptanceDecision.Accepted -> {
                            attempt.remainingMs(120_000)
                            inbox.checkHealthy()
                            return@coroutineScope AuthenticatedSessionResult.confirm(credentials, checkNotNull(proof), accepted, bond!!.state.value)
                        }
                        AcceptanceDecision.AwaitBond -> ensureBond()
                    }
                }
                error("Unreachable")
            } finally { receiver.cancel(); bonding?.cancel(); events.cancel() }
        } finally { token.fill(0) }
    }

    private fun monotonicMs() = System.nanoTime() / 1_000_000

    private suspend fun requestRound(
        transport: G7Transport,
        inbox: AuthenticationInbox,
        startCommand: ByteArray,
        ownPacket: ByteArray,
        logEvent: String,
        round: Int,
        base: org.bouncycastle.math.ec.ECPoint,
        receivedPackets: MutableList<ByteArray>,
        material: ProvisionalSessionMaterial,
    ): ValidatedRound {
        val packet = receiveRound(transport, inbox, startCommand, logEvent, round, base, receivedPackets, material)
        writePacket(transport, inbox, roundStage(round), G7GattUuids.CryptoData, ownPacket)
        return packet
    }

    private suspend fun receiveRound(
        transport: G7Transport,
        inbox: AuthenticationInbox,
        startCommand: ByteArray,
        logEvent: String,
        round: Int,
        base: org.bouncycastle.math.ec.ECPoint,
        receivedPackets: MutableList<ByteArray>,
        material: ProvisionalSessionMaterial,
    ): ValidatedRound {
        val stage = roundStage(round)
        inbox.beginReceive(stage, G7GattUuids.CryptoData)
        trace.emit(Event.JPAKE_ROUND_REQUEST_STARTED, stage.diagnosticPhase(), Outcome.STARTED,
            channel = DiagnosticChannel.AUTHENTICATION)
        writeChecked(transport, inbox, stage, G7GattUuids.Authentication, startCommand)
        val bytes = awaitPacket(
            inbox = inbox,
            characteristic = G7GattUuids.CryptoData,
            expectedLength = G7JPake.PacketSizeBytes,
            stage = stage,
        )
        inbox.ensureRoundBoundary(stage)
        if (receivedPackets.any { it.contentEquals(bytes) }) throw ConnectionFailure(stage, FailureCategory.UnexpectedMessage, evidence = FailureEvidence.RepeatedRound)
        return computeAt(stage) { ValidatedRound.receive(bytes, round, base, material.attemptId) }
            .also { material.acceptRound(it); receivedPackets += bytes.copyOf() }
    }

    private suspend fun writePacket(
        transport: G7Transport,
        inbox: AuthenticationInbox,
        stage: ConnectionStage,
        characteristic: UUID,
        packet: ByteArray,
    ) {
        val packetAssembler = PacketAssembler(expectedLength = packet.size)
        val maxPayloadSize = minOf(20, (transport as? ConfigurableG7Transport)?.payloadSize ?: 20)
        for (fragment in packetAssembler.fragment(packet, maxPayloadSize)) {
            delay(ROUND_FRAGMENT_PAUSE_MS)
            writeChecked(transport, inbox, stage, characteristic, fragment)
        }
        trace.emit(Event.JPAKE_LAST_FRAGMENT_COMPLETED, stage.diagnosticPhase(), Outcome.COMPLETED,
            channel = DiagnosticChannel.CRYPTO_DATA)
        // El callback de escritura local no confirma que el sensor haya procesado el paquete.
        delay(ROUND_FRAGMENT_PAUSE_MS)
        inbox.checkHealthy()
    }

    private fun roundStage(round: Int) = when (round) {
        1 -> ConnectionStage.Round1
        2 -> ConnectionStage.Round2
        else -> ConnectionStage.Round3
    }

    private suspend fun <T> computeAt(stage: ConnectionStage, onDiscard: (T) -> Unit = {}, block: () -> T): T =
        try { preparation.compute(onDiscard, block) }
        catch (failure: ConnectionFailure) {
            throw ConnectionFailure(stage, failure.category, failure.recovery, failure.evidence)
        }

    private suspend fun writeChecked(transport: G7Transport, inbox: AuthenticationInbox,
        stage: ConnectionStage, characteristic: UUID, bytes: ByteArray) {
        inbox.checkHealthy()
        try { transport.write(characteristic, bytes) }
        catch (failure: ConnectionFailure) {
            throw ConnectionFailure(stage, failure.category, failure.recovery, failure.evidence)
        }
        inbox.checkHealthy()
    }

    private suspend fun awaitPacket(
        inbox: AuthenticationInbox,
        characteristic: UUID,
        expectedLength: Int,
        stage: ConnectionStage,
    ): ByteArray = withTimeoutOrNull(receiveTimeout) {
        val assembler = PacketAssembler(expectedLength)
        while (true) {
            val notification = inbox.receive(characteristic)
            val packet = try { assembler.append(notification.payload) }
                catch (_: IllegalArgumentException) { throw ConnectionFailure(stage, FailureCategory.InvalidMessage) }
            if (packet != null) {
                return@withTimeoutOrNull packet
            }
        }
        error("Unreachable")
    } ?: throw ConnectionFailure(stage, FailureCategory.Timeout)
    private companion object {
        const val ROUND_FRAGMENT_PAUSE_MS = 40L
        val nextAttempt = java.util.concurrent.atomic.AtomicLong()
    }
}

interface ConfigurableG7Transport {
    val payloadSize: Int
}
