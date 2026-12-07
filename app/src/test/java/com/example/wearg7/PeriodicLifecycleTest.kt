package com.example.wearg7
import com.example.wearg7.bluetooth.*
import com.example.wearg7.protocol.*
import com.example.wearg7.storage.*
import com.example.wearg7.service.FollowupSessionStore
import com.example.wearg7.support.*
import com.example.wearg7.ui.*
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class PeriodicLifecycleTest {
    @Test fun restoringFollowupInvalidatesManualSearchAndConsumesBlockedPermissionResult() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val sessions = FollowupSessionStore(scope = this)
        val scanner = object : TestCandidateScanner() {
            override suspend fun findSensor(): ScanOutcome = error("unexpected manual scan")
        }
        val connector = object : GattConnector {
            override suspend fun connect(candidate: SensorCandidate, progress: (ConnectionStage) -> Unit): SessionConnection =
                error("unexpected manual connection")
        }
        val closed = CompletableDeferred<Unit>()
        var restorationId: String? = null
        val vm = MainViewModel(scanner, connector, CredentialWriter {}, sessions = sessions,
            launchRestore = { restorationId = sessions.claimRestore(closed) })
        val store = ViewModelStore()
        store.put("manual", vm)
        try {
            val granted = ConnectionPrerequisites(granted = true)
            vm.onPinChanged("0123")
            vm.primaryAction(granted)
            assertTrue(vm.searchNoticeVisible.value)
            vm.refresh(ConnectionPrerequisites())
            assertTrue(vm.needsPermissionRequest())

            sessions.attachIntent(FollowupIntent(FollowupMode.Active, "reference")) { true }
            assertTrue(vm.restoreFollowup())
            val id = checkNotNull(restorationId)
            assertFalse(vm.searchNoticeVisible.value)
            vm.confirmSearch(granted)
            vm.permissionResult(granted)
            assertFalse(vm.searchNoticeVisible.value)

            sessions.release(id)
            closed.complete(Unit)
            vm.permissionResult(granted)
            runCurrent()
            assertFalse(vm.searchNoticeVisible.value)
        } finally {
            closed.complete(Unit)
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test fun coldRestoreIsExclusiveAndRequiresTheSameConfirmedPublication() = runTest {
        val sensor = ConfirmedSensor("synthetic", "reference")
        val sessions = FollowupSessionStore(scope = this)
        sessions.attachIntent(FollowupIntent(FollowupMode.Active, sensor.reference)) { true }
        val completion = CompletableDeferred<Unit>()
        val id = checkNotNull(sessions.claimRestore(completion))
        assertNull(sessions.claimRestore(CompletableDeferred()))
        assertNull(sessions.restoreDelivery(id, ConfirmedSensor(sensor.endpoint, "replacement")))
        val delivery = checkNotNull(sessions.restoreDelivery(id, sensor))
        assertEquals(FollowupSessionStore.Origin.Restore, delivery.origin)
        assertEquals("", delivery.code)
        assertNull(delivery.seed.firstReading)
        sessions.release(id)
        assertFalse(sessions.canRestore)
        completion.complete(Unit)
        assertTrue(sessions.canRestore)
    }

    @Test fun bluetoothWaitKeepsOwnershipUntilDurablePauseAndCleanup() = runTest {
        val sensor = ConfirmedSensor("synthetic", "reference")
        var durable = FollowupIntent(FollowupMode.Active, sensor.reference)
        val sessions = FollowupSessionStore(scope = this)
        sessions.attachIntent(durable) { durable = it; true }
        val completion = CompletableDeferred<Unit>()
        val id = checkNotNull(sessions.claimRestore(completion))
        assertNotNull(sessions.restoreDelivery(id, sensor))
        sessions.waitingForBluetooth()
        assertEquals(Recovery.BluetoothSettings, sessions.state.value?.recovery)
        assertNull(sessions.claimRestore(CompletableDeferred()))
        sessions.cancelService = { completion.complete(Unit) }
        sessions.pause { }
        runCurrent()
        assertEquals(FollowupMode.Paused, durable.mode)
        assertEquals(sensor.reference, durable.reference)
        assertEquals(PeriodicPhase.Paused, sessions.state.value?.phase)
        assertNull(sessions.restoreDelivery(id, sensor))
        val restarted = FollowupSessionStore(initiallyPaused = true, scope = this)
        restarted.attachIntent(durable) { true }
        assertNull(restarted.claimRestore(CompletableDeferred()))
    }

    @Test fun failedFirstActivationDoesNotMakeTheSensorRecoverable() = runTest {
        val sessions = FollowupSessionStore(scope = this)
        val sensor = ConfirmedSensor("synthetic", "reference")
        sessions.attachIntent(FollowupIntent(FollowupMode.Inactive)) { false }
        val id = checkNotNull(sessions.offer(FollowupSeed(1, RecoveryTarget(sensor.endpoint, 1), periodicReading()), "0123"))
        val delivery = checkNotNull(sessions.claim(id))
        assertFalse(sessions.bindActive(delivery, sensor))
        sessions.release(id)
        assertFalse(sessions.canRestore)
    }

    private fun coordinator(runner:FollowupSessionPort, now:()->Long) = PeriodicGlucoseCoordinator(
        FollowupSeed(1,RecoveryTarget("synthetic",1),periodicReading(time=now())),runner,now,{ConnectionPrerequisites(granted=true)})
    @Test fun stopWaitingOrInFlightPreventsLatePublicationAndFurtherAcquisition()=runTest {
        repeat(2) { inFlight ->
            var calls=0;var cleanup=0
            val c=coordinator(FollowupSessionPort {_,_,_,_,_-> calls++;try {awaitCancellation()} finally {cleanup++}}, {testScheduler.currentTime})
            val j=launch{c.run("0123")};runCurrent()
            if(inFlight==1){advanceTimeBy(300000);runCurrent()}
            c.stop();j.join();val count=calls;advanceTimeBy(600000);runCurrent()
            assertEquals(count,calls);assertEquals(inFlight,cleanup);assertEquals(PeriodicPhase.Stopped,c.state.value.phase)
        }
    }
    @Test fun viewModelRequiresDrawAndKeepsRecoveryWhenHiddenUntilStopped()=runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val store=ViewModelStore()
        var calls=0;var releases=0;var recoveryClosed=0
        val first=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet())
        val scanner=object:TestCandidateScanner(){override suspend fun findSensor()=ScanOutcome.Unique(SensorCandidate("synthetic",Any()))}
        val connector=object:GattConnector{override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit)=first}
        val writer=object:CredentialWriter {
            override suspend fun publish(publication:ConfirmedPublication){completePublication(publication)}
            override fun release(){releases++}
        }
        val sessions = FollowupSessionStore()
        val runner = FollowupSessionPort { _, _, _, _, _ ->
            calls++
            if (calls == 1) FollowupResult.NoProgress
            else try { awaitCancellation() } finally { recoveryClosed++ }
        }
        val vm=MainViewModel(scanner,connector,writer,now={testScheduler.currentTime},
            sessions=sessions, launchFollowup={ id ->
                val delivery = checkNotNull(sessions.claim(id))
                backgroundScope.launch {
                    sessions.run(delivery, PeriodicGlucoseCoordinator(delivery.seed, runner,
                        { testScheduler.currentTime }, { ConnectionPrerequisites(granted=true) }))
                }
            },
            initialMachineFactory={tracked -> G7StateMachine(tracked,connector,writer,now={testScheduler.currentTime},pair={_,_,a,_->acceptedResult(a.attemptId)},automaticRecovery=false)})
        store.put("vm",vm)
        try {
            vm.onPinChanged("0123");vm.refresh(ConnectionPrerequisites(granted=true));vm.startDiscovery();runCurrent()
            assertEquals(1,first.closes);assertEquals(1,releases);assertEquals(0,calls);assertNull(vm.periodic.value)
            val r=(vm.state.value as G7ConnectionState.Glucose).presentation.latestReading!!
            vm.firstReadingPresented(vm.readingGeneration.value,r);runCurrent();assertNotNull(vm.periodic.value)
            vm.startDiscovery();runCurrent();assertEquals(1,first.requests)
            vm.onHostStopped();advanceTimeBy(300000);runCurrent();assertEquals(1,calls)
            vm.onHostFinished();advanceTimeBy(285_000);runCurrent();vm.onHostStarted()
            val recreated = MainViewModel(scanner, connector, writer, sessions = sessions)
            store.put("recreated", recreated)
            assertEquals(2,calls);assertSame(r,recreated.periodic.value!!.latestReading)
            assertEquals(PeriodicPhase.Recovering,vm.periodic.value!!.phase)
            vm.stopFollowup();runCurrent()
            assertEquals(1,recoveryClosed)
            assertEquals(PeriodicPhase.Stopped,vm.periodic.value!!.phase)
        } finally {store.clear();runCurrent();Dispatchers.resetMain()}
    }
    @Test fun acceptedBRejectsLateAckOfAAndRejectedStartKeepsGeneration()=runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler));val store=ViewModelStore()
        val sessions=java.util.ArrayDeque(listOf(
            GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet(),writeDelay=4000),
            GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet(sequence=2))))
        val scanner=object:TestCandidateScanner(){override suspend fun findSensor()=ScanOutcome.Unique(SensorCandidate("synthetic",Any()))}
        val connector=object:GattConnector{override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit)=sessions.removeFirst()}
        val writer=CredentialWriter{completePublication(it)};var calls=0
        val followup = FollowupSessionStore()
        val vm=MainViewModel(scanner,connector,writer,now={testScheduler.currentTime},
            sessions=followup, launchFollowup={ id ->
                val delivery = checkNotNull(followup.claim(id))
                val runner = FollowupSessionPort { _, _, _, _, _ -> calls++; FollowupResult.NoProgress }
                backgroundScope.launch {
                    followup.run(delivery, PeriodicGlucoseCoordinator(delivery.seed, runner,
                        { testScheduler.currentTime }, { ConnectionPrerequisites(granted=true) }))
                }
            },
            initialMachineFactory={tracked->G7StateMachine(tracked,connector,writer,now={testScheduler.currentTime},pair={_,_,a,_->acceptedResult(a.attemptId)},automaticRecovery=false)})
        store.put("vm",vm)
        try {
            vm.onPinChanged("0123");vm.refresh(ConnectionPrerequisites(granted=true));vm.startDiscovery();runCurrent()
            val a=vm.readingGeneration.value;vm.startDiscovery();assertEquals(a,vm.readingGeneration.value)
            advanceTimeBy(4000);runCurrent()
            val ar=(vm.state.value as G7ConnectionState.Glucose).presentation.latestReading!!
            assertNull(vm.periodic.value)
            vm.startDiscovery();runCurrent();val b=vm.readingGeneration.value;assertTrue(b>a)
            val br=(vm.state.value as G7ConnectionState.Glucose).presentation.latestReading!!
            vm.firstReadingPresented(a,ar);runCurrent();assertNull(vm.periodic.value);assertEquals(0,calls)
            vm.firstReadingPresented(b,br);runCurrent();assertSame(br,vm.periodic.value!!.latestReading)
            vm.stop();runCurrent();assertEquals(PeriodicPhase.Stopped,vm.periodic.value!!.phase);assertEquals(G7ConnectionState.Idle,vm.state.value)
        } finally {store.clear();runCurrent();Dispatchers.resetMain()}
    }
    @Test fun stoppedActionTracksStorageAndCurrentPrerequisites() {
        fun action(reason: Recovery, storage: StorageStatus, issue: Recovery? = null) =
            stoppedFollowupAction(reason, storage, issue)

        assertNull(action(Recovery.Retry, StorageStatus.Pending))
        assertNull(action(Recovery.Retry, StorageStatus.Unresolved))
        assertEquals(Recovery.Retry, action(Recovery.Retry, StorageStatus.PreviousRecovered))
        assertEquals(Recovery.BluetoothSettings, action(Recovery.Retry, StorageStatus.Ready, Recovery.BluetoothSettings))
        assertEquals(Recovery.Retry, action(Recovery.BluetoothSettings, StorageStatus.Ready))
        assertEquals(Recovery.EditCode, action(Recovery.EditCode, StorageStatus.Ready))
        assertNull(action(Recovery.None, StorageStatus.Ready))
    }

    @Test fun failedPromotionReleasesDeliveryAndKeepsReading() {
        val sessions = FollowupSessionStore()
        val first = periodicReading()
        val seed = FollowupSeed(1, RecoveryTarget("synthetic", 1), first)
        val id = checkNotNull(sessions.offer(seed, "0123"))
        assertNotNull(sessions.claim(id))
        assertNull(sessions.claim(id))
        sessions.fail(id, "No se pudo activar el seguimiento.")
        assertFalse(sessions.busy)
        assertSame(first, sessions.state.value!!.latestReading)
        assertEquals(PeriodicPhase.Stopped, sessions.state.value!!.phase)
        assertNotEquals(id, sessions.offer(seed, "0123"))
    }

    @Test fun stoppingBlocksNewSessionUntilCleanupAndOldActionCannotStopIt() = runTest {
        val sessions = FollowupSessionStore()
        val seed = FollowupSeed(1, RecoveryTarget("synthetic", 1), periodicReading())
        val id = checkNotNull(sessions.offer(seed, "0123"))
        val delivery = checkNotNull(sessions.claim(id))
        var closed = false
        val runner = FollowupSessionPort { _, _, _, _, _ ->
            try { awaitCancellation() } finally {
                withContext(NonCancellable) { delay(5_000); closed = true }
            }
        }
        val job = launch { sessions.run(delivery, coordinator(runner) { testScheduler.currentTime }) }
        advanceTimeBy(300_000)
        runCurrent()
        sessions.stop(id)
        sessions.stop(id)
        assertEquals(PeriodicPhase.Stopping, sessions.state.value!!.phase)
        assertNull(sessions.offer(seed, "0123"))
        advanceTimeBy(5_000)
        job.join()
        assertTrue(closed)
        assertEquals(PeriodicPhase.Stopped, sessions.state.value!!.phase)
        val nextId = checkNotNull(sessions.offer(seed, "0123"))
        sessions.stop(id)
        assertNotNull(sessions.claim(nextId))
    }

    @Test fun failedResumeRestoresDurablePauseAndExplicitRetryCanConfirm() = runTest {
        var saved = true
        var writes = 0
        val sessions = FollowupSessionStore(true, { value -> saved = value; writes++; true }, backgroundScope)
        sessions.resume(1, { "synthetic" }) { throw IllegalStateException() }
        assertTrue(saved)
        assertEquals(0, writes)
        assertEquals(PeriodicPhase.Paused, sessions.state.value?.phase)
        assertTrue(sessions.state.value!!.detail.isNotBlank())
        val reopened = FollowupSessionStore(saved)
        assertEquals(PeriodicPhase.Paused, reopened.state.value?.phase)
        assertNull(reopened.offer(FollowupSeed(1, RecoveryTarget("synthetic", 1), periodicReading()), "0123"))
        var delivery: FollowupSessionStore.Delivery? = null
        sessions.resume(2, { "synthetic" }) { delivery = sessions.claim(it) }
        sessions.resume(3, { error("duplicate") }) { error("duplicate") }
        assertTrue(saved)
        assertEquals("synthetic", delivery?.seed?.target?.endpointKey)
        assertNull(delivery?.seed?.firstReading)
        assertTrue(sessions.confirmResume(checkNotNull(delivery)))
        assertFalse(saved)
        assertEquals(1, writes)
    }

    @Test fun resumeWriteFailureKeepsPauseAndReleasesDeliveryForRetry() = runTest {
        val sessions = FollowupSessionStore(true, { false }, backgroundScope)
        val closed = CompletableDeferred<Unit>()
        var delivery: FollowupSessionStore.Delivery? = null
        sessions.resume(1, { "synthetic" }) { delivery = sessions.claim(it, closed) }
        assertFalse(sessions.confirmResume(checkNotNull(delivery)))
        assertEquals(PeriodicPhase.Resuming, sessions.state.value?.phase)
        closed.complete(Unit)
        sessions.resumeFailed("No se pudo guardar la reanudación.")
        assertEquals(PeriodicPhase.Paused, sessions.state.value?.phase)
        assertFalse(sessions.busy)
    }

    @Test fun pauseDuringResumeAwaitsAcquisitionAndServiceAndRejectsLateReading() = runTest {
        var persisted = true
        val sessions = FollowupSessionStore(true, { persisted = it; true }, backgroundScope)
        val closed = CompletableDeferred<Unit>()
        var delivery: FollowupSessionStore.Delivery? = null
        sessions.resume(1, { "synthetic" }) { delivery = sessions.claim(it, closed) }
        sessions.resume(2, { error("duplicate") }) { error("duplicate") }
        val active = checkNotNull(delivery)
        assertTrue(sessions.confirmResume(active))
        val finishAcquisition = CompletableDeferred<Unit>()
        var attempts = 0
        var published = 0
        val coordinator = PeriodicGlucoseCoordinator(active.seed, FollowupSessionPort { _, _, _, _, _ ->
            attempts++
            withContext(NonCancellable) { finishAcquisition.await() }
            FollowupResult.Candidate(periodicReading(testScheduler.currentTime))
        }, { testScheduler.currentTime }, { ConnectionPrerequisites(granted = true) },
            onReadingAdmitted = { _, _, _ -> published++ })
        val job = launch { sessions.run(active, coordinator) }
        runCurrent()
        assertEquals(1, attempts)
        sessions.pause {}
        sessions.pause { error("duplicate") }
        runCurrent()
        assertTrue(persisted)
        assertEquals(PeriodicPhase.Pausing, sessions.state.value?.phase)
        finishAcquisition.complete(Unit)
        job.join()
        assertEquals(PeriodicPhase.Pausing, sessions.state.value?.phase)
        closed.complete(Unit)
        runCurrent()
        assertEquals(PeriodicPhase.Paused, sessions.state.value?.phase)
        assertNull(sessions.state.value?.latestReading)
        assertEquals(0, published)
        assertEquals(1, attempts)
    }

    @Test fun pauseInvalidatesUnclaimedDeliveryAndSurvivesReopening() = runTest {
        var saved = false
        val sessions = FollowupSessionStore(false, { saved = it; true }, backgroundScope)
        val seed = FollowupSeed(1, RecoveryTarget("synthetic", 1), periodicReading())
        val id = checkNotNull(sessions.offer(seed, "0123"))
        sessions.pause {}
        runCurrent()
        assertTrue(saved)
        assertNull(sessions.claim(id))
        assertSame(seed.firstReading, sessions.state.value?.latestReading)
        val reopened = FollowupSessionStore(saved)
        assertNull(reopened.state.value?.latestReading)
        assertEquals(PeriodicPhase.Paused, reopened.state.value?.phase)
        assertNull(reopened.offer(seed, "0123"))
    }

    @Test fun claimedDeliveryCannotRunAfterPauseAndPersistenceFailureCanBeRetried() = runTest {
        var saveSucceeds = false
        val sessions = FollowupSessionStore(false, { saveSucceeds }, backgroundScope)
        val seed = FollowupSeed(1, RecoveryTarget("synthetic", 1), periodicReading())
        val closed = CompletableDeferred<Unit>()
        val delivery = checkNotNull(sessions.claim(checkNotNull(sessions.offer(seed, "0123")), closed))
        sessions.pause {}
        runCurrent()
        assertEquals(PeriodicPhase.Pausing, sessions.state.value?.phase)
        val forbidden = FollowupSessionPort { _, _, _, _, _ -> error("No iniciar una entrega cancelada") }
        sessions.run(delivery, coordinator(forbidden) { testScheduler.currentTime })
        closed.complete(Unit)
        runCurrent()
        assertEquals(PeriodicPhase.PauseFailed, sessions.state.value?.phase)
        saveSucceeds = true
        sessions.pause {}
        runCurrent()
        assertEquals(PeriodicPhase.Paused, sessions.state.value?.phase)
    }

    @Test fun revokedPermissionsStopWithoutRestartOrNewData()=runTest {
        var allowed=true;var calls=0
        val c=PeriodicGlucoseCoordinator(FollowupSeed(1,RecoveryTarget("synthetic",1),periodicReading()),
            FollowupSessionPort {_,_,_,_,_->calls++;FollowupResult.NoProgress},{testScheduler.currentTime},{ConnectionPrerequisites(granted=allowed)})
        launch{c.run("0123")};runCurrent();allowed=false;advanceTimeBy(300000);runCurrent()
        assertEquals(0,calls);assertEquals(PeriodicPhase.Stopped,c.state.value.phase)
        assertTrue(c.state.value.detail.contains("permisos"))
    }
    @Test fun nonCooperativeLateResponseCannotReplaceReadingAfterStop()=runTest {
        val first=periodicReading();var calls=0
        val c=PeriodicGlucoseCoordinator(FollowupSeed(1,RecoveryTarget("synthetic",1),first),FollowupSessionPort {_,_,_,_,_->
            calls++;withContext(NonCancellable){delay(5000)};FollowupResult.Candidate(periodicReading(testScheduler.currentTime,1300,2))
        },{testScheduler.currentTime},{ConnectionPrerequisites(granted=true)})
        val j=launch{c.run("0123")};advanceTimeBy(285_000);runCurrent();assertEquals(1,calls)
        c.stop();advanceTimeBy(5000);runCurrent();j.join()
        assertSame(first,c.state.value.latestReading);assertEquals(PeriodicPhase.Stopped,c.state.value.phase)
        advanceTimeBy(600000);runCurrent();assertEquals(1,calls)
    }
}
