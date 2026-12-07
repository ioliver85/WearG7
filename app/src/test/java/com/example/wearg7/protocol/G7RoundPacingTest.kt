package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.BondState
import com.example.wearg7.bluetooth.G7GattUuids
import com.example.wearg7.support.FakeBondController
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class G7RoundPacingTest {
    @Test
    fun waitsAfterLastFragmentBeforeEachNextCommand() = runBlocking {
        val fixture = FixtureRoundTransport()
        val transitions = mutableListOf<Pair<List<Byte>, Long>>()
        var lastFragmentFinishedAt: Long? = null
        val transport = object : G7Transport by fixture {
            override suspend fun write(characteristic: UUID, data: ByteArray) {
                if (characteristic == G7GattUuids.Authentication) {
                    lastFragmentFinishedAt?.let {
                        transitions += data.toList() to ((System.nanoTime() - it) / 1_000_000)
                        lastFragmentFinishedAt = null
                    }
                }
                fixture.write(characteristic, data)
                if (characteristic == G7GattUuids.CryptoData) {
                    lastFragmentFinishedAt = System.nanoTime()
                }
            }
        }

        G7PairingEngine(createSession = ::fixtureSession, certificateIdentity = null).authenticate(
            transport, "0123", null, null, AuthenticationAttempt(1),
            FakeBondController(BondState.Bonded), {},
        ).close()

        assertEquals(3, transitions.size)
        assertEquals(G7Commands.StartRound2.toList(), transitions[0].first)
        assertEquals(G7Commands.StartRound3.toList(), transitions[1].first)
        assertEquals(2.toByte(), transitions[2].first.first())
        transitions.forEachIndexed { index, (_, elapsedMs) ->
            assertTrue("Transición tras ronda ${index + 1}: ${elapsedMs} ms", elapsedMs >= 35)
        }
    }
}
