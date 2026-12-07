package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.G7GattUuids
import com.example.wearg7.logging.*
import com.example.wearg7.support.DiagnosticFixtures
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class AuthenticationFailureDiagnosticTest {
    @Test fun unsupportedAcceptanceReportsHeaderAndOnlyFramedStatusFields() = kotlinx.coroutines.runBlocking {
        for (payload in listOf(byteArrayOf(5, -1, 7), byteArrayOf(12, 0, 2), byteArrayOf(6, 1))) {
            val fixture = DiagnosticFixtures()
            val error = runCatching {
                G7PairingEngine(createSession=::fixtureSession,trace=fixture.root.journey().attempt())
                    .authenticate(FixtureRoundTransport(status=payload),"0123",null,null,AuthenticationAttempt(901),
                        com.example.wearg7.support.FakeBondController(com.example.wearg7.bluetooth.BondState.None),{})
            }.exceptionOrNull() as ConnectionFailure
            assertEquals(FailureCategory.UnsupportedRemoteStatus,error.category)
            val event = fixture.events.single { it.event == Event.AUTH_CONTROL && it.phase == Phase.CONFIRMING }
            assertEquals(payload[0].toInt().and(255),event.opcode)
            assertEquals(payload.size,event.messageLength)
            assertEquals(DiagnosticChannel.AUTHENTICATION,event.expectedChannel)
            assertEquals(DiagnosticChannel.AUTHENTICATION,event.receivedChannel)
            assertEquals(if(payload[0]==5.toByte()) 255 else null,event.authStatus)
            assertEquals(if(payload[0]==5.toByte()) 7 else null,event.bondStatus)
            assertEquals(Outcome.PENDING,event.outcome)
            assertTrue(fixture.events.any { it.event == Event.AUTH_FAILURE && it.reason == Reason.UNSUPPORTED_REMOTE_STATUS })
            assertFalse(fixture.events.any { it.phase == Phase.CERTIFICATES })
        }
    }
    @Test fun wrongAndUnknownChannelsAreReportedWithoutUuidOrPayload()=runTest {
        for(received in listOf(G7GattUuids.Authentication,UUID.fromString("00000000-0000-0000-0000-000000000001"))) {
            val f=DiagnosticFixtures();val messages=MutableSharedFlow<G7Notification>()
            val inbox=AuthenticationInbox(messages,this)
            try {
                inbox.beginReceive(ConnectionStage.Round1,G7GattUuids.CryptoData)
                messages.emit(G7Notification(received,"synthetic-private-payload".toByteArray()))
                val failure=runCatching{inbox.receive(G7GattUuids.CryptoData)}.exceptionOrNull() as ConnectionFailure
                val trace=f.root.journey().attempt()
                inbox.reportFailure(failure,trace);inbox.reportFailure(failure,trace)
                val event=f.events.single()
                assertEquals(FailureEvidence.WrongChannel,event.evidence)
                assertEquals(DiagnosticChannel.CRYPTO_DATA,event.expectedChannel)
                assertEquals(if(received==G7GattUuids.Authentication) DiagnosticChannel.AUTHENTICATION else DiagnosticChannel.UNKNOWN,event.receivedChannel)
                assertFalse(event.line().contains(received.toString()))
                assertFalse(event.line().contains("synthetic-private-payload"))
            } finally {inbox.close()}
        }
    }
    @Test fun closedWindowAndOverflowAndExcessRemainDistinct()=runTest {
        for(evidence in listOf(FailureEvidence.OutsideReceiveWindow,FailureEvidence.ReceiveQueueFull,FailureEvidence.ExcessRoundData)) {
            val f=DiagnosticFixtures();val messages=MutableSharedFlow<G7Notification>()
            val inbox=AuthenticationInbox(messages,this)
            try {
                inbox.beginReceive(ConnectionStage.Round1,G7GattUuids.CryptoData)
                if(evidence==FailureEvidence.OutsideReceiveWindow) inbox.ensureRoundBoundary(ConnectionStage.Round1)
                repeat(if(evidence==FailureEvidence.ReceiveQueueFull)33 else 1){messages.emit(G7Notification(G7GattUuids.CryptoData,byteArrayOf(7)))}
                val failure=runCatching {
                    if(evidence==FailureEvidence.ExcessRoundData) inbox.ensureRoundBoundary(ConnectionStage.Round1)
                    else inbox.receive(G7GattUuids.CryptoData)
                }.exceptionOrNull() as ConnectionFailure
                inbox.reportFailure(failure,f.root.journey().attempt())
                val event=f.events.single()
                assertEquals(evidence,event.evidence)
                assertEquals(if(evidence==FailureEvidence.OutsideReceiveWindow) DiagnosticChannel.NONE else DiagnosticChannel.CRYPTO_DATA,event.expectedChannel)
                assertEquals(DiagnosticChannel.CRYPTO_DATA,event.receivedChannel)
                assertTrue(event.line().contains("evidence=$evidence"))
            } finally{inbox.close()}
        }
    }
    @Test fun evidenceWithoutObservedChannelsDoesNotInventThem()=runTest {
        val f=DiagnosticFixtures();val inbox=AuthenticationInbox(MutableSharedFlow(),this)
        try {
            inbox.reportFailure(ConnectionFailure(ConnectionStage.Round1,FailureCategory.UnexpectedMessage,evidence=FailureEvidence.RepeatedRound),f.root.journey().attempt())
            val event=f.events.single()
            assertEquals(FailureEvidence.RepeatedRound,event.evidence)
            assertNull(event.expectedChannel);assertNull(event.receivedChannel)
        }finally{inbox.close()}
    }
}
