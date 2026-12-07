package com.example.wearg7.crypto

import java.math.BigInteger
import org.bouncycastle.asn1.ASN1InputStream
import org.bouncycastle.asn1.ASN1Integer
import org.bouncycastle.asn1.ASN1Sequence

object EcdsaSignatureCodec {
    fun derToRaw64(der: ByteArray): ByteArray {
        ASN1InputStream(der).use { input ->
            val sequence = input.readObject() as? ASN1Sequence
                ?: throw IllegalArgumentException("Signature is not a DER sequence.")
            require(sequence.size() == 2) { "ECDSA DER signature must contain r and s." }
            val r = (sequence.getObjectAt(0) as ASN1Integer).positiveValue.toFixedLength32()
            val s = (sequence.getObjectAt(1) as ASN1Integer).positiveValue.toFixedLength32()
            return r + s
        }
    }

    fun raw64ToDer(raw: ByteArray): ByteArray {
        require(raw.size == 64) { "Raw ECDSA signature must be 64 bytes." }
        val r = BigInteger(1, raw.copyOfRange(0, 32))
        val s = BigInteger(1, raw.copyOfRange(32, 64))
        return org.bouncycastle.asn1.DERSequence(
            arrayOf(
                ASN1Integer(r),
                ASN1Integer(s),
            ),
        ).encoded
    }
}
