package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ManualSearchAttemptTest {
    @Test fun searchSurvivesOldLimitsAndConnectsAtTwelveMinutesInEitherMode() = runTest {
        for (recovery in listOf(false, true)) {
            val scanner = ManualSearchScanner(flow { delay(720_000); emit(SensorCandidate("synthetic", Any())); awaitCancellation() })
            val f = ManualSearchFixture({ testScheduler.currentTime }, scanner, recovery)
            val job = launch { f.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
            runCurrent()
            for (delta in listOf(12_000L, 48_000L, 540_000L, 119_999L)) {
                advanceTimeBy(delta); runCurrent()
                assertEquals(G7ConnectionState.Scanning, f.machine.state.value)
            }
            advanceTimeBy(1); runCurrent()
            assertEquals(1, f.connections)
            assertEquals(1, scanner.closes)
            assertEquals(G7ConnectionState.StartingJPake, f.machine.state.value)
            f.machine.cancel(); job.cancelAndJoin()
        }
    }
    @Test fun acceptedCandidateSurvivesCleanupAcrossDeadlineAndHasFullPreparationBudget() = runTest {
        val start = testScheduler.currentTime
        val scanner = ManualSearchScanner(flow {
            try { delay(599_900); emit(SensorCandidate("synthetic", Any())) }
            finally { withContext(NonCancellable) { delay(200) } }
        })
        val f = ManualSearchFixture({ testScheduler.currentTime }, scanner, beforePrepare = { delay(59_000) })
        val job = launch { f.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
        runCurrent(); advanceTimeBy(600_100); runCurrent()
        assertEquals(1, f.connections)
        assertTrue(job.isActive)
        advanceTimeBy(59_000); runCurrent()
        assertEquals(G7ConnectionState.StartingJPake, f.machine.state.value)
        advanceTimeBy(120_000); runCurrent(); job.join()
        assertEquals(FailureCategory.AuthenticationTimeout, (f.machine.state.value as G7ConnectionState.Error).category)
        assertEquals(start + 779_100, testScheduler.currentTime)
        assertEquals(1, f.platform.closes)
    }
    @Test fun postDiscoveryWatchdogStillBoundsPreparation() = runTest {
        val scanner = ManualSearchScanner(flow { delay(599_000); emit(SensorCandidate("synthetic", Any())) })
        val f = ManualSearchFixture({ testScheduler.currentTime }, scanner, beforePrepare = { awaitCancellation() })
        val job = launch { f.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
        runCurrent(); advanceTimeBy(658_999); runCurrent(); assertTrue(job.isActive)
        advanceTimeBy(1); runCurrent(); job.join()
        assertEquals(FailureCategory.InitialDeadline, (f.machine.state.value as G7ConnectionState.Error).category)
        assertEquals(InitialOutcome.Failed, f.machine.initialOutcome)
        assertEquals(1, f.platform.closes)
    }
}
