package com.example.wearg7.crypto

import com.example.wearg7.support.IndependentJpakeReference
import com.example.wearg7.support.Next02VectorFixtures
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class IndependentVectorGeneratorTest {
    @Test fun referenceReproducesCheckedInVectors() {
        val vectors = IndependentJpakeReference.vectors()
        if (System.getenv("WEARG7_GENERATE_VECTORS") == "1") {
            val output = File("src/test/resources/jpake/next02-vectors.tsv")
            checkNotNull(output.parentFile).mkdirs()
            output.writeText("# Datos sintéticos; oráculo afín independiente; RFC8235/8236; perfil NEXT-02\n" + vectors.entries.joinToString("\n", postfix = "\n") { "${it.key}\t${it.value}" })
        } else {
            vectors.forEach { (name, value) -> assertEquals(name, value, IndependentJpakeReference.bytesHex(Next02VectorFixtures.bytes(name))) }
        }
    }
}
