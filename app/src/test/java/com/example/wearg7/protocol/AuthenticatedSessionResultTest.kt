package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.BondState
import com.example.wearg7.storage.G7Credentials
import org.junit.Assert.*
import org.junit.Test

class AuthenticatedSessionResultTest {
    private val key = ByteArray(16) { it.toByte() }
    private val token = ByteArray(8) { (it + 16).toByte() }
    private val hash = byteArrayOf(0xda.toByte(), 0x7f, 0x3d, 0xf3.toByte(), 0x89.toByte(), 0x3d, 0xa7.toByte(), 0xc0.toByte())

    @Test fun authTwoRequiresCertificateReceiptForThisExactResponseAndBond() {
        val proof = RemoteKeyProof.verify(17,key,token,hash) { 20 }
        val response = ResponseCompletion.afterWrite(proof)
        val acceptance = RemoteAcceptance.receive(17,AuthMessage.Status(2,2),AuthPhase.Acceptance,response)
        val credentials = G7Credentials(key.copyOf(),null,null)
        assertThrows(ConnectionFailure::class.java) { AuthenticatedSessionResult.confirm(credentials,proof,acceptance,BondState.Bonded) }
        val otherResponse = ResponseCompletion.afterWrite(proof)
        assertThrows(ConnectionFailure::class.java) {
            acceptance.withCertificates(CertificateCompletion.afterVerifiedExchange(otherResponse))
        }
        val otherProof = RemoteKeyProof.verify(18,key,token,hash) { 21 }
        assertThrows(ConnectionFailure::class.java) {
            acceptance.withCertificates(CertificateCompletion.afterVerifiedExchange(ResponseCompletion.afterWrite(otherProof)))
        }
        val completed = acceptance.withCertificates(CertificateCompletion.afterVerifiedExchange(response))
        assertThrows(ConnectionFailure::class.java) { AuthenticatedSessionResult.confirm(credentials,proof,completed,BondState.None) }
        assertThrows(ConnectionFailure::class.java) { AuthenticatedSessionResult.confirm(credentials,proof,completed,BondState.Bonding) }
        AuthenticatedSessionResult.confirm(credentials,proof,completed,BondState.Bonded).close()
    }

    @Test fun resultBindsAttemptKeyAcceptanceAndBond() {
        val proof = RemoteKeyProof.verify(17, key, token, hash) { 20 }
        val acceptance = RemoteAcceptance.receive(17, AuthMessage.Status(1, 1), AuthPhase.Acceptance, ResponseCompletion.afterWrite(proof))
        val credentials = G7Credentials(key.copyOf(), null, null)
        val result = AuthenticatedSessionResult.confirm(credentials, proof, acceptance, BondState.Bonded)
        assertEquals(17L, result.attemptId)
        assertTrue(result.bondSatisfied)
        val copy = result.copyCredentials()
        copy.sharedKey.fill(42)
        assertArrayEquals(key, result.copyCredentials().sharedKey)
        assertThrows(ConnectionFailure::class.java) { AuthenticatedSessionResult.confirm(credentials, proof, RemoteAcceptance.receive(18, AuthMessage.Status(1, 1), AuthPhase.Acceptance), BondState.Bonded) }
        assertThrows(ConnectionFailure::class.java) { AuthenticatedSessionResult.confirm(G7Credentials(ByteArray(16), null, null), proof, acceptance, BondState.Bonded) }
        assertThrows(ConnectionFailure::class.java) { AuthenticatedSessionResult.confirm(credentials, proof, acceptance, BondState.Bonding) }
        assertThrows(ConnectionFailure::class.java) { RemoteKeyProof.verify(17, key, token, ByteArray(8)) { 20 } }
        assertThrows(ConnectionFailure::class.java) { RemoteAcceptance.receive(17, AuthMessage.Status(1, 1), AuthPhase.Challenge) }
        assertThrows(ConnectionFailure::class.java) { AuthenticatedSessionResult.confirm(credentials, proof,
            RemoteAcceptance.receive(17, AuthMessage.Status(1, 1), AuthPhase.Acceptance), BondState.Bonded) }
    }
}
