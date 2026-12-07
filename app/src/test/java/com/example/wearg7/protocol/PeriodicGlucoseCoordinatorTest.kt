package com.example.wearg7.protocol
import com.example.wearg7.periodicReading
import com.example.wearg7.bluetooth.*
import com.example.wearg7.ui.PeriodicPhase
import com.example.wearg7.ui.FirstGlucosePresentation
import com.example.wearg7.ui.GlucosePhase
import com.example.wearg7.ui.text
import com.example.wearg7.ui.glucoseValueText
import com.example.wearg7.glucose.GlucoseAdmissionPolicy
import com.example.wearg7.support.FirstGlucoseFixtures.packet
import java.time.Instant
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class PeriodicGlucoseCoordinatorTest {
    @Test fun resumesWithoutSeedReadingAndAdoptsCadenceAfterFirstAdmission() = runTest {
        var attempts = 0
        var missed = 0
        val target = RecoveryTarget("synthetic", 4)
        val coordinator = PeriodicGlucoseCoordinator(FollowupSeed(4, target, null, recovering = true),
            FollowupSessionPort { requested, _, _, _, _ ->
                assertEquals(target.endpointKey, requested.endpointKey)
                attempts++
                if (attempts == 1) FollowupResult.NoProgress
                else FollowupResult.Candidate(periodicReading(testScheduler.currentTime, 1300, 2))
            }, { testScheduler.currentTime }, { ConnectionPrerequisites(granted = true) },
            onReadingMissed = { missed++ })
        val worker = launch { coordinator.run("") }
        runCurrent()
        assertEquals(PeriodicPhase.Recovering, coordinator.state.value.phase)
        assertNull(coordinator.state.value.latestReading)
        advanceTimeBy(17_000)
        runCurrent()
        assertEquals(2, coordinator.state.value.latestReading?.sequence)
        assertNull(coordinator.state.value.changeMgDl)
        assertEquals(317_000L, coordinator.state.value.nextDueElapsedMs)
        assertEquals(0, missed)
        coordinator.stop()
        worker.join()
    }

    @Test fun belowRangeStartsAndContinuesTrackingUntilNumericReading() = runTest {
        fun reading(glucose: Int, sequence: Int) = checkNotNull(
            GlucoseAdmissionPolicy().accept(G7Notification(
                G7GattUuids.ControlData, packet(age = 0, glucose = glucose, seconds = 1000 + sequence * 300, sequence = sequence),
                1, testScheduler.currentTime, Instant.EPOCH
            ), 1)
        )
        val first = reading(38, 1)
        val firstText = FirstGlucosePresentation(GlucosePhase.Received, first).text(0)
        assertTrue("BAJO" in firstText.lines())
        assertFalse("38 mg/dL" in firstText)

        var calls = 0
        val runner = FollowupSessionPort { _, _, _, _, _ ->
            delay(15_000)
            calls++
            FollowupResult.Candidate(reading(if (calls == 1) 39 else 100, calls + 1))
        }
        val coordinator = PeriodicGlucoseCoordinator(
            FollowupSeed(1, RecoveryTarget("synthetic", 1), first), runner,
            { testScheduler.currentTime }, { ConnectionPrerequisites(granted = true) }
        )
        val job = launch { coordinator.run("0123") }
        advanceTimeBy(300_000); runCurrent()
        assertEquals("BAJO", coordinator.state.value.latestReading!!.glucoseValueText())
        assertEquals(2, coordinator.state.value.latestReading!!.sequence)
        advanceTimeBy(300_000); runCurrent()
        assertEquals("100", coordinator.state.value.latestReading!!.glucoseValueText())
        assertNull(coordinator.state.value.changeMgDl)
        assertEquals(2, calls)
        coordinator.stop(); job.cancelAndJoin()
    }
    @Test fun threeWindowsContinueAndReplaceAtomicallyWithoutDrift()=runTest {
        var calls=0
        val runner=FollowupSessionPort { _,_,_,_,_ ->
            delay(15_000)
            calls++
            FollowupResult.Candidate(periodicReading(
                testScheduler.currentTime, 1000 + calls * 300L, calls + 1,
                glucose = if (calls == 1) 100 else 95, trend = if (calls == 1) -2.0 else null
            ))
        }
        val c=PeriodicGlucoseCoordinator(FollowupSeed(1,RecoveryTarget("synthetic",1),periodicReading(glucose = 95)),runner,{testScheduler.currentTime},{ConnectionPrerequisites(granted=true)})
        val j=launch{c.run("0123")}; runCurrent(); assertEquals(0,calls)
        listOf(5, -5, 0).forEachIndexed { index, expected ->
            advanceTimeBy(300_000)
            runCurrent()
            assertEquals(index + 1, calls)
            assertEquals(1000 + (index + 1) * 300L, c.state.value.latestReading!!.sensorMeasurementSeconds)
            assertEquals(expected, c.state.value.changeMgDl)
        }
        assertNull(c.state.value.latestReading!!.trendRate);assertEquals(PeriodicPhase.Waiting,c.state.value.phase)
        advanceTimeBy(300000);runCurrent();assertEquals(4,calls);c.stop();j.cancelAndJoin()
        assertEquals(0, c.state.value.changeMgDl)
    }
    @Test fun delayedWakeAcquiresOnceAndStopCancelsNextAlarm() = runTest {
        val deadlines = mutableListOf<Long>()
        var cancelled = 0
        var acquisitions = 0
        var missed = 0
        val coordinator = PeriodicGlucoseCoordinator(
            FollowupSeed(1, RecoveryTarget("synthetic", 1), periodicReading()),
            FollowupSessionPort { _, _, _, _, _ ->
                acquisitions++
                FollowupResult.Candidate(periodicReading(testScheduler.currentTime, 1900, 4, glucose = 125))
            },
            { testScheduler.currentTime }, { ConnectionPrerequisites(granted = true) },
            onReadingMissed = { missed++ },
            awaitDue = { due ->
                deadlines += due
                if (deadlines.size == 1) delay(900_000)
                if (deadlines.size == 3) try { awaitCancellation() } finally { cancelled++ }
            },
        )
        val job = launch { coordinator.run("0123") }
        advanceTimeBy(900_000)
        runCurrent()
        assertEquals(listOf(285_000L, 885_000L, 1_185_000L), deadlines)
        assertEquals(1, acquisitions)
        assertEquals(1, missed)
        assertEquals(5, coordinator.state.value.changeMgDl)
        coordinator.stop()
        job.join()
        assertEquals(1, cancelled)
    }

    @Test fun alertsOncePerFailedWindowAndIgnoresCancellation() = runTest {
        var attempts = 0
        val alerts = mutableListOf<Long>()
        val coordinator = PeriodicGlucoseCoordinator(
            FollowupSeed(1, RecoveryTarget("synthetic", 1), periodicReading()),
            FollowupSessionPort { _, _, _, _, _ ->
                delay(15_000)
                when (++attempts) {
                    3 -> FollowupResult.Candidate(periodicReading(testScheduler.currentTime, 1900, 4))
                    5 -> FollowupResult.Cancelled
                    else -> FollowupResult.NoProgress
                }
            },
            { testScheduler.currentTime }, { ConnectionPrerequisites(granted = true) },
            onReadingMissed = { alerts += testScheduler.currentTime },
        )
        val worker = launch { coordinator.run("") }
        advanceTimeBy(1_500_000)
        runCurrent()
        worker.join()
        assertEquals(listOf(300_000L, 600_000L, 1_200_000L), alerts)
        assertEquals(4, coordinator.state.value.latestReading?.sequence)
    }

    @Test fun delayedConfirmationDoesNotPublishCandidateEarly()=runTest {
        val confirmed=CompletableDeferred<Unit>();val first=periodicReading()
        val runner=FollowupSessionPort {_,_,_,_,_->confirmed.await();FollowupResult.Candidate(periodicReading(testScheduler.currentTime,1300,2))}
        val c=PeriodicGlucoseCoordinator(FollowupSeed(1,RecoveryTarget("synthetic",1),first),runner,{testScheduler.currentTime},{ConnectionPrerequisites(granted=true)})
        val j=launch{c.run("0123")};advanceTimeBy(304000);runCurrent();assertSame(first,c.state.value.latestReading)
        confirmed.complete(Unit);runCurrent();assertEquals(2,c.state.value.latestReading!!.sequence)
        c.stop();j.cancelAndJoin()
    }
}
