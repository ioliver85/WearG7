package com.example.wearg7

import com.example.wearg7.protocol.*
import com.example.wearg7.bluetooth.RecoveryTarget
import com.example.wearg7.glucose.ValidatedReading
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

internal fun periodicReading(time: Long = 0, measurement: Long = 1000, sequence: Int = 1,
    glucose: Int = 120, age: Long = 0, trend: Double? = null) = ValidatedReading(
    10, glucose, trend, Instant.EPOCH, Instant.EPOCH, time, age, measurement, sequence)
class FirstReadingBoundaryTest {
    private fun seed(g: Long) = FollowupSeed(g, RecoveryTarget("synthetic", g), periodicReading())
    private fun ack(g: Long) = PresentationAck(g, 10, 1000, 1)
    @Test fun bothOrdersRequireBothMilestonesAndConsumeOnce() {
        repeat(2) { order ->
            val gate = FollowupGate(); val g = gate.begin()
            if (order == 0) gate.presented(ack(g)) else gate.completed(seed(g))
            assertNull(gate.take(true))
            if (order == 0) gate.completed(seed(g)) else gate.presented(ack(g))
            assertNotNull(gate.take(true)); assertNull(gate.take(true))
        }
    }
    @Test fun acceptedBInvalidatesAWithoutAffectingB() {
        val gate = FollowupGate(); val a = gate.begin(); gate.completed(seed(a))
        val b = gate.begin(); gate.presented(ack(a)); assertNull(gate.take(true))
        gate.completed(seed(b)); assertNull(gate.take(true)); gate.presented(ack(b))
        assertEquals(b, gate.take(true)!!.generation)
    }
    @Test fun hiddenCancelledAndMismatchedNeverStart() {
        val gate = FollowupGate(); val g = gate.begin(); gate.completed(seed(g)); gate.presented(ack(g))
        assertNull(gate.take(false)); gate.invalidate(); gate.presented(ack(g)); assertNull(gate.take(true))
        val h = gate.begin(); gate.completed(seed(h)); gate.presented(PresentationAck(h, 99, 1000, 1))
        assertNull(gate.take(true))
    }
    @Test fun failuresWithoutCompletionAndRepeatedAckNeverStart() {
        val gate = FollowupGate(); val g = gate.begin(); repeat(4) { gate.presented(ack(g)) }
        assertNull(gate.take(true))
    }
}
