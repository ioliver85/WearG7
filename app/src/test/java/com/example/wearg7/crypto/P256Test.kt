package com.example.wearg7.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class P256Test {
    @Test fun rejectsNonCanonicalOutgoingScalarsAndPreservesEdgePoint() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { P256.scalarTo32Bytes(P256.curveOrder) }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { P256.scalarTo32Bytes(java.math.BigInteger.valueOf(-1)) }
        val expected = com.example.wearg7.support.Next02VectorFixtures.bytes("edgePoint")
        assertEquals(0.toByte(), expected[0])
        assertArrayEquals(expected, P256.serializePointRaw(P256.deserializePointRaw(expected)))
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { P256.deserializePointRaw(ByteArray(64)) }
    }
    @Test
    fun serializesAndDeserializesPublicPoint() {
        val point = P256.publicPointFromPrivate(PinCodec.toBigInteger("1155"))
        val serialized = P256.serializePointRaw(point)
        val decoded = P256.deserializePointRaw(serialized)

        assertEquals(64, serialized.size)
        assertEquals(point.normalize(), decoded.normalize())
    }

    @Test
    fun uncompressedEncodingMatchesBcEncoding() {
        val point = P256.publicPointFromPrivate(PinCodec.toBigInteger("1155"))
        assertArrayEquals(point.getEncoded(false), P256.serializePointUncompressed(point))
    }

    @Test
    fun xCoordinateIsAlways32Bytes() {
        val point = P256.publicPointFromPrivate(PinCodec.toBigInteger("1155"))
        assertEquals(32, P256.coordinateX32(point).size)
        assertTrue(P256.coordinateX32(point).any { it.toInt() != 0 })
    }
}
