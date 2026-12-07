package com.example.wearg7.protocol
import com.example.wearg7.bluetooth.*
import com.example.wearg7.storage.*
import com.example.wearg7.logging.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiagnosticPhaseCoverageTest {
    @Test fun realEngineReportsRoundsAndRemoteAcceptanceWithoutFragmentEvents()=runBlocking {
        val f=DiagnosticFixtures()
        val transport=FixtureRoundTransport()
        val result=G7PairingEngine(createSession=::fixtureSession,trace=f.root.journey().attempt()).authenticate(
            transport,"0123","synthetic-private-address","synthetic-private-name",AuthenticationAttempt(1),
            FakeBondController(BondState.Bonded),{})
        try {
            val phases=f.events.filter{it.event==Event.PHASE_START}.map{it.phase}
            assertTrue(phases.containsAll(listOf(Phase.AUTH_ROUND1,Phase.AUTH_ROUND2,Phase.AUTH_ROUND3,Phase.VERIFYING)))
            assertTrue(f.events.any{it.phase==Phase.REMOTE_ACCEPTED&&it.outcome==Outcome.COMPLETED})
            assertFalse(f.events.any{it.event==Event.READING_STATE})
            assertTrue(f.events.size<transport.writes.size*2)
            assertFalse(f.lines().any{it.contains("synthetic-private")||it.contains("0123")})
        } finally {result.close()}
    }
    @Test fun publicationPrecedesValidatedReadingWithoutExposingIt()=runTest {
        val f=DiagnosticFixtures{testScheduler.currentTime}
        val session=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet(glucose=123))
        val scanner=object:TestCandidateScanner(){override suspend fun findSensor()=ScanOutcome.Unique(SensorCandidate("synthetic-private-address",Any()))}
        val connector=object:GattConnector {override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit)=session}
        val writer=CredentialWriter{ p ->
            p.trace.emit(Event.STORAGE_STATE,Phase.STORAGE,Outcome.COMPLETED)
            completePublication(p)
        }
        val m=G7StateMachine(scanner,connector,writer,now={testScheduler.currentTime},pair={_,_,a,_->acceptedResult(a.attemptId)},diagnostics=f.root)
        m.startDiscovery("0123",ConnectionPrerequisites(granted=true))
        val published=f.events.single{it.event==Event.STORAGE_STATE&&it.outcome==Outcome.COMPLETED}
        val reading=f.events.single{it.event==Event.READING_STATE&&it.outcome==Outcome.COMPLETED}
        assertTrue(published.sequence<reading.sequence)
        assertFalse(f.lines().any{it.contains("synthetic-private-address")||it.contains("0123")||it.contains("glucose=")})
        assertEquals(Outcome.COMPLETED,f.events.single{it.event==Event.JOURNEY_END}.outcome)
    }
    @Test fun failedRoundNeverCompletesLaterPhases() {
        val f=DiagnosticFixtures();val phases=DiagnosticPhases(f.root.journey().attempt())
        phases.enter(Phase.AUTH_ROUND1);phases.enter(Phase.AUTH_ROUND2);phases.finish(Outcome.FAILED,Reason.INVALID_PROOF)
        assertEquals(listOf(Phase.AUTH_ROUND1,Phase.AUTH_ROUND2),f.events.filter{it.event==Event.PHASE_END}.map{it.phase})
        assertEquals(Outcome.FAILED,f.events.last().outcome)
        assertFalse(f.events.any{it.phase==Phase.REMOTE_ACCEPTED})
    }
}
