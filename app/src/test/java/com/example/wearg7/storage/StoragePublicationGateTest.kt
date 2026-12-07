package com.example.wearg7.storage

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.*
import org.junit.Test

/** Contraejemplo del enfoque timeout+commit no cancelable; no simula cifrado Android. */
@OptIn(ExperimentalCoroutinesApi::class)
class StoragePublicationGateTest {
    @Test fun diagnosticResolutionSurvivesJourneyCancellation() = runTest {
        val f=com.example.wearg7.support.DiagnosticFixtures()
        val journey=f.root.journey();val operation=journey.attempt().operation()
        val worker=CoroutineScope(SupervisorJob()+kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))
        val coordinator=CredentialPublicationCoordinator(object:CredentialPublicationBackend {
            override fun recover()=PublicationRecovery(RecoveryOutcome.Empty)
            override fun publish(control:PublicationControl)=PublicationReceipt.afterCommit(control,true)
        },worker)
        coordinator.recover()
        val attempt=com.example.wearg7.protocol.AuthenticationAttempt(1,now={testScheduler.currentTime})
        attempt.beginPersistence()
        val candidate=PreparedCredentialCandidate(1,CredentialCandidateSlot("wearg7_prepared_00000000-0000-0000-0000-000000000001")){}
        val waiter=launch(start=CoroutineStart.UNDISPATCHED){coordinator.publish(candidate,attempt,operation)}
        waiter.cancel()
        journey.end(com.example.wearg7.logging.Event.JOURNEY_END,com.example.wearg7.logging.Phase.ADMISSION,com.example.wearg7.logging.Outcome.CANCELLED)
        runCurrent()
        waiter.join()
        val end=f.events.single{it.event==com.example.wearg7.logging.Event.JOURNEY_END}
        val resolved=f.events.single{it.event==com.example.wearg7.logging.Event.STORAGE_STATE&&it.outcome==com.example.wearg7.logging.Outcome.COMPLETED}
        assertTrue(resolved.sequence>end.sequence)
        assertEquals(end.journey,resolved.journey)
        assertNotNull(resolved.operation)
        assertEquals(1,f.events.count{it.event==com.example.wearg7.logging.Event.JOURNEY_END})
        assertFalse(f.lines().any{it.contains("wearg7_prepared_")})
        worker.cancel()
    }
    @Test fun abandoningAWaitDoesNotPreventAnAlreadyStartedWriteFromPublishingLate() = runTest {
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val finished = CountDownLatch(1)
        val value = AtomicInteger(1) // Registro sintético anterior.
        val worker = Thread {
            try {
                entered.countDown()
                check(release.await(5, TimeUnit.SECONDS))
                // Operación nativa/síncrona que ya no consulta el Job del llamador.
                value.set(2)
            } finally { finished.countDown() }
        }.apply { isDaemon = true }
        try {
            worker.start()
            assertTrue(entered.await(5, TimeUnit.SECONDS))
            val waiter = launch { awaitCancellation() }
            waiter.cancelAndJoin()
            assertEquals(1, value.get())
            release.countDown()
            assertTrue(finished.await(5, TimeUnit.SECONDS))
            assertEquals("Cancelar el Job no revierte una escritura subyacente ya iniciada", 2, value.get())
        } finally {
            release.countDown()
            worker.join(5_000)
        }
    }
}
