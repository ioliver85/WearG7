package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.*
import com.example.wearg7.logging.TraceContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FollowupTargetTrackerTest {
    @Test fun legacyAndDiagnosticDispatchRemainTransparent() = runTest {
        var legacy = 0; var diagnostic = 0
        val unique = ScanOutcome.Unique(SensorCandidate("synthetic", Any()))
        val old = object: CandidateScanner {
            override suspend fun findInitialSensor(budget: ManualSearchBudget): ScanOutcome { legacy++; return unique }
            override suspend fun findSensor(): ScanOutcome { legacy++; return unique }
            override suspend fun findSensor(target: RecoveryTarget): ScanOutcome { legacy++; return unique }
        }
        val tracker = FollowupTargetTracker(old); tracker.begin(1)
        assertSame(unique, tracker.searchInitial(ManualSearchBudget({0L}, 100), TraceContext.None))
        assertSame(unique, tracker.search(TraceContext.None))
        assertSame(unique, tracker.search(RecoveryTarget("synthetic",1), TraceContext.None))
        assertEquals(3, legacy); assertEquals("synthetic", tracker.target(1)!!.endpointKey)
        val modern = object: DiagnosticCandidateScanner, CandidateScanner by old {
            override suspend fun findSensor(trace: TraceContext): ScanOutcome { diagnostic++; return unique }
        }
        FollowupTargetTracker(modern).search(TraceContext.None)
        assertEquals(1, diagnostic); assertEquals(3, legacy)
    }
    @Test fun lateResultCannotCaptureAnotherGenerationAndExceptionsKeepIdentity() = runTest {
        val response = CompletableDeferred<ScanOutcome>()
        val expected = IllegalStateException("synthetic")
        val source = object: CandidateScanner {
            override suspend fun findInitialSensor(budget: ManualSearchBudget) = response.await()
            override suspend fun findSensor(): ScanOutcome = throw expected
        }
        val tracker = FollowupTargetTracker(source); tracker.begin(1)
        val task = launch { tracker.findInitialSensor(ManualSearchBudget({0L},100)) }; runCurrent()
        tracker.begin(2); response.complete(ScanOutcome.Unique(SensorCandidate("synthetic",Any())))
        task.join(); assertNull(tracker.target(2))
        try { tracker.findSensor(); fail() } catch (e: IllegalStateException) { assertSame(expected,e) }
    }
}
