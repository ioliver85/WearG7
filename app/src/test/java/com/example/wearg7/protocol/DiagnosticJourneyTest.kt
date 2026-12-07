package com.example.wearg7.protocol
import com.example.wearg7.bluetooth.*
import com.example.wearg7.logging.*
import com.example.wearg7.storage.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiagnosticJourneyTest {
    @Test fun earlyRejectionsAndConsecutiveJourneys()=runTest {
        val f=DiagnosticFixtures {testScheduler.currentTime};var searches=0
        val scanner=object:TestCandidateScanner(){override suspend fun findSensor():ScanOutcome {searches++;return ScanOutcome.NotFound}}
        val connector=object:GattConnector{override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection=error("unexpected")}
        val m=G7StateMachine(scanner,connector,CredentialWriter{},diagnostics=f.root)
        m.startDiscovery("invalid",ConnectionPrerequisites(granted=true))
        m.startDiscovery("0123",ConnectionPrerequisites(granted=false))
        m.startDiscovery("0123",ConnectionPrerequisites(granted=true))
        assertEquals(1,searches)
        val ends=f.events.filter{it.event==Event.JOURNEY_END}
        assertEquals(3,ends.size);assertEquals(3,ends.map{it.journey}.distinct().size)
        assertEquals(listOf(Reason.INVALID_INPUT,Reason.PERMISSIONS,Reason.NOT_FOUND),ends.map{it.reason})
        assertFalse(f.lines().any{it.contains("invalid")||it.contains("0123")})
    }
    @Test fun busyAdmissionDoesNotCreateAnotherAttempt()=runTest {
        val f=DiagnosticFixtures();val scanner=object:TestCandidateScanner(){override suspend fun findSensor():ScanOutcome=awaitCancellation()}
        val connector=object:GattConnector{override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection=error("unexpected")}
        val m=G7StateMachine(scanner,connector,CredentialWriter{},diagnostics=f.root)
        val job=launch{m.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent()
        m.startDiscovery("0123",ConnectionPrerequisites(granted=true))
        assertEquals(1,f.events.count{it.event==Event.ATTEMPT_START})
        assertTrue(f.events.any{it.event==Event.JOURNEY_ADMISSION&&it.reason==Reason.BUSY})
        m.cancel();job.join()
        assertEquals(1,f.events.count{it.event==Event.JOURNEY_END})
    }
}
