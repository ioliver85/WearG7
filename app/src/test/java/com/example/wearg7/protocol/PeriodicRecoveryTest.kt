package com.example.wearg7.protocol
import com.example.wearg7.periodicReading
import com.example.wearg7.bluetooth.RecoveryTarget
import com.example.wearg7.bluetooth.SensorCandidate
import com.example.wearg7.ui.PeriodicPhase
import com.example.wearg7.ui.windowDiagnosticAt
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class PeriodicRecoveryTest {
    @Test fun freshRecoveryRequiresMeasurementPastTheQuantizationMargin() {
        val policy = com.example.wearg7.glucose.PeriodicReadingPolicy()
        val floor = 10_000L
        assertFalse(policy.measuredAfter(periodicReading(time = 10_999L), floor))
        assertTrue(policy.measuredAfter(periodicReading(time = 11_000L), floor))
        assertTrue(policy.measuredAfter(periodicReading(time = 11_001L), floor))
    }

    @Test fun coldRecoveryKeepsWaitingAfterAnOldSampleAndAdmitsTheNextMeasurement() = runTest {
        var calls = 0
        var admitted = 0
        val coordinator = PeriodicGlucoseCoordinator(
            FollowupSeed(1, RecoveryTarget("synthetic", 1), null, recovering = true),
            FollowupSessionPort { _, _, _, _, _ ->
                calls++
                FollowupResult.Candidate(periodicReading(time = testScheduler.currentTime, measurement = 1000L + calls))
            },
            { testScheduler.currentTime }, { ConnectionPrerequisites(granted = true) },
            firstMeasurementFloor = 0,
            awaitFallback = { error("El arranque sin referencia conserva su espera") },
            onReadingAdmitted = { _, _, _ -> admitted++ },
        )
        val job = launch { coordinator.run("") }
        runCurrent()
        assertEquals(PeriodicPhase.Recovering, coordinator.state.value.phase)
        assertNull(coordinator.state.value.latestReading)
        assertEquals(0, admitted)
        advanceTimeBy(17_000)
        runCurrent()
        assertEquals(1, admitted)
        coordinator.stop()
        job.join()
    }

    @Test fun exhaustedWindowWaitsForNextSensorWindow() = runTest {
        val first = periodicReading()
        val starts = mutableListOf<Long>()
        val runner = object : FollowupSessionPort {
            override suspend fun run(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
                generation: Long, remainingBudgetMs: Long): FollowupResult = error("Se esperaba un intento de ventana")

            override suspend fun runWindow(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
                generation: Long, remainingBudgetMs: Long, candidate: SensorCandidate?, scanBudgetMs: Long?,
                directBondedFallback: Boolean): FollowupResult {
                starts += testScheduler.currentTime
                assertNull(candidate)
                assertEquals(45_000L, scanBudgetMs)
                assertFalse(directBondedFallback)
                if (starts.size == 1) {
                    delay(checkNotNull(scanBudgetMs))
                    return FollowupResult.Failed(ConnectionFailure(ConnectionStage.Scanning, FailureCategory.NotFound))
                }
                delay(15_000)
                return FollowupResult.Candidate(periodicReading(600_000, 1600, 3))
            }
        }
        val coordinator = PeriodicGlucoseCoordinator(FollowupSeed(1, RecoveryTarget("synthetic", 1), first),
            runner, { testScheduler.currentTime }, { ConnectionPrerequisites(granted = true) })
        val job = launch { coordinator.run("0123") }

        advanceTimeBy(330_000)
        runCurrent()
        assertEquals(listOf(285_000L), starts)
        assertSame(first, coordinator.state.value.latestReading)
        assertEquals(PeriodicPhase.Recovering, coordinator.state.value.phase)
        assertEquals(600_000L, coordinator.state.value.nextDueElapsedMs)
        assertEquals("Sensor no detectado", coordinator.state.value.lastWindowResult)

        advanceTimeBy(255_000)
        assertEquals(1, starts.size)
        runCurrent()
        assertEquals(listOf(285_000L, 585_000L), starts)
        advanceTimeBy(15_000)
        runCurrent()
        assertEquals(3, coordinator.state.value.latestReading?.sequence)
        assertEquals("Lectura recibida", coordinator.state.value.lastWindowResult)
        assertEquals(PeriodicPhase.Waiting, coordinator.state.value.phase)
        coordinator.stop()
        job.join()
    }

    @Test fun delayedAlarmSkipsExpiredWindowAndUsesRemainingScanTime() = runTest {
        val alarms = mutableListOf<Long>()
        val runner = object : FollowupSessionPort {
            override suspend fun run(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
                generation: Long, remainingBudgetMs: Long): FollowupResult = error("Se esperaba un intento de ventana")

            override suspend fun runWindow(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
                generation: Long, remainingBudgetMs: Long, candidate: SensorCandidate?, scanBudgetMs: Long?,
                directBondedFallback: Boolean): FollowupResult {
                assertEquals(610_000L, testScheduler.currentTime)
                assertEquals(20_000L, scanBudgetMs)
                assertTrue(directBondedFallback)
                return FollowupResult.Failed(ConnectionFailure(ConnectionStage.Connecting, FailureCategory.Disconnected))
            }
        }
        val coordinator = PeriodicGlucoseCoordinator(
            FollowupSeed(1, RecoveryTarget("synthetic", 1), periodicReading()),
            runner, { testScheduler.currentTime }, { ConnectionPrerequisites(granted = true) },
            awaitDue = { due ->
                alarms += due
                val delivery = when (alarms.size) {
                    1 -> 330_000L
                    2 -> 610_000L
                    else -> due
                }
                delay(delivery - testScheduler.currentTime)
            },
            awaitAdvertisement = { awaitCancellation() },
        )
        val job = launch { coordinator.run("0123") }
        advanceTimeBy(330_000)
        assertNull(coordinator.state.value.windowDiagnosticAt(329_999))
        assertEquals("Venció sin inicio de escaneo registrado", coordinator.state.value.windowDiagnosticAt(330_000))
        runCurrent()
        assertEquals("El reloj despertó fuera de la ventana", coordinator.state.value.lastWindowResult)

        advanceTimeBy(280_000)
        runCurrent()
        assertEquals(listOf(310_000L, 610_000L, 910_000L), alarms)
        assertEquals("Desconexión durante la conexión", coordinator.state.value.lastWindowResult)
        assertEquals(PeriodicPhase.Recovering, coordinator.state.value.phase)
        coordinator.stop()
        job.join()
    }

    @Test fun nonRecoverableAndStoragePendingStopImmediately()=runTest {
        for(result in listOf(FollowupResult.Failed(ConnectionFailure(ConnectionStage.VerifyingRemoteKey,FailureCategory.InvalidProof)),FollowupResult.StoragePending)) {
            var calls=0
            val c=PeriodicGlucoseCoordinator(FollowupSeed(1,RecoveryTarget("synthetic",1),periodicReading()),FollowupSessionPort {_,_,_,_,_->calls++;result},
                {testScheduler.currentTime},{ConnectionPrerequisites(granted=true)})
            launch{c.run("0123")};advanceUntilIdle();assertEquals(1,calls);assertEquals(PeriodicPhase.Stopped,c.state.value.phase)
        }
    }
    @Test fun advertisementDuringGraceWinsAndAlarmStillProvidesOneFallback() = runTest {
        val candidate = SensorCandidate("synthetic", Any())
        val attempts = mutableListOf<Triple<SensorCandidate?, Long?, Boolean>>()
        var listening = false
        var alarmPending = false
        val runner = object : FollowupSessionPort {
            override suspend fun run(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
                generation: Long, remainingBudgetMs: Long): FollowupResult = error("Se esperaba un intento de ventana")

            override suspend fun runWindow(target: RecoveryTarget, code: String, prerequisites: ConnectionPrerequisites,
                generation: Long, remainingBudgetMs: Long, candidate: SensorCandidate?, scanBudgetMs: Long?,
                directBondedFallback: Boolean): FollowupResult {
                attempts += Triple(candidate, scanBudgetMs, directBondedFallback)
                return FollowupResult.NoProgress
            }
        }
        val coordinator = PeriodicGlucoseCoordinator(
            FollowupSeed(1, RecoveryTarget("synthetic", 1), periodicReading()),
            runner, { testScheduler.currentTime }, { ConnectionPrerequisites(granted = true) },
            awaitDue = { error("La ventana usa el respaldo periódico") },
            awaitFallback = { due ->
                alarmPending = true
                try { delay(due - testScheduler.currentTime) } finally { alarmPending = false }
            },
            awaitAdvertisement = { windowDue ->
                listening = true
                try {
                    if (testScheduler.currentTime != 0L) awaitCancellation()
                    assertNull(windowDue(284_999L, 285_000L))
                    assertEquals(300_000L, windowDue(329_999L, 329_999L))
                    assertNull(windowDue(329_999L, 330_000L))
                    assertNull(windowDue(330_000L, 330_000L))
                    assertEquals(600_000L, windowDue(585_000L, 585_000L))
                    delay(306_000L)
                    AdvertisementWake(candidate, checkNotNull(windowDue(306_000L, 306_000L)))
                } finally {
                    listening = false
                }
            },
        )
        val job = launch { coordinator.run("") }
        runCurrent()
        assertTrue(listening)
        assertTrue(alarmPending)
        advanceTimeBy(300_000)
        runCurrent()
        assertTrue(attempts.isEmpty())
        assertTrue(listening)
        advanceTimeBy(6_000)
        runCurrent()
        assertEquals(listOf(Triple(candidate, 24_000L, false)), attempts)
        advanceTimeBy(294_000)
        runCurrent()
        assertEquals(1, attempts.size)
        assertTrue(listening)
        advanceTimeBy(10_000)
        runCurrent()
        assertEquals(listOf(Triple(candidate, 24_000L, false), Triple(null, 20_000L, true)), attempts)
        advanceTimeBy(295_000)
        runCurrent()
        assertEquals(2, attempts.size)
        assertTrue(listening)
        assertTrue(alarmPending)
        coordinator.stop()
        job.join()
        assertFalse(listening)
        assertFalse(alarmPending)
        advanceTimeBy(5_000)
        assertEquals(2, attempts.size)
    }

    @Test fun unavailableAdvertisementKeepsTheSameAlarmDeadline() = runTest {
        val alarms = mutableListOf<Long>()
        val attempts = mutableListOf<Long>()
        val coordinator = PeriodicGlucoseCoordinator(
            FollowupSeed(1, RecoveryTarget("synthetic", 1), periodicReading()),
            FollowupSessionPort { _, _, _, _, _ ->
                attempts += testScheduler.currentTime
                FollowupResult.Cancelled
            },
            { testScheduler.currentTime }, { ConnectionPrerequisites(granted = true) },
            awaitDue = { due ->
                alarms += due
                delay(due - testScheduler.currentTime)
            },
            awaitAdvertisement = { null },
        )
        val job = launch { coordinator.run("") }
        advanceTimeBy(310_000)
        assertTrue(attempts.isEmpty())
        runCurrent()
        job.join()
        assertEquals(listOf(310_000L), alarms)
        assertEquals(alarms, attempts)
    }

    @Test fun storageUncertaintyAfterOuterTimeoutStopsRecovery()=runTest {
        var calls=0;var pending=false
        val runner=object:FollowupSessionPort {
            override val uncertainStorage get()=pending
            override suspend fun run(target:RecoveryTarget,code:String,prerequisites:ConnectionPrerequisites,generation:Long,remainingBudgetMs:Long):FollowupResult {
                calls++;pending=true;awaitCancellation()
            }
        }
        val c=PeriodicGlucoseCoordinator(FollowupSeed(1,RecoveryTarget("synthetic",1),periodicReading()),runner,{testScheduler.currentTime},{ConnectionPrerequisites(granted=true)})
        launch{c.run("0123")};advanceUntilIdle();assertEquals(1,calls)
        assertEquals(PeriodicPhase.Stopped,c.state.value.phase);assertTrue(c.state.value.detail.contains("almacenamiento"))
    }
}
