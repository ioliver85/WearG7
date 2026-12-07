package com.example.wearg7.protocol

import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class CryptoWorkerFlowTest {
    @Test fun cancellingEveryLaterCalculationClosesInboxAndRejectsBusyRetries() = runBlocking {
        for (index in 2..6) {
            val held = HeldCalculation(index)
            exerciseHeldCalculation(SessionPreparation(held::beforeCompute), held)
        }
    }

    @Test fun tenCancelledCyclesReuseOneWorkerWithoutAccumulation() = runBlocking {
        val current = AtomicReference<HeldCalculation>()
        val threads = java.util.concurrent.ConcurrentHashMap.newKeySet<Thread>()
        val worker = SessionPreparation { threads.add(Thread.currentThread()); current.get().beforeCompute() }
        repeat(10) {
            val held = HeldCalculation(2)
            current.set(held)
            exerciseHeldCalculation(worker, held)
        }
        assertEquals(1, threads.size)
    }

    private class HeldCalculation(val index: Int) {
        val calls = AtomicInteger()
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        fun beforeCompute() {
            if (calls.incrementAndGet() == index) {
                entered.countDown()
                while (release.count > 0) try { release.await() } catch (_: InterruptedException) { }
            }
        }
    }

    private suspend fun exerciseHeldCalculation(worker: SessionPreparation, held: HeldCalculation) = coroutineScope {
        val transport = FixtureRoundTransport()
        val engine = G7PairingEngine(createSession = ::fixtureSession, preparation = worker)
        val job = launch(Dispatchers.Default) { engine.pair(transport, "0123", null, null, {}) }
        try {
            assertTrue(held.entered.await(3, TimeUnit.SECONDS))
            withTimeout(1_000) { job.cancelAndJoin() }
            assertEquals(1L, held.release.count)
            assertEquals(0, transport.notifications.subscriptionCount.value)
            val writesAtCancellation = transport.writes.size
            repeat(10) {
                val error = runCatching { engine.pair(FixtureRoundTransport(), "0123", null, null, {}) }.exceptionOrNull()
                assertTrue(error is ConnectionFailure)
            }
            assertEquals(held.index, held.calls.get())
            held.release.countDown()
            awaitIdle(worker)
            assertEquals(writesAtCancellation, transport.writes.size)
        } finally {
            held.release.countDown()
            job.cancelAndJoin()
            awaitIdle(worker)
        }
    }

    private suspend fun awaitIdle(worker: SessionPreparation) = withTimeout(2_000) {
        while (true) {
            val failure = runCatching { worker.compute { Unit } }.exceptionOrNull()
            if (failure == null) break
            if (failure !is ConnectionFailure) throw failure
            delay(1)
        }
    }

    @Test fun everyProofDerivationAndRoundThreeUseTheBoundedWorker() = runBlocking {
        val calls = AtomicInteger()
        val caller = Thread.currentThread()
        val worker = SessionPreparation {
            assertNotSame(caller, Thread.currentThread())
            calls.incrementAndGet()
        }
        val credentials = G7PairingEngine(createSession = ::fixtureSession, preparation = worker)
            .pair(FixtureRoundTransport(), "0123", null, null, {})
        try {
            // Creación, tres verificaciones, derivación y construcción de R3.
            assertEquals(6, calls.get())
            assertArrayEquals(com.example.wearg7.support.Next02VectorFixtures.bytes("key"), credentials.sharedKey)
        } finally { credentials.sharedKey.fill(0) }
    }
}
