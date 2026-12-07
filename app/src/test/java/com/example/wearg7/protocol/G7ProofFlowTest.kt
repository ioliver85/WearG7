package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.G7GattUuids
import com.example.wearg7.crypto.G7JPake
import com.example.wearg7.support.Next02VectorFixtures as F
import java.util.UUID
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

internal fun fixtureSession() = G7JPake.Session(
    G7JPake.Round(F.scalar("l1"), G7JPake.Packet.parse(F.bytes("L1"))),
    G7JPake.Round(F.scalar("l2"), G7JPake.Packet.parse(F.bytes("L2"))),
)

internal class FixtureRoundTransport(
    private val corruptRound: Int = 0,
    private val packetTransform: (Int, ByteArray) -> ByteArray = { _, bytes -> bytes },
    override val payloadSize: Int = 20,
    private val earlyRound2: Boolean = false,
    private val failCryptoWriteAt: Int? = null,
    private val invalidHash: Boolean = false,
    private val earlyStatus: Boolean = false,
    private val status: ByteArray = byteArrayOf(5, 1, 1),
    private val statusBeforeCompletion: Boolean = false,
    private val readyBeforeStatus: Boolean = false,
    private val statusReceivedMs: Long? = null,
) : G7Transport, ConfigurableG7Transport {
    override val notifications = MutableSharedFlow<G7Notification>()
    val writes = mutableListOf<G7Write>()
    override suspend fun writeWithCompletion(characteristic: UUID, data: ByteArray, completed: (Long) -> Unit) {
        write(characteristic, data)
        if (statusBeforeCompletion) notifications.emit(G7Notification(characteristic, status, 1))
        completed(2)
        if (readyBeforeStatus) notifications.emit(G7Notification(characteristic, byteArrayOf(6,25), 3))
        if (!statusBeforeCompletion) notifications.emit(G7Notification(characteristic, status, 3, statusReceivedMs))
    }
    override suspend fun write(characteristic: UUID, data: ByteArray) {
        writes += G7Write(characteristic, data.copyOf())
        if (characteristic == G7GattUuids.CryptoData) {
            val count = writes.count { it.characteristic == G7GattUuids.CryptoData }
            if (count == failCryptoWriteAt) throw ConnectionFailure(ConnectionStage.Authentication, FailureCategory.Timeout)
            if (earlyRound2 && count == 1) {
                for (chunk in F.bytes("S2").asList().chunked(20))
                    notifications.emit(G7Notification(G7GattUuids.CryptoData, chunk.toByteArray()))
            }
        }
        if (characteristic == G7GattUuids.Authentication && data.size == 2 && data[0] == 10.toByte()) {
            val round = data[1].toInt() + 1
            if (earlyRound2 && round == 2) return
            val packet = packetTransform(round, F.bytes("S$round"))
            if (round == corruptRound) packet[159] = (packet[159].toInt() xor 1).toByte()
            // La fragmentación pertenece al transporte, no al oráculo de pruebas.
            for (chunk in packet.asList().chunked(20)) notifications.emit(G7Notification(G7GattUuids.CryptoData, chunk.toByteArray()))
        }
        if (characteristic == G7GattUuids.Authentication && data.firstOrNull() == 2.toByte()) {
            val cipher = javax.crypto.Cipher.getInstance("AES/ECB/NoPadding")
            cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, javax.crypto.spec.SecretKeySpec(F.bytes("key"), "AES"))
            val token = data.copyOfRange(1, 9)
            val hash = cipher.doFinal(token + token).copyOf(8)
            if (invalidHash) hash[0] = (hash[0].toInt() xor 1).toByte()
            notifications.emit(G7Notification(characteristic, if (earlyStatus) status else byteArrayOf(3) + hash + ByteArray(8) { 9 }))
        }
    }
}

