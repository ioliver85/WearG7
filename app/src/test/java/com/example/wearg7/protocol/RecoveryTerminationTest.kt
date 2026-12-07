package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.*
import com.example.wearg7.ui.*
import com.example.wearg7.support.*
import com.example.wearg7.storage.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RecoveryTerminationTest {
    @Test fun globalDeadlineAppliesInEveryPhaseAndPreservesUncertainPublication()=runTest {
        for(phase in listOf("scan","connect","services","prepare","auth","publish","read","pause")) {
            val start=testScheduler.currentTime
            val raw=List(4){GlucoseSession({testScheduler.currentTime})}
            var connections=0;var authentications=0;var publications=0;var releases=0
            val scanner=object:com.example.wearg7.support.TestCandidateScanner() {
                override suspend fun findSensor()=ScanOutcome.Unique(SensorCandidate("synthetic",Any()))
                override suspend fun findSensor(target:RecoveryTarget):ScanOutcome {
                    if(connections==3 && phase=="scan")awaitCancellation()
                    return findSensor()
                }
            }
            val connector=object:GattConnector {
                override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection {
                    val n=++connections
                    progress(ConnectionStage.Connecting)
                    if(n in 2..3)delay(if(phase=="pause")50000 else 40000)
                    if(n==4 && phase in listOf("connect","services")) {
                        if(phase=="services")progress(ConnectionStage.Services)
                        try {awaitCancellation()} finally {raw[n-1].close()}
                    }
                    return object:SessionConnection by raw[n-1] {
                        override suspend fun prepareAuthentication() {
                            if(n==4 && phase=="prepare")awaitCancellation()
                        }
                    }
                }
            }
            val writer=object:CredentialWriter {
                override suspend fun publish(publication:ConfirmedPublication) {
                    if(++publications==4 && phase=="publish") {
                        publication.attempt.beginPersistence()
                        check(publication.attempt.beginFinalPublication(java.util.UUID.randomUUID()))
                        awaitCancellation()
                    }
                    completePublication(publication)
                }
                override fun release(){releases++}
            }
            val m=G7StateMachine(scanner,connector,writer,timeouts=ConnectionTimeouts(recoveryLimitMs=600_000),
                now={testScheduler.currentTime},pair={_,_,a,_->
                val n=++authentications
                if(n in 2..3)delay(110000)
                if(n==4 && phase=="auth")awaitCancellation()
                if(n==4 && phase=="publish")delay(9999)
                acceptedResult(a.attemptId)
            })
            val j=launch{m.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
            runCurrent();raw[0].disconnect();runCurrent()
            advanceTimeBy(599999);runCurrent();assertFalse("$phase prematuro",j.isCompleted)
            advanceTimeBy(1);runCurrent();j.join()
            assertEquals("$phase plazo",start+600000,testScheduler.currentTime)
            if(phase=="publish")assertEquals(G7ConnectionState.StoragePending,m.state.value)
            else assertEquals(phase,RecoveryPhase.Exhausted,(m.state.value as G7ConnectionState.Recovering).presentation.phase)
            assertEquals(phase,1,releases)
            assertTrue(raw.take(3).all{it.closes==1})
            if(connections==4)assertEquals(phase,1,raw[3].closes)
        }
    }
    @Test fun absentTargetConsumesExactlyThreeAttemptsAtPrescribedTimes()=runTest {
        val s=GlucoseSession({testScheduler.currentTime})
        val f=RecoveryFixture({testScheduler.currentTime},listOf(s),absent=true)
        val j=launch{f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();s.disconnect();runCurrent()
        advanceUntilIdle();j.join()
        assertEquals(listOf(5000L,20000L,50000L),f.searchTimes)
        assertEquals(RecoveryPhase.Exhausted,(f.machine.state.value as G7ConnectionState.Recovering).presentation.phase)
        assertEquals(1,f.releases);assertEquals(1,f.connects)
    }
    @Test fun cancellingAndLosingPermissionDuringPauseNeverRestart()=runTest {
        for(permissionLoss in listOf(false,true)) {
            val s=GlucoseSession({testScheduler.currentTime})
            val f=RecoveryFixture({testScheduler.currentTime},listOf(s))
            val j=launch{f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
            runCurrent();s.disconnect();runCurrent()
            if(permissionLoss)f.machine.refresh(ConnectionPrerequisites(granted=false)) else f.machine.cancel()
            runCurrent();j.join();advanceTimeBy(600000);runCurrent()
            assertEquals(1,f.connects);assertEquals(1,f.releases)
            assertEquals(if(permissionLoss)RecoveryPhase.InterventionRequired else RecoveryPhase.Cancelled,(f.machine.state.value as G7ConnectionState.Recovering).presentation.phase)
            f.machine.refresh(ConnectionPrerequisites(granted=true));runCurrent();assertEquals(1,f.connects)
        }
    }
    @Test fun authenticationTimeoutRequiresInterventionWithoutAnotherAttempt()=runTest {
        val first=GlucoseSession({testScheduler.currentTime})
        val second=GlucoseSession({testScheduler.currentTime})
        val f=RecoveryFixture({testScheduler.currentTime},listOf(first,second),auth={n,a->
            if(n==2)awaitCancellation() else acceptedResult(a.attemptId)
        })
        val j=launch{f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();first.disconnect();runCurrent()
        advanceTimeBy(5000);runCurrent()
        advanceTimeBy(120000);runCurrent();j.join()
        assertEquals(RecoveryPhase.InterventionRequired,(f.machine.state.value as G7ConnectionState.Recovering).presentation.phase)
        assertEquals(2,f.connects);assertEquals(1,second.closes)
    }
    @Test fun tenMinuteDeadlineCutsThirdReadingAndReleasesEverything()=runTest {
        val sessions=List(4){GlucoseSession({testScheduler.currentTime})}
        val f=RecoveryFixture({testScheduler.currentTime},sessions,auth={n,a->
            if(n>1) delay(100000)
            acceptedResult(a.attemptId)
        })
        val j=launch{f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();sessions[0].disconnect();runCurrent()
        advanceTimeBy(599999);runCurrent()
        assertFalse(j.isCompleted)
        assertEquals(4,f.connects)
        advanceTimeBy(1);runCurrent();j.join()
        assertEquals(600000L,testScheduler.currentTime)
        assertEquals(RecoveryPhase.Exhausted,(f.machine.state.value as G7ConnectionState.Recovering).presentation.phase)
        assertTrue(sessions.all{it.closes==1});assertEquals(1,f.releases)
        advanceTimeBy(600000);runCurrent();assertEquals(4,f.connects)
    }
    @Test fun thirdAttemptRejectionIsInterventionNotExhaustion()=runTest {
        val sessions=List(4){GlucoseSession({testScheduler.currentTime})}
        val f=RecoveryFixture({testScheduler.currentTime},sessions,auth={n,a->
            if(n==4)throw ConnectionFailure(ConnectionStage.Confirming,FailureCategory.RemoteRejected)
            acceptedResult(a.attemptId)
        })
        val j=launch{f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();sessions[0].disconnect();runCurrent()
        advanceTimeBy(5000);runCurrent();sessions[1].disconnect();runCurrent()
        advanceTimeBy(15000);runCurrent();sessions[2].disconnect();runCurrent()
        advanceTimeBy(30000);runCurrent();j.join()
        assertEquals(RecoveryPhase.InterventionRequired,(f.machine.state.value as G7ConnectionState.Recovering).presentation.phase)
        assertEquals(4,f.connects);assertEquals(1,f.releases)
    }
}
