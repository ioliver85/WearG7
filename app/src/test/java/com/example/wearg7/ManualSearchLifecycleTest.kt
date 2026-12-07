package com.example.wearg7

import androidx.lifecycle.ViewModelStore
import com.example.wearg7.bluetooth.*
import com.example.wearg7.protocol.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ManualSearchLifecycleTest {
    @Test fun manualSearchAndRetryWaitForOneConfirmation() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val checks = ConnectionPrerequisites(granted = true)
        var scans = 0
        val scanner = object : TestCandidateScanner() {
            override suspend fun findSensor(): ScanOutcome {
                scans++
                return ScanOutcome.NotFound
            }
        }
        val connector = object : GattConnector {
            override suspend fun connect(candidate: SensorCandidate, progress: (ConnectionStage) -> Unit): SessionConnection =
                error("unexpected connection")
        }
        val vm = MainViewModel(scanner, connector, com.example.wearg7.storage.CredentialWriter {})
        val store = ViewModelStore()
        store.put("manual", vm)
        try {
            vm.onPinChanged("0123")
            vm.primaryAction(checks)
            runCurrent()
            assertTrue(vm.searchNoticeVisible.value)
            assertEquals(0, scans)
            vm.dismissSearchNotice()
            vm.confirmSearch(checks)
            runCurrent()
            assertEquals(0, scans)

            vm.primaryAction(checks)
            vm.confirmSearch(checks.copy(enabled = false))
            runCurrent()
            assertFalse(vm.searchNoticeVisible.value)
            assertEquals(0, scans)
            assertEquals(Recovery.BluetoothSettings, (vm.state.value as G7ConnectionState.Error).recovery)

            repeat(2) { index ->
                vm.primaryAction(checks)
                assertTrue(vm.searchNoticeVisible.value)
                assertEquals(index, scans)
                vm.confirmSearch(checks)
                vm.confirmSearch(checks)
                runCurrent()
                assertFalse(vm.searchNoticeVisible.value)
                assertEquals(index + 1, scans)
            }
        } finally {
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test fun stopOrClearAfterEightMinutesClosesAndOldGenerationCannotConnect() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            for (clear in listOf(false, true)) {
                val late = MutableSharedFlow<SensorCandidate>(extraBufferCapacity = 1)
                val scanner = ManualSearchScanner(late)
                val f = ManualSearchFixture({ testScheduler.currentTime }, scanner)
                val vm = MainViewModel(scanner, f.connector, f.writer, f.machine)
                val store = ViewModelStore(); store.put("manual", vm)
                try {
                    vm.onPinChanged("0123"); vm.refresh(ConnectionPrerequisites(granted = true))
                    repeat(10) { vm.startDiscovery() }; runCurrent()
                    advanceTimeBy(480_000); runCurrent()
                    assertEquals(G7ConnectionState.Scanning, vm.state.value)
                    if (clear) store.clear() else vm.stop()
                    runCurrent()
                    late.emit(SensorCandidate("old", Any())); runCurrent()
                    assertEquals(G7ConnectionState.Idle, vm.state.value)
                    assertEquals(1, scanner.closes)
                    assertEquals(1, f.releases)
                    assertEquals(0, f.connections)
                    if (!clear) {
                        scanner.results = flow { awaitCancellation() }
                        vm.startDiscovery(); runCurrent()
                        late.emit(SensorCandidate("old", Any())); runCurrent()
                        assertEquals(G7ConnectionState.Scanning, vm.state.value)
                        assertEquals(0, f.connections)
                        vm.stop(); runCurrent()
                        assertEquals(2, f.releases)
                    }
                } finally { store.clear(); runCurrent() }
            }
        } finally { Dispatchers.resetMain() }
    }
}
