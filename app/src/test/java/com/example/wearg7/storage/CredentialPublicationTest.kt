package com.example.wearg7.storage

import com.example.wearg7.protocol.*
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CredentialPublicationTest {
    private val name = "wearg7_prepared_00000000-0000-0000-0000-000000000001"
    @Test fun numericAttemptIdDoesNotProveDurablePublication() {
        val attempt = AuthenticationAttempt(1, now = { 0 }); attempt.beginPersistence()
        assertFalse(attempt.publishSuccess(1L))
    }
    @Test fun cancellationBeforeFinalStartNeverWrites() = runTest {
        var writes = 0
        val coordinator = coordinator(this) { writes++; PublicationReceipt.afterCommit(it,true) }
        coordinator.recover()
        val attempt = AuthenticationAttempt(1, now = { testScheduler.currentTime })
        attempt.beginPersistence(); attempt.cancel()
        assertEquals(PublicationWaitOutcome.Cancelled, coordinator.publish(candidate(), attempt))
        assertEquals(0,writes); assertTrue(coordinator.canAdmit)
    }
    @Test fun confirmationBeforeDeadlineCompletesExactlyOnce() = runTest {
        val coordinator = coordinator(this) { PublicationReceipt.afterCommit(it,true) }
        coordinator.recover()
        val attempt = AuthenticationAttempt(1, now = { testScheduler.currentTime }); attempt.beginPersistence()
        assertEquals(PublicationWaitOutcome.Completed, coordinator.publish(candidate(), attempt))
        assertFalse(attempt.cancel()); assertTrue(coordinator.canAdmit)
    }
    @Test fun localAndGlobalTimeoutArePendingAndLateReceiptNeverRewritesTerminal() = runTest {
        for (start in listOf(0L,119_000L)) {
            val worker = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
            val coordinator = coordinator(worker) { PublicationReceipt.afterCommit(it,true) }
            coordinator.recover()
            var now = start
            val attempt = AuthenticationAttempt(1, now = { now }, startedAtMs = 0); attempt.beginPersistence()
            val waiter = async(start = CoroutineStart.UNDISPATCHED) { coordinator.publish(candidate(),attempt) }
            assertFalse(coordinator.canAdmit)
            now = if(start == 0L) 5_000 else 120_000
            // El worker aún no se ejecutó; el inicio lógico final ya ganó.
            attempt.markStoragePending()
            runCurrent()
            assertEquals(PublicationWaitOutcome.StoragePending,waiter.await())
            assertEquals(AuthenticationTerminal.StoragePending,attempt.terminal)
            assertEquals(PublicationResolution.Confirmed,coordinator.resolution.value)
            assertTrue(coordinator.canAdmit)
            worker.cancel()
        }
    }
    @Test fun cancelWaitDoesNotCancelWorkerOrPermitAnotherPublication() = runTest {
        val worker = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler))
        val coordinator = coordinator(worker) { PublicationReceipt.afterCommit(it,true) }; coordinator.recover()
        val attempt = AuthenticationAttempt(1, now = { testScheduler.currentTime }); attempt.beginPersistence()
        val waiter = launch(start = CoroutineStart.UNDISPATCHED) { coordinator.publish(candidate(),attempt) }
        waiter.cancel()
        assertFalse(coordinator.canAdmit)
        assertTrue(runCatching { coordinator.publish(candidate(),attempt) }.isFailure)
        runCurrent(); waiter.join()
        assertEquals(AuthenticationTerminal.StoragePending,attempt.terminal)
        assertEquals(PublicationResolution.Confirmed,coordinator.resolution.value)
        assertTrue(coordinator.canAdmit)
        worker.cancel()
    }
    @Test fun failedOrWrongOperationReceiptKeepsAdmissionBlocked() = runTest {
        for (wrong in listOf(false,true)) {
            val coordinator = coordinator(this) { control ->
                if (!wrong) null else PublicationReceipt.afterCommit(PublicationControl(control.sequence,control.current,control.previous,UUID.randomUUID()),true)
            }
            coordinator.recover()
            val attempt = AuthenticationAttempt(1, now = { testScheduler.currentTime }); attempt.beginPersistence()
            assertEquals(PublicationWaitOutcome.StoragePending,coordinator.publish(candidate(),attempt))
            assertFalse(coordinator.canAdmit)
            assertEquals(PublicationResolution.Unresolved,coordinator.resolution.value)
        }
    }
    @Test fun realRetainedWorkerDoesNotBlockVirtualWaitDeadline() = runTest {
        val entered = java.util.concurrent.CountDownLatch(1)
        val release = java.util.concurrent.CountDownLatch(1)
        val worker = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val coordinator = coordinator(worker) { control ->
            entered.countDown()
            check(release.await(3,java.util.concurrent.TimeUnit.SECONDS))
            PublicationReceipt.afterCommit(control,true)
        }
        coordinator.recover()
        val attempt = AuthenticationAttempt(1,now={ testScheduler.currentTime }); attempt.beginPersistence()
        val waiter = async(start=CoroutineStart.UNDISPATCHED) { coordinator.publish(candidate(),attempt) }
        try {
            withContext(Dispatchers.IO) { check(entered.await(2,java.util.concurrent.TimeUnit.SECONDS)) }
            advanceTimeBy(5_000); runCurrent()
            assertEquals(PublicationWaitOutcome.StoragePending,waiter.await())
            assertFalse(coordinator.canAdmit)
            release.countDown()
            withContext(Dispatchers.IO) {
                withTimeout(2_000) { coordinator.resolution.first { it == PublicationResolution.Confirmed } }
            }
            assertEquals(AuthenticationTerminal.StoragePending,attempt.terminal)
            assertTrue(coordinator.canAdmit)
        } finally { release.countDown(); worker.cancel() }
    }

    @Test fun alreadyCancelledCallerCannotStartFinalWrite() = runTest {
        var writes = 0
        val coordinator = coordinator(this) { writes++; PublicationReceipt.afterCommit(it,true) }
        coordinator.recover()
        val attempt = AuthenticationAttempt(1,now={testScheduler.currentTime}); attempt.beginPersistence()
        val job = launch(start=CoroutineStart.UNDISPATCHED) {
            currentCoroutineContext().cancel()
            coordinator.publish(candidate(),attempt)
        }
        job.join()
        assertEquals(0,writes); assertTrue(coordinator.canAdmit)
        assertEquals(AuthenticationTerminal.Cancelled,attempt.terminal)
    }

    private fun candidate() = PreparedCredentialCandidate(1,CredentialCandidateSlot(name)) {}
    private fun coordinator(scope:CoroutineScope, write:(PublicationControl)->PublicationReceipt?) =
        CredentialPublicationCoordinator(object:CredentialPublicationBackend {
            override fun recover() = PublicationRecovery(RecoveryOutcome.Empty)
            override fun publish(control:PublicationControl) = write(control)
        },scope)
}
