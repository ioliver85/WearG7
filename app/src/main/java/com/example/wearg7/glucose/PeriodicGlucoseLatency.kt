package com.example.wearg7.glucose

internal class PeriodicGlucoseLatency {
    private data class Admission(val reading: ValidatedReading, val elapsedMs: Long)

    private var pending: Admission? = null

    @Synchronized
    fun admitted(reading: ValidatedReading, elapsedMs: Long) {
        pending = Admission(reading, elapsedMs)
    }

    @Synchronized
    fun presented(reading: ValidatedReading, elapsedMs: Long): Long? {
        val admission = pending ?: return null
        if (admission.reading !== reading) return null
        pending = null
        return elapsedMs - admission.elapsedMs
    }

    @Synchronized
    fun clear(reading: ValidatedReading) {
        if (pending?.reading === reading) pending = null
    }

    companion object {
        val debug = PeriodicGlucoseLatency()
        const val LOG_TAG = "WearG7PeriodicLatency"
    }
}
