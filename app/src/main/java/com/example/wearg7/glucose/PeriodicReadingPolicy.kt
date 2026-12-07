package com.example.wearg7.glucose

class PeriodicReadingPolicy {
    internal fun measuredAfter(reading: ValidatedReading, floorElapsedMs: Long): Boolean =
        reading.receivedElapsedMs - reading.ageAtReceptionMs - 1_000L >= floorElapsedMs

    fun nextDue(reading: ValidatedReading): Long = reading.receivedElapsedMs + PERIOD_MS - reading.ageAtReceptionMs

    fun nextWindowAtOrAfter(reading: ValidatedReading, earliest: Long): Long {
        val due = nextDue(reading)
        if (earliest <= due) return due
        val periods = (earliest - due - 1) / PERIOD_MS + 1
        return due + periods * PERIOD_MS
    }

    fun accepts(previous: ValidatedReading?, next: ValidatedReading, now: Long): Boolean =
        ReadingFreshness.classify(next, now) == Freshness.Current &&
            (previous == null || (next.sensorMeasurementSeconds > previous.sensorMeasurementSeconds &&
                next.sequence > previous.sequence))

    private companion object {
        const val PERIOD_MS = 300_000L
    }
}
