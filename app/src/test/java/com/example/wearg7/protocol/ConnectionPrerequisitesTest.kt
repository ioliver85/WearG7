package com.example.wearg7.protocol
import org.junit.Assert.*
import org.junit.Test
class ConnectionPrerequisitesTest {
    @Test fun permissionsArePrioritizedAndRecoverable() {
        assertEquals(Recovery.RequestPermissions,ConnectionPrerequisites().failure()?.recovery)
        assertEquals(Recovery.ApplicationSettings,ConnectionPrerequisites(requestedBefore=true).failure()?.recovery)
        assertEquals(Recovery.RequestPermissions,ConnectionPrerequisites(requestedBefore=true,rationale=true).failure()?.recovery)
    }
    @Test fun bluetoothAndLocationHaveSeparateActions() {
        assertEquals(Recovery.None,ConnectionPrerequisites(granted=true,available=false).failure()?.recovery)
        assertEquals(Recovery.BluetoothSettings,ConnectionPrerequisites(granted=true,enabled=false).failure()?.recovery)
        assertEquals(Recovery.LocationSettings,ConnectionPrerequisites(granted=true,locationEnabled=false).failure()?.recovery)
        assertNull(ConnectionPrerequisites(granted=true).failure())
    }
    @Test fun deadlineMilestoneAndExpiryAreMutuallyExclusive() {
        var clock=0L; val first=InitialDeadline({clock},60)
        clock=59; assertTrue(first.authenticate()); clock=60; assertFalse(first.expire())
        val second=InitialDeadline({clock},60); clock=120
        assertFalse(second.authenticate()); assertEquals(InitialOutcome.Failed,second.outcome())
    }
}
