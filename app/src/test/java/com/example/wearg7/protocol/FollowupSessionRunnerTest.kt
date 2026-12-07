package com.example.wearg7.protocol
import com.example.wearg7.bluetooth.*
import com.example.wearg7.logging.TraceContext
import com.example.wearg7.storage.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class FollowupSessionRunnerTest {
    @Test fun directedSessionClosesBeforeReleaseAndWaitsForConfirmation()=runTest {
        var searches=0;var releases=0;var acquired=0
        val session=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet(),writeDelay=4000)
        val scanner=object:TestCandidateScanner(){
            override suspend fun findSensor():ScanOutcome=error("No libre")
            override suspend fun findSensor(target:RecoveryTarget):ScanOutcome {searches++;assertEquals("synthetic",target.endpointKey);return ScanOutcome.Unique(SensorCandidate("synthetic",Any()))}
        }
        val writer=object:CredentialWriter{
            override suspend fun acquire():Boolean {acquired++;return true}
            override suspend fun publish(publication:ConfirmedPublication){completePublication(publication)}
            override fun release(){assertEquals(1,session.closes);releases++}
        }
        val connector=object:GattConnector{override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit)=session}
        val runner=FollowupSessionRunner(scanner,connector,writer,{testScheduler.currentTime},pair={_,_,a,_->acceptedResult(a.attemptId)})
        val j=async{runner.run(RecoveryTarget("synthetic",1),"0123",ConnectionPrerequisites(granted=true),1,120000)}
        runCurrent();assertFalse(j.isCompleted);advanceTimeBy(4000);runCurrent()
        assertTrue(j.await() is FollowupResult.Candidate);assertEquals(1,searches);assertEquals(1,acquired);assertEquals(1,releases)
    }
    @Test fun savedOnlySearchesExactTargetWithoutPinAndStopsWhenBondIsMissing() = runTest {
        val target = RecoveryTarget("synthetic", 1)
        val session = GlucoseSession({ testScheduler.currentTime })
        var searches = 0
        val scanner = object : TestCandidateScanner() {
            override suspend fun findSensor(): ScanOutcome = error("No iniciar búsqueda libre")
            override suspend fun findSensor(requested: RecoveryTarget): ScanOutcome {
                assertEquals(target.endpointKey, requested.endpointKey)
                searches++
                return ScanOutcome.Unique(SensorCandidate(target.endpointKey, Any()))
            }
        }
        val connector = object : GattConnector {
            override suspend fun connect(candidate: SensorCandidate, progress: (ConnectionStage) -> Unit) = session
        }
        val writer = CredentialWriter { error("No guardar") }
        val checks = ConnectionPrerequisites(granted = true)
        val result = FollowupSessionRunner(scanner, connector, writer, { testScheduler.currentTime }, savedOnly = true)
            .run(target, "", checks, 1, 120_000)
        assertEquals(Recovery.EditCode, (result as FollowupResult.Failed).failure.recovery)
        assertEquals(1, searches)
        assertEquals(1, session.closes)
        val manual = FollowupSessionRunner(scanner, connector, writer, { testScheduler.currentTime })
            .run(target, "", checks, 1, 120_000)
        assertEquals(Recovery.EditCode, (manual as FollowupResult.Failed).failure.recovery)
        assertEquals(1, searches)
    }

    @Test fun bondedWindowReusesAuthenticationAndSelectsOnlyOneRoute() = runTest {
        val target = RecoveryTarget("synthetic", 1)
        val announcement = SensorCandidate(target.endpointKey, Any())
        val events = mutableListOf<String>()
        var bonded = true
        fun session() = GlucoseSession({ testScheduler.currentTime }, FirstGlucoseFixtures.packet())
        val connector = object : GattConnector {
            override suspend fun connect(candidate: SensorCandidate, progress: (ConnectionStage) -> Unit): SessionConnection {
                assertSame(announcement, candidate)
                events += "direct"
                return session()
            }
            override suspend fun connectBonded(
                target: RecoveryTarget, deadlineElapsedMs: Long, autoConnect: Boolean, trace: TraceContext,
                progress: (ConnectionStage) -> Unit,
            ): SessionConnection? {
                assertEquals("synthetic", target.endpointKey)
                assertEquals(testScheduler.currentTime + 20_000, deadlineElapsedMs)
                events += if (autoConnect) "bond-auto" else "bond-direct"
                return if (bonded) session() else null
            }
        }
        val scanner = object : TestCandidateScanner() {
            override suspend fun findSensor(): ScanOutcome = error("No iniciar búsqueda libre")
            override suspend fun findSensor(target: RecoveryTarget): ScanOutcome {
                assertEquals("synthetic", target.endpointKey)
                events += "scan"
                return ScanOutcome.Unique(announcement)
            }
        }
        val runner = FollowupSessionRunner(scanner, connector, CredentialWriter(::completePublication),
            { testScheduler.currentTime }, pair = { _, _, attempt, _ ->
                events += "authenticate"
                acceptedResult(attempt.attemptId)
            })
        suspend fun runWindow(
            candidate: SensorCandidate? = null, budget: Long = 20_000, directBondedFallback: Boolean = false,
        ) = runner.runWindow(target, "0123", ConnectionPrerequisites(granted = true), 1, 120_000,
            candidate, budget, directBondedFallback)

        assertTrue(runWindow() is FollowupResult.Candidate)
        assertEquals(listOf("bond-auto", "authenticate"), events)
        events.clear()
        assertTrue(runWindow(directBondedFallback = true) is FollowupResult.Candidate)
        assertEquals(listOf("bond-direct", "authenticate"), events)
        events.clear()
        assertTrue(runWindow(announcement) is FollowupResult.Candidate)
        assertEquals(listOf("direct", "authenticate"), events)
        events.clear()
        bonded = false
        assertTrue(runWindow(directBondedFallback = true) is FollowupResult.Candidate)
        assertEquals(listOf("bond-direct", "scan", "direct", "authenticate"), events)
        events.clear()
        assertTrue(runWindow(budget = 0) is FollowupResult.Failed)
        assertTrue(events.isEmpty())
    }

    @Test fun pendingBondedConnectionTimesOutOrCancelsWithoutAnotherGatt() = runTest {
        val target = RecoveryTarget("synthetic", 1)
        repeat(2) { cancel ->
            val platform = FakeGattPlatform().apply { automatic = false }
            val session = GattSession(platform, ConnectionTimeouts(connectMs = 4_000))
            var requests = 0
            var releases = 0
            val connector = object : GattConnector {
                override suspend fun connect(candidate: SensorCandidate, progress: (ConnectionStage) -> Unit): SessionConnection =
                    error("Una espera iniciada ocupa la ventana")
                override suspend fun connectBonded(
                    target: RecoveryTarget, deadlineElapsedMs: Long, autoConnect: Boolean, trace: TraceContext,
                    progress: (ConnectionStage) -> Unit,
                ): SessionConnection {
                    requests++
                    session.open(progress)
                    return session
                }
            }
            val writer = object : CredentialWriter {
                override suspend fun publish(publication: ConfirmedPublication) = error("Sin conexión")
                override fun release() {
                    assertEquals(1, platform.closes)
                    releases++
                }
            }
            val scanner = object : TestCandidateScanner() {
                override suspend fun findSensor(): ScanOutcome = error("No iniciar búsqueda libre")
                override suspend fun findSensor(target: RecoveryTarget): ScanOutcome = error("Sin escaneo en paralelo")
            }
            val runner = FollowupSessionRunner(scanner, connector, writer, { testScheduler.currentTime },
                pair = { _, _, _, _ -> error("Sin conexión") })
            val task = async {
                runner.runWindow(target, "0123", ConnectionPrerequisites(granted = true), 1, 120_000, null, 4_000)
            }
            runCurrent()
            assertEquals(1, requests)
            assertEquals(0, releases)
            val lateConnect = platform.captureCallback { it.connected() }
            if (cancel == 1) {
                task.cancelAndJoin()
            } else {
                advanceTimeBy(4_000)
                runCurrent()
                val failure = (task.await() as FollowupResult.Failed).failure
                assertEquals(ConnectionStage.Connecting, failure.stage)
                assertEquals(FailureCategory.Timeout, failure.category)
            }
            lateConnect()
            assertEquals(0, platform.discoveries)
            assertEquals(1, platform.closes)
            assertEquals(1, releases)
            assertEquals(0, session.pendingCount)
        }
    }

    @Test fun refusalDoesNotSearchOrRelease()=runTest {
        var releases=0
        val writer=object:CredentialWriter{
            override suspend fun acquire()=false
            override suspend fun publish(publication:ConfirmedPublication)=error("no")
            override fun release(){releases++}
        }
        val scanner=object:TestCandidateScanner(){override suspend fun findSensor():ScanOutcome=error("no")}
        val connector=object:GattConnector{override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection=error("no")}
        val r=FollowupSessionRunner(scanner,connector,writer,{testScheduler.currentTime}).run(RecoveryTarget("synthetic",1),"0123",ConnectionPrerequisites(granted=true),1,120000)
        assertTrue(r is FollowupResult.Failed);assertEquals(0,releases)
    }
    @Test fun wrongEndpointNeverConnectsAndReleasesReservation()=runTest {
        var releases=0;var connections=0
        val scanner=object:TestCandidateScanner(){override suspend fun findSensor():ScanOutcome=error("no libre");override suspend fun findSensor(target:RecoveryTarget)=ScanOutcome.Unique(SensorCandidate("other-synthetic",Any()))}
        val connector=object:GattConnector{override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection {connections++;error("no")}}
        val writer=object:CredentialWriter{override suspend fun publish(publication:ConfirmedPublication){};override fun release(){releases++}}
        val result=FollowupSessionRunner(scanner,connector,writer,{testScheduler.currentTime}).run(RecoveryTarget("synthetic",1),"0123",ConnectionPrerequisites(granted=true),1,120000)
        assertTrue(result is FollowupResult.Failed);assertEquals(0,connections);assertEquals(1,releases)
    }
    @Test fun timeoutAndExternalCancelCloseBeforeReleasingExactlyOnce()=runTest {
        repeat(2){ cancel ->
            var releases=0
            val session=GlucoseSession({testScheduler.currentTime})
            val scanner=object:TestCandidateScanner(){override suspend fun findSensor():ScanOutcome=error("no libre");override suspend fun findSensor(target:RecoveryTarget)=ScanOutcome.Unique(SensorCandidate("synthetic",Any()))}
            val connector=object:GattConnector{override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit)=session}
            val writer=object:CredentialWriter {
                override suspend fun publish(publication:ConfirmedPublication){completePublication(publication)}
                override fun release(){assertEquals(1,session.closes);releases++}
            }
            val runner=FollowupSessionRunner(scanner,connector,writer,{testScheduler.currentTime},pair={_,_,a,_->acceptedResult(a.attemptId)})
            val task=async{runner.run(RecoveryTarget("synthetic",1),"0123",ConnectionPrerequisites(granted=true),1,5000)}
            runCurrent();assertEquals(1,session.requests)
            if(cancel==1){task.cancelAndJoin()} else {advanceTimeBy(5000);runCurrent();assertTrue(task.await() is FollowupResult.Failed)}
            assertEquals(1,releases);assertEquals(1,session.closes)
        }
    }
    @Test fun uncertainPublicationWinsTimeoutAndBlockedAcquisitionDoesNotRelease()=runTest {
        var releases=0
        val status=kotlinx.coroutines.flow.MutableStateFlow(StorageStatus.Ready)
        val session=GlucoseSession({testScheduler.currentTime})
        val scanner=object:TestCandidateScanner(){override suspend fun findSensor():ScanOutcome=error("no libre");override suspend fun findSensor(target:RecoveryTarget)=ScanOutcome.Unique(SensorCandidate("synthetic",Any()))}
        val connector=object:GattConnector{override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit)=session}
        val writer=object:CredentialWriter {
            override val status=status
            override suspend fun publish(publication:ConfirmedPublication){status.value=StorageStatus.Pending;awaitCancellation()}
            override fun release(){assertEquals(1,session.closes);releases++}
        }
        val runner=FollowupSessionRunner(scanner,connector,writer,{testScheduler.currentTime},pair={_,_,a,_->acceptedResult(a.attemptId)})
        val task=async{runner.run(RecoveryTarget("synthetic",1),"0123",ConnectionPrerequisites(granted=true),1,5000)}
        advanceTimeBy(5000);runCurrent();assertSame(FollowupResult.StoragePending,task.await());assertEquals(1,releases)
        assertTrue(runner.uncertainStorage)
        val blocked=object:CredentialWriter {
            override suspend fun acquire():Boolean=awaitCancellation()
            override suspend fun publish(publication:ConfirmedPublication)=error("no")
            override fun release(){error("sin reserva")}
        }
        val pending=async{FollowupSessionRunner(scanner,connector,blocked,{testScheduler.currentTime}).run(RecoveryTarget("synthetic",1),"0123",ConnectionPrerequisites(granted=true),1,120000)}
        runCurrent();pending.cancelAndJoin()
    }
}
