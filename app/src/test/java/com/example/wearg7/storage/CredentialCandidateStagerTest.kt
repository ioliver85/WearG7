package com.example.wearg7.storage

import com.example.wearg7.bluetooth.BondState
import com.example.wearg7.protocol.*
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CredentialCandidateStagerTest {
    @Test fun cancellationBeforePreparedResultDeliveryReleasesTheSlotOnce() = runBlocking {
        val queued = java.util.concurrent.LinkedBlockingQueue<Runnable>()
        val dispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: kotlin.coroutines.CoroutineContext, block: Runnable) { queued.add(block) }
        }
        val released = AtomicInteger()
        val backend = object : CredentialCandidateBackend {
            override fun stage(record: CredentialRecord) = CredentialCandidateSlot("synthetic_pending_delivery")
            override fun abandon(slot: CredentialCandidateSlot) { released.incrementAndGet() }
        }
        val parent = SupervisorJob()
        val attempt = AuthenticationAttempt(1)
        val job = CoroutineScope(parent + dispatcher).launch(start = CoroutineStart.UNDISPATCHED) {
            CredentialCandidateStager(backend, SessionPreparation()).stage(accepted(1), attempt)
            error("No debe entregar un candidato cancelado")
        }
        try {
            val resume = checkNotNull(queued.poll(2, TimeUnit.SECONDS))
            job.cancel()
            resume.run()
            withTimeout(1_000) { job.join() }
            assertEquals(AuthenticationTerminal.Cancelled, attempt.terminal)
            assertEquals(1, released.get())
        } finally { parent.cancel(); while (queued.isNotEmpty()) queued.poll()?.run() }
    }

    @Test fun closingPreparedHandleReleasesOwnershipExactlyOnce() = runTest {
        val released = AtomicInteger()
        val backend = object : CredentialCandidateBackend {
            override fun stage(record: CredentialRecord) = CredentialCandidateSlot("synthetic_owned")
            override fun abandon(slot: CredentialCandidateSlot) { released.incrementAndGet() }
        }
        val prepared = withContext(Dispatchers.Default) {
            CredentialCandidateStager(backend, SessionPreparation()).stage(accepted(1), AuthenticationAttempt(1))
        }
        assertEquals(0, released.get())
        prepared.close(); prepared.close()
        assertEquals(1, released.get())
    }

    @Test fun cancelledLatePreparationReleasesItsSlotWithoutBlockingCancellation() = runTest {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val abandoned = CompletableDeferred<Unit>()
        val calls = AtomicInteger()
        val backend = object : CredentialCandidateBackend {
            override fun stage(record: CredentialRecord): CredentialCandidateSlot {
                entered.countDown()
                while (release.count > 0) try { release.await() } catch (_: InterruptedException) { }
                return CredentialCandidateSlot("synthetic_abandoned")
            }
            override fun abandon(slot: CredentialCandidateSlot) { calls.incrementAndGet(); abandoned.complete(Unit) }
        }
        val job = launch { CredentialCandidateStager(backend, SessionPreparation()).stage(accepted(1), AuthenticationAttempt(1)) }
        try {
            runCurrent()
            assertTrue(entered.await(3, TimeUnit.SECONDS))
            job.cancelAndJoin()
            assertEquals(1L, release.count)
            release.countDown()
            withContext(Dispatchers.Default) { withTimeout(1_000) { abandoned.await() } }
            assertEquals(1, calls.get())
        } finally { release.countDown(); job.cancelAndJoin() }
    }

    private val key = ByteArray(16) { it.toByte() }
    private fun accepted(id: Long): AuthenticatedSessionResult {
        val token = ByteArray(8) { (it + 16).toByte() }
        val hash = byteArrayOf(0xda.toByte(), 0x7f, 0x3d, 0xf3.toByte(), 0x89.toByte(), 0x3d, 0xa7.toByte(), 0xc0.toByte())
        val proof = RemoteKeyProof.verify(id, key, token, hash) { 0 }
        return AuthenticatedSessionResult.confirm(
            G7Credentials(key.copyOf(), null, null),
            proof,
            RemoteAcceptance.receive(id, AuthMessage.Status(1, 1), AuthPhase.Acceptance, com.example.wearg7.protocol.ResponseCompletion.afterWrite(proof)), BondState.Bonded,
        )
    }

    @Test fun preparesOnlyConfirmedMaterialWithoutPublishingSuccessAndClearsTemporaryCopies() = runTest {
        var borrowed: ByteArray? = null
        val backend = CredentialCandidateBackend { record ->
            assertEquals(CredentialTrust.RemoteAccepted, record.trust)
            assertArrayEquals(key, record.credentials.sharedKey)
            borrowed = record.credentials.sharedKey
            CredentialCandidateSlot("synthetic_slot")
        }
        val attempt = AuthenticationAttempt(1)
        val prepared = withContext(Dispatchers.Default) { CredentialCandidateStager(backend, SessionPreparation()).stage(accepted(1), attempt) }
        assertEquals(1L, prepared.attemptId)
        assertNull(attempt.terminal)
        assertEquals(ConnectionStage.Persisting, attempt.phase)
        assertArrayEquals(ByteArray(16), borrowed)
        assertArrayEquals(key, accepted(1).copyCredentials().sharedKey)
        assertEquals("PreparedCredentialCandidate(redactado)", prepared.toString())
        assertEquals("CredentialCandidateSlot(redactado)", prepared.slot.toString())
    }

    @Test fun mismatchedAttemptNeverReachesTheBackend() = runTest {
        val calls = AtomicInteger()
        val stager = CredentialCandidateStager(CredentialCandidateBackend { calls.incrementAndGet(); CredentialCandidateSlot("synthetic") })
        val attempt = AuthenticationAttempt(2)
        val error = runCatching { stager.stage(accepted(1), attempt) }.exceptionOrNull() as ConnectionFailure
        assertEquals(FailureCategory.UnexpectedMessage, error.category)
        assertEquals(0, calls.get())
        assertEquals(ConnectionStage.Authentication, attempt.phase)
    }

    @Test fun cancelledAttemptNeverReachesTheBackend() = runTest {
        val calls = AtomicInteger()
        val attempt = AuthenticationAttempt(1).apply { cancel() }
        val error = runCatching {
            CredentialCandidateStager(CredentialCandidateBackend { calls.incrementAndGet(); CredentialCandidateSlot("synthetic") }).stage(accepted(1), attempt)
        }.exceptionOrNull()
        assertTrue(error is CancellationException)
        assertEquals(AuthenticationTerminal.Cancelled, attempt.terminal)
        assertEquals(0, calls.get())
    }

    @Test fun ioFailureIsTypedAndTemporaryKeyIsCleared() = runTest {
        var borrowed: ByteArray? = null
        val backend = CredentialCandidateBackend { record -> borrowed = record.credentials.sharedKey; throw IOException("synthetic") }
        val attempt = AuthenticationAttempt(1)
        val error = runCatching { withContext(Dispatchers.Default) { CredentialCandidateStager(backend, SessionPreparation()).stage(accepted(1), attempt) } }.exceptionOrNull() as ConnectionFailure
        assertEquals(ConnectionStage.Persisting, error.stage)
        assertEquals(FailureCategory.StorageFailure, error.category)
        assertEquals(AuthenticationTerminal.Failed, attempt.terminal)
        assertArrayEquals(ByteArray(16), borrowed)
    }

    @Test fun localAndGlobalDeadlinesAbandonTheWaitWithoutPublishing() = runTest {
        for (start in listOf(0L, 119_000L)) {
            val held = RetainedBackend()
            val baseline = testScheduler.currentTime
            val attempt = AuthenticationAttempt(1, now = { start + testScheduler.currentTime - baseline }, startedAtMs = 0)
            val stager = CredentialCandidateStager(held, SessionPreparation())
            val job = async { runCatching { stager.stage(accepted(1), attempt) }.exceptionOrNull() }
            try {
                runCurrent()
                assertTrue(held.entered.await(3, TimeUnit.SECONDS))
                advanceTimeBy(if (start == 0L) 5_000 else 1_000)
                runCurrent()
                val failure = job.await() as ConnectionFailure
                assertEquals(if (start == 0L) FailureCategory.StorageTimeout else FailureCategory.AuthenticationTimeout, failure.category)
                assertEquals(AuthenticationTerminal.Failed, attempt.terminal)
                assertEquals(1L, held.release.count)
            } finally { held.finish() }
            withContext(Dispatchers.Default) { withTimeout(1_000) { held.abandoned.await() } }
            assertEquals(1, held.abandonCalls.get())
        }
    }

    @Test fun cancellationReturnsBeforeRetainedIoAndNewWorkCannotAccumulate() = runTest {
        val held = RetainedBackend()
        val stager = CredentialCandidateStager(held, SessionPreparation())
        val attempt = AuthenticationAttempt(1)
        val job = launch { stager.stage(accepted(1), attempt) }
        try {
            runCurrent()
            assertTrue(held.entered.await(3, TimeUnit.SECONDS))
            job.cancelAndJoin()
            assertEquals(AuthenticationTerminal.Cancelled, attempt.terminal)
            assertEquals(1L, held.release.count)
            val next = runCatching { stager.stage(accepted(2), AuthenticationAttempt(2)) }.exceptionOrNull() as ConnectionFailure
            assertEquals(ConnectionStage.Persisting, next.stage)
            assertEquals(FailureCategory.StorageFailure, next.category)
            assertEquals(1, held.calls.get())
        } finally { held.finish() }
        // El trabajador antiguo conserva su copia hasta acabar; nunca recibió un registro activo.
        assertArrayEquals(key, held.afterRelease.get())
    }

    private class RetainedBackend : CredentialCandidateBackend {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        private val finished = CountDownLatch(1)
        val calls = AtomicInteger()
        val afterRelease = AtomicReference<ByteArray>()
        val abandoned = CompletableDeferred<Unit>()
        val abandonCalls = AtomicInteger()
        override fun abandon(slot: CredentialCandidateSlot) { abandonCalls.incrementAndGet(); abandoned.complete(Unit) }
        override fun stage(record: CredentialRecord): CredentialCandidateSlot {
            calls.incrementAndGet()
            entered.countDown()
            try {
                while (release.count > 0) {
                    try { check(release.await(3, TimeUnit.SECONDS)) } catch (_: InterruptedException) { /* E/S no cooperativa simulada */ }
                }
                afterRelease.set(record.credentials.sharedKey.copyOf())
                return CredentialCandidateSlot("synthetic_late_slot")
            } finally { finished.countDown() }
        }
        fun finish() { release.countDown(); if (entered.count == 0L) check(finished.await(3, TimeUnit.SECONDS)) }
    }
}