class G7ProofFlowTest {
    @Test fun transportWithoutCompletionEvidenceFailsClosed() = kotlinx.coroutines.runBlocking {
        val fixture = FixtureRoundTransport()
        val transport = object:G7Transport {
            override val notifications = fixture.notifications
            override suspend fun write(characteristic:UUID,data:ByteArray) = fixture.write(characteristic,data)
        }
        val failure = runCatching { G7PairingEngine(createSession=::fixtureSession).authenticate(transport,"0123",null,null,
            AuthenticationAttempt(8),com.example.wearg7.support.FakeBondController(com.example.wearg7.bluetooth.BondState.Bonded),{}) }.exceptionOrNull()
        assertEquals(FailureCategory.Incompatible,(failure as ConnectionFailure).category)
        assertEquals(0,fixture.writes.count {
            it.characteristic == G7GattUuids.Authentication && it.payload.firstOrNull() == 4.toByte()
        })
    }
    @Test fun acceptanceArrivingWhileBondWaitsIsPreservedAndStillNeedsBonded() = kotlinx.coroutines.runBlocking {
        val transport = FixtureRoundTransport(readyBeforeStatus=true)
        val bond = com.example.wearg7.support.FakeBondController(com.example.wearg7.bluetooth.BondState.None)
        val result = async(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            G7PairingEngine(createSession=::fixtureSession).authenticate(transport,"0123",null,null,AuthenticationAttempt(7),bond,{})
        }
        kotlinx.coroutines.withTimeout(2_000) { bond.state.subscriptionCount.first { it > 0 } }
        assertFalse(result.isCompleted)
        assertEquals(1,bond.requests)
        bond.emitBond(com.example.wearg7.bluetooth.BondState.Bonded)
        val accepted = kotlinx.coroutines.withTimeout(2_000) { result.await() }
        assertEquals(7L,accepted.attemptId); accepted.close()
    }
    @Test fun rejectedUnknownAndCertificateBranchesDoNotReturnAcceptedResults() = kotlinx.coroutines.runBlocking {
        for ((status, state, expected) in listOf(
            Triple(byteArrayOf(5,0,1),com.example.wearg7.bluetooth.BondState.Bonded,FailureCategory.RemoteRejected),
            Triple(byteArrayOf(5,1,2),com.example.wearg7.bluetooth.BondState.None,FailureCategory.UnsupportedAuthenticationPath),
            Triple(byteArrayOf(5,-1,3),com.example.wearg7.bluetooth.BondState.Bonded,FailureCategory.UnsupportedRemoteStatus),
            Triple(byteArrayOf(5,0,3),com.example.wearg7.bluetooth.BondState.Bonded,FailureCategory.RemoteRefreshRequired),
        )) {
            val transport = FixtureRoundTransport(status=status)
            val failure = runCatching { G7PairingEngine(createSession=::fixtureSession, certificateIdentity=null).authenticate(transport,"0123",null,null,
                AuthenticationAttempt(7),com.example.wearg7.support.FakeBondController(state),{}) }.exceptionOrNull()
            assertEquals(expected,(failure as ConnectionFailure).category)
        }
    }
    @Test fun eachAttemptGeneratesANewTokenWithoutPersistingIt() = kotlinx.coroutines.runBlocking {
        val engine = G7PairingEngine(createSession=::fixtureSession)
        val tokens = mutableListOf<ByteArray>()
        repeat(2) { id ->
            val transport = FixtureRoundTransport()
            val result = engine.authenticate(transport,"0123",null,null,AuthenticationAttempt(id.toLong()),
                com.example.wearg7.support.FakeBondController(com.example.wearg7.bluetooth.BondState.Bonded),{})
            tokens += transport.writes.single { it.payload.size == 10 && it.payload[0] == 2.toByte() }.payload.copyOfRange(1,9)
            result.close()
        }
        assertFalse(tokens[0].contentEquals(tokens[1]))
    }
    @Test fun invalidTokenHashMustFailInsteadOfReturningALocalKey() = kotlinx.coroutines.runBlocking {
        val transport = FixtureRoundTransport(invalidHash = true)
        val result = runCatching { G7PairingEngine(createSession = ::fixtureSession).authenticate(transport, "0123", null, null, AuthenticationAttempt(1), com.example.wearg7.support.FakeBondController(com.example.wearg7.bluetooth.BondState.Bonded), {}) }
        assertTrue("Una clave local no acredita aceptación", result.isFailure)
        assertEquals(0, transport.writes.count { it.characteristic == G7GattUuids.Authentication && it.payload.firstOrNull() == 4.toByte() })
    }
    @Test fun acceptanceBeforeResponseMustFailInsteadOfReturningALocalKey() = kotlinx.coroutines.runBlocking {
        val transport = FixtureRoundTransport(earlyStatus = true)
        val result = runCatching { G7PairingEngine(createSession = ::fixtureSession).authenticate(transport, "0123", null, null, AuthenticationAttempt(1), com.example.wearg7.support.FakeBondController(com.example.wearg7.bluetooth.BondState.Bonded), {}) }
        assertTrue("05 adelantado nunca acepta", result.isFailure)
    }
    @Test fun currentResponseAndStatusBeforeSuspendedWriteReturnsAreAccepted() = kotlinx.coroutines.runBlocking {
        val transport = FixtureRoundTransport()
        val result = G7PairingEngine(createSession = ::fixtureSession).authenticate(transport, "0123", null, null,
            AuthenticationAttempt(4), com.example.wearg7.support.FakeBondController(com.example.wearg7.bluetooth.BondState.Bonded), {})
        assertEquals(4L, result.attemptId)
        assertArrayEquals(F.bytes("key"), result.copyCredentials().sharedKey)
        assertEquals(1, transport.writes.count { it.characteristic == G7GattUuids.Authentication && it.payload.first() == 4.toByte() })
        result.close()
    }
    @Test fun statusBeforeWriteCompletionIsNotReusedAfterCallback() = kotlinx.coroutines.runBlocking {
        val transport = FixtureRoundTransport(statusBeforeCompletion = true)
        val error = runCatching { G7PairingEngine(createSession = ::fixtureSession).authenticate(transport, "0123", null, null,
            AuthenticationAttempt(4), com.example.wearg7.support.FakeBondController(com.example.wearg7.bluetooth.BondState.Bonded), {}) }.exceptionOrNull()
        assertTrue(error is ConnectionFailure)
        assertEquals(FailureCategory.UnexpectedMessage, (error as ConnectionFailure).category)
    }
    @Test fun earlyRoundDuringLocalWriteIsRejectedBeforeStartingTheNextRound() = runTest {
        val transport = FixtureRoundTransport(earlyRound2 = true)
        val error = runCatching { G7PairingEngine(createSession = ::fixtureSession).pair(transport, "0123", null, null, {}) }.exceptionOrNull()
        assertTrue(error is ConnectionFailure)
        val failure = error as ConnectionFailure
        assertEquals(ConnectionStage.Round1, failure.stage)
        assertEquals(FailureCategory.UnexpectedMessage, failure.category)
        assertEquals(1, transport.writes.count { it.characteristic == G7GattUuids.Authentication })
        assertEquals(1, transport.writes.count { it.characteristic == G7GattUuids.CryptoData })
    }

