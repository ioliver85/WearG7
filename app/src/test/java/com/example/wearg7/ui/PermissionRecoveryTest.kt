package com.example.wearg7.ui
import androidx.lifecycle.viewModelScope
import com.example.wearg7.MainViewModel
import com.example.wearg7.bluetooth.*
import com.example.wearg7.protocol.*
import com.example.wearg7.storage.CredentialWriter
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class PermissionRecoveryTest {
    @Test fun unavailableBluetoothIsExplainedByScreenAction() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var scans=0
        val scanner=object:com.example.wearg7.support.TestCandidateScanner() {override suspend fun findSensor():ScanOutcome {scans++;return ScanOutcome.NotFound}}
        val connector=object:GattConnector {override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection=error("unexpected")}
        val vm=MainViewModel(scanner,connector,CredentialWriter {})
        try {
            vm.onPinChanged("0123")
            assertNull(vm.primaryAction(ConnectionPrerequisites(granted=true,available=false)))
            assertTrue(vm.state.value is G7ConnectionState.Error)
            assertEquals(Recovery.None,(vm.state.value as G7ConnectionState.Error).recovery)
            assertEquals(0,scans)
        } finally {vm.viewModelScope.cancel();runCurrent();Dispatchers.resetMain()}
    }
    @Test fun settingsAreOfferedOnlyAfterExplainingCurrentBlock() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val scanner=object:com.example.wearg7.support.TestCandidateScanner() {override suspend fun findSensor():ScanOutcome=error("must not scan")}
        val connector=object:GattConnector {override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection=error("unexpected")}
        val vm=MainViewModel(scanner,connector,CredentialWriter {})
        try {
            vm.onPinChanged("0123")
            for(checks in listOf(ConnectionPrerequisites(granted=true,enabled=false),ConnectionPrerequisites(granted=true,locationEnabled=false),ConnectionPrerequisites(requestedBefore=true))) {
                vm.edit()
                assertNull(vm.primaryAction(checks))
                assertTrue(vm.state.value is G7ConnectionState.Error)
                assertEquals(checks.failure()?.recovery,vm.primaryAction(checks))
            }
        } finally {vm.viewModelScope.cancel();runCurrent();Dispatchers.resetMain()}
    }
    @Test fun grantConsumesIntentOnceAndReturnFromSettingsDoesNotStart() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var scans=0
            val scanner=object:com.example.wearg7.support.TestCandidateScanner() { override suspend fun findSensor():ScanOutcome {scans++; return ScanOutcome.NotFound} }
            val connector=object:GattConnector { override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection = error("unexpected") }
            val vm=MainViewModel(scanner,connector,CredentialWriter {})
            vm.onPinChanged("0123"); assertTrue(vm.needsPermissionRequest())
            vm.onHostStopped()
            val granted = ConnectionPrerequisites(granted = true)
            vm.permissionResult(granted)
            vm.onHostStarted()
            runCurrent()
            assertTrue(vm.searchNoticeVisible.value)
            assertEquals(0, scans)
            vm.dismissSearchNotice()
            assertEquals(G7ConnectionState.Idle, vm.state.value)
            assertFalse(vm.searchNoticeVisible.value)
            vm.permissionResult(granted)
            assertFalse(vm.searchNoticeVisible.value)
            assertEquals(0, scans)
            vm.primaryAction(granted)
            vm.confirmSearch(granted)
            runCurrent()
            assertEquals(1, scans)
            vm.refresh(ConnectionPrerequisites(granted=true)); runCurrent(); assertEquals(1,scans)
            vm.edit(); vm.refresh(ConnectionPrerequisites())
            assertTrue(vm.needsPermissionRequest()); vm.permissionResult(ConnectionPrerequisites(requestedBefore=true))
            vm.refresh(ConnectionPrerequisites(granted=true)); runCurrent(); assertEquals(1,scans)
            vm.cancel(); vm.viewModelScope.cancel(); runCurrent()
        } finally { Dispatchers.resetMain() }
    }
    @Test fun recoveryIsTypedAndServicesStayBusy() {
        val ui=G7ConnectionState.Error("Mensaje sin palabra técnica",Recovery.BluetoothSettings).toUiState("0123",true)
        assertTrue(ui.showBluetoothSettings)
        assertTrue(G7ConnectionState.DexcomServicesReady(null,"synthetic").toUiState("0123",true).isBusy)
    }
}


