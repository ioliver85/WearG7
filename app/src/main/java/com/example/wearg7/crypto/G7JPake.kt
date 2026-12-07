package com.example.wearg7.crypto

import java.math.BigInteger
import java.security.SecureRandom
import org.bouncycastle.math.ec.ECPoint

object G7JPake {
    const val PacketSizeBytes: Int = 160
    val ClientId: ByteArray get() = "client".encodeToByteArray()
    val ServerId: ByteArray get() = "server".encodeToByteArray()

    data class Packet(
        val publicPoint: ECPoint,
        val proof: ZeroKnowledgeProof.Proof,
    ) {
        fun toByteArray(): ByteArray = buildByteArray {
            append(P256.serializePointRaw(publicPoint))
            append(P256.serializePointRaw(proof.proofPoint))
            append(P256.scalarTo32Bytes(proof.proofScalar))
        }

        companion object {
            fun parse(bytes: ByteArray): Packet {
                require(bytes.size == PacketSizeBytes) { "J-PAKE packet must be 160 bytes." }
                val publicPoint = P256.deserializePointRaw(bytes.copyOfRange(0, 64))
                val proofPoint = P256.deserializePointRaw(bytes.copyOfRange(64, 128))
                val proofScalar = P256.bytesToPositiveBigInteger(bytes.copyOfRange(128, 160))
                require(proofScalar < P256.curveOrder) { "Respuesta de prueba fuera de dominio" }
                return Packet(
                    publicPoint = publicPoint,
                    proof = ZeroKnowledgeProof.Proof(
                        proofPoint = proofPoint,
                        proofScalar = proofScalar,
                    ),
                )
            }
        }
    }

    data class Round(
        val privateScalar: BigInteger,
        val packet: Packet,
    )

    data class Session(
        val round1: Round,
        val round2: Round,
    )

    fun createSession(
        secureRandom: SecureRandom = SecureRandom(),
        partyId: ByteArray = ClientId,
    ): Session = Session(
        round1 = createRound(basePoint = P256.generator, secureRandom = secureRandom, partyId = partyId),
        round2 = createRound(basePoint = P256.generator, secureRandom = secureRandom, partyId = partyId),
    )

    fun createRound(
        basePoint: ECPoint = P256.generator,
        secureRandom: SecureRandom = SecureRandom(),
        partyId: ByteArray = ClientId,
    ): Round {
        val privateScalar = P256.randomScalar(secureRandom)
        val publicPoint = P256.multiply(basePoint, privateScalar)
        val proof = ZeroKnowledgeProof.create(
            basePoint = basePoint,
            privateScalar = privateScalar,
            publicPoint = publicPoint,
            partyId = partyId,
            secureRandom = secureRandom,
        )
        return Round(
            privateScalar = privateScalar,
            packet = Packet(publicPoint = publicPoint, proof = proof),
        )
    }

    fun createRound3Packet(
        basePoint: ECPoint,
        round2PrivateScalar: BigInteger,
        pin: String,
        partyId: ByteArray = ClientId,
        secureRandom: SecureRandom = SecureRandom(),
    ): Packet {
        val secretScalar = P256.normalizeScalar(round2PrivateScalar.multiply(PinCodec.toBigInteger(pin)))
        val publicPoint = P256.multiply(basePoint, secretScalar)
        val proof = ZeroKnowledgeProof.create(
            basePoint = basePoint,
            privateScalar = secretScalar,
            publicPoint = publicPoint,
            partyId = partyId,
            secureRandom = secureRandom,
        )
        return Packet(publicPoint = publicPoint, proof = proof)
    }

    fun createDexcomRound3Packet(
        localRound1Public: ECPoint,
        peerRound1Public: ECPoint,
        peerRound2Public: ECPoint,
        round2PrivateScalar: BigInteger,
        pin: String,
        partyId: ByteArray = ClientId,
        secureRandom: SecureRandom = SecureRandom(),
    ): Packet {
        val basePoint = P256.add(
            localRound1Public,
            P256.add(peerRound1Public, peerRound2Public),
        )
        val secretScalar = P256.normalizeScalar(round2PrivateScalar.multiply(PinCodec.toBigInteger(pin)))
        val publicPoint = P256.multiply(basePoint, secretScalar)
        val proof = ZeroKnowledgeProof.create(
            basePoint = basePoint,
            privateScalar = secretScalar,
            publicPoint = publicPoint,
            partyId = partyId,
            secureRandom = secureRandom,
        )
        return Packet(publicPoint = publicPoint, proof = proof)
    }

    fun deriveSharedPoint(
        peerRound3Public: ECPoint,
        peerRound2Public: ECPoint,
        localRound2Private: BigInteger,
        pin: String,
    ): ECPoint {
        val pinScalar = PinCodec.toBigInteger(pin)
        val localSecret = P256.normalizeScalar(localRound2Private.multiply(pinScalar))
        val adjustedPeer = P256.subtract(
            peerRound3Public,
            P256.multiply(peerRound2Public, localSecret),
        )
        return P256.multiply(adjustedPeer, localRound2Private).also(P256::requireValidPoint)
    }

    fun verifyPacket(
        packet: Packet,
        basePoint: ECPoint,
        partyId: ByteArray,
    ): Boolean = ZeroKnowledgeProof.verify(
        basePoint = basePoint,
        publicPoint = packet.publicPoint,
        proof = packet.proof,
        partyId = partyId,
    )

    private fun buildByteArray(builder: MutableList<Byte>.() -> Unit): ByteArray =
        mutableListOf<Byte>().apply(builder).toByteArray()

    private fun MutableList<Byte>.append(bytes: ByteArray) {
        addAll(bytes.toList())
    }
}
