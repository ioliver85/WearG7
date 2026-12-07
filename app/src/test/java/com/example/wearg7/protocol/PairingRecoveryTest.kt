package com.example.wearg7.protocol
import com.example.wearg7.bluetooth.*
import com.example.wearg7.logging.TraceContext
import com.example.wearg7.storage.CredentialWriter
import com.example.wearg7.support.*
import com.example.wearg7.ui.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class PairingRecoveryTest {
    @Test fun initialConnectionTimeoutRetriesTheIdentifiedSensor() = runTest {
        val now = { testScheduler.currentTime }
        val second = GlucoseSession(now, FirstGlucoseFixtures.packet())
        val fixture = RecoveryFixture(now, listOf(second, second), beforeConnect = { index ->
            if (index == 0) throw ConnectionFailure(ConnectionStage.Connecting, FailureCategory.Timeout)
        })
        fixture.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true))
        assertEquals(listOf("synthetic"), fixture.targets)
        assertEquals(2, fixture.connects)
        assertEquals(1, fixture.authentications)
        assertEquals(GlucosePhase.Received, (fixture.machine.state.value as G7ConnectionState.Glucose).presentation.phase)
    }

    @Test fun initialBondFailureOrAuthenticationDeadlineRetriesWithFreshAuthentication() = runTest {
        for (category in listOf(FailureCategory.BondFailed, FailureCategory.AuthenticationTimeout)) {
            val now = { testScheduler.currentTime }
            val first = GlucoseSession(now)
            val second = GlucoseSession(now, FirstGlucoseFixtures.packet())
            val fixture = RecoveryFixture(now, listOf(first, second), auth = { number, attempt ->
                if (number == 1) throw ConnectionFailure(ConnectionStage.Bonding, category)
                assertEquals(1, first.closes)
                acceptedResult(attempt.attemptId)
            })
            fixture.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true))
            assertEquals(listOf("synthetic"), fixture.targets)
            assertEquals(2, fixture.authentications)
            assertEquals(1, fixture.publications)
            assertEquals(GlucosePhase.Received, (fixture.machine.state.value as G7ConnectionState.Glucose).presentation.phase)
        }
    }

    private fun mismatch()=ConnectionFailure(ConnectionStage.VerifyingRemoteKey,FailureCategory.RemoteRejected,evidence=FailureEvidence.TokenHashMismatch)
    @Test fun localMismatchClosesThenReauthenticatesSameTargetWithNewAttempt()=runTest {
        val first=GlucoseSession({testScheduler.currentTime});val second=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet())
        val attempts=mutableListOf<Long>()
        val f=RecoveryFixture({testScheduler.currentTime},listOf(first,second),auth={n,a->attempts+=a.attemptId;if(n==1)throw mismatch();assertEquals(1,first.closes);acceptedResult(a.attemptId)})
        val job=launch{f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent()
        assertTrue(f.machine.state.value is G7ConnectionState.Recovering);advanceTimeBy(5000);runCurrent();job.join()
        assertEquals(2,f.connects);assertEquals(listOf("synthetic"),f.targets);assertEquals(2,attempts.distinct().size)
        assertEquals(1,f.publications);assertEquals(1,f.acquires);assertEquals(1,f.releases)
        assertEquals(GlucosePhase.Received,(f.machine.state.value as G7ConnectionState.Glucose).presentation.phase)
    }
    @Test fun repeatedMismatchStopsAtThreeRetriesAndCancellationStopsWaiting()=runTest {
        val sessions=List(4){GlucoseSession({testScheduler.currentTime})}
        val f=RecoveryFixture({testScheduler.currentTime},sessions,auth={_,_->throw mismatch()})
        launch{f.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))};advanceUntilIdle()
        assertEquals(4,f.connects);assertEquals(0,f.publications);assertTrue(sessions.all{it.closes==1})
        assertEquals(RecoveryPhase.Exhausted,(f.machine.state.value as G7ConnectionState.Recovering).presentation.phase)
        val x=RecoveryFixture({testScheduler.currentTime},listOf(GlucoseSession({testScheduler.currentTime})),auth={_,_->throw mismatch()})
        val j=launch{x.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent();x.machine.cancel();j.join()
        advanceTimeBy(600000);runCurrent();assertEquals(1,x.connects)
    }
    @Test fun unbondedMismatchSwitchesTheTrackingTargetAfterClosingTheFirstGatt() = runTest {
        val fixture = EnrollmentFixture({ testScheduler.currentTime }, "other-synthetic")
        fixture.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true))

        assertEquals(listOf("first-synthetic", "other-synthetic"), fixture.connected)
        assertEquals(1, fixture.alternateSearches)
        assertEquals("other-synthetic", fixture.tracker.target(1)?.endpointKey)
        assertEquals(listOf("other-synthetic"), fixture.admitted)
        assertEquals(1, fixture.publications)
    }

    @Test fun aSecondMismatchStopsWithEditableCodeAndNoPublication() = runTest {
        val fixture = EnrollmentFixture({ testScheduler.currentTime }, "first-synthetic")
        fixture.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true))

        assertEquals(listOf("first-synthetic", "first-synthetic"), fixture.connected)
        assertEquals(1, fixture.alternateSearches)
        assertEquals(0, fixture.publications)
        val error = fixture.machine.state.value as G7ConnectionState.Error
        assertEquals("Comprueba el código o acerca el reloj a tu sensor", error.message)
        assertEquals(Recovery.EditCode, error.recovery)
        assertEquals(FailureEvidence.TokenHashMismatch, error.evidence)
    }

    @Test fun alternativeSearchExpiresAndCancellationDoesNotStartAnotherGatt() = runTest {
        for (cancel in listOf(false, true)) {
            val fixture = EnrollmentFixture({ testScheduler.currentTime }, null)
            val job = launch { fixture.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true)) }
            runCurrent()
            assertEquals(1, fixture.alternateSearches)
            assertEquals(G7ConnectionState.Scanning, fixture.machine.state.value)
            if (cancel) fixture.machine.cancel()
            advanceTimeBy(360_000)
            runCurrent()
            job.join()
            assertEquals(listOf("first-synthetic"), fixture.connected)
            if (!cancel) {
                val error = fixture.machine.state.value as G7ConnectionState.Error
                assertEquals("Comprueba el código o acerca el reloj a tu sensor", error.message)
                assertEquals(Recovery.EditCode, error.recovery)
            }
        }
    }

    @Test fun alternativeConnectionTimeoutDoesNotReturnToIndefiniteRecovery() = runTest {
        val fixture = EnrollmentFixture({ testScheduler.currentTime }, "other-synthetic",
            secondConnectionFailure = ConnectionFailure(ConnectionStage.Connecting, FailureCategory.Timeout))
        fixture.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true))

        assertEquals(listOf("first-synthetic", "other-synthetic"), fixture.connected)
        assertEquals(0, fixture.publications)
        val error = fixture.machine.state.value as G7ConnectionState.Error
        assertEquals("Comprueba el código o acerca el reloj a tu sensor", error.message)
        assertEquals(Recovery.EditCode, error.recovery)
    }

    @Test fun bondedMismatchRetainsDirectedRecovery() = runTest {
        val fixture = EnrollmentFixture({ testScheduler.currentTime }, "other-synthetic", BondState.Bonded)
        fixture.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true))

        assertEquals(0, fixture.alternateSearches)
        assertEquals(listOf("first-synthetic", "first-synthetic"), fixture.connected)
        assertEquals(listOf("first-synthetic"), fixture.admitted)
        assertEquals(1, fixture.publications)
    }

    @Test fun losingTheBondAfterConfirmedEnrollmentDoesNotEnableCandidateSwitching() = runTest {
        val now = { testScheduler.currentTime }
        val first = object : SessionConnection by GlucoseSession(now) {
            override suspend fun prepareGlucose() {
                throw ConnectionFailure(ConnectionStage.ReceivingGlucose, FailureCategory.Disconnected)
            }
        }
        fun unbonded() = object : SessionConnection by GlucoseSession(now) {
            override val bondController = FakeBondController(BondState.None)
        }
        val final = GlucoseSession(now, FirstGlucoseFixtures.packet())
        val fixture = RecoveryFixture(now, listOf(first, unbonded(), unbonded(), final), auth = { index, attempt ->
            if (index == 2 || index == 3) throw mismatch()
            acceptedResult(attempt.attemptId)
        })
        fixture.machine.startDiscovery("0123", ConnectionPrerequisites(granted = true))

        assertEquals(4, fixture.connects)
        assertEquals(listOf("synthetic", "synthetic", "synthetic"), fixture.targets)
        assertEquals(2, fixture.publications)
        assertEquals(GlucosePhase.Received, (fixture.machine.state.value as G7ConnectionState.Glucose).presentation.phase)
    }

    private inner class EnrollmentFixture(
        now: () -> Long, alternate: String?, bondState: BondState = BondState.None,
        secondConnectionFailure: ConnectionFailure? = null,
    ) {
        private val first = GlucoseSession(now)
        private val second = GlucoseSession(now, FirstGlucoseFixtures.packet())
        val connected = mutableListOf<String>()
        val admitted = mutableListOf<String>()
        var alternateSearches = 0
        var publications = 0
        val tracker = FollowupTargetTracker(object : TestCandidateScanner() {
            override suspend fun findSensor(): ScanOutcome =
                ScanOutcome.Unique(SensorCandidate("first-synthetic", Any()))

            override suspend fun findSensor(target: RecoveryTarget): ScanOutcome {
                assertEquals("first-synthetic", target.endpointKey)
                return findSensor()
            }

            override suspend fun findEnrollmentRetry(previous: RecoveryTarget, trace: TraceContext): ScanOutcome {
                assertEquals(1, first.closes)
                assertEquals("first-synthetic", previous.endpointKey)
                alternateSearches++
                val key = alternate ?: awaitCancellation()
                return ScanOutcome.Unique(SensorCandidate(key, Any()))
            }
        }).also { it.begin(1) }

        val machine = G7StateMachine(tracker, object : GattConnector {
            override suspend fun connect(candidate: SensorCandidate, progress: (ConnectionStage) -> Unit): SessionConnection {
                connected += candidate.key
                val session = if (connected.size == 1) first else {
                    assertEquals(1, first.closes)
                    secondConnectionFailure?.let { throw it }
                    second
                }
                return object : SessionConnection by session {
                    override val bondController = FakeBondController(bondState)
                }
            }
        }, CredentialWriter { publications++; completePublication(it) }, now = now,
            pair = { _, _, attempt, _ ->
                if (connected.size == 1 || bondState == BondState.None && alternate == "first-synthetic") throw mismatch()
                acceptedResult(attempt.attemptId)
            },
            onReadingAdmitted = { endpoint, _, _ -> admitted += endpoint })
    }

    @Test fun proofFailureAndExplicitRejectionAreNotAutomaticPairingRecovery() {
        assertTrue(PairingRecoveryPolicy.retryable(mismatch()))
        assertTrue(PairingRecoveryPolicy.retryable(ConnectionFailure(ConnectionStage.Confirming,FailureCategory.RemoteRefreshRequired)))
        assertFalse(PairingRecoveryPolicy.retryable(ConnectionFailure(ConnectionStage.Round1,FailureCategory.InvalidProof)))
        assertFalse(PairingRecoveryPolicy.retryable(ConnectionFailure(ConnectionStage.VerifyingRemoteKey,FailureCategory.RemoteRejected)))
        assertFalse(PairingRecoveryPolicy.retryable(ConnectionFailure(ConnectionStage.Round1,FailureCategory.RemoteRejected,evidence=FailureEvidence.TokenHashMismatch)))
        assertFalse(PairingRecoveryPolicy.retryable(ConnectionFailure(ConnectionStage.Persisting,FailureCategory.StorageFailure)))
    }
}
