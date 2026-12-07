package com.example.wearg7.bluetooth

import org.junit.Assert.*
import org.junit.Test

class G7ChannelPolicyTest {
    @Test fun channelCapabilitiesAreExactAndDoNotFallback() {
        // Bits públicos de propiedades GATT: WRITE=8, WRITE_NO_RESPONSE=4,
        // NOTIFY=16, INDICATE=32. No se simula el framework Android.
        assertTrue(G7ChannelPolicy.supported(G7GattUuids.Authentication, 8 or 32, true))
        assertFalse(G7ChannelPolicy.supported(G7GattUuids.Authentication, 8 or 16, true))
        assertTrue(G7ChannelPolicy.supported(G7GattUuids.CryptoData, 4 or 16, true))
        assertFalse(G7ChannelPolicy.supported(G7GattUuids.CryptoData, 8 or 16, true))
        assertFalse(G7ChannelPolicy.supported(G7GattUuids.CryptoData, 4 or 16, false))
        assertEquals(GattWritePolicy.WithoutResponse, G7ChannelPolicy.writePolicy(G7GattUuids.CryptoData))
        assertEquals(GattWritePolicy.WithResponse, G7ChannelPolicy.writePolicy(G7GattUuids.Authentication))
    }
}
