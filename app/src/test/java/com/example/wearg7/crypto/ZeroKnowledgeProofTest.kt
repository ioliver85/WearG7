package com.example.wearg7.crypto

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZeroKnowledgeProofTest {
    @Test fun zeroResponseIsAllowedByEquationButNotAnUnverifiedWireProof() {
        val f = com.example.wearg7.support.Next02VectorFixtures
        val public = P256.deserializePointRaw(f.bytes("zeroResponsePublic"))
        val proof = ZeroKnowledgeProof.Proof(P256.deserializePointRaw(f.bytes("zeroResponseCommitment")), java.math.BigInteger.ZERO)
        assertTrue(ZeroKnowledgeProof.verifyEquation(P256.generator, public, proof, f.scalar("zeroResponseChallenge")))
        // Un desafío algebraico controlado no sustituye al hash de la transcripción.
        assertFalse(ZeroKnowledgeProof.verify(P256.generator, public, proof, "server".toByteArray()))
        val wire = P256.serializePointRaw(public) + P256.serializePointRaw(proof.proofPoint) + ByteArray(32)
        org.junit.Assert.assertEquals(java.math.BigInteger.ZERO, G7JPake.Packet.parse(wire).proof.proofScalar)
    }
    @Test fun matchesIndependentHashAndRejectsNonCanonicalResponse() {
        val f = com.example.wearg7.support.Next02VectorFixtures
        val packet = G7JPake.Packet.parse(f.bytes("S1"))
        org.junit.Assert.assertEquals(f.scalar("S1Challenge"), ZeroKnowledgeProof.challenge(P256.generator, packet.proof.proofPoint, packet.publicPoint, "server".toByteArray()))
        assertTrue(G7JPake.verifyPacket(packet, P256.generator, "server".toByteArray()))
        val aliased = packet.copy(proof = packet.proof.copy(proofScalar = packet.proof.proofScalar + P256.curveOrder))
        assertFalse(G7JPake.verifyPacket(aliased, P256.generator, "server".toByteArray()))
    }

    @Test fun rejectsAlteredPointCommitmentResponseRoleAndBase() {
        val f = com.example.wearg7.support.Next02VectorFixtures
        for (name in listOf("S1", "S2", "S3")) {
            val packet = G7JPake.Packet.parse(f.bytes(name))
            val base = if (name == "S3") P256.deserializePointRaw(f.bytes("serverBase3")) else P256.generator
            val role = "server".toByteArray()
            assertTrue(name, G7JPake.verifyPacket(packet, base, role))
            assertFalse(G7JPake.verifyPacket(packet.copy(publicPoint = packet.publicPoint.add(P256.generator)), base, role))
            assertFalse(G7JPake.verifyPacket(packet.copy(proof = packet.proof.copy(proofPoint = packet.proof.proofPoint.add(P256.generator))), base, role))
            assertFalse(G7JPake.verifyPacket(packet.copy(proof = packet.proof.copy(proofScalar = packet.proof.proofScalar + java.math.BigInteger.ONE)), base, role))
            assertFalse(G7JPake.verifyPacket(packet, base, "client".toByteArray()))
            assertFalse(G7JPake.verifyPacket(packet, base.twice(), role))
        }
    }
    @Test
    fun createsVerifiableProof() {
        val privateScalar = PinCodec.toBigInteger("1155")
        val publicPoint = P256.publicPointFromPrivate(privateScalar)
        val proof = ZeroKnowledgeProof.create(
            basePoint = P256.generator,
            privateScalar = privateScalar,
            publicPoint = publicPoint,
            partyId = "client".encodeToByteArray(),
        )

        assertTrue(
            ZeroKnowledgeProof.verify(
                basePoint = P256.generator,
                publicPoint = publicPoint,
                proof = proof,
                partyId = "client".encodeToByteArray(),
            ),
        )
    }

    @Test
    fun rejectsWrongPartyId() {
        val privateScalar = PinCodec.toBigInteger("1155")
        val publicPoint = P256.publicPointFromPrivate(privateScalar)
        val proof = ZeroKnowledgeProof.create(
            basePoint = P256.generator,
            privateScalar = privateScalar,
            publicPoint = publicPoint,
            partyId = "client".encodeToByteArray(),
        )

        assertFalse(
            ZeroKnowledgeProof.verify(
                basePoint = P256.generator,
                publicPoint = publicPoint,
                proof = proof,
                partyId = "sensor".encodeToByteArray(),
            ),
        )
    }
}
