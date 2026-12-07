package com.example.wearg7.protocol

import org.junit.Assert.*
import org.junit.Test

class SessionAttemptResultTest {
    @Test fun failurePreservesStageAndCutTimeWithoutSuccessFromAuthentication() {
        val failure=ConnectionFailure(ConnectionStage.ReceivingGlucose,FailureCategory.Disconnected)
        val result=SessionAttemptResult.Failed(failure, 42)
        assertSame(failure,result.failure)
        assertEquals(42L,result.observedElapsedMs)
        assertEquals(FailureCategory.Disconnected,result.failure.category)
    }
}
