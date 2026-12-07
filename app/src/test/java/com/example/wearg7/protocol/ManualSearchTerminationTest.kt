package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ManualSearchTerminationTest {
    @Test fun cancellationBeforeObservationAndDuringAcceptedCleanupNeverConnects() = runTest {
        for (accepted in listOf(false, true)) {
            val observation = CompletableDeferred<Unit>()
            val cleanup = CompletableDeferred<Unit>()
            val scanner = ManualSearchScanner(flow {
                try { observation.await(); emit(SensorCandidate("synthetic", Any())) }
                finally { withContext(NonCancellable) { cleanup.await() } }
            })
            val f = ManualSearchFixture({ testScheduler.currentTime }, scanner)
            val job = launch { f.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
            runCurrent(); advanceTimeBy(599_900)
            if (accepted) { observation.complete(Unit); runCurrent() }
            f.machine.cancel()
            observation.complete(Unit); cleanup.complete(Unit); runCurrent(); job.cancelAndJoin()
            assertEquals(0, f.connections)
            assertEquals(1, scanner.closes)
            assertEquals(1, f.releases)
            assertEquals(G7ConnectionState.Idle, f.machine.state.value)
            assertEquals(InitialOutcome.Cancelled, f.machine.initialOutcome)
        }
    }
    @Test fun cancellationAndExpiryPublishOnlyOneResult() = runTest {
        for (cancelFirst in listOf(false, true)) {
            val scanner = ManualSearchScanner(flow { awaitCancellation() })
            val f = ManualSearchFixture({ testScheduler.currentTime }, scanner,
                timeouts = ConnectionTimeouts(manualScanMs = 600_000))
            val job = launch { f.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
            runCurrent(); advanceTimeBy(600_000)
            if (cancelFirst) f.machine.cancel()
            runCurrent()
            f.machine.cancel(); job.join()
            if (cancelFirst) assertEquals(G7ConnectionState.Idle, f.machine.state.value)
            else assertEquals(FailureCategory.NotFound, (f.machine.state.value as G7ConnectionState.Error).category)
            assertEquals(0, f.connections)
            assertEquals(1, scanner.closes)
            assertEquals(1, f.releases)
        }
    }
    @Test fun prerequisiteLossAndPlatformFailureKeepOriginalCause() = runTest {
        for (category in listOf(FailureCategory.Permissions, FailureCategory.BluetoothOff, FailureCategory.Platform)) {
            val trigger = CompletableDeferred<Unit>()
            val scanner = ManualSearchScanner(flow {
                trigger.await()
                throw ConnectionFailure(ConnectionStage.Scanning, FailureCategory.Platform)
            })
            val f = ManualSearchFixture({ testScheduler.currentTime }, scanner)
            val job = launch { f.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
            runCurrent(); advanceTimeBy(480_000)
            when (category) {
                FailureCategory.Permissions -> f.machine.refresh(ConnectionPrerequisites(granted = false))
                FailureCategory.BluetoothOff -> f.machine.refresh(ConnectionPrerequisites(granted = true, enabled = false))
                else -> trigger.complete(Unit)
            }
            runCurrent(); job.join()
            assertEquals(category, (f.machine.state.value as G7ConnectionState.Error).category)
            assertEquals(0, f.connections)
            assertEquals(1, scanner.closes)
            assertEquals(1, f.releases)
        }
    }
}
