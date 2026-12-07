package com.example.wearg7.glucose
import com.example.wearg7.periodicReading
import org.junit.Assert.*
import org.junit.Test
class PeriodicReadingPolicyTest {
    @Test fun scheduleUsesMeasurementNotReceptionAndKeepsCivilClockOut() {
        val policy = PeriodicReadingPolicy()
        assertEquals(290000L, policy.nextDue(periodicReading(time=10000, age=20000)))
        assertEquals(-100000L, policy.nextDue(periodicReading(age=400000)))
    }
    @Test fun sameValueWithNewTimeIsNewButDuplicatesRetrogradeAndStaleAreNot() {
        val p=PeriodicReadingPolicy(); val old=periodicReading()
        assertTrue(p.accepts(old,periodicReading(time=300000,measurement=1300,sequence=2),300000))
        assertFalse(p.accepts(old,periodicReading(),0))
        assertFalse(p.accepts(old,periodicReading(measurement=999,sequence=2),0))
        assertFalse(p.accepts(old,periodicReading(measurement=1300,sequence=1),0))
        assertFalse(p.accepts(old,periodicReading(measurement=1300,sequence=2),600000))
    }
}
