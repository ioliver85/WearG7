package com.example.wearg7.bluetooth

import com.example.wearg7.protocol.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InitialCandidateSelectionTest {
    @Test fun absenceUsesFullWindowAndClosesExactlyOnce() = runTest {
        var closed = 0
        val result = async { selectInitialCandidate(flow<SensorCandidate> {
            try { awaitCancellation() } finally { closed++ }
        }, ManualSearchBudget({ testScheduler.currentTime }, 600_000)) }
        runCurrent()
        advanceTimeBy(599_999); runCurrent(); assertTrue(result.isActive)
        advanceTimeBy(1); runCurrent()
        assertEquals(ScanOutcome.NotFound, result.await())
        assertEquals(1, closed)
    }
    @Test fun exactDeadlineWinsInEitherSchedulingOrderAndLateObservationIsRejected() = runTest {
        for (arrival in listOf(600_000L, 600_001L)) for (timerFirst in listOf(false, true)) {
            var clock = 0L
            val budget = ManualSearchBudget({ clock }, 600_000)
            var closed = 0
            val input = flow {
                try {
                    clock = arrival
                    if (timerFirst) budget.expire()
                    emit(SensorCandidate("synthetic", Any()))
                } finally { closed++ }
            }
            assertEquals(ScanOutcome.NotFound, selectInitialCandidate(input, budget))
            assertEquals(1, closed)
            assertTrue(budget.expired())
            assertFalse(budget.accept())
        }
    }
    @Test fun layersShareRemainingBudgetAndAcceptedResultCannotExpire() = runTest {
        val budget = ManualSearchBudget({ testScheduler.currentTime }, 600_000)
        advanceTimeBy(599_000)
        val result = searchWithinBudget(budget) {
            selectInitialCandidate(flow {
                try { delay(900); emit(SensorCandidate("synthetic", Any())) }
                finally { withContext(NonCancellable) { delay(200) } }
            }, budget)
        }
        assertTrue(result is ScanOutcome.Unique)
        assertEquals(600_100L, testScheduler.currentTime)
        assertFalse(budget.expire())
        assertFalse(budget.accept())
    }
    @Test fun delayBetweenLayersDoesNotStartAnotherTenMinutes() = runTest {
        val budget = ManualSearchBudget({ testScheduler.currentTime }, 600_000)
        advanceTimeBy(599_000)
        assertEquals(ScanOutcome.NotFound, searchWithinBudget(budget) {
            selectInitialCandidate(flow<SensorCandidate> { awaitCancellation() }, budget)
        })
        assertEquals(600_000L, testScheduler.currentTime)
    }
    @Test fun firstCandidateReturnsImmediatelyAndClosesSource() = runTest {
        for (arrival in listOf(5_000L, 480_000L, 599_000L)) {
            val start = testScheduler.currentTime
            val candidate = SensorCandidate("synthetic", Any())
            var closed = 0
            val result = selectInitialCandidate(flow {
                try { delay(arrival); emit(candidate); emit(candidate); awaitCancellation() }
                finally { closed++ }
            }, ManualSearchBudget({ testScheduler.currentTime }, 600_000))
            assertSame(candidate, (result as ScanOutcome.Unique).candidate)
            assertEquals(arrival, testScheduler.currentTime - start)
            assertEquals(1, closed)
        }
    }
    @Test fun alternateWinsEvenWhenThePreviousSensorAdvertisesFirst() = runTest {
        val previous = RecoveryTarget("first-synthetic", 1)
        val original = SensorCandidate(previous.endpointKey, Any())
        val other = SensorCandidate("other-synthetic", Any())
        var closed = false
        val result = selectEnrollmentCandidate(flow {
            try {
                delay(16_000)
                emit(original)
                delay(1_000)
                emit(other)
                awaitCancellation()
            } finally { closed = true }
        }, previous, { testScheduler.currentTime })
        assertSame(other, (result as ScanOutcome.Unique).candidate)
        assertEquals(17_000L, testScheduler.currentTime)
        assertTrue(closed)
    }

    @Test fun earlyRepeatDoesNotReconnectAndLaterRepeatCanWinOnceGraceExpires() = runTest {
        val previous = RecoveryTarget("first-synthetic", 1)
        val early = SensorCandidate(previous.endpointKey, Any())
        val late = SensorCandidate(previous.endpointKey, Any())
        val result = selectEnrollmentCandidate(flow {
            emit(early)
            delay(20_000)
            emit(late)
            awaitCancellation()
        }, previous, { testScheduler.currentTime })
        assertSame(late, (result as ScanOutcome.Unique).candidate)
        assertEquals(22_000L, testScheduler.currentTime)
    }

    @Test fun sourceFailureIsNotAbsence() = runTest {
        val failure = ConnectionFailure(ConnectionStage.Scanning, FailureCategory.Platform)
        try {
            selectInitialCandidate(flow { throw failure }, ManualSearchBudget({ testScheduler.currentTime }, 600_000))
            fail("Debe propagar el error")
        } catch (actual: ConnectionFailure) { assertSame(failure, actual) }
    }
}
