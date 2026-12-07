package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.*
import com.example.wearg7.crypto.*
import com.example.wearg7.support.FakeBondController
import com.example.wearg7.support.DiagnosticFixtures
import com.example.wearg7.logging.*
import java.util.UUID
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class CertificateExchangeTest {
    private enum class MetadataOrder { Before, AfterFirstFragment, Absent }
    private class Transport(val corrupt: Boolean = false, val malformed: Boolean = false, val silent: Boolean = false, auth: Int = 1,
        val metadataOrder: MetadataOrder = MetadataOrder.Before, val lengthDelta: Int = 0,
        val finalReply: ByteArray = byteArrayOf(0x0d,0), val bondReply: ByteArray? = byteArrayOf(6,25),
        val disconnectOnRequest: Boolean = false, statusReceivedMs: Long? = null) : G7Transport {
        val base = FixtureRoundTransport(status = byteArrayOf(5, auth.toByte(), 2), statusReceivedMs = statusReceivedMs)
        override val notifications = base.notifications
        val identity = G7CertificateIdentity.reference()
        val writes = mutableListOf<G7Write>()
        var certificateMode = false
        var certificateBytes = 0
        var expectedBytes = 0
        var requests = 0
        private val challenge = ByteArray(16) { (it + 19).toByte() }
        private val answer = mutableListOf<Byte>()
        private var signing = false
        var clientSignatureValid = false
        suspend fun emit(auth: Boolean, data: ByteArray) {
            notifications.emit(G7Notification(if (auth) G7GattUuids.Authentication else G7GattUuids.CryptoData, data, 3))
        }
        override suspend fun writeWithCompletion(characteristic: UUID, data: ByteArray, completed: (Long) -> Unit) =
            base.writeWithCompletion(characteristic, data, completed)

        override suspend fun write(characteristic: UUID, data: ByteArray) {
            writes += G7Write(characteristic, data.copyOf())
            if (characteristic == G7GattUuids.Authentication && data[0] == 0x0b.toByte()) {
                certificateMode = true; requests++
                if (disconnectOnRequest) throw ConnectionFailure(ConnectionStage.Certificates, FailureCategory.Disconnected)
                val index = data[1].toInt()
                expectedBytes = ByteBuffer.wrap(data, 2, 4).order(ByteOrder.LITTLE_ENDIAN).int
                certificateBytes = 0
                if (silent) return
                val der = identity.certificates[index]
                val metadata = ByteBuffer.allocate(7).order(ByteOrder.LITTLE_ENDIAN).put(0x0b.toByte()).put(0.toByte())
                    .put(if (malformed) 9.toByte() else index.toByte()).putInt(der.size + lengthDelta).array()
                if (metadataOrder == MetadataOrder.Before) emit(true,metadata)
                if (!malformed) for ((partIndex,part) in der.asList().chunked(20).withIndex()) {
                    emit(false, part.toByteArray())
                    if (partIndex == 0 && metadataOrder == MetadataOrder.AfterFirstFragment) emit(true,metadata)
                }
            } else if (characteristic == G7GattUuids.CryptoData && certificateMode) {
                if (signing) answer.addAll(data.toList()) else {
                    certificateBytes += data.size
                    check(certificateBytes <= expectedBytes)
                }
            } else if (characteristic == G7GattUuids.Authentication && data[0] == 0x0c.toByte()) {
                signing = true
                val signature = identity.signer.signChallenge(data.copyOfRange(1,17))
                if (corrupt) signature[0] = (signature[0].toInt() xor 1).toByte()
                // Auth may arrive before completion of the crypto stream.
                emit(true, byteArrayOf(0x0c, 0) + challenge)
                for (part in signature.asList().chunked(20)) emit(false, part.toByteArray())
            } else if (characteristic == G7GattUuids.Authentication && data[0] == 0x0d.toByte()) {
                clientSignatureValid = identity.certificates.any {
                    G7CertificateAuthenticator.verifyChallenge(G7CertificateAuthenticator.parseCertificate(it).publicKey, challenge, answer.toByteArray())
                }
                emit(true, finalReply)
            } else if (certificateMode && characteristic == G7GattUuids.Authentication && data.contentEquals(byteArrayOf(6,25))) {
                bondReply?.let { emit(true,it) }
            } else if (!certificateMode) base.write(characteristic, data)
        }
    }

    @Test fun nineByteCompletionRequestsBondWithoutLoggingOpaqueTailOrAcceptingEarly() = runBlocking {
        val transport = Transport(auth=2,finalReply=byteArrayOf(0x0d)+"secret!!".toByteArray())
        val diagnostics = DiagnosticFixtures()
        val bond = FakeBondController()
        val pending = async {
            G7PairingEngine(createSession=::fixtureSession,trace=diagnostics.root.journey().attempt())
                .authenticate(transport,"0123",null,null,AuthenticationAttempt(88),bond,{})
        }
        bond.state.first { it == BondState.Bonding }
        assertTrue(transport.clientSignatureValid)
        assertFalse(pending.isCompleted)
        assertEquals(1,bond.requests)
        bond.emitBond(BondState.Bonded)
        pending.await().close()
        assertTrue(diagnostics.events.any { it.phase == Phase.CERTIFICATE_CHALLENGE && it.opcode == 13 && it.messageLength == 9 })
        assertFalse(diagnostics.lines().any { it.contains("secret!!") })
        val writes = diagnostics.events.filter { it.event == Event.CERTIFICATE_REQUEST_WRITE }
        assertEquals(listOf(Outcome.STARTED, Outcome.COMPLETED), writes.map { it.outcome })
        assertNotNull(writes.first().operation)
        assertEquals(writes.first().operation, writes.last().operation)
        assertTrue(writes.all { it.opcode == 0x0b && it.messageLength == null })
    }

    @Test fun firstCertificateWriteRecordsDisconnectAndPreservesFailure() = runBlocking {
        val diagnostics = DiagnosticFixtures { 125L }
        val transport = Transport(auth = 2, disconnectOnRequest = true, statusReceivedMs = 100L)
        var preloaded = false
        val failure = runCatching {
            G7PairingEngine(createSession = { check(preloaded); fixtureSession() },
                trace = diagnostics.root.journey().attempt(),
                certificateIdentity = { preloaded = true; transport.identity })
                .authenticate(transport, "0123", null, null, AuthenticationAttempt(90), FakeBondController(), {})
        }.exceptionOrNull() as ConnectionFailure
        assertEquals(FailureCategory.Disconnected, failure.category)
        val writes = diagnostics.events.filter { it.event == Event.CERTIFICATE_REQUEST_WRITE }
        assertEquals(listOf(Outcome.STARTED, Outcome.FAILED), writes.map { it.outcome })
        assertEquals(25L, writes.first().durationMs)
        assertNull(writes.last().durationMs)
        assertEquals(Reason.DISCONNECTED, writes.last().reason)
    }

    @Test fun opaqueCompletionNeedsRecognizedBondReadyWithinDeadline() = runBlocking {
        for (reply in listOf(byteArrayOf(6,1),null)) {
            val transport = Transport(finalReply=byteArrayOf(13)+ByteArray(8),bondReply=reply)
            val bond = FakeBondController()
            val failure = runCatching {
                G7PairingEngine(createSession=::fixtureSession,receiveTimeout=2.seconds)
                    .authenticate(transport,"0123",null,null,AuthenticationAttempt(89),bond,{})
            }.exceptionOrNull() as ConnectionFailure
            assertEquals(if(reply == null) FailureCategory.Timeout else FailureCategory.UnexpectedMessage,failure.category)
            if(reply != null) assertEquals(FailureEvidence.CertificateReady,failure.evidence)
            assertEquals(0,bond.requests)
        }
    }

    @Test fun malformedCompletionDoesNotRequestBond() = runBlocking {
        for (reply in listOf(byteArrayOf(13)+ByteArray(7),byteArrayOf(14)+ByteArray(8))) {
            val transport = Transport(finalReply=reply)
            val bond = FakeBondController()
            val failure = runCatching {
                G7PairingEngine(createSession=::fixtureSession)
                    .authenticate(transport,"0123",null,null,AuthenticationAttempt(90),bond,{})
            }.exceptionOrNull() as ConnectionFailure
            assertEquals(FailureEvidence.CertificateReady,failure.evidence)
            assertEquals(0,bond.requests)
            assertFalse(transport.writes.any { it.characteristic == G7GattUuids.Authentication && it.payload.contentEquals(byteArrayOf(6,25)) })
        }
    }

    @Test fun cryptoCanPrecedeMetadataOrArriveWithoutMetadata() = runBlocking {
        for (order in listOf(MetadataOrder.AfterFirstFragment,MetadataOrder.Absent)) {
            val transport = Transport(auth=2,metadataOrder=order)
            val result = G7PairingEngine(createSession=::fixtureSession).authenticate(transport,"0123",null,null,
                AuthenticationAttempt(86),FakeBondController(BondState.Bonded),{})
            try {
                assertEquals(2,transport.requests)
                assertTrue(transport.clientSignatureValid)
                assertEquals("certificate-bond",result.remoteAcceptance.policyBranch)
            } finally { result.close() }
        }
    }

    @Test fun metadataLengthMustMatchDerEvenWhenItArrivesAfterCrypto() = runBlocking {
        val transport = Transport(metadataOrder=MetadataOrder.AfterFirstFragment,lengthDelta=1)
        val bond = FakeBondController()
        val failure = runCatching { G7PairingEngine(createSession=::fixtureSession).authenticate(transport,"0123",null,null,
            AuthenticationAttempt(87),bond,{}) }.exceptionOrNull() as ConnectionFailure
        assertEquals(FailureCategory.InvalidMessage,failure.category)
        assertEquals(FailureEvidence.CertificateLength,failure.evidence)
        assertEquals(0,bond.requests)
    }

    @Test fun derLengthIsIncrementalBoundedAndCanonical() {
        assertNull(CertificateDerLength.read(byteArrayOf()))
        assertNull(CertificateDerLength.read(byteArrayOf(0x30)))
        assertNull(CertificateDerLength.read(byteArrayOf(0x30,0x82.toByte(),1)))
        assertEquals(258,CertificateDerLength.read(byteArrayOf(0x30,0x81.toByte(),0xff.toByte())))
        assertEquals(260,CertificateDerLength.read(byteArrayOf(0x30,0x82.toByte(),1,0)))
        for (header in listOf(
            byteArrayOf(0x31,1), byteArrayOf(0x30,0x80.toByte()), byteArrayOf(0x30,0x83.toByte()),
            byteArrayOf(0x30,0x81.toByte(),0x7f), byteArrayOf(0x30,0x82.toByte(),0,0xff.toByte()),
            byteArrayOf(0x30,0x82.toByte(),0x10,0))) {
            assertThrows(IllegalArgumentException::class.java) { CertificateDerLength.read(header) }
        }
    }

    @Test fun fullExchangeWaitsForRealBondAndValidatesClientSignature() = runBlocking {
        for (auth in 1..2) {
        val transport = Transport(auth = auth)
        val bond = FakeBondController()
        val result = async { G7PairingEngine(createSession = ::fixtureSession).authenticate(transport, "0123", null, null, AuthenticationAttempt(80), bond, {}) }
        bond.state.first { it == BondState.Bonding }
        assertEquals(2, transport.requests)
        assertTrue(transport.clientSignatureValid)
        assertEquals(1, bond.requests)
        assertFalse(result.isCompleted)
        bond.emitBond(BondState.Bonded)
        result.await().close()
        assertTrue(transport.writes.filter { it.characteristic == G7GattUuids.CryptoData }.all { it.payload.size <= 20 })
        }
    }

    @Test fun authTwoStillRequiresCertificatesWithExistingAndroidBond() = runBlocking {
        val transport = Transport(auth = 2)
        val result = G7PairingEngine(createSession = ::fixtureSession).authenticate(transport,"0123",null,null,
            AuthenticationAttempt(84),FakeBondController(BondState.Bonded),{})
        try {
            assertEquals(2,transport.requests)
            assertTrue(transport.clientSignatureValid)
            assertEquals("certificate-bond",result.remoteAcceptance.policyBranch)
            assertEquals(2,result.remoteAcceptance.authStatus)
        } finally { result.close() }
        val missing = FixtureRoundTransport(status = byteArrayOf(5,2,2))
        val failure = runCatching {
            G7PairingEngine(createSession=::fixtureSession,certificateIdentity=null).authenticate(missing,"0123",null,null,
                AuthenticationAttempt(85),FakeBondController(BondState.Bonded),{})
        }.exceptionOrNull() as ConnectionFailure
        assertEquals(FailureCategory.UnsupportedAuthenticationPath,failure.category)
        assertFalse(missing.writes.any { it.characteristic == G7GattUuids.Authentication && it.payload.firstOrNull() == 11.toByte() })
    }

    @Test fun malformedMetadataOrSignatureNeverRequestsBond() = runBlocking {
        for (transport in listOf(Transport(malformed = true), Transport(corrupt = true), Transport(corrupt = true,auth = 2))) {
            val bond = FakeBondController()
            val error = runCatching { G7PairingEngine(createSession = ::fixtureSession).authenticate(transport, "0123", null, null, AuthenticationAttempt(81), bond, {}) }.exceptionOrNull()
            assertTrue(error is ConnectionFailure)
            assertEquals(if (transport.malformed) FailureCategory.InvalidMessage else FailureCategory.InvalidProof, (error as ConnectionFailure).category)
            assertEquals(0, bond.requests)
        }
    }

    @Test fun timeoutAndCancellationDoNotBondAndRemoveCollector() = runBlocking {
        val transport = Transport(silent = true)
        val bond = FakeBondController()
        val error = runCatching { G7PairingEngine(receiveTimeout = 100.milliseconds, createSession = ::fixtureSession).authenticate(transport, "0123", null, null, AuthenticationAttempt(82), bond, {}) }.exceptionOrNull()
        assertEquals(FailureCategory.Timeout, (error as ConnectionFailure).category)
        assertEquals(0, bond.requests)
        val cancelledTransport = Transport(silent = true)
        val job = launch { G7PairingEngine(createSession = ::fixtureSession).authenticate(cancelledTransport, "0123", null, null, AuthenticationAttempt(83), bond, {}) }
        withTimeout(5_000) { while (cancelledTransport.requests < 1) yield() }
        job.cancelAndJoin()
        assertEquals(0, cancelledTransport.notifications.subscriptionCount.value)
        assertEquals(0, bond.requests)
    }
}
