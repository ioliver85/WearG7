package com.example.wearg7.crypto

data class G7PairingData(
    val pin: String,
    val serial: String? = null,
    val gtin: String? = null,
    val sensorCode: String? = null,
)
