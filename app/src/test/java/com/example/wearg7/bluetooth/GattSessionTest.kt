package com.example.wearg7.bluetooth
import com.example.wearg7.support.FakeGattPlatform
import com.example.wearg7.protocol.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class GattSessionTest {
    @Test fun firstCertificateRequestRetriesImmediateRejectionsWithSpacing() = runTest {
        val platform = FakeGattPlatform().apply { rejectWrites = 2 }
        val session = GattSession(platform)
        session.open {}
        val request = byteArrayOf(0x0b, 0, 1, 0, 0, 0)
        val job = launch { session.writeFirstCertificateRequest(request) }
        runCurrent()
        assertEquals(1, platform.writes)
        repeat(2) { index ->
            advanceTimeBy(19)
            runCurrent()
            assertEquals(index + 1, platform.writes)
            advanceTimeBy(1)
            runCurrent()
            assertEquals(index + 2, platform.writes)
        }
        job.join()
        assertTrue(platform.writtenValues.all { it.contentEquals(request) })
        assertEquals(0, platform.closes)
        session.close()
    }

    @Test fun firstCertificateRequestStopsRetryingAfterDisconnectOrExhaustion() = runTest {
        for (disconnect in listOf(true, false)) {
            val platform = FakeGattPlatform().apply { rejectWrites = 10 }
            val session = GattSession(platform)
            session.open {}
            val request = byteArrayOf(0x0b, 0, 1, 0, 0, 0)
            val result = async { runCatching { session.writeFirstCertificateRequest(request) } }
            runCurrent()
            if (disconnect) session.failed()
            advanceUntilIdle()
            val error = result.await().exceptionOrNull() as ConnectionFailure
            assertEquals(if (disconnect) FailureCategory.Disconnected else FailureCategory.Platform, error.category)
            assertEquals(if (disconnect) 1 else 4, platform.writes)
            assertEquals(1, platform.closes)
        }
    }

    @Test fun firstCertificateRequestIsNeverResentAfterAndroidAcceptsIt() = runTest {
        for (callbackFailure in listOf(true, false)) {
            val platform = FakeGattPlatform()
            val session = GattSession(platform)
            session.open {}
            platform.automatic = false
            val result = async {
                runCatching { session.writeFirstCertificateRequest(byteArrayOf(0x0b, 0, 1, 0, 0, 0)) }
            }
            runCurrent()
            if (callbackFailure) {
                session.completed("write", G7GattUuids.Authentication, null, false)
            }
            advanceUntilIdle()
            val error = result.await().exceptionOrNull() as ConnectionFailure
            assertEquals(if (callbackFailure) FailureCategory.Platform else FailureCategory.Timeout, error.category)
            assertEquals(1, platform.writes)
        }
    }

    @Test fun ordinaryWriteDoesNotUseCertificateRetry() = runTest {
        val platform = FakeGattPlatform().apply { rejectWrites = 1 }
        val session = GattSession(platform)
        session.open {}
        val result = runCatching { session.write(G7GattUuids.Authentication, byteArrayOf(0x0b, 1, 1, 0, 0, 0)) }
        assertEquals(FailureCategory.Platform, (result.exceptionOrNull() as ConnectionFailure).category)
        assertEquals(1, platform.writes)
    }

    @Test fun notificationWithoutSubscriberFailsExplicitlyAndClosesOnce() = runTest {
        val platform = FakeGattPlatform()
        val session = GattSession(platform)
        session.open {}
        session.notification(G7GattUuids.CryptoData, byteArrayOf(1))
        assertEquals(FailureCategory.ReceiveOverflow, session.disconnected.await().category)
        session.close()
        session.notification(G7GattUuids.CryptoData, byteArrayOf(2))
        assertEquals(1, platform.closes)
        assertEquals(1, platform.disconnects)
    }

    @Test fun slowSubscriberGetsACopyAndOverflowClosesSessionRatherThanDroppingSilently() = runTest {
        val platform = FakeGattPlatform()
        val session = GattSession(platform)
        session.open {}
        var received: ByteArray? = null
        val collector = launch(start = CoroutineStart.UNDISPATCHED) {
            session.notifications.collect { received = it.payload; awaitCancellation() }
        }
        val bytes = byteArrayOf(7)
        session.notification(G7GattUuids.CryptoData, bytes)
        bytes[0] = 9
        runCurrent()
        assertArrayEquals(byteArrayOf(7), received)
        repeat(33) { session.notification(G7GattUuids.CryptoData, byteArrayOf(1)) }
        assertEquals(FailureCategory.ReceiveOverflow, session.disconnected.await().category)
        assertEquals(1, platform.closes)
        assertEquals(0, session.pendingCount)
        collector.cancelAndJoin()
    }

    @Test fun discoveryTimeoutAndIncompatibleServicesClose() = runTest {
        for(incompatible in listOf(false,true)) {
            val p=FakeGattPlatform().apply {automatic=false}; val s=GattSession(p)
            val result=async {runCatching {s.open {}}.exceptionOrNull()}
            runCurrent(); s.connected(); runCurrent()
            if(incompatible) s.discovered(false) else advanceTimeBy(10_000)
            runCurrent()
            assertEquals(if(incompatible) FailureCategory.Incompatible else FailureCategory.Timeout,(result.await() as ConnectionFailure).category)
            assertEquals(1,p.closes)
        }
    }
    @Test fun writeTimeoutAndImmediateRejectionClose() = runTest {
        val p=FakeGattPlatform(); val s=GattSession(p); s.open {}; p.automatic=false
        val result=async {runCatching {s.write(G7GattUuids.Authentication,byteArrayOf())}.exceptionOrNull()}
        runCurrent(); advanceTimeBy(5_000); runCurrent()
        assertEquals(FailureCategory.Timeout,(result.await() as ConnectionFailure).category)
        assertEquals(1,p.closes)
        val rejected=FakeGattPlatform().apply {automatic=false; accepted=false}
        runCatching {GattSession(rejected).open {}}
        assertEquals(1,rejected.closes)
    }
    @Test fun connectionAndPreparationCloseOnce() = runTest {
        val p = FakeGattPlatform(); val s = GattSession(p)
        val stages = mutableListOf<ConnectionStage>()
        s.open(stages::add); s.prepareAuthentication(); s.write(G7GattUuids.Authentication, byteArrayOf(1))
        s.close(); s.close()
        assertEquals(listOf(ConnectionStage.Connecting, ConnectionStage.Services), stages)
        assertEquals(1,p.closes); assertEquals(0,s.pendingCount)
    }
    @Test fun timeoutClosesAndIgnoresLateCallback() = runTest {
        val p = FakeGattPlatform().apply { automatic=false }; val s=GattSession(p)
        val result = async { runCatching { s.open {} }.exceptionOrNull() }
        runCurrent(); advanceTimeBy(15_000); runCurrent()
        assertEquals(FailureCategory.Timeout,(result.await() as ConnectionFailure).category)
        s.connected(); assertEquals(1,p.closes); assertEquals(0,s.pendingCount)
    }
    @Test fun disconnectFailsPendingWriteWithoutWaiting() = runTest {
        val p=FakeGattPlatform(); val s=GattSession(p); s.open {}; p.automatic=false
        val result=async { runCatching { s.write(G7GattUuids.Authentication, byteArrayOf()) }.exceptionOrNull() }
        runCurrent(); s.failed(); runCurrent()
        assertEquals(FailureCategory.Disconnected,(result.await() as ConnectionFailure).category)
        assertEquals(1,p.closes)
    }
    @Test fun cancellationClosesDespiteDisconnectFailure() = runTest {
        val p=FakeGattPlatform().apply { automatic=false; throwDisconnect=true }; val s=GattSession(p)
        val job=launch { s.open {} }; runCurrent(); job.cancelAndJoin()
        assertEquals(1,p.closes); assertEquals(0,s.pendingCount)
    }
}

