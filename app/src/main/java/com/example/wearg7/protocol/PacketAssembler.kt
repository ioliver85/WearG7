package com.example.wearg7.protocol

class PacketAssembler(
    private val expectedLength: Int,
) {
    private val buffer = ArrayList<Byte>(expectedLength)

    fun append(fragment: ByteArray): ByteArray? {
        require(fragment.isNotEmpty()) { "Fragment cannot be empty." }
        require(fragment.size <= expectedLength - buffer.size) { "Packet exceeds the expected length." }
        buffer += fragment.toList()
        return if (buffer.size == expectedLength) {
            val packet = buffer.take(expectedLength).toByteArray()
            reset()
            packet
        } else {
            null
        }
    }

    fun fragment(payload: ByteArray, maxChunkSize: Int): List<ByteArray> {
        require(maxChunkSize > 0) { "maxChunkSize must be positive." }
        if (payload.isEmpty()) return emptyList()
        return payload.asList()
            .chunked(maxChunkSize)
            .map { it.toByteArray() }
    }

    fun reset() {
        buffer.clear()
    }
}
