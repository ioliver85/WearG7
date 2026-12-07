package com.example.wearg7.support

object Next02VectorFixtures {
    private val rows: Map<String, String> by lazy {
        val stream = checkNotNull(javaClass.getResourceAsStream("/jpake/next02-vectors.tsv")) { "Generar fixtures independientes primero" }
        stream.bufferedReader().use { reader -> reader.lineSequence().filter { it.isNotBlank() && !it.startsWith("#") }.map {
            val parts = it.split('\t'); require(parts.size == 2); parts[0] to parts[1]
        }.toMap() }
    }
    fun bytes(name: String): ByteArray = rows.getValue(name).chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    fun scalar(name: String) = java.math.BigInteger(1, bytes(name))
}
