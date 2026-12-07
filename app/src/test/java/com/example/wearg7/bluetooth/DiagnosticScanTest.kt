package com.example.wearg7.bluetooth
import com.example.wearg7.logging.*
import com.example.wearg7.support.DiagnosticFixtures
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import java.util.concurrent.CountDownLatch
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiagnosticScanTest {
    @Test fun ninetySecondsDeduplicationAndBoundedMemory()=runTest {
        val f=DiagnosticFixtures { testScheduler.currentTime }
        val scan=ScanDiagnostics(f.root.journey().attempt());scan.start()
        repeat(1000){scan.candidate("synthetic-${it%50}")}
        val job=launch {scan.heartbeat()};runCurrent()
        advanceTimeBy(90_000);runCurrent()
        assertEquals(listOf(30_000L,60_000L,90_000L),f.events.filter{it.event==Event.SCAN_ACTIVE}.map{it.elapsedMs})
        assertEquals(32,f.events.count{it.event==Event.SCAN_CANDIDATE})
        scan.close();scan.active();scan.close();job.cancelAndJoin()
        assertEquals(1,f.events.count{it.event==Event.SCAN_STOP})
        assertEquals(Event.SCAN_STOP,f.events.last().event)
        assertFalse(f.lines().any{it.contains("synthetic-")})
    }
    @Test fun preparedActivityCannotOvertakeClose() {
        val f=DiagnosticFixtures();val scan=ScanDiagnostics(f.root.journey().attempt())
        val prepared=CountDownLatch(1);val resume=CountDownLatch(1)
        val worker=Thread {prepared.countDown();resume.await();scan.active()}
        worker.start();prepared.await();scan.close();resume.countDown();worker.join(2000)
        assertFalse(worker.isAlive)
        assertFalse(f.events.any{it.event==Event.SCAN_ACTIVE})
    }
}
