package com.example.wearg7.storage

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.util.UUID

/** Solo propiedad local; nunca serializa generación, reloj ni datos del sensor. */
internal class CandidateLeaseRegistry {
    private val owned = mutableSetOf<String>()
    @Synchronized fun claim(key: String): Boolean = owned.add(key)
    @Synchronized fun release(key: String) { owned.remove(key) }
}

internal data class CandidateRecovery(val scanned: Int, val removed: Int, val failed: Int)

/** Catálogo privado de nombres, no almacena credenciales ni decide qué cargar. */
internal class PreparedCandidateCatalog(
    directory: File,
    private val leases: CandidateLeaseRegistry = sharedLeases,
) {
    private val directory = directory.canonicalFile
    private fun marker(name: String): File {
        require(validName(name)) { "Nombre de candidato inválido" }
        return File(directory, name)
    }
    private fun ensureDirectory() {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("No se pudo abrir el catálogo")
    }

    /** Debe terminar antes de iniciar la E/S cifrada, con la propiedad ya reservada. */
    fun reserve(): CredentialCandidateSlot {
        ensureDirectory()
        val slot = CredentialCandidateSlot("wearg7_prepared_${UUID.randomUUID()}")
        val file = marker(slot.storageName)
        check(leases.claim(file.path))
        try {
            if (!file.createNewFile()) throw IOException("Candidato ocupado")
            FileOutputStream(file).use { it.fd.sync() }
            return slot
        } catch (failure: Exception) {
            leases.release(file.path)
            throw failure
        }
    }

    /** Sin E/S: apto para callback de cancelación o cierre del handle. */
    fun abandon(slot: CredentialCandidateSlot) { leases.release(marker(slot.storageName).path) }

    /** Trabajo acotado por entradas visitadas, también ante nombres extraños o vivos. */
    fun recover(maxEntries: Int = 32, protectedNames: Set<String> = emptySet(), removeEncrypted: (CredentialCandidateSlot) -> Boolean): CandidateRecovery {
        require(maxEntries in 1..64)
        ensureDirectory()
        var scanned = 0; var removed = 0; var failed = 0
        Files.newDirectoryStream(directory.toPath()).use { entries ->
            for (entry in entries) {
                if (scanned == maxEntries) break
                scanned++
                val name = entry.fileName.toString()
                if (!validName(name) || name in protectedNames || !Files.isRegularFile(entry, LinkOption.NOFOLLOW_LINKS)) continue
                val file = marker(name)
                if (!leases.claim(file.path)) continue
                try {
                    if (removeEncrypted(CredentialCandidateSlot(name))) {
                        Files.deleteIfExists(entry)
                        removed++
                    } else failed++
                } catch (_: Exception) { failed++ }
                finally { leases.release(file.path) }
            }
        }
        return CandidateRecovery(scanned, removed, failed)
    }

    companion object {
        private val sharedLeases = CandidateLeaseRegistry()
        internal fun validName(name: String): Boolean {
            if (!name.startsWith("wearg7_prepared_")) return false
            val suffix = name.removePrefix("wearg7_prepared_")
            return runCatching { UUID.fromString(suffix).toString() == suffix }.getOrDefault(false)
        }
    }
}
