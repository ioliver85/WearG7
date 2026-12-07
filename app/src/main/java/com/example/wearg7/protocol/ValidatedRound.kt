package com.example.wearg7.protocol

import com.example.wearg7.crypto.G7JPake
import org.bouncycastle.math.ec.ECPoint

/** Solo esta fábrica permite usar un paquete remoto en la siguiente fase. */
class ValidatedRound private constructor(val attemptId: Long, val round: Int, val packet: G7JPake.Packet) {
    val publicPoint: ECPoint get() = packet.publicPoint
    val peerId: ByteArray get() = G7JPake.ServerId

    override fun toString() = "ValidatedRound(redactado)"

    companion object {
        fun receive(bytes: ByteArray, round: Int, base: ECPoint, attemptId: Long = 0): ValidatedRound {
            require(round in 1..3)
            val stage = when (round) { 1 -> ConnectionStage.Round1; 2 -> ConnectionStage.Round2; else -> ConnectionStage.Round3 }
            if (bytes.size != G7JPake.PacketSizeBytes) throw ConnectionFailure(stage, FailureCategory.InvalidMessage)
            val packet = try { G7JPake.Packet.parse(bytes) }
                catch (_: IllegalArgumentException) { throw ConnectionFailure(stage, FailureCategory.InvalidProof) }
            if (!G7JPake.verifyPacket(packet, base, G7JPake.ServerId)) throw ConnectionFailure(stage, FailureCategory.InvalidProof)
            return ValidatedRound(attemptId, round, packet)
        }
    }
}
