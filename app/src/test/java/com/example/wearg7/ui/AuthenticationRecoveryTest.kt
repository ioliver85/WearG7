package com.example.wearg7.ui

import com.example.wearg7.protocol.*
import com.example.wearg7.storage.StorageStatus
import org.junit.Assert.*
import org.junit.Test

class AuthenticationRecoveryTest {
    @Test fun rejectingAConcurrentAttemptDoesNotPretendThatItHasAnUncertainWrite() {
        val blocked = G7ConnectionState.AdmissionBlocked.toUiState("",true,StorageStatus.Active)
        assertFalse(blocked.canConnect)
        assertTrue(blocked.body.contains("conexión en curso"))
        assertTrue(G7ConnectionState.AdmissionBlocked.toUiState("",true,StorageStatus.Ready).canConnect)
    }
    @Test fun recoveryPendingAndUnresolvedAllowLeavingButNotConnecting() {
        for (status in listOf(StorageStatus.Recovering,StorageStatus.Pending,StorageStatus.Unresolved,StorageStatus.Active)) {
            val ui = G7ConnectionState.Idle.toUiState("",true,status)
            assertFalse(ui.canConnect)
            assertFalse(ui.isBusy)
            assertFalse(ui.title.contains("Autenticado"))
        }
    }
    @Test fun lateConfirmationIsHistoricalRatherThanCurrentAuthentication() {
        val ui = G7ConnectionState.StoragePending.toUiState("",true,StorageStatus.HistoricalConfirmed)
        assertTrue(ui.canConnect)
        assertEquals("Guardado anterior confirmado",ui.title)
        assertTrue(ui.body.contains("no está autenticada"))
        val current = G7ConnectionState.Authenticated.toUiState("",true,StorageStatus.HistoricalConfirmed)
        assertEquals("Autenticado",current.title)
    }
    @Test fun acceptanceSavingAndCompleteAreDistinctAndNoGlucoseIsInvented() {
        val saving = G7ConnectionState.Persisting.toUiState("",true,StorageStatus.Pending)
        assertTrue(saving.isBusy)
        assertTrue(saving.body.contains("Guardando"))
        val local = G7ConnectionState.SharedKeyReady(null,"").toUiState("",true)
        assertFalse(local.title.contains("Autenticado"))
        assertTrue(G7ConnectionState.Authenticated.toUiState("",true).body.contains("no hay lecturas"))
    }
}
