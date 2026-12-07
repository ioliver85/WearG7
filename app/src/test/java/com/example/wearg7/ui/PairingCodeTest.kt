package com.example.wearg7.ui
import com.example.wearg7.protocol.G7ConnectionState
import org.junit.Assert.*
import org.junit.Test
class PairingCodeTest {
    @Test fun asciiValidationPreservesLeadingZero() { assertTrue(PairingCode.isValid("0123")); assertTrue(PairingCode.isEditable("")); for(value in listOf("123", "12345", "abcd", "١٢٣٤")) assertFalse(PairingCode.isValid(value)) }
    @Test fun localKeyDoesNotClaimPairingOrExposeIdentity() {
        val ui=G7ConnectionState.SharedKeyReady("private-name", "private-address").toUiState("0123",true)
        assertFalse(ui.title.contains("Emparejado")); assertFalse(ui.body.contains("private"))
    }
}

