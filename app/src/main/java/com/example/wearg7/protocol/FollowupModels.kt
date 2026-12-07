package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.RecoveryTarget
import com.example.wearg7.glucose.ValidatedReading

class FollowupSeed(val generation: Long, val target: RecoveryTarget, val firstReading: ValidatedReading?,
                   val recovering: Boolean = false) {
    override fun toString() = "FollowupSeed(redactado)"
}
class PresentationAck(val generation: Long, val attemptId: Long, val sensorMeasurementSeconds: Long, val sequence: Int) {
    fun matches(reading: ValidatedReading) = attemptId == reading.attemptId &&
        sensorMeasurementSeconds == reading.sensorMeasurementSeconds && sequence == reading.sequence
    override fun toString() = "PresentationAck(redactado)"
}
/** Arbitraje en el hilo principal: un inicio aceptado invalida el handoff anterior. */
class FollowupGate {
    var generation = 0L; private set
    private var seed: FollowupSeed? = null
    private var ack: PresentationAck? = null
    private var consumed = false
    fun begin(): Long { generation++; seed = null; ack = null; consumed = false; return generation }
    fun invalidate() { begin() }
    fun completed(value: FollowupSeed) { if (value.generation == generation) seed = value }
    fun presented(value: PresentationAck) { if (value.generation == generation) ack = value }
    fun wasPresented(generation: Long, reading: ValidatedReading) = ack?.let { it.generation == generation && it.matches(reading) } == true
    fun take(visible: Boolean): FollowupSeed? {
        val current = seed ?: return null
        val reading = current.firstReading ?: return null
        if (!visible || consumed || ack?.matches(reading) != true) return null
        consumed = true
        return current
    }
}
