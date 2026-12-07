package com.example.wearg7.glucose

import com.example.wearg7.periodicReading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PeriodicGlucoseLatencyTest {
    @Test
    fun measuresOnlyTheFirstDrawOfTheAdmittedReading() {
        val latency = PeriodicGlucoseLatency()
        val reading = periodicReading()
        val other = periodicReading()

        assertNull(latency.presented(reading, 100))
        latency.admitted(reading, 200)
        assertNull(latency.presented(other, 250))
        assertEquals(80L, latency.presented(reading, 280) ?: -1L)
        assertNull(latency.presented(reading, 300))
    }

    @Test
    fun dropsSupersededAndStoppedReadings() {
        val latency = PeriodicGlucoseLatency()
        val previous = periodicReading()
        val latest = periodicReading()

        latency.admitted(previous, 100)
        latency.admitted(latest, 200)
        latency.clear(previous)
        assertNull(latency.presented(previous, 250))
        assertEquals(60L, latency.presented(latest, 260) ?: -1L)

        latency.admitted(latest, 300)
        latency.clear(latest)
        assertNull(latency.presented(latest, 350))
    }
}
