package com.example.wearg7.ui

import com.example.wearg7.protocol.G7ConnectionState
import com.example.wearg7.protocol.*
import com.example.wearg7.storage.StorageStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class G7UiStateTest {
    @Test
    fun editCodeRecoveryLeavesOnlyTheDirectEditAction() {
        val invalidCode = G7ConnectionState.Error(
            ConnectionFailure(ConnectionStage.Input, FailureCategory.InvalidCode, Recovery.EditCode),
        ).toUiState("", true)
        val reconnect = G7ConnectionState.Recovering(
            RecoveryPresentation(RecoveryPhase.InterventionRequired, attempt = 1, recovery = Recovery.EditCode),
        ).toUiState("", true)
        val retry = G7ConnectionState.Error(
            ConnectionFailure(ConnectionStage.Scanning, FailureCategory.NotFound),
        ).toUiState("", true)
        val blocked = G7ConnectionState.StoragePending.toUiState("", true, StorageStatus.Pending)

        assertNull(invalidCode.connectionPrimaryLabel)
        assertNull(reconnect.connectionPrimaryLabel)
        assertEquals("Reintentar", retry.connectionPrimaryLabel)
        assertEquals("Conectar sensor", blocked.connectionPrimaryLabel)
    }

    @Test fun manualSearchKeepsCancelAndExpiryOffersRetryWithoutClaimingAuthentication() {
        val scanning = G7ConnectionState.Scanning.toUiState("", true)
        assertEquals("Cancelar", scanning.primaryAction)
        val expired = G7ConnectionState.Error(ConnectionFailure(ConnectionStage.Scanning, FailureCategory.NotFound)).toUiState("", true)
        assertEquals("Reintentar", expired.primaryAction)
        assertTrue(expired.body.contains("No se encuentra el sensor"))
        assertTrue(!expired.isBusy)
        val found = G7ConnectionState.SensorFound("synthetic", "synthetic-address").toUiState("", true)
        assertEquals("Sensor candidato encontrado", found.body)
        assertEquals("Conectando...", G7ConnectionState.Connecting.toUiState("", true).body)
    }
    @Test
    fun mapsScanningToFriendlyMessage() {
        val ui = G7ConnectionState.Scanning.toUiState(pin = "1155", hasPermissions = true)
        assertEquals("Buscando sensor...", ui.body)
        assertTrue(ui.isBusy)
    }

    @Test
    fun mapsReadyStateToSuccessCopy() {
        val ui = G7ConnectionState.DexcomServicesReady("Dexcom", "AA:BB").toUiState(
            pin = "1155",
            hasPermissions = true,
        )
        assertTrue(ui.body.contains("Servicios Dexcom encontrados"))
    }
}
