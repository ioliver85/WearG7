package com.example.wearg7.crypto

import java.math.BigInteger
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.ECKey
import org.bouncycastle.asn1.ASN1Integer
import org.bouncycastle.asn1.ASN1Sequence
import org.bouncycastle.asn1.DERSequence

/** G7 challenge signatures. Key provisioning is deliberately external to this class. */
class G7CertificateAuthenticator(private val signingKey: PrivateKey, clientKey: PublicKey) {
    init {
        requireP256(signingKey as? ECKey)
        requireP256(clientKey as? ECKey)
        // Reject a mismatched identity before any certificate is sent to a sensor.
        val probe = ByteArray(16) { it.toByte() }
        require(verifyChallenge(clientKey, probe, signChallenge(probe))) { "Certificate/key mismatch" }
    }

    fun signChallenge(challenge: ByteArray): ByteArray {
        require(challenge.size == 16) { "Challenge must contain 16 bytes" }
        val signature = Signature.getInstance("SHA256withECDSA")
        signature.initSign(signingKey)
        signature.update(challenge)
        val sequence = ASN1Sequence.getInstance(signature.sign())
        require(sequence.size() == 2)
        return scalar(ASN1Integer.getInstance(sequence.getObjectAt(0)).value) +
            scalar(ASN1Integer.getInstance(sequence.getObjectAt(1)).value)
    }

    companion object {
        fun parseCertificate(encoded: ByteArray): X509Certificate {
            require(encoded.size in 1..4096) { "Invalid certificate length" }
            val input = encoded.inputStream()
            val certificate = CertificateFactory.getInstance("X.509").generateCertificate(input) as X509Certificate
            require(input.available() == 0 && certificate.encoded.contentEquals(encoded)) { "Non-canonical certificate" }
            requireP256(certificate.publicKey as? ECKey)
            return certificate
        }

        /** Verifies possession only; this does not establish a trusted certificate chain. */
        fun verifyChallenge(key: PublicKey, challenge: ByteArray, rawSignature: ByteArray): Boolean {
            require(challenge.size == 16 && rawSignature.size == 64) { "Invalid challenge/signature length" }
            requireP256(key as? ECKey)
            val order = (key as ECKey).params.order
            val r = BigInteger(1, rawSignature.copyOfRange(0, 32))
            val s = BigInteger(1, rawSignature.copyOfRange(32, 64))
            if (r.signum() <= 0 || s.signum() <= 0 || r >= order || s >= order) return false
            val signature = Signature.getInstance("SHA256withECDSA")
            signature.initVerify(key)
            signature.update(challenge)
            return signature.verify(DERSequence(arrayOf(ASN1Integer(r), ASN1Integer(s))).encoded)
        }

        private fun requireP256(key: ECKey?) {
            val expected = java.security.AlgorithmParameters.getInstance("EC").apply {
                init(java.security.spec.ECGenParameterSpec("secp256r1"))
            }.getParameterSpec(java.security.spec.ECParameterSpec::class.java)
            require(key != null && key.params.curve == expected.curve &&
                key.params.generator == expected.generator && key.params.order == expected.order &&
                key.params.cofactor == expected.cofactor) { "Expected P-256 key" }
        }

        private fun scalar(value: BigInteger): ByteArray {
            require(value.signum() > 0 && value.bitLength() <= 256)
            val bytes = value.toByteArray()
            val unsigned = if (bytes.size == 33 && bytes[0] == 0.toByte()) bytes.copyOfRange(1, 33) else bytes
            return ByteArray(32 - unsigned.size) + unsigned
        }
    }
}
