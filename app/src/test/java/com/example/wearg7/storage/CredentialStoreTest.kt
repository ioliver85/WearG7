package com.example.wearg7.storage

import org.junit.Assert.*
import org.junit.Test

class CredentialStoreTest {
    @Test fun legacyNeverBecomesConfirmedThroughDecoding() {
        val credentials = G7Credentials(ByteArray(16), null, null)
        assertEquals(CredentialTrust.LegacyUnconfirmed, CredentialRecord.decode(credentials, null, null).trust)
        assertEquals(CredentialTrust.LegacyUnconfirmed, CredentialRecord.decode(credentials, 2, null).trust)
        assertEquals(CredentialTrust.LegacyUnconfirmed, CredentialRecord.decode(credentials, null, "RemoteAccepted").trust)
        assertEquals(CredentialTrust.RemoteAccepted, CredentialRecord.decode(credentials, 2, "RemoteAccepted").trust)
    }

    @Test fun unknownMetadataAndWrongKeyLengthAreRejected() {
        val credentials = G7Credentials(ByteArray(16), null, null)
        assertThrows(IllegalArgumentException::class.java) { CredentialRecord.decode(credentials, 3, "RemoteAccepted") }
        assertThrows(IllegalArgumentException::class.java) { CredentialRecord.decode(credentials, 2, "unknown") }
        assertThrows(IllegalArgumentException::class.java) { CredentialRecord.decode(G7Credentials(ByteArray(15), null, null), null, null) }
    }
}
