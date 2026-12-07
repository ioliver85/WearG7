package com.example.wearg7.protocol

import com.example.wearg7.support.*
import com.example.wearg7.bluetooth.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ManualSearchRetryTest {
    @Test fun expiryDoesNotRecoverAndRetryHasFreshBudgetAfterCleanup() = runTest {
        val scanner = ManualSearchScanner(flow { awaitCancellation() })
        val f = ManualSearchFixture({ testScheduler.currentTime }, scanner, automaticRecovery = true,
            timeouts = ConnectionTimeouts(manualScanMs = 600_000))
        repeat(2) {
            val job = launch { f.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
            runCurrent()
            repeat(10) { f.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
            advanceTimeBy(599_999); runCurrent()
            assertEquals(G7ConnectionState.Scanning, f.machine.state.value)
            assertEquals(it + 1, scanner.searches)
            assertEquals(it, f.releases)
            advanceTimeBy(1); runCurrent(); job.join()
            val failure = f.machine.state.value as G7ConnectionState.Error
            assertEquals(FailureCategory.NotFound, failure.category)
            assertEquals(ConnectionStage.Scanning, failure.stage)
            assertEquals(InitialOutcome.Failed, f.machine.initialOutcome)
            assertEquals(AttemptCompletion.Failed, f.machine.completion)
            assertEquals(it + 1, scanner.closes)
            assertEquals(it + 1, f.releases)
            assertFalse(f.active)
        }
        advanceTimeBy(600_000); runCurrent()
        assertEquals(2, scanner.searches)
        assertEquals(0, f.connections)
    }
    @Test fun delayedPrerequisitesReservationDoesNotConsumeSearchWindow() = runTest {
        val scanner = ManualSearchScanner(flow { awaitCancellation() })
        var released = false
        val writer = object : com.example.wearg7.storage.CredentialWriter {
            override suspend fun acquire(): Boolean { delay(90_000); return true }
            override fun release() { released = true }
            override suspend fun publish(publication: com.example.wearg7.storage.ConfirmedPublication) = error("No guardar")
        }
        val connector = object : GattConnector {
            override suspend fun connect(candidate: SensorCandidate, progress: (ConnectionStage) -> Unit): SessionConnection = error("No conectar")
        }
        val machine = G7StateMachine(scanner, connector, writer, timeouts = ConnectionTimeouts(manualScanMs = 600_000),
            now = { testScheduler.currentTime })
        val job = launch { machine.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
        runCurrent(); advanceTimeBy(689_999); runCurrent(); assertTrue(job.isActive)
        assertEquals(G7ConnectionState.Scanning, machine.state.value)
        advanceTimeBy(1); runCurrent(); job.join()
        assertEquals(690_000L, testScheduler.currentTime)
        assertEquals(FailureCategory.NotFound, (machine.state.value as G7ConnectionState.Error).category)
        assertTrue(released)
    }
    @Test fun unboundedPortIsStillStoppedBySessionBudget() = runTest {
        var closed = 0
        val scanner = object : CandidateScanner {
            override suspend fun findInitialSensor(budget: ManualSearchBudget): ScanOutcome {
                try { awaitCancellation() } finally { closed++ }
            }
            override suspend fun findSensor(): ScanOutcome = error("Puerto incorrecto")
        }
        val f = ManualSearchFixture({ testScheduler.currentTime }, scanner,
            timeouts = ConnectionTimeouts(manualScanMs = 600_000))
        f.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true))
        assertEquals(600_000L, testScheduler.currentTime)
        assertEquals(FailureCategory.NotFound, (f.machine.state.value as G7ConnectionState.Error).category)
        assertEquals(1, closed)
        assertEquals(1, f.releases)
    }
}
