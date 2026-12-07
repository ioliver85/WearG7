package com.example.wearg7.crypto

import java.security.KeyPairGenerator
import java.security.spec.ECGenParameterSpec
import org.junit.Assert.*
import org.junit.Test

class G7CertificateAuthenticatorTest {
    @Test fun bundledReferenceSignerMatchesOneCertificate() {
        assertEquals(2, G7CertificateIdentity.reference().certificates.size)
    }
    private fun keys(curve: String = "secp256r1") = KeyPairGenerator.getInstance("EC").apply {
        initialize(ECGenParameterSpec(curve))
    }.generateKeyPair()

    @Test fun signsFixedWidthAndVerifiesWithSyntheticIdentity() {
        val keys = keys()
        val signer = G7CertificateAuthenticator(keys.private, keys.public)
        val challenge = ByteArray(16) { (it + 7).toByte() }
        repeat(32) {
            val signature = signer.signChallenge(challenge)
            assertEquals(64, signature.size)
            assertTrue(G7CertificateAuthenticator.verifyChallenge(keys.public, challenge, signature))
            val changed = challenge.copyOf().apply { this[0] = (this[0].toInt() xor 1).toByte() }
            assertFalse(G7CertificateAuthenticator.verifyChallenge(keys.public, changed, signature))
        }
    }

    @Test fun rejectsWrongIdentityAndCurve() {
        val keys = keys()
        assertThrows(IllegalArgumentException::class.java) { G7CertificateAuthenticator(keys.private, keys().public) }
        val wrongCurve = keys("secp384r1")
        assertThrows(IllegalArgumentException::class.java) { G7CertificateAuthenticator(wrongCurve.private, wrongCurve.public) }
    }

    @Test fun rejectsLengthsAndOutOfRangeScalars() {
        val keys = keys()
        val signer = G7CertificateAuthenticator(keys.private, keys.public)
        assertThrows(IllegalArgumentException::class.java) { signer.signChallenge(ByteArray(15)) }
        assertThrows(IllegalArgumentException::class.java) {
            G7CertificateAuthenticator.verifyChallenge(keys.public, ByteArray(16), ByteArray(63))
        }
        assertFalse(G7CertificateAuthenticator.verifyChallenge(keys.public, ByteArray(16), ByteArray(64)))
        assertFalse(G7CertificateAuthenticator.verifyChallenge(keys.public, ByteArray(16), ByteArray(64) { 0xff.toByte() }))
    }

    @Test fun parsesPublicReferenceCertificatesAndRejectsTrailingBytes() {
        for (index in 0..1) {
            val encoded = javaClass.getResourceAsStream("/juggluco/client-$index.der")!!.use { it.readBytes() }
            assertEquals("EC", G7CertificateAuthenticator.parseCertificate(encoded).publicKey.algorithm)
            assertThrows(IllegalArgumentException::class.java) {
                G7CertificateAuthenticator.parseCertificate(encoded + byteArrayOf(0))
            }
        }
    }
}
