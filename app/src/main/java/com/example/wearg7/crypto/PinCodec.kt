package com.example.wearg7.crypto

import java.math.BigInteger

object PinCodec {
    fun asciiBytes(pin: String): ByteArray {
        require(pin.length == 4 && pin.all { it in '0'..'9' }) {
            "The Dexcom G7 pairing PIN must contain exactly 4 digits."
        }
        return pin.encodeToByteArray()
    }

    fun toBigInteger(pin: String): BigInteger = BigInteger(1, asciiBytes(pin))
}
