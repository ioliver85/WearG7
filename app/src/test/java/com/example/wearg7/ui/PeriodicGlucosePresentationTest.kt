package com.example.wearg7.ui
import com.example.wearg7.periodicReading
import org.junit.Assert.*
import org.junit.Test
class PeriodicGlucosePresentationTest {
    @Test fun periodicScreenShowsSignedDifference() {
        val examples = mapOf(
            5 to "+5",
            -5 to "-5",
            0 to "0",
        )
        for ((change, expected) in examples) {
            assertEquals(expected, glucoseChangeText(change))
        }
    }

    @Test fun firstReadingHasNoDifferenceEvenWithSensorTrend() {
        val first = FirstGlucosePresentation(GlucosePhase.Received, periodicReading(trend = 1.0))
        assertTrue("Tendencia no disponible" in first.text(0).lines())
    }

    @Test fun pauseControlTracksLifecycleWithoutRequiringAReading() {
        fun control(phase: PeriodicPhase) = PeriodicGlucosePresentation(1, phase, null).pauseControl()
        assertEquals(PauseControl(false), control(PeriodicPhase.Waiting))
        assertEquals(PauseControl(false), control(PeriodicPhase.Recovering))
        assertEquals(PauseControl(false, false), control(PeriodicPhase.Pausing))
        assertEquals(PauseControl(true), control(PeriodicPhase.Paused))
        assertEquals(PauseControl(true, false), control(PeriodicPhase.Resuming))
        assertEquals(PauseControl(false), control(PeriodicPhase.PauseFailed))
    }

    @Test fun ageUsesWholeMinutesAndOmitsUnknownAge() {
        val reading = periodicReading()
        assertNull(reading.glucoseAgeText(-1))
        assertEquals("Hace 0 minutos", reading.glucoseAgeText(0))
        assertEquals("Hace 1 minuto", reading.glucoseAgeText(119_999))
        assertEquals("Hace 2 minutos", reading.glucoseAgeText(120_000))
        assertEquals("Hace 10 minutos", reading.glucoseAgeText(600_000))
    }
}
