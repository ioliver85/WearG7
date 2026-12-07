package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.*
import com.example.wearg7.logging.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class RoundControlTest {
    @Test fun unknownShortControlIsDeferredOnlyOncePerActiveRound() {
        val policy=RoundControlPolicy()
        val first=policy.classify(byteArrayOf(-16,0x66,0x55),ConnectionStage.Round1)
        assertTrue(first.deferred);assertNull(first.failure);assertEquals(240,first.opcode)
        assertEquals(FailureCategory.UnsupportedRemoteStatus,policy.classify(byteArrayOf(0x71,0,0),ConnectionStage.Round1).failure)
        assertTrue(policy.classify(byteArrayOf(0x71,0,0),ConnectionStage.Round2).deferred)
        assertFalse(RoundControlPolicy().classify(byteArrayOf(0x71,0,0),ConnectionStage.Authentication).deferred)
        val long=RoundControlPolicy().classify(byteArrayOf(0x71,1,2,3),ConnectionStage.Round1)
        assertFalse(long.deferred);assertNull(long.opcode)
        assertFalse(RoundControlPolicy().classify(byteArrayOf(5,1,1),ConnectionStage.Round1).deferred)
        assertFalse(RoundControlPolicy().classify(byteArrayOf(11,0,0),ConnectionStage.Round1).deferred)
    }
    @Test fun deferredControlIsPendingAndNeverQueuedAsCryptography()=runTest {
        val f=DiagnosticFixtures();val messages=MutableSharedFlow<G7Notification>()
        val inbox=AuthenticationInbox(messages,this,f.root.journey().attempt())
        try {
            inbox.beginReceive(ConnectionStage.Round1,G7GattUuids.CryptoData)
            messages.emit(G7Notification(G7GattUuids.Authentication,byteArrayOf(-16,0x66,0x55)))
            messages.emit(G7Notification(G7GattUuids.CryptoData,byteArrayOf(7)))
            assertArrayEquals(byteArrayOf(7),inbox.receive(G7GattUuids.CryptoData).payload)
            inbox.ensureRoundBoundary(ConnectionStage.Round1)
            val event=f.events.single{it.event==Event.AUTH_CONTROL}
            assertEquals(Outcome.PENDING,event.outcome);assertEquals(240,event.opcode)
            assertEquals(ControlType.UNKNOWN,event.controlType)
            assertNull(event.status)
            assertFalse(event.line().contains("payload="))
        }finally{inbox.close()}
    }
    @Test fun deferredUnknownDoesNotCompleteOrRenewCryptoWait()=runTest {
        val messages=MutableSharedFlow<G7Notification>();val inbox=AuthenticationInbox(messages,this)
        try {
            inbox.beginReceive(ConnectionStage.Round1,G7GattUuids.CryptoData)
            messages.emit(G7Notification(G7GattUuids.Authentication,byteArrayOf(0x71,0,0)))
            assertNull(withTimeoutOrNull(50){inbox.receive(G7GattUuids.CryptoData)})
            assertEquals(50L,testScheduler.currentTime)
        }finally{inbox.close()}
    }
    @Test fun realEngineStillRequiresValidProofAfterUnknownControl()=runBlocking {
        for(corrupt in listOf(false,true)) {
            val f=DiagnosticFixtures();val fixture=FixtureRoundTransport(corruptRound=if(corrupt)1 else 0)
            val transport=object:G7Transport,ConfigurableG7Transport {
                override val notifications=fixture.notifications
                override val payloadSize=20
                override suspend fun write(characteristic:UUID,data:ByteArray) {
                    if(characteristic==G7GattUuids.Authentication&&data.size==2&&data[0]==10.toByte())
                        notifications.emit(G7Notification(G7GattUuids.Authentication,byteArrayOf(0x71,0x66,0x55)))
                    fixture.write(characteristic,data)
                }
                override suspend fun writeWithCompletion(characteristic:UUID,data:ByteArray,completed:(Long)->Unit)=fixture.writeWithCompletion(characteristic,data,completed)
            }
            val outcome=runCatching{G7PairingEngine(createSession=::fixtureSession,trace=f.root.journey().attempt()).authenticate(
                transport,"0123",null,null,AuthenticationAttempt(1),FakeBondController(BondState.Bonded),{})}
            if(corrupt) {
                assertEquals(FailureCategory.InvalidProof,(outcome.exceptionOrNull() as ConnectionFailure).category)
                assertFalse(f.events.any{it.phase==Phase.REMOTE_ACCEPTED})
            }else{
                outcome.getOrThrow().close()
                assertEquals(3,f.events.count{it.event==Event.AUTH_CONTROL&&it.outcome==Outcome.PENDING&&it.controlType==ControlType.UNKNOWN})
            }
        }
    }
    private fun info(index:Int=0,state:Int=0,size:Int=160)=byteArrayOf(11,state.toByte(),index.toByte(),size.toByte(),(size ushr 8).toByte(),(size ushr 16).toByte(),(size ushr 24).toByte())
    @Test fun policyIsStrictAndBoundedPerRound() {
        val policy=RoundControlPolicy()
        assertNull(policy.classify(info(),ConnectionStage.Round1).failure)
        assertEquals(FailureCategory.UnexpectedMessage,policy.classify(info(),ConnectionStage.Round1).failure)
        assertNull(policy.classify(info(1),ConnectionStage.Round2).failure)
        assertNull(policy.classify(info(2),ConnectionStage.Round3).failure)
        assertEquals(FailureCategory.UnexpectedMessage,RoundControlPolicy().classify(info(1),ConnectionStage.Round1).failure)
        assertEquals(FailureCategory.RemoteRejected,RoundControlPolicy().classify(info(state=1),ConnectionStage.Round1).failure)
        assertEquals(FailureCategory.InvalidMessage,RoundControlPolicy().classify(info(size=161),ConnectionStage.Round1).failure)
        assertEquals(FailureCategory.InvalidMessage,RoundControlPolicy().classify(info(size=0x10000+160),ConnectionStage.Round1).failure)
        assertEquals(FailureCategory.InvalidMessage,RoundControlPolicy().classify(byteArrayOf(11),ConnectionStage.Round1).failure)
        assertEquals(FailureCategory.UnsupportedRemoteStatus,RoundControlPolicy().classify(byteArrayOf(88),ConnectionStage.Round1).failure)
        assertEquals(FailureCategory.UnexpectedMessage,RoundControlPolicy().classify(byteArrayOf(5,1,1),ConnectionStage.Round1).failure)
    }
    @Test fun controlDoesNotEnterCryptoQueueOrAdvanceTheRound()=runTest {
        val f=DiagnosticFixtures();val messages=MutableSharedFlow<G7Notification>()
        val inbox=AuthenticationInbox(messages,this,f.root.journey().attempt())
        try {
            inbox.beginReceive(ConnectionStage.Round1,G7GattUuids.CryptoData)
            messages.emit(G7Notification(G7GattUuids.CryptoData,byteArrayOf(7)))
            messages.emit(G7Notification(G7GattUuids.Authentication,info()))
            messages.emit(G7Notification(G7GattUuids.CryptoData,byteArrayOf(8)))
            assertArrayEquals(byteArrayOf(7),inbox.receive(G7GattUuids.CryptoData).payload)
            assertArrayEquals(byteArrayOf(8),inbox.receive(G7GattUuids.CryptoData).payload)
            inbox.ensureRoundBoundary(ConnectionStage.Round1)
            assertEquals(ControlType.ROUND_INFO,f.events.single{it.event==Event.AUTH_CONTROL}.controlType)
        }finally{inbox.close()}
    }
    @Test fun metadataOutsideWindowStillFailsClosed()=runTest {
        val messages=MutableSharedFlow<G7Notification>();val inbox=AuthenticationInbox(messages,this)
        try {
            messages.emit(G7Notification(G7GattUuids.Authentication,info()))
            val e=runCatching{inbox.beginReceive(ConnectionStage.Round1,G7GattUuids.CryptoData)}.exceptionOrNull() as ConnectionFailure
            assertEquals(FailureEvidence.OutsideReceiveWindow,e.evidence)
        }finally{inbox.close()}
    }
    @Test fun oneControlWithoutCryptoDoesNotCompleteReceive()=runTest {
        val messages=MutableSharedFlow<G7Notification>();val inbox=AuthenticationInbox(messages,this)
        try {
            inbox.beginReceive(ConnectionStage.Round1,G7GattUuids.CryptoData)
            messages.emit(G7Notification(G7GattUuids.Authentication,info()))
            val result=withTimeoutOrNull(50){inbox.receive(G7GattUuids.CryptoData)}
            assertNull(result)
            assertEquals(50L,testScheduler.currentTime)
        }finally{inbox.close()}
    }
    @Test fun realEngineCanReceiveControlBeforeEachCryptographicRound()=runBlocking {
        val f=DiagnosticFixtures();val fixture=FixtureRoundTransport()
        val transport=object:G7Transport,ConfigurableG7Transport {
            override val notifications=fixture.notifications
            override val payloadSize=20
            override suspend fun write(characteristic:UUID,data:ByteArray) {
                if(characteristic==G7GattUuids.Authentication && data.size==2 && data[0]==10.toByte())
                    notifications.emit(G7Notification(G7GattUuids.Authentication,info(data[1].toInt())))
                fixture.write(characteristic,data)
            }
            override suspend fun writeWithCompletion(characteristic:UUID,data:ByteArray,completed:(Long)->Unit)=fixture.writeWithCompletion(characteristic,data,completed)
        }
        val result=G7PairingEngine(createSession=::fixtureSession,trace=f.root.journey().attempt()).authenticate(
            transport,"0123",null,null,AuthenticationAttempt(1),FakeBondController(BondState.Bonded),{})
        result.close()
        assertEquals(3,f.events.count{it.event==Event.AUTH_CONTROL&&it.outcome==Outcome.COMPLETED})
        assertTrue(f.events.any{it.phase==Phase.REMOTE_ACCEPTED&&it.outcome==Outcome.COMPLETED})
        assertFalse(f.lines().any{it.contains("0123")})
    }
}
