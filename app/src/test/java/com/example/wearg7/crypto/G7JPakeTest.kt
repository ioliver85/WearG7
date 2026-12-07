package com.example.wearg7.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class G7JPakeTest {
    @Test fun wireResponseIsNeverReducedIntoDomain() {
        val f = com.example.wearg7.support.Next02VectorFixtures
        for (scalar in listOf(P256.curveOrder, P256.curveOrder + java.math.BigInteger.ONE, java.math.BigInteger.ONE.shiftLeft(256) - java.math.BigInteger.ONE)) {
            val packet = f.bytes("S1")
            com.example.wearg7.support.IndependentJpakeReference.fixed(scalar).copyInto(packet, 128)
            org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { G7JPake.Packet.parse(packet) }
        }
    }
    @Test fun matchesIndependentThirdRoundsAndRejectsDegenerateBase() {
        val f = com.example.wearg7.support.Next02VectorFixtures
        val base = P256.deserializePointRaw(f.bytes("localBase3"))
        val packet = G7JPake.createRound3Packet(base, f.scalar("l2"), "0123", secureRandom = com.example.wearg7.support.ScriptedSecureRandom(com.example.wearg7.support.IndependentJpakeReference.fixed(java.math.BigInteger.valueOf(31))))
        org.junit.Assert.assertArrayEquals(f.bytes("L3"), packet.toByteArray())
        org.junit.Assert.assertTrue(G7JPake.verifyPacket(G7JPake.Packet.parse(f.bytes("S3")), P256.deserializePointRaw(f.bytes("serverBase3")), "server".toByteArray()))
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { G7JPake.createRound3Packet(P256.generator.subtract(P256.generator), f.scalar("l2"), "0123") }
    }
    @Test
    fun packetSerializesTo160Bytes() {
        val round = G7JPake.createRound()
        val bytes = round.packet.toByteArray()

        assertEquals(G7JPake.PacketSizeBytes, bytes.size)
        assertEquals(round.packet.publicPoint.normalize(), G7JPake.Packet.parse(bytes).publicPoint.normalize())
    }

    @Test
    fun roundProofVerifies() {
        val round = G7JPake.createRound()
        assertTrue(G7JPake.verifyPacket(round.packet, P256.generator, "client".encodeToByteArray()))
    }

    @Test
    fun twoPartyEcJpakeDerivesSameSharedPoint() {
        val pin = "1155"
        val client = G7JPake.createSession(partyId = "client".encodeToByteArray())
        val sensor = G7JPake.createSession(partyId = "sensor".encodeToByteArray())

        val clientBase = P256.add(
            client.round1.packet.publicPoint,
            P256.add(sensor.round1.packet.publicPoint, sensor.round2.packet.publicPoint),
        )
        val sensorBase = P256.add(
            sensor.round1.packet.publicPoint,
            P256.add(client.round1.packet.publicPoint, client.round2.packet.publicPoint),
        )

        val clientRound3 = G7JPake.createRound3Packet(
            basePoint = clientBase,
            round2PrivateScalar = client.round2.privateScalar,
            pin = pin,
            partyId = "client".encodeToByteArray(),
        )
        val sensorRound3 = G7JPake.createRound3Packet(
            basePoint = sensorBase,
            round2PrivateScalar = sensor.round2.privateScalar,
            pin = pin,
            partyId = "sensor".encodeToByteArray(),
        )

        assertTrue(G7JPake.verifyPacket(clientRound3, clientBase, "client".encodeToByteArray()))
        assertTrue(G7JPake.verifyPacket(sensorRound3, sensorBase, "sensor".encodeToByteArray()))

        val clientShared = G7JPake.deriveSharedPoint(
            peerRound3Public = sensorRound3.publicPoint,
            peerRound2Public = sensor.round2.packet.publicPoint,
            localRound2Private = client.round2.privateScalar,
            pin = pin,
        )
        val sensorShared = G7JPake.deriveSharedPoint(
            peerRound3Public = clientRound3.publicPoint,
            peerRound2Public = client.round2.packet.publicPoint,
            localRound2Private = sensor.round2.privateScalar,
            pin = pin,
        )

        assertEquals(clientShared.normalize(), sensorShared.normalize())
    }
}
