package com.example.wearg7.protocol

object G7Commands {
    fun requestAuthentication(token: ByteArray): ByteArray = AuthMessageCodec.request(token)
    fun answerChallenge(response: ByteArray): ByteArray = AuthMessageCodec.response(response)
    val StartRound1: ByteArray = byteArrayOf(0x0A, 0x00)
    val StartRound2: ByteArray = byteArrayOf(0x0A, 0x01)
    val StartRound3: ByteArray = byteArrayOf(0x0A, 0x02)
}
