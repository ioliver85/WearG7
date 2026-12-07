package com.example.wearg7.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PacketAssemblerTest {
    @Test
    fun rejectsOversizedPacketInsteadOfSilentlyDiscardingBytes() {
        val assembler = PacketAssembler(160)
        assertNull(assembler.append(ByteArray(159)))
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { assembler.append(ByteArray(2)) }
        assembler.reset()
        assertEquals(160, assembler.append(ByteArray(160))!!.size)
    }

    @Test
    fun rejectsEmptyFragment() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { PacketAssembler(160).append(byteArrayOf()) }
    }
    @Test
    fun assemblesPacketFromFragments() {
        val assembler = PacketAssembler(expectedLength = 6)
        assertNull(assembler.append(byteArrayOf(1, 2)))
        assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5, 6), assembler.append(byteArrayOf(3, 4, 5, 6)))
    }

    @Test
    fun fragmentsPayloadUsingConfigurableMtuSize() {
        val assembler = PacketAssembler(expectedLength = 160)
        val chunks = assembler.fragment(ByteArray(11) { it.toByte() }, maxChunkSize = 4)
        assertEquals(listOf(4, 4, 3), chunks.map { it.size })
    }
}
