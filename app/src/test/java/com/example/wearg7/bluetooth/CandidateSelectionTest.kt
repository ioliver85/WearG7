package com.example.wearg7.bluetooth
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class CandidateSelectionTest {
    @Test fun fullWindowDeduplicatesAndStopsOnce() = runTest {
        var stopped = 0
        val result = selectCandidates(flow {
            try {
                emit(SensorCandidate("a", Any())); emit(SensorCandidate("a", Any()))
                awaitCancellation()
            } finally { stopped++ }
        }, 12_000)
        assertTrue(result is ScanOutcome.Unique)
        assertEquals(12_000L, testScheduler.currentTime); assertEquals(1, stopped)
    }
    @Test fun secondCandidateEndsSearchEarlyAndCancellationStopsScan() = runTest {
        var stopped = 0
        val flow = flow {
            try { emit(SensorCandidate("a",Any())); emit(SensorCandidate("b",Any())); awaitCancellation() }
            finally { stopped++ }
        }
        assertTrue(selectCandidates(flow,12_000) is ScanOutcome.Ambiguous)
        assertEquals(0L,testScheduler.currentTime); assertEquals(1,stopped)
        val job=launch { selectCandidates(flow { try { awaitCancellation() } finally {stopped++} },12_000) }
        runCurrent(); job.cancelAndJoin(); assertEquals(2,stopped)
    }
    @Test fun absentUniqueDuplicateAndAmbiguous() {
        val selection=CandidateSelection()
        assertTrue(selection.result() is ScanOutcome.NotFound)
        val first=SensorCandidate("synthetic-a",Any()); selection.add(first); selection.add(SensorCandidate("synthetic-a",Any()))
        assertSame(first,(selection.result() as ScanOutcome.Unique).candidate)
        selection.add(SensorCandidate("synthetic-b",Any())); assertTrue(selection.result() is ScanOutcome.Ambiguous)
    }
}

