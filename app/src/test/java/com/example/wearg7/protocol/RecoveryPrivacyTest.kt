package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.RecoveryTarget
import org.junit.Assert.*
import org.junit.Test

class RecoveryPrivacyTest {
    @Test fun endpointAndCycleRepresentationsAreRedacted() {
        val target=RecoveryTarget("synthetic-private-endpoint",4)
        assertFalse(target.toString().contains(target.endpointKey))
        assertFalse(RecoveryCycle(4,target,0).toString().contains(target.endpointKey))
    }
}
