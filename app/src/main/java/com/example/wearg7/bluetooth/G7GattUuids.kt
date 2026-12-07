package com.example.wearg7.bluetooth

import java.util.UUID

object G7GattUuids {
    val AdvertisingService: UUID = UUID.fromString("0000FEBC-0000-1000-8000-00805F9B34FB")
    val MainService: UUID = UUID.fromString("F8083532-849E-531C-C594-30F1F86A4EA5")
    val ControlData: UUID = UUID.fromString("F8083534-849E-531C-C594-30F1F86A4EA5")
    val Authentication: UUID = UUID.fromString("F8083535-849E-531C-C594-30F1F86A4EA5")
    val Backfill: UUID = UUID.fromString("F8083536-849E-531C-C594-30F1F86A4EA5")
    val CryptoData: UUID = UUID.fromString("F8083538-849E-531C-C594-30F1F86A4EA5")

    val RequiredCharacteristics: Set<UUID> = setOf(
        ControlData,
        Authentication,
        Backfill,
        CryptoData,
    )

    fun validateDexcomServices(services: List<DiscoveredService>): DexcomServiceValidation {
        val mainService = services.firstOrNull { it.uuid == MainService }
            ?: return DexcomServiceValidation.MissingMainService

        val missing = RequiredCharacteristics - mainService.characteristics
        return if (missing.isEmpty()) {
            DexcomServiceValidation.Valid(mainService)
        } else {
            DexcomServiceValidation.MissingCharacteristics(missing)
        }
    }
}

data class DiscoveredService(
    val uuid: UUID,
    val characteristics: Set<UUID>,
)

sealed interface DexcomServiceValidation {
    data object MissingMainService : DexcomServiceValidation
    data class MissingCharacteristics(val uuids: Set<UUID>) : DexcomServiceValidation
    data class Valid(val service: DiscoveredService) : DexcomServiceValidation
}
