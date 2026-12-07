package com.example.wearg7.crypto

import org.bouncycastle.math.ec.ECPoint

object SharedKeyDeriver {
    fun deriveAes128Key(sharedPoint: ECPoint): ByteArray {
        P256.requireValidPoint(sharedPoint)
        return Sha256.hash(P256.coordinateX32(sharedPoint)).copyOfRange(0, 16)
    }
}
