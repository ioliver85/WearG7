package com.example.wearg7.crypto

import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class EcdsaSignatureCodecTest {
    @Test
    fun convertsDerToRaw64AndBack() {
        val keyPairGenerator = KeyPairGenerator.getInstance("EC")
        keyPairGenerator.initialize(ECGenParameterSpec("secp256r1"))
        val keyPair = keyPairGenerator.generateKeyPair()

        val signature = Signature.getInstance("SHA256withECDSA")
        signature.initSign(keyPair.private)
        signature.update("dexcom".encodeToByteArray())
        val der = signature.sign()

        val raw = EcdsaSignatureCodec.derToRaw64(der)
        val roundTripDer = EcdsaSignatureCodec.raw64ToDer(raw)

        val verifier = Signature.getInstance("SHA256withECDSA")
        verifier.initVerify(
            KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(keyPair.public.encoded)),
        )
        verifier.update("dexcom".encodeToByteArray())

        assertEquals(64, raw.size)
        assertArrayEquals(raw, EcdsaSignatureCodec.derToRaw64(roundTripDer))
        org.junit.Assert.assertTrue(verifier.verify(roundTripDer))
    }
}
