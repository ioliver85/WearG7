package com.example.wearg7.bluetooth
import com.example.wearg7.support.FakeGattPlatform
import com.example.wearg7.protocol.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlinx.coroutines.flow.collect
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
@OptIn(ExperimentalCoroutinesApi::class)
class GattSessionRaceTest {
    @Test fun callbackBoundaryIsRecordedBeforeResumptionEvenWhenCollectorIsDelayed() = runTest {
        val platform = FakeGattPlatform()
        val session = GattSession(platform)
        session.open {}; platform.automatic=false
        val received = mutableListOf<G7Notification>()
        val reader = launch(start=CoroutineStart.UNDISPATCHED) { session.notifications.collect { received += it } }
        var boundary = -1L
        var returned = false
        val writing = launch {
            session.writeWithCompletion(G7GattUuids.Authentication,byteArrayOf(4)) { boundary=it; assertFalse(returned) }
            returned=true
        }
        runCurrent()
        session.notification(G7GattUuids.Authentication,byteArrayOf(5,1,1))
        session.completed("write",G7GattUuids.Authentication,null,true)
        session.notification(G7GattUuids.Authentication,byteArrayOf(5,1,1))
        assertTrue(boundary>0)
        assertFalse(returned)
        runCurrent(); writing.join()
        assertEquals(2,received.size)
        assertTrue(received[0].sequence < boundary)
        assertTrue(received[1].sequence > boundary)
        reader.cancelAndJoin(); session.close()
        assertEquals(1,platform.closes)
    }
    @Test fun cancelledAcquisitionClosesLateHandleExactlyOnce() {
        var released=0
        val owner=GattHandleOwner<Any> {released++}
        val handle=Any()
        owner.close()
        assertFalse(owner.bind(handle)); assertFalse(owner.bind(handle))
        assertEquals(1,released); assertNull(owner.get())
    }
    @Test fun callbackBeforeConnectReturnsTransfersSameHandle() {
        var released=0
        val owner=GattHandleOwner<Any> {released++}
        val handle=Any()
        assertTrue(owner.bind(handle)); assertTrue(owner.bind(handle))
        owner.close(); owner.close(); assertFalse(owner.bind(handle))
        assertEquals(1,released)
    }
    @Test fun duplicateAndWrongTargetDoNotCompleteAnotherOperation() = runTest {
        val p=FakeGattPlatform(); val s=GattSession(p); s.open {}; p.automatic=false
        val job=async { s.write(G7GattUuids.Authentication,byteArrayOf()) }
        runCurrent(); s.completed("write",G7GattUuids.CryptoData,null,true)
        assertFalse(job.isCompleted)
        s.completed("write",G7GattUuids.Authentication,null,true)
        s.completed("write",G7GattUuids.Authentication,null,true)
        job.await(); s.close(); assertEquals(1,p.closes)
    }
    @Test fun timeoutDuringDescriptorClosesWholeSession() = runTest {
        val p=FakeGattPlatform(); val s=GattSession(p); s.open {}; p.automatic=false
        val job=async { runCatching { s.prepareAuthentication() }.exceptionOrNull() }
        runCurrent(); advanceTimeBy(5_000); runCurrent()
        assertEquals(FailureCategory.Timeout,(job.await() as ConnectionFailure).category)
        assertEquals(1,p.closes); assertEquals(0,s.pendingCount)
    }
    @Test fun cancellationWaitsForReleaseStartedByPlatformCallback() = runTest {
        val closeStarted = CountDownLatch(1)
        val finishClose = CountDownLatch(1)
        val base = FakeGattPlatform()
        val platform = object : GattPlatform by base {
            override fun close() {
                closeStarted.countDown()
                finishClose.await(5, TimeUnit.SECONDS)
                base.close()
            }
        }
        val session = GattSession(platform)
        session.open {}
        val failure = base.captureCallback { it.failed() }
        val callback = Thread { failure() }
        callback.start()
        val closing = async { session.closeAndAwait() }
        try {
            assertTrue(closeStarted.await(5, TimeUnit.SECONDS))
            runCurrent()
            assertFalse(closing.isCompleted)
        } finally {
            finishClose.countDown()
            callback.join(5_000)
        }
        closing.await()
        assertEquals(1, base.closes)
    }

    @Test fun simultaneousCloseAndCallbackHaveOneTerminalTransition() = runTest {
        repeat(20) {
            val p=FakeGattPlatform(); val s=GattSession(p); s.open {}; p.automatic=false
            val job=async { runCatching { s.write(G7GattUuids.Authentication,byteArrayOf()) } }
            runCurrent()
            val threads=listOf(Thread { s.close() },Thread { s.completed("write",G7GattUuids.Authentication,null,true) },Thread { s.failed() })
            threads.forEach {it.start()}; threads.forEach {it.join()}
            job.await(); assertEquals(1,p.closes); assertEquals(0,s.pendingCount)
        }
    }
}

