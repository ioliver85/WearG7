package com.example.wearg7.protocol

import org.junit.Assert.*
import org.junit.Test

class ProvisionalSessionMaterialTest {
    @Test fun closeDropsMaterialAndCopiesDoNotAlias() {
        val material = ProvisionalSessionMaterial(fixtureSession())
        val key = ByteArray(16) { it.toByte() }
        material.installKey(key); material.installToken(ByteArray(8))
        key.fill(42)
        assertEquals(0.toByte(), material.copyKey()[0])
        material.copyKey().fill(99)
        assertEquals(0.toByte(), material.copyKey()[0])
        material.close(); material.close()
        assertNull(material.session)
        assertThrows(IllegalStateException::class.java) { material.copyKey() }
        assertThrows(IllegalStateException::class.java) { material.copyToken() }
    }
    @Test fun verifiedRoundCannotCrossAttemptsRepeatOrReviveClosedMaterial() {
        val round = ValidatedRound.receive(
            com.example.wearg7.support.Next02VectorFixtures.bytes("S1"),1,
            com.example.wearg7.crypto.P256.generator,41,
        )
        val first = ProvisionalSessionMaterial(fixtureSession(),41)
        val other = ProvisionalSessionMaterial(fixtureSession(),42)
        assertThrows(ConnectionFailure::class.java) { other.acceptRound(round) }
        first.acceptRound(round)
        assertThrows(ConnectionFailure::class.java) { first.acceptRound(round) }
        first.close()
        assertThrows(ConnectionFailure::class.java) { first.acceptRound(round) }
        other.close()
        assertEquals("ValidatedRound(redactado)",round.toString())
        assertEquals("ProvisionalSessionMaterial(redactado)",first.toString())
    }
}
