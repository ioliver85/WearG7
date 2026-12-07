package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.*
import com.example.wearg7.storage.*
import com.example.wearg7.support.*
import com.example.wearg7.ui.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecoveryIsolationTest {
    @Test fun directedSearchWaitsPastTenMinutesAndIgnoresOtherCandidates() = runTest {
        val first = GlucoseSession({ testScheduler.currentTime })
        val next = GlucoseSession({ testScheduler.currentTime }, FirstGlucoseFixtures.packet())
        val fixture = RecoveryFixture({ testScheduler.currentTime }, listOf(first, next))
        var searches = 0
        val scanner = object : CandidateScanner by fixture.scanner {
            override suspend fun awaitSensor(target: RecoveryTarget, trace: com.example.wearg7.logging.TraceContext): ScanOutcome {
                searches++
                return awaitTargetCandidate(flow {
                    emit(SensorCandidate("other", Any()))
                    delay(720_000)
                    emit(SensorCandidate(target.endpointKey, Any()))
                }, target)
            }
        }
        val machine = G7StateMachine(scanner, fixture.connector, fixture.writer,
            now = { testScheduler.currentTime }, pair = { _, _, attempt, _ -> acceptedResult(attempt.attemptId) })
        val job = launch { machine.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
        runCurrent()
        first.disconnect()
        advanceTimeBy(724_999); runCurrent()
        assertEquals(1, searches)
        assertEquals(1, fixture.connects)
        assertTrue((machine.state.value as G7ConnectionState.Recovering).presentation.busy)
        advanceTimeBy(1); runCurrent()
        job.join()
        assertEquals(2, fixture.connects)
        assertEquals(1, fixture.releases)
        assertEquals(GlucosePhase.Received, (machine.state.value as G7ConnectionState.Glucose).presentation.phase)
    }
    @Test fun longManualSearchDoesNotExtendRecoveryWindowsOrPauses()=runTest {
        val start=testScheduler.currentTime
        val first=GlucoseSession({testScheduler.currentTime})
        val f=RecoveryFixture({testScheduler.currentTime},listOf(first))
        var manual=0
        val directedTimes=mutableListOf<Long>()
        val scanner=object:CandidateScanner by f.scanner {
            override suspend fun findInitialSensor(budget:ManualSearchBudget):ScanOutcome {
                manual++
                return selectInitialCandidate(flow {delay(480000);emit(SensorCandidate("synthetic",Any()))},budget)
            }
            override suspend fun findSensor(target:RecoveryTarget):ScanOutcome {
                assertEquals("synthetic",target.endpointKey)
                directedTimes+=testScheduler.currentTime
                return selectTargetCandidates(flow {awaitCancellation()},target,ConnectionTimeouts().scanMs)
            }
        }
        val m=G7StateMachine(scanner,f.connector,f.writer,timeouts=ConnectionTimeouts(recoveryLimitMs=600_000),
            now={testScheduler.currentTime},pair={_,_,a,_->acceptedResult(a.attemptId)})
        val job=launch {m.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();advanceTimeBy(480000);runCurrent()
        assertEquals(1,f.connects)
        first.disconnect();runCurrent()
        advanceTimeBy(4999);runCurrent();assertTrue(directedTimes.isEmpty())
        advanceTimeBy(1);runCurrent();assertEquals(listOf(start+485000),directedTimes)
        advanceTimeBy(11999);runCurrent()
        assertEquals(RecoveryPhase.Attempting,(m.state.value as G7ConnectionState.Recovering).presentation.phase)
        advanceTimeBy(1);runCurrent()
        assertEquals(RecoveryPhase.Waiting,(m.state.value as G7ConnectionState.Recovering).presentation.phase)
        advanceUntilIdle();job.join()
        assertEquals(listOf(start+485000,start+512000,start+554000),directedTimes)
        assertEquals(start+566000,testScheduler.currentTime)
        assertEquals(RecoveryPhase.Exhausted,(m.state.value as G7ConnectionState.Recovering).presentation.phase)
        assertEquals(1,manual);assertEquals(1,f.acquires);assertEquals(1,f.releases)
    }
    @Test fun recoveryStillHasSixtySecondsBeforeAuthenticationIncludingItsSearch()=runTest {
        val start=testScheduler.currentTime
        val first=GlucoseSession({testScheduler.currentTime})
        val f=RecoveryFixture({testScheduler.currentTime},listOf(first))
        var directed=0
        val scanner=object:CandidateScanner by f.scanner {
            override suspend fun findSensor(target:RecoveryTarget):ScanOutcome {directed++;awaitCancellation()}
        }
        val m=G7StateMachine(scanner,f.connector,f.writer,timeouts=ConnectionTimeouts(recoveryLimitMs=600_000),
            now={testScheduler.currentTime},pair={_,_,a,_->acceptedResult(a.attemptId)})
        val job=launch {m.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();first.disconnect();runCurrent()
        advanceTimeBy(64999);runCurrent()
        assertEquals(1,directed)
        assertEquals(RecoveryPhase.Attempting,(m.state.value as G7ConnectionState.Recovering).presentation.phase)
        advanceTimeBy(1);runCurrent()
        assertEquals(start+65000,testScheduler.currentTime)
        assertEquals(RecoveryPhase.Waiting,(m.state.value as G7ConnectionState.Recovering).presentation.phase)
        m.cancel();job.cancelAndJoin();assertEquals(1,f.releases)
    }
    @Test fun tenRecoveryCyclesLeaveNoSessionOrReservationAndCannotCrossReadings()=runTest {
        repeat(10) { i ->
            val first=GlucoseSession({testScheduler.currentTime})
            val next=GlucoseSession({testScheduler.currentTime},if(i%3==0)FirstGlucoseFixtures.packet(glucose=110+i) else null)
            val f=RecoveryFixture({testScheduler.currentTime},listOf(first,next),absent=i%3==2)
            val j=launch{f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
            runCurrent();first.disconnect();runCurrent()
            if(i%3==1)f.machine.cancel()
            advanceUntilIdle();j.join()
            assertEquals(1,f.acquires);assertEquals(1,f.releases);assertFalse(f.held)
            assertEquals(1,first.closes)
            val terminal=f.machine.state.value
            first.send(FirstGlucoseFixtures.packet(glucose=400));runCurrent()
            assertEquals(terminal,f.machine.state.value)
            if(i%3==0) {
                assertEquals(1,next.closes)
                assertEquals(110+i,(terminal as G7ConnectionState.Glucose).presentation.latestReading!!.glucoseMgDl)
            } else assertEquals(if(i%3==1)RecoveryPhase.Cancelled else RecoveryPhase.Exhausted,(terminal as G7ConnectionState.Recovering).presentation.phase)
        }
    }
    @Test fun newManualJourneyAfterCancelUsesFreshTargetAndDoesNotAcceptOldSession()=runTest {
        val a=GlucoseSession({testScheduler.currentTime});val b=GlucoseSession({testScheduler.currentTime})
        val f=RecoveryFixture({testScheduler.currentTime},listOf(a,b))
        val j=launch{f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();a.disconnect();runCurrent();f.machine.cancel();j.join()
        val next=launch{f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();a.send(FirstGlucoseFixtures.packet(glucose=400));runCurrent()
        assertTrue((f.machine.state.value as G7ConnectionState.Glucose).presentation.busy)
        b.send(FirstGlucoseFixtures.packet(glucose=120));runCurrent();next.join()
        assertEquals(120,(f.machine.state.value as G7ConnectionState.Glucose).presentation.latestReading!!.glucoseMgDl)
        assertEquals(2,f.acquires);assertEquals(2,f.releases)
    }
    @Test fun anotherOwnerCannotAcquireDuringPauseAndPendingOnThirdAttemptNeverExhausts()=runTest {
        val sessions=List(4){GlucoseSession({testScheduler.currentTime})}
        var late:ConfirmedPublication?=null
        val f=RecoveryFixture({testScheduler.currentTime},sessions,publish={n,p->
            if(n<4)completePublication(p) else {
                p.attempt.beginPersistence()
                assertTrue(p.attempt.beginFinalPublication(java.util.UUID.randomUUID()))
                late=p
                awaitCancellation()
            }
        })
        val j=launch{f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();sessions[0].disconnect();runCurrent()
        assertFalse(f.writer.acquire())
        advanceTimeBy(5000);runCurrent();sessions[1].disconnect();runCurrent()
        advanceTimeBy(15000);runCurrent();sessions[2].disconnect();runCurrent()
        advanceTimeBy(30000);runCurrent();assertNotNull(late)
        f.machine.cancel();runCurrent();j.join()
        assertEquals(G7ConnectionState.StoragePending,f.machine.state.value)
        assertEquals(AuthenticationTerminal.StoragePending,late!!.attempt.terminal)
        assertFalse(late!!.attempt.publishSuccess(1))
        assertEquals(1,f.releases);assertTrue(sessions.all{it.closes==1})
    }
}
