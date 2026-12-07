package com.example.wearg7.service

import org.junit.Assert.*
import org.junit.Test

class FollowupWakeSchedulerTest {
    @Test fun supportedIdleAlarmIsTheOnlyAlarmRegistered() {
        val mode = armFollowupAlarm({}) { fail("Ya hay un respaldo registrado") }
        assertEquals(FollowupAlarmMode.ExactWhileIdle, mode)
    }

    @Test fun unavailableIdleAlarmRegistersTheCompatibleFallback() {
        var exactCalls = 0
        val mode = armFollowupAlarm(null) { exactCalls++ }
        assertEquals(FollowupAlarmMode.Exact, mode)
        assertEquals(1, exactCalls)
    }

    @Test fun missingOrRejectedIdleApiFallsBackOnce() {
        for (error in listOf(NoSuchMethodError(), SecurityException(), UnsupportedOperationException())) {
            val calls = mutableListOf<String>()
            val mode = armFollowupAlarm({
                calls += "idle"
                throw error
            }) { calls += "exact" }
            assertEquals(FollowupAlarmMode.Exact, mode)
            assertEquals(listOf("idle", "exact"), calls)
        }
    }

    @Test fun finalPlatformFailureIsNotHidden() {
        val error = SecurityException()
        val actual = assertThrows(SecurityException::class.java) {
            armFollowupAlarm({ throw UnsupportedOperationException() }) { throw error }
        }
        assertSame(error, actual)
    }
}
