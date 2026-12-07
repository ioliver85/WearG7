package com.example.wearg7.storage
import org.junit.Assert.*
import org.junit.Test
class ConfirmedCredentialCacheTest {
    private fun record(endpoint:String="synthetic",trust:CredentialTrust=CredentialTrust.RemoteAccepted)=CredentialRecord.decode(G7Credentials(ByteArray(16){it.toByte()},endpoint,null),2,trust.name)
    @Test fun onlyConfirmedExactEndpointAndDefensiveCopiesCanResume() {
        val c=ConfirmedCredentialCache();val r=record();c.install(r);r.credentials.sharedKey.fill(99)
        assertEquals("synthetic", c.endpoint())
        val copy=c.copyFor("synthetic")!!;assertEquals(0,copy.sharedKey[0].toInt());copy.sharedKey.fill(77)
        assertEquals(0,c.copyFor("synthetic")!!.sharedKey[0].toInt());assertNull(c.copyFor("other"))
        assertFalse(c.toString().contains("synthetic"))
    }
    @Test fun legacyInvalidationAndReplacementDoNotLeakOrResume() {
        val c=ConfirmedCredentialCache();c.install(record(trust=CredentialTrust.LegacyUnconfirmed));assertNull(c.copyFor("synthetic"));assertNull(c.endpoint())
        c.install(record());c.invalidate("other");assertNotNull(c.copyFor("synthetic"));c.invalidate("synthetic");assertNull(c.copyFor("synthetic"))
        c.install(record());assertNotNull(c.copyFor("synthetic"));c.install(record("new"));assertNull(c.copyFor("synthetic"));assertNotNull(c.copyFor("new"))
    }
}
