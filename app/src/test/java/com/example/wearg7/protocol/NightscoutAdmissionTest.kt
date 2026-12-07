package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.RecoveryTarget
import com.example.wearg7.periodicReading
import com.example.wearg7.support.FirstGlucoseFixtures
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NightscoutAdmissionTest {
    @Test fun initialReadingEmitsOnlyAfterSuccessfulAdmission() = runTest {
        val emitted = mutableListOf<Pair<String, Int?>>()
        for (fail in listOf(true, false)) {
            val session = GlucoseSession({ testScheduler.currentTime },
                FirstGlucoseFixtures.packet(glucose = 38), failWrite = fail)
            val machine = fixtureMachine(session, { testScheduler.currentTime },
                onReadingAdmitted = { endpoint, reading, _ ->
                    emitted += endpoint to reading.originalGlucoseMgDl
                    assertNull(reading.glucoseMgDl)
                })
            machine.startDiscovery("0123", ConnectionPrerequisites(granted = true))
            assertEquals(if (fail) 0 else 1, emitted.size)
        }
        assertEquals("synthetic" to 38, emitted.single())
    }

    @Test fun cancelledAcquisitionDoesNotPublishOverAnEarlierAdmission() = runTest {
        val releaseLateResponse = CompletableDeferred<Unit>()
        val emitted = mutableListOf<Int>()
        var attempts = 0
        val coordinator = PeriodicGlucoseCoordinator(
            FollowupSeed(1, RecoveryTarget("synthetic", 1), periodicReading()),
            FollowupSessionPort { _, _, _, _, _ ->
                attempts++
                if (attempts == 2) withContext(NonCancellable) { releaseLateResponse.await() }
                FollowupResult.Candidate(periodicReading(testScheduler.currentTime, 1000L + 300L * attempts, attempts + 1))
            }, { testScheduler.currentTime }, { ConnectionPrerequisites(granted = true) },
            onReadingAdmitted = { _, reading, _ -> emitted += reading.sequence },
        )
        val job = launch { coordinator.run("0123") }
        advanceTimeBy(600_000)
        runCurrent()
        assertEquals(2, attempts)
        coordinator.stop()
        releaseLateResponse.complete(Unit)
        job.join()
        assertEquals(listOf(2), emitted)
        assertEquals(2, coordinator.state.value.latestReading?.sequence)
    }

    @Test fun periodicAdmissionExcludesSeedAndDuplicates() = runTest {
        val initial = periodicReading()
        val emitted = mutableListOf<Int>()
        var attempts = 0
        val coordinator = PeriodicGlucoseCoordinator(
            FollowupSeed(1, RecoveryTarget("synthetic", 1), initial),
            FollowupSessionPort { _, _, _, _, _ ->
                attempts++
                FollowupResult.Candidate(if (attempts == 1) initial
                    else periodicReading(testScheduler.currentTime, 1300, 2))
            },
            { testScheduler.currentTime }, { ConnectionPrerequisites(granted = true) },
            onReadingAdmitted = { endpoint, reading, at ->
                assertEquals("synthetic", endpoint)
                assertEquals(testScheduler.currentTime, at)
                emitted += reading.sequence
            },
        )
        val job = launch { coordinator.run("0123") }
        runCurrent()
        assertTrue(emitted.isEmpty())
        advanceTimeBy(300_000)
        runCurrent()
        assertTrue(emitted.isEmpty())
        advanceTimeBy(300_000)
        runCurrent()
        assertEquals(listOf(2), emitted)
        coordinator.stop()
        job.join()
    }
}
