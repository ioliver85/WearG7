package com.example.wearg7.crypto

import com.example.wearg7.support.ScriptedSecureRandom
import com.example.wearg7.support.IndependentJpakeReference
import java.math.BigInteger
import org.junit.Assert.*
import org.junit.Test

class ScalarRandomnessTest {
    @Test fun rejectsZeroOrderAndAboveOrderInsteadOfReducingThem() {
        val encode = IndependentJpakeReference::fixed
        val rng = ScriptedSecureRandom(encode(BigInteger.ZERO), encode(P256.curveOrder), encode(P256.curveOrder + BigInteger.ONE), encode(BigInteger.valueOf(42)))
        assertEquals(BigInteger.valueOf(42), P256.randomScalar(rng))
        assertEquals(4, rng.requests)
    }

    @Test fun dexcomRound3DoesNotReuseAFixedProofNonce() {
        val f = com.example.wearg7.support.Next02VectorFixtures
        fun generate() = G7JPake.createDexcomRound3Packet(
            G7JPake.Packet.parse(f.bytes("L1")).publicPoint,
            G7JPake.Packet.parse(f.bytes("S1")).publicPoint,
            G7JPake.Packet.parse(f.bytes("S2")).publicPoint,
            f.scalar("l2"), "0123",
        )
        assertFalse(generate().toByteArray().contentEquals(generate().toByteArray()))
    }
}
