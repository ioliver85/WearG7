package com.example.wearg7.protocol

import com.example.wearg7.service.FollowupSessionStore
import com.example.wearg7.service.SensorForgetState
import com.example.wearg7.storage.FollowupIntent
import com.example.wearg7.storage.FollowupMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FollowupForgetTest {
    @Test fun activeSessionClosesBeforeCredentialsAreForgotten() = runTest {
        val sessions = FollowupSessionStore(scope = this)
        val events = mutableListOf<String>()
        val closed = CompletableDeferred<Unit>()
        sessions.attachIntent(FollowupIntent(FollowupMode.Active)) {
            assertEquals(FollowupMode.Inactive, it.mode)
            events += "persist"
            true
        }
        assertNotNull(sessions.claimRestore(closed))
        sessions.cancelService = { events += "cancel service" }
        val cancelForeground: suspend () -> Unit = { events += "cancel foreground" }
        val clear: suspend () -> Boolean = { events += "clear"; true }

        sessions.forgetSensor(cancelForeground, clear)
        sessions.forgetSensor(cancelForeground, clear)
        assertEquals(SensorForgetState.Working, sessions.sensorForgetState.value)
        assertTrue(sessions.blocksEntry)
        assertNull(sessions.claimRestore(CompletableDeferred()))
        testScheduler.runCurrent()
        assertFalse("clear" in events)

        closed.complete(Unit)
        testScheduler.runCurrent()
        assertEquals(listOf("cancel service", "cancel foreground", "persist", "clear"), events)
        assertEquals(SensorForgetState.Done, sessions.sensorForgetState.value)
        assertNull(sessions.state.value)
        assertFalse(sessions.blocksEntry)
        assertFalse(sessions.wantsRestore)
    }

    @Test fun pausedSessionOffersRetryWithoutReopeningAdmission() = runTest {
        var saveSucceeds = false
        var clearSucceeds = false
        val sessions = FollowupSessionStore(initiallyPaused = true, savePaused = { paused ->
            assertFalse(paused)
            saveSucceeds
        }, scope = this)
        var calls = 0
        val clear: suspend () -> Boolean = { calls++; clearSucceeds }

        sessions.forgetSensor({}, clear)
        testScheduler.runCurrent()
        assertEquals(0, calls)
        assertEquals(SensorForgetState.Failed, sessions.sensorForgetState.value)
        assertFalse(sessions.canResume)

        saveSucceeds = true
        sessions.forgetSensor({}, clear)
        testScheduler.runCurrent()
        assertEquals(1, calls)
        assertEquals(SensorForgetState.Failed, sessions.sensorForgetState.value)
        assertTrue(sessions.blocksEntry)

        clearSucceeds = true
        sessions.forgetSensor({}, clear)
        testScheduler.runCurrent()
        assertEquals(SensorForgetState.Done, sessions.sensorForgetState.value)
        assertNull(sessions.state.value)
        assertFalse(sessions.blocksEntry)
    }
}
