package com.example.wearg7.crypto

import java.math.BigInteger
import java.security.AlgorithmParameters
import java.security.KeyFactory
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.ECPrivateKeySpec

/** Shared upstream identity, never a sensor/user-specific credential. See bundled NOTICE. */
class G7CertificateIdentity(val certificates: List<ByteArray>, val signer: G7CertificateAuthenticator) {
    init { require(certificates.size == 2); certificates.forEach(G7CertificateAuthenticator::parseCertificate) }

    companion object {
        fun reference(): G7CertificateIdentity {
            fun resource(name: String) = checkNotNull(G7CertificateIdentity::class.java.getResourceAsStream("/juggluco/$name")) {
                "Missing reference identity resource"
            }.use { it.readBytes() }
            val certificates = (0..1).map { resource("client-$it.der") }
            val scalar = resource("signing-scalar.bin")
            try {
                require(scalar.size == 32)
                val params = AlgorithmParameters.getInstance("EC").apply { init(ECGenParameterSpec("secp256r1")) }
                    .getParameterSpec(ECParameterSpec::class.java)
                val value = BigInteger(1, scalar)
                require(value.signum() > 0 && value < params.order)
                val key = KeyFactory.getInstance("EC").generatePrivate(ECPrivateKeySpec(value, params))
                val signers = certificates.mapNotNull {
                    runCatching { G7CertificateAuthenticator(key, G7CertificateAuthenticator.parseCertificate(it).publicKey) }.getOrNull()
                }
                require(signers.size == 1) { "Reference identity does not match certificates" }
                return G7CertificateIdentity(certificates, signers.single())
            } finally { scalar.fill(0) }
        }
    }
}
