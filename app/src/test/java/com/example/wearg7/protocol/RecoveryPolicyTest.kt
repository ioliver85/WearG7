package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.RecoveryTarget
import org.junit.Assert.*
import org.junit.Test

class RecoveryPolicyTest {
    @Test fun absoluteBudgetAndThreeAttempts() {
        val c = RecoveryCycle(1, RecoveryTarget("synthetic", 1), 100)
        assertFalse(c.canStart(5099)); assertTrue(c.canStart(5100))
        c.start(5100); c.scheduleNext(6000)
        assertFalse(c.canStart(20999)); assertTrue(c.canStart(21000))
        c.start(21000); c.scheduleNext(22000)
        assertFalse(c.canStart(51999)); assertTrue(c.canStart(52000))
        c.start(52000); assertFalse(c.canStart(60000))
        assertEquals(600100, c.deadlineElapsedMs)
        assertFalse(c.finish(RecoveryTerminal.Recovered, 600100))
        assertTrue(c.finish(RecoveryTerminal.Exhausted, 600100))
        assertFalse(c.finish(RecoveryTerminal.Recovered, 600099))
    }
    @Test fun allowlistIsClosedForEveryCategoryAndStage() {
        for(stage in ConnectionStage.entries) for(category in FailureCategory.entries) {
            val expected = category == FailureCategory.Disconnected ||
                category == FailureCategory.NotFound && stage == ConnectionStage.Scanning ||
                category == FailureCategory.Timeout && (stage in ConnectionStage.Scanning..ConnectionStage.Bonding ||
                    stage == ConnectionStage.ReceivingGlucose) ||
                category == FailureCategory.InitialDeadline && stage in ConnectionStage.Scanning..ConnectionStage.Preparing ||
                category == FailureCategory.BondFailed && stage == ConnectionStage.Bonding
            assertEquals("$stage/$category", expected, RecoveryPolicy.retryable(ConnectionFailure(stage, category)))
        }
    }
    @Test fun finalAttemptDoesNotHideInterventionOrPending() {
        assertEquals(RecoveryTerminal.Exhausted, RecoveryPolicy.terminal(ConnectionFailure(ConnectionStage.Connecting,FailureCategory.Disconnected),3,false))
        assertEquals(RecoveryTerminal.InterventionRequired, RecoveryPolicy.terminal(ConnectionFailure(ConnectionStage.Confirming,FailureCategory.RemoteRejected),3,false))
        assertEquals(RecoveryTerminal.InterventionRequired, RecoveryPolicy.terminal(null,3,true))
    }
}
