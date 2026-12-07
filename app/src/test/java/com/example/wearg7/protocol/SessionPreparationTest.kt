package com.example.wearg7.protocol

import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class SessionPreparationTest {
    @Test fun cancelledNonCooperativeResultIsDisposedByItsOwner() = runBlocking {
        val preparation = SessionPreparation()
        val entered = CompletableDeferred<Unit>()
        val release = CountDownLatch(1)
        val discarded = CompletableDeferred<Unit>()
        val bytes = ByteArray(16) { 7 }
        val job = launch {
            preparation.compute(onDiscard = { value: ByteArray -> value.fill(0); discarded.complete(Unit) }) {
                entered.complete(Unit)
                while (release.count > 0) try { release.await() } catch (_: InterruptedException) { }
                bytes
            }
        }
        try {
            withTimeout(2_000) { entered.await() }
            withTimeout(1_000) { job.cancelAndJoin() }
            assertEquals(1L, release.count)
            release.countDown()
            withTimeout(2_000) { discarded.await() }
            assertArrayEquals(ByteArray(16), bytes)
        } finally { release.countDown(); job.cancelAndJoin() }
    }

    @Test fun resultCancelledAfterResumeButBeforeDeliveryIsDisposedExactlyOnce() = runBlocking {
        val queued = LinkedBlockingQueue<Runnable>()
        val dispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) { queued.add(block) }
        }
        val bytes = ByteArray(16) { 9 }
        val discards = java.util.concurrent.atomic.AtomicInteger()
        val parent = SupervisorJob()
        val job = CoroutineScope(parent + dispatcher).launch(start = CoroutineStart.UNDISPATCHED) {
            SessionPreparation().compute(onDiscard = { value: ByteArray -> value.fill(0); discards.incrementAndGet() }) { bytes }
            error("No debe entregar un resultado cancelado")
        }
        try {
            val resume = checkNotNull(queued.poll(2, TimeUnit.SECONDS))
            job.cancel()
            resume.run()
            withTimeout(1_000) { job.join() }
            assertEquals(1, discards.get())
            assertArrayEquals(ByteArray(16), bytes)
        } finally { parent.cancel(); while (queued.isNotEmpty()) queued.poll()?.run() }
    }

    @Test fun cancelledCalculationDoesNotQueueRetryCalculations() = runBlocking {
        val preparation=SessionPreparation()
        val started=CompletableDeferred<Unit>()
        val release=CountDownLatch(1)
        val finished=CompletableDeferred<Unit>()
        var calls=0
        val first=launch {
            preparation.compute {
                calls++;started.complete(Unit)
                var waiting=true
                while(waiting) try {release.await();waiting=false} catch(_:InterruptedException) { }
                finished.complete(Unit)
                1
            }
        }
        try {
            withTimeout(2_000) {started.await()}
            first.cancel();withTimeout(1_000) {first.join()}
            withTimeout(1_000) {
                repeat(10) {
                    val failure=runCatching {preparation.compute {calls++;2}}.exceptionOrNull()
                    assertTrue(failure is ConnectionFailure)
                }
            }
            assertEquals(1,calls)
        } finally {release.countDown();withTimeout(2_000) {finished.await()};first.cancelAndJoin()}
    }
}
