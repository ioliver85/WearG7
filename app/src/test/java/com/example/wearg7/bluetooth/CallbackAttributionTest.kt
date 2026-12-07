package com.example.wearg7.bluetooth
import com.example.wearg7.logging.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class CallbackAttributionTest {
    @Test fun secondLegitimateWriteIsObservedAsProcessedNotDiscarded()=runTest {
        val f=DiagnosticFixtures();val p=FakeGattPlatform();val s=GattSession(p,diagnostic=f.root.journey().attempt())
        try {
            s.open{};s.write(G7GattUuids.Authentication,byteArrayOf(10,0));s.write(G7GattUuids.Authentication,byteArrayOf(10,1))
            val repeated=f.events.single{it.reason==Reason.AMBIGUOUS_ORIGIN}
            assertEquals("CALLBACK_OBSERVED",repeated.event.name);assertEquals(Outcome.COMPLETED,repeated.outcome)
            assertEquals(2,p.writes);assertFalse(f.events.any{it.event==Event.CALLBACK_DISCARDED})
            s.completed("write",G7GattUuids.Authentication,null,true)
            assertTrue(f.events.any{it.event==Event.CALLBACK_DISCARDED && it.reason==Reason.LATE_CALLBACK})
        }finally{s.close()}
    }
    @Test fun wrongChannelCallbackDoesNotCompletePendingWrite()=runTest {
        val f=DiagnosticFixtures();val p=FakeGattPlatform();val s=GattSession(p,diagnostic=f.root.journey().attempt())
        try {
            s.open{};p.automatic=false
            val writing=launch{s.write(G7GattUuids.Authentication,byteArrayOf(2))};runCurrent()
            s.completed("write",G7GattUuids.CryptoData,null,true);runCurrent();assertTrue(writing.isActive)
            assertTrue(f.events.any{it.event==Event.CALLBACK_DISCARDED && it.reason==Reason.UNEXPECTED_MESSAGE})
            s.completed("write",G7GattUuids.Authentication,null,true);writing.join()
        }finally{s.close()}
    }
}