    @Test fun wrongChannelRetainsTheReceivingRound() = runTest {
        val transport = object : G7Transport {
            override val notifications = MutableSharedFlow<G7Notification>()
            override suspend fun write(characteristic: UUID, data: ByteArray) {
                notifications.emit(G7Notification(G7GattUuids.Authentication, byteArrayOf(5, 1, 1)))
            }
        }
        val failure = runCatching { G7PairingEngine(createSession = ::fixtureSession).pair(transport, "0123", null, null, {}) }.exceptionOrNull() as ConnectionFailure
        assertEquals(ConnectionStage.Round1, failure.stage)
        assertEquals(FailureCategory.UnexpectedMessage, failure.category)
    }

    @Test fun gattWriteFailureRetainsTheTransmittingRound() = runTest {
        val transport = FixtureRoundTransport(failCryptoWriteAt = 9)
        val failure = runCatching { G7PairingEngine(createSession = ::fixtureSession).pair(transport, "0123", null, null, {}) }.exceptionOrNull() as ConnectionFailure
        assertEquals(ConnectionStage.Round2, failure.stage)
        assertEquals(FailureCategory.Timeout, failure.category)
    }

    @Test fun repeatedCompleteRoundCannotAdvanceIntoTheNextRound() = runTest {
        val transport = FixtureRoundTransport(packetTransform = { round, bytes -> if (round == 2) F.bytes("S1") else bytes })
        val failure = runCatching { G7PairingEngine(createSession = ::fixtureSession).pair(transport, "0123", null, null, {}) }.exceptionOrNull()
        assertTrue(failure is ConnectionFailure)
        assertEquals(ConnectionStage.Round2, (failure as ConnectionFailure).stage)
        assertEquals(FailureCategory.UnexpectedMessage, failure.category)
        assertEquals(8, transport.writes.count { it.characteristic == G7GattUuids.CryptoData })
    }

