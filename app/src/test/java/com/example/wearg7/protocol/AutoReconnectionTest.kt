package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.*
import com.example.wearg7.storage.*
import com.example.wearg7.support.*
import com.example.wearg7.ui.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AutoReconnectionTest {
    @Test fun directedScannerReturningAnotherEndpointNeverConnectsIt()=runTest {
        val first=GlucoseSession({testScheduler.currentTime})
        val f=RecoveryFixture({testScheduler.currentTime},listOf(first))
        val scanner=object:CandidateScanner by f.scanner {
            override suspend fun awaitSensor(target:RecoveryTarget, trace:com.example.wearg7.logging.TraceContext) =
                ScanOutcome.Unique(SensorCandidate("other",Any()))
        }
        val m=G7StateMachine(scanner,f.connector,f.writer,now={testScheduler.currentTime},pair={_,_,a,_->acceptedResult(a.attemptId)})
        val j=launch{m.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();first.disconnect();runCurrent();advanceTimeBy(5000);runCurrent();j.join()
        assertEquals(1,f.connects)
        assertEquals(RecoveryPhase.InterventionRequired,(m.state.value as G7ConnectionState.Recovering).presentation.phase)
    }
    @Test fun noIdentifiedEndpointDoesNotStartCycle()=runTest {
        var directed=0
        val scanner=object:com.example.wearg7.support.TestCandidateScanner() {
            override suspend fun findSensor():ScanOutcome=throw ConnectionFailure(ConnectionStage.Scanning,FailureCategory.Disconnected)
            override suspend fun findSensor(target:RecoveryTarget):ScanOutcome {directed++;error("no objetivo")}
        }
        val connector=object:GattConnector {override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection=error("no GATT")}
        val m=G7StateMachine(scanner,connector,CredentialWriter{},now={testScheduler.currentTime})
        m.startDiscovery("0123",ConnectionPrerequisites(granted=true))
        assertEquals(0,directed);assertTrue(m.state.value is G7ConnectionState.Error)
    }
    @Test fun cutAfterPublicationBeforeGlucoseStillRecovers()=runTest {
        val first=GlucoseSession({testScheduler.currentTime})
        val second=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet())
        val f=RecoveryFixture({testScheduler.currentTime},listOf(first,second),publish={n,p->
            completePublication(p)
            if(n==1) {first.disconnect();yield()}
        })
        val job=launch {f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent()
        assertTrue(f.machine.state.value is G7ConnectionState.Recovering)
        advanceTimeBy(5000);runCurrent();job.join()
        assertEquals(2,f.connects)
        assertEquals(GlucosePhase.Received,(f.machine.state.value as G7ConnectionState.Glucose).presentation.phase)
    }
    @Test fun disconnectRecoversSameEndpointWithFreshAuthenticationAndOneReservation()=runTest {
        val first=GlucoseSession({testScheduler.currentTime})
        val second=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet())
        val f=RecoveryFixture({testScheduler.currentTime},listOf(first,second))
        val job=launch { f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true)) }
        runCurrent(); first.disconnect(); runCurrent()
        assertTrue(f.machine.state.value is G7ConnectionState.Recovering)
        assertEquals(1,first.closes); assertEquals(0,f.releases)
        advanceTimeBy(4999);runCurrent();assertEquals(1,f.connects)
        advanceTimeBy(1);runCurrent();job.join()
        assertEquals(2,f.authentications);assertEquals(2,f.publications)
        assertEquals(1,f.acquires);assertEquals(1,f.releases);assertEquals(1,second.closes)
        assertEquals(listOf("synthetic"),f.targets)
        assertEquals(GlucosePhase.Received,(f.machine.state.value as G7ConnectionState.Glucose).presentation.phase)
    }
    @Test fun noTargetAndNormalCloseNeverCreateRecovery()=runTest {
        val s=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet())
        val f=RecoveryFixture({testScheduler.currentTime},listOf(s))
        f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))
        advanceTimeBy(600000);runCurrent()
        assertEquals(1,f.connects);assertTrue(f.targets.isEmpty())
    }
}

internal class RecoveryFixture(
    val now:()->Long,
    val sessions:List<SessionConnection>,
    var absent:Boolean=false,
    val auth:suspend (Int,AuthenticationAttempt)->AuthenticatedSessionResult={_,a->acceptedResult(a.attemptId)},
    val publish:suspend (Int,ConfirmedPublication)->Unit={_,p->completePublication(p)},
    recoveryLimitMs: Long? = 600_000,
    val beforeConnect: (Int) -> Unit = {},
) {
    var connects=0;var authentications=0;var publications=0;var acquires=0;var releases=0;var held=false
    val targets=mutableListOf<String>()
    val searchTimes=mutableListOf<Long>()
    val writer=object:CredentialWriter {
        override suspend fun acquire():Boolean {if(held)return false;held=true;acquires++;return true}
        override fun release(){held=false;releases++}
        override suspend fun publish(publication:ConfirmedPublication){publications++;publish(publications,publication)}
    }
    val scanner=object:com.example.wearg7.support.TestCandidateScanner() {
        override suspend fun findSensor()=ScanOutcome.Unique(SensorCandidate("synthetic",Any()))
        override suspend fun findSensor(target:RecoveryTarget):ScanOutcome {
            targets+=target.endpointKey;searchTimes+=now()
            return if(absent)ScanOutcome.NotFound else ScanOutcome.Unique(SensorCandidate(target.endpointKey,Any()))
        }
    }
    val connector=object:GattConnector {
        override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection {
            assertEquals("synthetic",candidate.key)
            val index = connects++
            beforeConnect(index)
            return sessions[index]
        }
    }
    val machine=G7StateMachine(scanner,connector,writer,timeouts=ConnectionTimeouts(recoveryLimitMs=recoveryLimitMs),
        now=now,pair={_,_,a,_->auth(++authentications,a)})
}
