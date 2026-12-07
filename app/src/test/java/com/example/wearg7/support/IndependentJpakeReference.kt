package com.example.wearg7.support

import java.math.BigInteger
import java.nio.ByteBuffer
import java.security.MessageDigest

/** Oráculo de prueba: aritmética afín propia, sin BC ni código crypto de app. */
object IndependentJpakeReference {
    private fun hex(s: String) = BigInteger(s, 16)
    val p = hex("ffffffff00000001000000000000000000000000ffffffffffffffffffffffff")
    val n = hex("ffffffff00000000ffffffffffffffffbce6faada7179e84f3b9cac2fc632551")
    private val a = p - BigInteger.valueOf(3)
    data class Point(val x: BigInteger, val y: BigInteger)
    val g = Point(hex("6b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296"), hex("4fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5"))

    fun add(left: Point?, right: Point?): Point? {
        if (left == null) return right
        if (right == null) return left
        if (left.x == right.x && (left.y + right.y).mod(p) == BigInteger.ZERO) return null
        val slope = if (left == right) {
            (BigInteger.valueOf(3) * left.x * left.x + a) * (BigInteger.TWO * left.y).mod(p).modInverse(p)
        } else {
            (right.y - left.y) * (right.x - left.x).mod(p).modInverse(p)
        }.mod(p)
        val x = (slope * slope - left.x - right.x).mod(p)
        return Point(x, (slope * (left.x - x) - left.y).mod(p))
    }

    fun multiply(point: Point?, scalar: BigInteger): Point? {
        var k = scalar.mod(n)
        var term = point
        var sum: Point? = null
        while (k.signum() != 0) {
            if (k.testBit(0)) sum = add(sum, term)
            term = add(term, term)
            k = k.shiftRight(1)
        }
        return sum
    }

    fun public(scalar: BigInteger): Point = requireNotNull(multiply(g, scalar))
    fun fixed(value: BigInteger): ByteArray {
        require(value.signum() >= 0 && value.bitLength() <= 256)
        val raw = value.toByteArray().let { if (it.size == 33 && it[0] == 0.toByte()) it.copyOfRange(1, 33) else it }
        return ByteArray(32 - raw.size) + raw
    }
    fun raw(point: Point) = fixed(point.x) + fixed(point.y)
    fun hash(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)
    fun challenge(base: Point, commitment: Point, public: Point, party: String): BigInteger {
        val parts = listOf(byteArrayOf(4) + raw(base), byteArrayOf(4) + raw(commitment), byteArrayOf(4) + raw(public), party.toByteArray(Charsets.US_ASCII))
        val input = parts.fold(byteArrayOf()) { acc, bytes -> acc + ByteBuffer.allocate(4).putInt(bytes.size).array() + bytes }
        return BigInteger(1, hash(input)).mod(n)
    }
    data class Proof(val public: Point, val commitment: Point, val response: BigInteger, val challenge: BigInteger) {
        fun bytes() = raw(public) + raw(commitment) + fixed(response)
    }
    fun proof(base: Point, secret: BigInteger, nonce: BigInteger, party: String): Proof {
        val public = requireNotNull(multiply(base, secret))
        val commitment = requireNotNull(multiply(base, nonce))
        val c = challenge(base, commitment, public, party)
        return Proof(public, commitment, (nonce - secret * c).mod(n), c)
    }
    fun shared(peer3: Point, peer2: Point, local2: BigInteger, pin: String): Point {
        val secret = BigInteger(1, pin.toByteArray(Charsets.US_ASCII))
        val sub = requireNotNull(multiply(peer2, local2 * secret))
        return requireNotNull(multiply(add(peer3, Point(sub.x, (-sub.y).mod(p))), local2))
    }
    fun key(point: Point) = hash(fixed(point.x)).copyOf(16)
    fun bytesHex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it.toInt() and 255) }

    /** Datos públicos/sintéticos de prueba; nunca se usa en producción. */
    fun vectors(): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val l1 = BigInteger.valueOf(5); val l2 = BigInteger.valueOf(7)
        val s1 = BigInteger.valueOf(11)
        val pin = "0123"
        val pinNumber = BigInteger(1, pin.toByteArray(Charsets.US_ASCII))
        // Buscar X compartida con cero inicial mediante otro secreto sintético S2.
        var s2 = BigInteger.ONE
        var sharedPoint: Point
        while (true) {
            sharedPoint = public((l1 + s1) * l2 * s2 * pinNumber)
            if (fixed(sharedPoint.x)[0] == 0.toByte()) break
            s2 += BigInteger.ONE
            check(s2 < BigInteger.valueOf(10_000))
        }
        fun put(name: String, bytes: ByteArray) { result[name] = bytesHex(bytes) }
        val lb = requireNotNull(add(public(l1), add(public(s1), public(s2))))
        val sb = requireNotNull(add(public(s1), add(public(l1), public(l2))))
        val proofs = linkedMapOf(
            "L1" to proof(g, l1, BigInteger.valueOf(17), "client"),
            "L2" to proof(g, l2, BigInteger.valueOf(19), "client"),
            "S1" to proof(g, s1, BigInteger.valueOf(23), "server"),
            "S2" to proof(g, s2, BigInteger.valueOf(29), "server"),
            "L3" to proof(lb, l2 * pinNumber, BigInteger.valueOf(31), "client"),
            "S3" to proof(sb, s2 * pinNumber, BigInteger.valueOf(37), "server"),
        )
        proofs.forEach { (name, proof) -> put(name, proof.bytes()); put(name + "Challenge", fixed(proof.challenge)) }
        put("l1", fixed(l1)); put("l2", fixed(l2)); put("s1", fixed(s1)); put("s2", fixed(s2))
        put("localBase3", raw(lb)); put("serverBase3", raw(sb))
        put("shared", raw(sharedPoint)); put("key", key(sharedPoint))
        require(shared(proofs.getValue("S3").public, public(s2), l2, pin) == sharedPoint)
        require(shared(proofs.getValue("L3").public, public(l2), s2, pin) == sharedPoint)
        var edgeScalar = BigInteger.ONE
        while (fixed(public(edgeScalar).x)[0] != 0.toByte()) edgeScalar += BigInteger.ONE
        put("edgeScalar", fixed(edgeScalar)); put("edgePoint", raw(public(edgeScalar)))
        // r=0: fixture algebraico con c controlado; NO es una transcripción SHA-256.
        val c = BigInteger.valueOf(3)
        put("zeroResponsePublic", raw(public(l1)))
        put("zeroResponseCommitment", raw(public(l1 * c)))
        put("zeroResponseChallenge", fixed(c))
        return result
    }
}
