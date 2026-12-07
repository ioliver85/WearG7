package com.example.wearg7.protocol
import com.example.wearg7.logging.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiagnosticRecoveryTest {
    @Test fun recoveryWaitsKeepJourneyAndUseNewAttempts()=runTest {
        val f=DiagnosticFixtures {testScheduler.currentTime}
        val first=GlucoseSession({testScheduler.currentTime})
        val next=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet())
        val fixture=RecoveryFixture({testScheduler.currentTime},listOf(first,next))
        val m=G7StateMachine(fixture.scanner,fixture.connector,fixture.writer,now={testScheduler.currentTime},
            pair={_,_,a,_->acceptedResult(a.attemptId)},diagnostics=f.root)
        val job=launch{m.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();first.disconnect();runCurrent()
        assertEquals(5000L,f.events.single{it.event==Event.RECOVERY_WAIT}.waitMs)
        advanceUntilIdle();job.join()
        val attempts=f.events.filter{it.event==Event.ATTEMPT_START}
        assertEquals(2,attempts.size);assertEquals(2,attempts.map{it.attempt}.distinct().size)
        assertEquals(1,attempts.map{it.journey}.distinct().size)
        assertNotNull(attempts.last().cycle)
        assertEquals(Outcome.COMPLETED,f.events.single{it.event==Event.JOURNEY_END}.outcome)
    }
    @Test fun absenceExhaustsThreeAttemptsWithoutChangingPauses()=runTest {
        val f=DiagnosticFixtures{testScheduler.currentTime}
        val first=GlucoseSession({testScheduler.currentTime})
        val fixture=RecoveryFixture({testScheduler.currentTime},listOf(first),absent=true)
        val m=G7StateMachine(fixture.scanner,fixture.connector,fixture.writer,
            timeouts=ConnectionTimeouts(recoveryLimitMs=600_000),now={testScheduler.currentTime},
            pair={_,_,a,_->acceptedResult(a.attemptId)},diagnostics=f.root)
        val job=launch{m.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();first.disconnect();advanceUntilIdle();job.join()
        assertEquals(listOf(5000L,15000L,30000L),f.events.filter{it.event==Event.RECOVERY_WAIT}.map{it.waitMs})
        assertEquals(4,f.events.count{it.event==Event.ATTEMPT_START})
        assertEquals(1,f.events.count{it.event==Event.RECOVERY_END})
        assertEquals(1,f.events.count{it.event==Event.JOURNEY_END})
    }
}
