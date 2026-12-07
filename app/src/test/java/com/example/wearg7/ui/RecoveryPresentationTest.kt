package com.example.wearg7.ui

import com.example.wearg7.protocol.*
import com.example.wearg7.storage.StorageStatus
import org.junit.Assert.*
import org.junit.Test

class RecoveryPresentationTest {
    @Test fun countdownRoundsUpAndNeverBecomesNegative() {
        val p=RecoveryPresentation(RecoveryPhase.Waiting,2,5000)
        assertTrue(p.text(4001).contains("en 1 s"))
        assertTrue(p.text(5000).contains("en 0 s"))
        assertTrue(p.text(6000).contains("en 0 s"))
        assertTrue(p.text(4001).contains("Intento 2 de 3"))
    }
    @Test fun ownReservationNeverHidesCancelAndEveryPhaseHasAnAction() {
        for(phase in RecoveryPhase.entries) {
            val p=RecoveryPresentation(phase,1,5000)
            val ui=G7ConnectionState.Recovering(p).toUiState("",true,StorageStatus.Active)
            assertTrue(ui.canConnect)
            assertEquals(p.busy,ui.isBusy)
            assertEquals(if(p.busy)"Cancelar" else "Reintentar",ui.primaryAction)
            assertFalse(p.text(0).isBlank())
        }
    }
}
