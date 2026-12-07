package com.example.wearg7.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedKeyDeriverTest {
    @Test fun matchesIndependentSharedPointWithLeadingZeroX() {
        val f = com.example.wearg7.support.Next02VectorFixtures
        val shared = G7JPake.deriveSharedPoint(G7JPake.Packet.parse(f.bytes("S3")).publicPoint, G7JPake.Packet.parse(f.bytes("S2")).publicPoint, f.scalar("l2"), "0123")
        org.junit.Assert.assertArrayEquals(f.bytes("shared"), P256.serializePointRaw(shared))
        org.junit.Assert.assertEquals(0.toByte(), f.bytes("shared")[0])
        org.junit.Assert.assertArrayEquals(f.bytes("key"), SharedKeyDeriver.deriveAes128Key(shared))
    }
    @Test
    fun derivesAes128KeyFromSharedPoint() {
        val sharedPoint = P256.publicPointFromPrivate(PinCodec.toBigInteger("1155"))
        val key = SharedKeyDeriver.deriveAes128Key(sharedPoint)

        assertEquals(16, key.size)
        assertTrue(key.any { it.toInt() != 0 })
    }
}
