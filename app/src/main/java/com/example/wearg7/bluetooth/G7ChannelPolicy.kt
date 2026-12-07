package com.example.wearg7.bluetooth

import java.util.UUID

enum class GattWritePolicy { WithResponse, WithoutResponse }

/** Contrato por canal. Un callback de escritura nunca confirma autenticación. */
object G7ChannelPolicy {
    fun writePolicy(characteristic: UUID): GattWritePolicy = when (characteristic) {
        G7GattUuids.CryptoData -> GattWritePolicy.WithoutResponse
        G7GattUuids.Authentication, G7GattUuids.ControlData -> GattWritePolicy.WithResponse
        else -> error("Canal no admitido en autenticación")
    }

    fun supported(characteristic: UUID, properties: Int, hasCccd: Boolean): Boolean {
        val required = when (characteristic) {
            G7GattUuids.ControlData -> 0x08 or 0x10
            G7GattUuids.Authentication -> 0x08 or 0x20 // WRITE | INDICATE
            G7GattUuids.CryptoData -> 0x04 or 0x10 // WRITE_NO_RESPONSE | NOTIFY
            else -> return false
        }
        return hasCccd && properties and required == required
    }
}