    @Test fun truncatedRoundTimesOutAsAnErrorWithItsRoundRatherThanCancellation() = runTest {
        val transport = FixtureRoundTransport(packetTransform = { round, bytes -> if (round == 2) bytes.copyOf(159) else bytes })
        val failure = runCatching { G7PairingEngine(createSession = ::fixtureSession).pair(transport, "0123", null, null, {}) }.exceptionOrNull()
        assertTrue(failure is ConnectionFailure)
        assertEquals(ConnectionStage.Round2, (failure as ConnectionFailure).stage)
        assertEquals(FailureCategory.Timeout, failure.category)
        assertEquals(8, transport.writes.count { it.characteristic == G7GattUuids.CryptoData })
    }

    @Test fun oversizedRoundIsTypedInvalidMessageWithoutFurtherWrites() = runTest {
        val transport = FixtureRoundTransport(packetTransform = { round, bytes -> if (round == 1) bytes + byteArrayOf(0) else bytes })
        val failure = runCatching { G7PairingEngine(createSession = ::fixtureSession).pair(transport, "0123", null, null, {}) }.exceptionOrNull()
        assertTrue(failure is ConnectionFailure)
        assertEquals(ConnectionStage.Round1, (failure as ConnectionFailure).stage)
        assertEquals(FailureCategory.InvalidMessage, failure.category)
        assertEquals(0, transport.writes.count { it.characteristic == G7GattUuids.CryptoData })
    }

    @Test fun cryptoFragmentsNeverExceedTwentyEvenWithALargerTransportPayload() = runTest {
        val transport = FixtureRoundTransport(payloadSize = 100)
        G7PairingEngine(createSession = ::fixtureSession).pair(transport, "0123", null, null, {})
        val fragments = transport.writes.filter { it.characteristic == G7GattUuids.CryptoData }
        assertEquals(24, fragments.size)
        assertTrue(fragments.all { it.payload.size <= 20 })
    }

    @Test fun independentTranscriptDerivesExpectedKey() = runTest {
        val transport = FixtureRoundTransport()
        val credentials = G7PairingEngine(createSession = ::fixtureSession).pair(transport, "0123", null, null, {})
        assertArrayEquals(F.bytes("key"), credentials.sharedKey)
    }

    @Test fun alteredProofInAnyRoundStopsBeforeFurtherUseOrWrites() = runTest {
        for (round in 1..3) {
            val transport = FixtureRoundTransport(round)
            val states = mutableListOf<G7ConnectionState>()
            val failure = runCatching { G7PairingEngine(createSession = ::fixtureSession).pair(transport, "0123", null, null, states::add) }.exceptionOrNull()
            assertTrue("R$round debe rechazar la prueba", failure is ConnectionFailure)
            assertEquals(FailureCategory.InvalidProof, (failure as ConnectionFailure).category)
            assertEquals(round, transport.writes.count { it.characteristic == G7GattUuids.Authentication })
            assertEquals((round - 1) * 8, transport.writes.count { it.characteristic == G7GattUuids.CryptoData })
            assertFalse(states.contains(G7ConnectionState.DerivingSharedKey))
        }
    }
}
