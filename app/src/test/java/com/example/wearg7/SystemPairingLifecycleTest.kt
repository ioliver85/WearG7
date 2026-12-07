package com.example.wearg7

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import com.example.wearg7.bluetooth.*
import com.example.wearg7.protocol.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SystemPairingLifecycleTest {
    private class Fixture(now: () -> Long, stage: ConnectionStage, timeout: Long) {
        val session = GlucoseSession(now)
        val continuePairing = CompletableDeferred<Unit>()
        val writer = CountingCredentialWriter()
        var connections = 0
        val scanner = object: TestCandidateScanner() {
            override suspend fun findSensor() = ScanOutcome.Unique(SensorCandidate("synthetic",Any()))
        }
        val connector = object: GattConnector {
            override suspend fun connect(candidate: SensorCandidate, progress: (ConnectionStage) -> Unit): SessionConnection {
                connections++; return session
            }
        }
        val machine = G7StateMachine(scanner,connector,writer,now=now,
            timeouts=ConnectionTimeouts(authenticationMs=timeout),automaticRecovery=false,
            pair={ _,_,attempt,change ->
                change(G7ConnectionState.AuthenticationProgress(stage))
                continuePairing.await()
                acceptedResult(attempt.attemptId)
            })
        val model = MainViewModel(scanner,connector,writer,machine)
    }

    private suspend fun TestScope.withModel(stage: ConnectionStage = ConnectionStage.Bonding,
        timeout: Long = 120_000, block: suspend TestScope.(Fixture) -> Unit) {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val fixture = Fixture({testScheduler.currentTime},stage,timeout)
        try {
            fixture.model.onHostStarted()
            fixture.model.onPinChanged("0123")
            fixture.model.refresh(ConnectionPrerequisites(granted=true))
            fixture.model.startDiscovery()
            runCurrent()
            assertTrue(fixture.model.state.value is G7ConnectionState.AuthenticationProgress)
            block(fixture)
        } finally {
            fixture.model.stop()
            fixture.model.viewModelScope.coroutineContext[Job]?.cancelAndJoin()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test fun systemDialogCanHideActivityAndReturnToSameAttempt() = runTest {
        withModel { f ->
            f.model.onHostStopped(); runCurrent()
            advanceTimeBy(5_000); runCurrent()
            assertEquals(0,f.session.closes)
            assertEquals(0,f.writer.saves)
            f.model.onHostStarted()
            f.continuePairing.complete(Unit); runCurrent()
            assertEquals(1,f.connections)
            assertEquals(1,f.writer.saves)
            assertEquals(1,f.session.requests)
            assertEquals(0,f.session.closes)
        }
    }

    @Test fun returnAfterBondFinishesUsesGraceInsteadOfCancelling() = runTest {
        withModel { f ->
            f.model.onHostStopped()
            f.continuePairing.complete(Unit); runCurrent()
            advanceTimeBy(999); runCurrent()
            assertEquals(0,f.session.closes)
            f.model.onHostStarted()
            advanceTimeBy(5_000); runCurrent()
            assertEquals(0,f.session.closes)
            assertEquals(1,f.connections)
        }
    }

    @Test fun remainingHiddenAfterPairingWindowStopsReceiving() = runTest {
        withModel { f ->
            f.model.onHostStopped()
            f.continuePairing.complete(Unit); runCurrent()
            advanceTimeBy(1_001); runCurrent()
            assertEquals(1,f.session.closes)
            advanceTimeBy(600_000); runCurrent()
            assertEquals(1,f.connections)
            assertEquals(1,f.session.requests)
        }
    }

    @Test fun stopOutsidePairingWindowStillCancelsImmediately() = runTest {
        withModel(ConnectionStage.VerifyingRemoteKey) { f ->
            f.model.onHostStopped(); runCurrent()
            assertEquals(1,f.session.closes)
            assertEquals(0,f.writer.saves)
        }
    }

    @Test fun cancelAndViewModelClearStillCloseDuringSystemDialog() = runTest {
        for (clear in listOf(false,true)) withModel(ConnectionStage.CertificateChallenge) { f ->
            f.model.onHostStopped(); runCurrent()
            assertEquals(0,f.session.closes)
            if(clear) ViewModelStore().apply { put("vm",f.model); clear() } else f.model.cancel()
            runCurrent()
            f.continuePairing.complete(Unit); advanceTimeBy(5_000); runCurrent()
            assertEquals(1,f.session.closes)
            assertEquals(0,f.writer.saves)
            assertEquals(0,f.session.requests)
        }
    }

    @Test fun systemDialogDoesNotExtendAuthenticationDeadline() = runTest {
        withModel(timeout=2_000) { f ->
            f.model.onHostStopped()
            advanceTimeBy(2_001); runCurrent()
            assertEquals(1,f.session.closes)
            assertEquals(0,f.writer.saves)
            assertEquals(FailureCategory.AuthenticationTimeout,(f.model.state.value as G7ConnectionState.Error).category)
            advanceTimeBy(1_001); runCurrent()
            assertEquals(1,f.connections)
        }
    }
}
