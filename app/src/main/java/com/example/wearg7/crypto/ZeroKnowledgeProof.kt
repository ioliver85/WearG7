package com.example.wearg7.crypto

import java.math.BigInteger
import java.security.SecureRandom
import org.bouncycastle.math.ec.ECPoint

object ZeroKnowledgeProof {
    data class Proof(
        val proofPoint: ECPoint,
        val proofScalar: BigInteger,
    )

    fun create(
        basePoint: ECPoint,
        privateScalar: BigInteger,
        publicPoint: ECPoint,
        partyId: ByteArray,
        secureRandom: SecureRandom = SecureRandom(),
    ): Proof {
        P256.requireValidPoint(basePoint)
        P256.requireValidPoint(publicPoint)
        require(privateScalar.signum() > 0 && privateScalar < P256.curveOrder)
        val v = P256.randomScalar(secureRandom)
        val proofPoint = P256.multiply(basePoint, v)
        val challenge = challenge(
            basePoint = basePoint,
            proofPoint = proofPoint,
            publicPoint = publicPoint,
            partyId = partyId,
        )
        val response = v.subtract(privateScalar.multiply(challenge)).mod(P256.curveOrder)
        return Proof(
            proofPoint = proofPoint,
            proofScalar = response,
        )
    }

    fun verify(
        basePoint: ECPoint,
        publicPoint: ECPoint,
        proof: Proof,
        partyId: ByteArray,
    ): Boolean {
        if (proof.proofScalar.signum() < 0 || proof.proofScalar >= P256.curveOrder) return false
        return try {
            P256.requireValidPoint(basePoint)
            P256.requireValidPoint(publicPoint)
            P256.requireValidPoint(proof.proofPoint)
            val challenge = challenge(basePoint, proof.proofPoint, publicPoint, partyId)
            verifyEquation(basePoint, publicPoint, proof, challenge)
        } catch (_: IllegalArgumentException) { false }
    }

    /** Frontera algebraica separada para verificar r=0 con desafío controlado. */
    internal fun verifyEquation(basePoint: ECPoint, publicPoint: ECPoint, proof: Proof, challenge: BigInteger): Boolean {
        if (proof.proofScalar.signum() < 0 || proof.proofScalar >= P256.curveOrder) return false
        if (challenge.signum() < 0 || challenge >= P256.curveOrder) return false
        val expected = P256.add(
            P256.multiply(basePoint, proof.proofScalar),
            P256.multiply(publicPoint, challenge),
        )
        return expected.normalize() == proof.proofPoint.normalize()
    }

    fun challenge(
        basePoint: ECPoint,
        proofPoint: ECPoint,
        publicPoint: ECPoint,
        partyId: ByteArray,
    ): BigInteger {
        val input = buildList {
            add(withLengthPrefix(P256.serializePointUncompressed(basePoint)))
            add(withLengthPrefix(P256.serializePointUncompressed(proofPoint)))
            add(withLengthPrefix(P256.serializePointUncompressed(publicPoint)))
            add(withLengthPrefix(partyId))
        }.fold(ByteArray(0)) { acc, bytes -> acc + bytes }

        return BigInteger(1, Sha256.hash(input)).mod(P256.curveOrder)
    }

    private fun withLengthPrefix(bytes: ByteArray): ByteArray {
        return java.nio.ByteBuffer.allocate(4).putInt(bytes.size).array() + bytes
    }
}
