package com.example.wearg7.protocol
import com.example.wearg7.bluetooth.*
import com.example.wearg7.storage.*
import com.example.wearg7.support.FakeGattPlatform
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionAttemptTest {
    @Test fun authenticationBudgetDoesNotStopAtLocalMilestone() = runTest {
        val session = GattSession(FakeGattPlatform())
        val controller = machine(session, { _, _, _, change -> change(G7ConnectionState.StartingJPake); awaitCancellation() }, { testScheduler.currentTime })
        val job = launch { controller.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
        runCurrent(); advanceTimeBy(120_000); runCurrent()
        try {
            assertTrue("El hito no desarma los120s de autenticación", job.isCompleted)
            assertEquals(FailureCategory.AuthenticationTimeout, (controller.state.value as G7ConnectionState.Error).category)
        } finally { controller.cancel(); job.cancelAndJoin() }
    }
    @Test fun roundAndAuthenticationProgressSurvivePlatformFailureOrDisconnect() = runTest {
        val stages = listOf(
            G7ConnectionState.JPakeRound1 to ConnectionStage.Round1,
            G7ConnectionState.JPakeRound2 to ConnectionStage.Round2,
            G7ConnectionState.JPakeRound3 to ConnectionStage.Round3,
            G7ConnectionState.AuthenticationProgress(ConnectionStage.Confirming) to ConnectionStage.Confirming,
        )
        for ((state, expected) in stages) for (disconnect in listOf(false, true)) {
            val platform = FakeGattPlatform()
            val session = GattSession(platform)
            var saves = 0
            val controller = machine(session, { _, _, _, change ->
                change(G7ConnectionState.StartingJPake)
                change(state)
                if (disconnect) { session.failed(); awaitCancellation() }
                else throw IllegalStateException("Fallo sintético")
            }, { testScheduler.currentTime }, CredentialWriter { saves++ })
            val job = launch { controller.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
            runCurrent(); job.join()
            val error = controller.state.value as G7ConnectionState.Error
            assertEquals(expected, error.stage)
            assertEquals(if (disconnect) FailureCategory.Disconnected else FailureCategory.Platform, error.category)
            assertTrue(error.message.contains(expected.label()))
            assertEquals(0, saves)
            assertEquals(1, platform.closes)
        }
    }

    @Test fun oldCallbacksCannotChangeNewActiveAttempt() = runTest {
        val updates=mutableListOf<(G7ConnectionState)->Unit>()
        val progressCallbacks=mutableListOf<(ConnectionStage)->Unit>()
        val scanner=object:com.example.wearg7.support.TestCandidateScanner() {override suspend fun findSensor():ScanOutcome=ScanOutcome.Unique(SensorCandidate("synthetic",Any()))}
        val connector=object:GattConnector {override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection {
            progressCallbacks.add(progress)
            return GattSession(FakeGattPlatform()).also {it.open(progress)}
        }}
        var saves=0
        val m=G7StateMachine(scanner,connector,CredentialWriter {saves++},now={testScheduler.currentTime},pair={_,_,_,change ->
            updates.add(change);change(G7ConnectionState.StartingJPake);change(G7ConnectionState.JPakeRound1);awaitCancellation()
        },receiveGlucose=false)
        val first=launch {m.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();m.cancel();first.cancelAndJoin()
        val second=launch {m.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent()
        assertTrue(second.isActive)
        updates.first()(G7ConnectionState.DerivingSharedKey)
        progressCallbacks.first()(ConnectionStage.Services)
        assertEquals(G7ConnectionState.JPakeRound1,m.state.value)
        assertEquals(0,saves)
        m.cancel();second.cancelAndJoin()
    }
    @Test fun cancellationAtEveryStageClosesResourcesWithinBudget() = runTest {
        for(stage in ConnectionStage.entries.filter {it in listOf(ConnectionStage.Scanning,ConnectionStage.Connecting,ConnectionStage.Services,ConnectionStage.Preparing,ConnectionStage.Authentication)}) {
            val p=FakeGattPlatform().apply {automatic=stage !in listOf(ConnectionStage.Connecting,ConnectionStage.Services)}
            var scans=0
            val scanner=object:com.example.wearg7.support.TestCandidateScanner() {override suspend fun findSensor():ScanOutcome {
                scans++
                try {if(stage==ConnectionStage.Scanning) awaitCancellation();return ScanOutcome.Unique(SensorCandidate("s",Any()))} finally {scans--}
            }}
            var session:GattSession?=null
            val connector=object:GattConnector {override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection {
                val s=GattSession(p);session=s
                try {s.open(progress);if(stage==ConnectionStage.Preparing)p.automatic=false;return s} catch(e:Exception) {s.close();throw e}
            }}
            val m=G7StateMachine(scanner,connector,CredentialWriter {error("unexpected save")},now={testScheduler.currentTime},pair={_,_,_,change ->change(G7ConnectionState.StartingJPake);awaitCancellation()},receiveGlucose=false)
            val job=launch {m.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
            runCurrent()
            if(stage==ConnectionStage.Services) {session!!.connected();runCurrent()}
            val before=testScheduler.currentTime
            m.cancel();job.cancelAndJoin()
            assertTrue(testScheduler.currentTime-before<=2_000)
            assertEquals(0,scans)
            assertEquals(if(stage==ConnectionStage.Scanning)0 else 1,p.closes)
            assertEquals(0,session?.pendingCount ?: 0)
            assertEquals(G7ConnectionState.Idle,m.state.value)
        }
    }
    @Test fun milestoneDeadlineAndCancellationHaveOneWinner() = runTest {
        for(cancelFirst in listOf(false,true)) {
            var clock=0L
            val trigger=CompletableDeferred<Unit>()
            val s=GattSession(FakeGattPlatform())
            val m=machine(s,{_,_,_,_ ->awaitCancellation()},{clock},beforeMilestone={trigger.await()})
            val job=launch {m.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
            runCurrent();clock=60_000
            if(cancelFirst) {m.cancel();job.cancel()}
            trigger.complete(Unit);runCurrent()
            advanceTimeBy(60_000);runCurrent();job.join()
            assertNotEquals(InitialOutcome.AuthenticationStarted,m.initialOutcome)
            assertEquals(0,s.pendingCount)
            assertTrue(m.state.value is G7ConnectionState.Error || m.state.value == G7ConnectionState.Idle)
        }
    }
    @Test fun cancellationDoesNotWaitForNonCooperativePreparation() = runBlocking {
        heldPreparation(initialTimeout=false)
    }
    @Test fun authenticationDeadlineIncludesNonCooperativeSessionCreation() = runBlocking {
        heldPreparation(initialTimeout=true)
    }
    private suspend fun heldPreparation(initialTimeout:Boolean) = coroutineScope {
        val ready=CompletableDeferred<Unit>()
        val release=java.util.concurrent.CountDownLatch(1)
        val finished=CompletableDeferred<Unit>()
        val synthetic=com.example.wearg7.crypto.G7JPake.createSession()
        val engine=G7PairingEngine(preparation=SessionPreparation(),createSession={
            ready.complete(Unit)
            var waiting=true
            while(waiting) try {release.await();waiting=false} catch(_:InterruptedException) { /* model non-cooperative native math */ }
            finished.complete(Unit)
            synthetic
        })
        var saves=0
        val p=FakeGattPlatform(); val session=GattSession(p)
        val scanner=object:com.example.wearg7.support.TestCandidateScanner() {override suspend fun findSensor():ScanOutcome=ScanOutcome.Unique(SensorCandidate("synthetic",Any()))}
        val connector=object:GattConnector {override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection {session.open(progress);return session}}
        val m=G7StateMachine(scanner,connector,CredentialWriter {saves++},ConnectionTimeouts(authenticationMs=if(initialTimeout) 250 else 120_000),pair={transport,pin,auth,change -> engine.authenticate(transport,pin,null,null,auth,transport.bondController,change)},receiveGlucose=false)
        val job=launch {m.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        try {
            withTimeout(2_000) {ready.await()}
            if(!initialTimeout) {m.cancel();job.cancel()}
            withTimeout(1_000) {job.join()}
            assertEquals(1,p.closes)
            assertEquals(0,saves)
            if(initialTimeout) assertTrue(m.state.value is G7ConnectionState.Error)
            else assertEquals(G7ConnectionState.Idle,m.state.value)
        } finally {release.countDown();job.cancelAndJoin();withTimeout(2_000) {finished.await()}}
        assertEquals(0,saves)
        assertFalse(m.state.value is G7ConnectionState.SharedKeyReady)
    }
    @Test fun sameControllerCanCancelAndRetryTenTimes() = runTest {
        var active: GattSession? = null
        val platforms = mutableListOf<FakeGattPlatform>()
        val scanner = object:com.example.wearg7.support.TestCandidateScanner() { override suspend fun findSensor():ScanOutcome = ScanOutcome.Unique(SensorCandidate("synthetic",Any())) }
        val connector = object:GattConnector {
            override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection {
                val p=FakeGattPlatform(); platforms.add(p)
                val session=GattSession(p); active=session; session.open(progress); return session
            }
        }
        val m=G7StateMachine(scanner,connector,CredentialWriter {error("cancelled attempt saved")},now={testScheduler.currentTime},pair={_,_,_,change -> change(G7ConnectionState.StartingJPake); awaitCancellation()},receiveGlucose=false)
        repeat(10) {
            val job=launch {m.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
            runCurrent(); m.cancel(); job.cancelAndJoin()
            active?.connected(); active?.failed()
            assertEquals(G7ConnectionState.Idle,m.state.value)
        }
        assertEquals(10,platforms.size)
        assertTrue(platforms.all {it.closes==1})
    }
    private val candidate=SensorCandidate("synthetic",Any())
    @Test fun invalidCodeAndMissingPermissionsNeverScan() = runTest {
        var scans=0
        val scanner=object:com.example.wearg7.support.TestCandidateScanner() { override suspend fun findSensor():ScanOutcome { scans++; return ScanOutcome.NotFound } }
        val connector=object:GattConnector { override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection = error("must not connect") }
        val m=G7StateMachine(scanner,connector,CredentialWriter {},receiveGlucose=false)
        m.startDiscovery("١٢٣٤",ConnectionPrerequisites(granted=true)); m.startDiscovery("0123",ConnectionPrerequisites())
        assertEquals(0,scans); assertTrue(m.state.value is G7ConnectionState.Error)
    }
    @Test fun globalDeadlineCoversGapBeforeMilestone() = runTest {
        val p=FakeGattPlatform(); val s=GattSession(p)
        val m=machine(s,{_,_,_,_ -> error("No debe empezar J-PAKE") }, {testScheduler.currentTime},beforeMilestone={delay(60_001)})
        val job=launch { m.startDiscovery("0123",ConnectionPrerequisites(granted=true)) }
        advanceTimeBy(60_000); runCurrent(); job.join()
        assertEquals(InitialOutcome.Failed,m.initialOutcome)
        assertEquals(1,p.closes); assertEquals(AttemptCompletion.Failed,m.completion)
    }
    @Test fun roundsContinueBeyondInitialDeadlineAfterMilestone() = runTest {
        val p=FakeGattPlatform(); val s=GattSession(p)
        val m=machine(s,{_,_,auth,change -> change(G7ConnectionState.StartingJPake); delay(61_000); com.example.wearg7.support.acceptedResult(auth.attemptId) }, {testScheduler.currentTime})
        m.startDiscovery("0123",ConnectionPrerequisites(granted=true))
        assertEquals(InitialOutcome.AuthenticationStarted,m.initialOutcome)
        assertEquals(AttemptCompletion.AuthenticationAccepted,m.completion); assertEquals(1,p.closes)
    }
    @Test fun cancelTenCyclesAndDiscardOldEvents() = runTest {
        repeat(10) {
            val p=FakeGattPlatform(); val s=GattSession(p)
            val m=machine(s,{_,_,_,change -> change(G7ConnectionState.StartingJPake); awaitCancellation() }, {testScheduler.currentTime})
            val job=launch { m.startDiscovery("0123",ConnectionPrerequisites(granted=true)) }
            runCurrent(); m.cancel(); job.cancelAndJoin(); s.connected(); s.failed()
            assertEquals(1,p.closes); assertEquals(0,s.pendingCount)
            assertEquals(G7ConnectionState.Idle,m.state.value)
        }
    }
    @Test fun disconnectWhileReceivingCancelsImmediatelyAndDoesNotSave() = runTest {
        val p=FakeGattPlatform(); val s=GattSession(p); var saves=0
        val m=machine(s,{_,_,_,change -> change(G7ConnectionState.StartingJPake); awaitCancellation() }, {testScheduler.currentTime},CredentialWriter {saves++})
        val job=launch { m.startDiscovery("0123",ConnectionPrerequisites(granted=true)) }
        runCurrent(); s.failed(); runCurrent(); job.join()
        assertEquals(0L,testScheduler.currentTime); assertEquals(0,saves)
        assertEquals(InitialOutcome.AuthenticationStarted,m.initialOutcome); assertEquals(AttemptCompletion.Failed,m.completion)
    }
    private fun machine(s:GattSession,pair:suspend(SessionConnection,String,AuthenticationAttempt,(G7ConnectionState)->Unit)->AuthenticatedSessionResult,now:()->Long,writer:CredentialWriter=CredentialWriter { com.example.wearg7.support.completePublication(it) },beforeMilestone:suspend()->Unit={}):G7StateMachine {
        val scanner=object:com.example.wearg7.support.TestCandidateScanner() { override suspend fun findSensor():ScanOutcome = ScanOutcome.Unique(candidate) }
        val connector=object:GattConnector { override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection {
            s.open(progress)
            return object:SessionConnection by s { override suspend fun prepareAuthentication() { s.prepareAuthentication(); beforeMilestone() } }
        } }
        return G7StateMachine(scanner,connector,writer,now=now,pair=pair,receiveGlucose=false)
    }
}





