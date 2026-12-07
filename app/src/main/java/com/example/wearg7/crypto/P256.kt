package com.example.wearg7.crypto

import java.math.BigInteger
import java.security.SecureRandom
import org.bouncycastle.asn1.nist.NISTNamedCurves
import org.bouncycastle.crypto.params.ECDomainParameters
import org.bouncycastle.math.ec.ECPoint

object P256 {
    private val params = requireNotNull(NISTNamedCurves.getByName("P-256")) {
        "Unable to load NIST P-256 parameters."
    }

    val domain: ECDomainParameters = ECDomainParameters(
        params.curve,
        params.g,
        params.n,
        params.h,
    )

    val curveOrder: BigInteger = domain.n
    val generator: ECPoint = domain.g.normalize()

    fun randomScalar(
        secureRandom: SecureRandom = SecureRandom(),
        requireNonZero: Boolean = true,
    ): BigInteger {
        while (true) {
            val candidate = BigInteger(curveOrder.bitLength(), secureRandom)
            if (candidate < curveOrder && (!requireNonZero || candidate != BigInteger.ZERO)) {
                return candidate
            }
        }
    }

    fun normalizeScalar(value: BigInteger): BigInteger = value.mod(curveOrder)

    fun publicPointFromPrivate(privateScalar: BigInteger): ECPoint =
        generator.multiply(normalizeScalar(privateScalar)).normalize()

    fun multiply(point: ECPoint, scalar: BigInteger): ECPoint =
        point.normalize().multiply(normalizeScalar(scalar)).normalize()

    fun add(left: ECPoint, right: ECPoint): ECPoint = left.add(right).normalize()

    fun subtract(left: ECPoint, right: ECPoint): ECPoint = left.subtract(right).normalize()

    fun serializePointRaw(point: ECPoint): ByteArray {
        requireValidPoint(point)
        val normalized = point.normalize()
        return normalized.affineXCoord.encoded.toUnsignedFixedLength32() +
            normalized.affineYCoord.encoded.toUnsignedFixedLength32()
    }

    fun serializePointUncompressed(point: ECPoint): ByteArray {
        requireValidPoint(point)
        return point.normalize().getEncoded(false)
    }

    fun deserializePointRaw(data: ByteArray): ECPoint {
        require(data.size == 64) { "A raw P-256 point must be exactly 64 bytes." }
        require(BigInteger(1, data.copyOfRange(0, 32)) < domain.curve.field.characteristic)
        require(BigInteger(1, data.copyOfRange(32, 64)) < domain.curve.field.characteristic)
        val encoded = byteArrayOf(0x04) + data
        return domain.curve.decodePoint(encoded).normalize().also(::requireValidPoint)
    }

    fun scalarTo32Bytes(value: BigInteger): ByteArray {
        require(value.signum() >= 0 && value < curveOrder) { "Escalar fuera de dominio" }
        return value.toFixedLength32()
    }

    fun requireValidPoint(point: ECPoint) {
        require(point.curve == domain.curve && !point.isInfinity && point.isValid) { "Punto P-256 inválido" }
        // P-256 tiene cofactor 1: un punto válido no infinito está en el subgrupo.
    }

    fun bytesToPositiveBigInteger(bytes: ByteArray): BigInteger = BigInteger(1, bytes)

    fun coordinateX32(point: ECPoint): ByteArray = point.normalize().affineXCoord.encoded.toUnsignedFixedLength32()
}

fun BigInteger.toFixedLength32(): ByteArray {
    require(signum() >= 0) { "No se admiten valores negativos" }
    val bytes = toByteArray().stripLeadingZero()
    require(bytes.size <= 32) { "Value does not fit in 32 bytes." }
    return ByteArray(32 - bytes.size) + bytes
}

private fun ByteArray.stripLeadingZero(): ByteArray =
    if (size > 1 && first() == 0.toByte()) copyOfRange(1, size) else this

private fun ByteArray.toUnsignedFixedLength32(): ByteArray {
    val bytes = stripLeadingZero()
    require(bytes.size <= 32) { "Value does not fit in 32 bytes." }
    return ByteArray(32 - bytes.size) + bytes
}
