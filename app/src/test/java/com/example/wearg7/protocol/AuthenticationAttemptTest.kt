package com.example.wearg7.protocol

import com.example.wearg7.support.AuthenticationTestClock
import org.junit.Assert.*
import org.junit.Test

class AuthenticationAttemptTest {
    @Test fun aLaterBudgetReadCannotRewriteAnAlreadyPublishedTerminal() {
        for (expected in listOf(AuthenticationTerminal.Cancelled, AuthenticationTerminal.Succeeded)) {
            val clock = AuthenticationTestClock()
            val attempt = AuthenticationAttempt(12, clock::now)
            attempt.beginPersistence()
            if (expected == AuthenticationTerminal.Cancelled) attempt.cancel() else assertTrue(attempt.publishSuccess(receipt(attempt)))
            clock.milliseconds = 120_000
            assertTrue(runCatching { attempt.remainingMs(20_000) }.isFailure)
            assertEquals(expected, attempt.terminal)
        }
    }

    @Test fun budgetChecksAndCalculatesFromOneClockSnapshot() {
        var reads = 0
        val attempt = AuthenticationAttempt(11, now = { reads++; if (reads == 1) 119_999L else 120_000L }, startedAtMs = 0)
        assertEquals(1L, attempt.remainingMs(20_000))
        assertEquals("No consultar de nuevo el reloj después de comprobar el deadline", 1, reads)
        val failure = runCatching { attempt.remainingMs(20_000) }.exceptionOrNull() as ConnectionFailure
        assertEquals(FailureCategory.AuthenticationTimeout, failure.category)
    }

    @Test fun phaseChangesAndFragmentsCannotRenewDeadline() {
        val clock = AuthenticationTestClock()
        val attempt = AuthenticationAttempt(7, clock::now)
        clock.milliseconds = 119_000
        attempt.enter(ConnectionStage.Confirming)
        assertEquals(1_000L, attempt.remainingMs(20_000))
        clock.milliseconds = 120_000
        val failure = runCatching { attempt.remainingMs(5_000) }.exceptionOrNull() as ConnectionFailure
        assertEquals(FailureCategory.AuthenticationTimeout, failure.category)
        assertFalse(attempt.publishSuccess(7))
    }

    @Test fun persistenceKeepsGlobalBudgetAndHasItsOwnLimit() {
        for (start in listOf(0L, 119_000L)) {
            val clock = AuthenticationTestClock(start)
            // El inicio de autenticación sigue siendo cero para ambos escenarios.
            val attempt = AuthenticationAttempt(8, clock::now, startedAtMs = 0)
            attempt.beginPersistence()
            val limit = minOf(start + 5_000, 120_000)
            clock.milliseconds = limit - 1
            assertEquals(1L, attempt.remainingMs(20_000))
            clock.milliseconds = limit
            val failure = runCatching { attempt.remainingMs(20_000) }.exceptionOrNull() as ConnectionFailure
            assertEquals(if (limit == 120_000L) FailureCategory.AuthenticationTimeout else FailureCategory.StorageTimeout, failure.category)
            assertFalse(attempt.publishSuccess(8))
        }
    }

    @Test fun cancellationAndOldReceiptCannotPublish() {
        val clock = AuthenticationTestClock()
        val attempt = AuthenticationAttempt(9, clock::now)
        attempt.beginPersistence()
        assertFalse(attempt.publishSuccess(8))
        assertTrue(attempt.cancel())
        assertFalse(attempt.publishSuccess(9))
        assertEquals(AuthenticationTerminal.Cancelled, attempt.terminal)
        assertFalse(attempt.cancel())
    }

    @Test fun successfulReceiptIsTerminalButAuthorizationIsNot() {
        val clock = AuthenticationTestClock()
        val attempt = AuthenticationAttempt(10, clock::now)
        assertFalse(attempt.publishSuccess(10))
        attempt.beginPersistence()
        assertNull(attempt.terminal)
        assertTrue(attempt.publishSuccess(receipt(attempt)))
        assertFalse(attempt.cancel())
        assertFalse(attempt.publishSuccess(10))
        assertEquals(AuthenticationTerminal.Succeeded, attempt.terminal)
    }
    private fun receipt(attempt: AuthenticationAttempt): com.example.wearg7.storage.PublicationReceipt {
        val operation = java.util.UUID.randomUUID()
        check(attempt.beginFinalPublication(operation))
        return com.example.wearg7.storage.PublicationReceipt.afterCommit(
            com.example.wearg7.storage.PublicationControl(1,"wearg7_prepared_00000000-0000-0000-0000-000000000001",null,operation), true,
        )!! // Doble de backend; no evidencia Android.
    }
}
