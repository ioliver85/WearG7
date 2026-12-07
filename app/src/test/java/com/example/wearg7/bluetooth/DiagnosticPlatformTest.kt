package com.example.wearg7.bluetooth
import com.example.wearg7.logging.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiagnosticPlatformTest {
    @Test fun firstCallbackAfterCloseIsRecordedWithoutAnOperation()=runTest {
        val f=DiagnosticFixtures();val p=FakeGattPlatform()
        val s=GattSession(p,diagnostic=f.root.journey().attempt());s.open{}
        val late=p.captureCallback{it.completed("write",G7GattUuids.Authentication,null,true)}
        s.close();repeat(100){late()}
        val discarded=f.events.filter{it.reason==Reason.LATE_CALLBACK}
        assertEquals(1,discarded.size);assertNull(discarded.single().operation)
        assertEquals(1,p.closes)
    }
    @Test fun rejectedStartIsDistinctFromCallbackFailure()=runTest {
        val f=DiagnosticFixtures();val p=FakeGattPlatform().also{it.automatic=false;it.accepted=false}
        val s=GattSession(p,diagnostic=f.root.journey().attempt())
        assertTrue(runCatching{s.open{}}.isFailure)
        assertTrue(f.events.any{it.event==Event.PLATFORM_RESULT&&it.outcome==Outcome.REJECTED})
        assertEquals(1,p.closes)
    }
    @Test fun repeatedCallbackHasNoInventedOperationAndCloseIsIdempotent()=runTest {
        val f=DiagnosticFixtures();val p=FakeGattPlatform();val t=f.root.journey().attempt()
        val s=GattSession(p,diagnostic=t);s.open{}
        s.diagnosticOperation(t.operation());s.write(G7GattUuids.Authentication,byteArrayOf(1))
        s.diagnosticOperation(t.operation());s.write(G7GattUuids.Authentication,byteArrayOf(2))
        repeat(100){s.completed("write",G7GattUuids.Authentication,null,true)}
        val ambiguous=f.events.filter{it.reason==Reason.AMBIGUOUS_ORIGIN}
        assertEquals(1,ambiguous.size);assertNull(ambiguous.single().operation)
        s.close();s.close();assertEquals(1,p.closes)
    }
    @Test fun timeoutAndCloseFailureHaveDistinctEvidence()=runTest {
        val f=DiagnosticFixtures();val p=FakeGattPlatform();val s=GattSession(p,diagnostic=f.root.journey().attempt())
        s.open{};p.automatic=false;p.throwDisconnect=true
        val job=async{runCatching{s.prepareAuthentication()}}
        advanceUntilIdle();assertTrue(job.await().isFailure)
        assertTrue(f.events.any{it.event==Event.OPERATION_END&&it.outcome==Outcome.TIMEOUT})
        assertTrue(f.events.any{it.event==Event.RESOURCE_CLOSE&&it.outcome==Outcome.FAILED})
        assertEquals(1,p.closes)
    }
}
