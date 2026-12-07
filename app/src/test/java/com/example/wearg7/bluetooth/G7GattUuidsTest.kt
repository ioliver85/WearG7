package com.example.wearg7.bluetooth

import org.junit.Assert.assertTrue
import org.junit.Test

class G7GattUuidsTest {
    @Test
    fun validatesCompleteDexcomService() {
        val services = listOf(
            DiscoveredService(
                uuid = G7GattUuids.MainService,
                characteristics = G7GattUuids.RequiredCharacteristics,
            ),
        )

        val validation = G7GattUuids.validateDexcomServices(services)
        assertTrue(validation is DexcomServiceValidation.Valid)
    }

    @Test
    fun reportsMissingCharacteristics() {
        val services = listOf(
            DiscoveredService(
                uuid = G7GattUuids.MainService,
                characteristics = setOf(G7GattUuids.ControlData),
            ),
        )

        val validation = G7GattUuids.validateDexcomServices(services)
        assertTrue(validation is DexcomServiceValidation.MissingCharacteristics)
    }
}
