package com.example.wearg7.protocol

import com.example.wearg7.logging.*
import com.example.wearg7.support.*
import com.example.wearg7.bluetooth.BondState
import org.junit.Assert.*
import org.junit.Test

class LocalVerificationDiagnosticTest {
    @Test fun wrongKeyOrTokenAreLocalEvidenceAndNeverRemoteAcceptance() {
        val key=ByteArray(16){it.toByte()}; val token=ByteArray(8){(it+16).toByte()}
        val hash=byteArrayOf(0xda.toByte(),0x7f,0x3d,0xf3.toByte(),0x89.toByte(),0x3d,0xa7.toByte(),0xc0.toByte())
        for ((k,t) in listOf(ByteArray(16) to token,key to ByteArray(8))) {
            val error=assertThrows(ConnectionFailure::class.java){RemoteKeyProof.verify(1,k,t,hash){0}}
            assertEquals(FailureCategory.RemoteRejected,error.category)
            assertEquals("TokenHashMismatch",error.evidence?.name)
            assertEquals("LOCAL_TOKEN_HASH_MISMATCH",error.diagnosticReason().name)
            assertTrue(error.userMessage.contains("comprobación local"))
        }
        val explicit=ConnectionFailure(ConnectionStage.Confirming,FailureCategory.RemoteRejected)
        assertEquals(Reason.REMOTE_REJECTED,explicit.diagnosticReason())
    }
    @Test fun requestAndResponseAreCorrelatedWithoutTokenOrHashPayload()=kotlinx.coroutines.runBlocking {
        val f=DiagnosticFixtures();val transport=FixtureRoundTransport(invalidHash=true)
        val failure=runCatching{G7PairingEngine(createSession=::fixtureSession,trace=f.root.journey().attempt())
            .authenticate(transport,"0123",null,null,AuthenticationAttempt(901),FakeBondController(BondState.Bonded),{})}.exceptionOrNull() as ConnectionFailure
        assertEquals("TokenHashMismatch",failure.evidence?.name)
        val exchange=f.events.filter{it.event.name in listOf("AUTH_REQUEST_STARTED","AUTH_REQUEST_COMPLETED","AUTH_CHALLENGE_RECEIVED","AUTH_TOKEN_CHECK")}
        assertEquals(listOf("AUTH_REQUEST_STARTED","AUTH_REQUEST_COMPLETED","AUTH_CHALLENGE_RECEIVED","AUTH_TOKEN_CHECK"),exchange.map{it.event.name})
        assertEquals(1,exchange.map{it.attempt}.distinct().size)
        assertEquals(Outcome.FAILED,exchange.last().outcome)
        assertFalse(transport.writes.any{it.payload.firstOrNull()==4.toByte()})
        assertFalse(f.events.any{it.phase==Phase.REMOTE_ACCEPTED})
        assertFalse(f.events.joinToString{it.line()}.contains("0123"))
        assertTrue(exchange.all{it.channel==DiagnosticChannel.AUTHENTICATION})
    }
    @Test fun terminalJourneyPreservesLocalEvidence()=kotlinx.coroutines.test.runTest {
        val f=DiagnosticFixtures()
        val scanner=object:TestCandidateScanner(){override suspend fun findSensor()=com.example.wearg7.bluetooth.ScanOutcome.Unique(com.example.wearg7.bluetooth.SensorCandidate("synthetic",Any()))}
        val session=GlucoseSession({testScheduler.currentTime})
        val connector=object:com.example.wearg7.bluetooth.GattConnector{
            override suspend fun connect(candidate:com.example.wearg7.bluetooth.SensorCandidate,progress:(ConnectionStage)->Unit)=session
        }
        val machine=G7StateMachine(scanner,connector,com.example.wearg7.storage.CredentialWriter{error("no guardar")},
            now={testScheduler.currentTime},pair={_,_,_,_->
                RemoteKeyProof.verify(1,ByteArray(16),ByteArray(8),ByteArray(8)){0}
                error("No debe aceptar")
            },automaticRecovery=false,diagnostics=f.root)
        machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))
        val error=machine.state.value as G7ConnectionState.Error
        assertEquals(FailureEvidence.TokenHashMismatch,error.evidence)
        assertEquals(Reason.LOCAL_TOKEN_HASH_MISMATCH,f.events.single{it.event==Event.JOURNEY_END}.reason)
        assertEquals(1,session.closes)
    }
}