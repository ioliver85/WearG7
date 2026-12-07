package com.example.wearg7.protocol
import androidx.lifecycle.viewModelScope
import com.example.wearg7.MainViewModel
import com.example.wearg7.bluetooth.*
import com.example.wearg7.storage.CredentialWriter
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionAdmissionTest {
    @Test fun stopRecreationAndDestructionDoNotRestartWork() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var scans=0;var active=0
        val scanner=object:com.example.wearg7.support.TestCandidateScanner() {override suspend fun findSensor():ScanOutcome {scans++;active++;try {awaitCancellation()} finally {active--}}}
        val connector=object:GattConnector {override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection=error("unexpected")}
        val vm=MainViewModel(scanner,connector,CredentialWriter {})
        val store=androidx.lifecycle.ViewModelStore()
        store.put("connection",vm)
        try {
            vm.onPinChanged("0123");vm.primaryAction(ConnectionPrerequisites(granted=true))
            vm.confirmSearch(ConnectionPrerequisites(granted=true));runCurrent()
            assertEquals(1,active)
            vm.stop();runCurrent();assertEquals(0,active)
            vm.refresh(ConnectionPrerequisites(granted=true));runCurrent()
            assertEquals(1,scans) // Activity recreation/return retains VM but is not a connect action.
            vm.primaryAction(ConnectionPrerequisites(granted=true))
            vm.confirmSearch(ConnectionPrerequisites(granted=true));runCurrent();assertEquals(2,scans)
            store.clear();runCurrent();assertEquals(0,active)
            val fresh=MainViewModel(scanner,connector,CredentialWriter {})
            fresh.refresh(ConnectionPrerequisites(granted=true));runCurrent();assertEquals(2,scans)
            fresh.viewModelScope.cancel();runCurrent()
        } finally {store.clear();vm.viewModelScope.cancel();runCurrent();Dispatchers.resetMain()}
    }
    @Test fun rapidClicksHaveOneJobAndNoQueuedAttempt() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            var scans=0
            val scanner=object:com.example.wearg7.support.TestCandidateScanner() { override suspend fun findSensor():ScanOutcome { scans++; awaitCancellation() } }
            val connector=object:GattConnector { override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection = error("unexpected") }
            val vm=MainViewModel(scanner,connector,CredentialWriter {})
            vm.onPinChanged("0123"); vm.refresh(ConnectionPrerequisites(granted=true))
            repeat(10) {vm.startDiscovery()}; runCurrent(); assertEquals(1,scans)
            vm.onPinChanged("9999"); vm.cancel(); runCurrent()
            assertEquals(G7ConnectionState.Idle,vm.state.value)
            repeat(10) {vm.startDiscovery()}; runCurrent(); assertEquals(2,scans)
            vm.stop(); runCurrent(); vm.viewModelScope.cancel(); runCurrent()
        } finally { Dispatchers.resetMain() }
    }
}


