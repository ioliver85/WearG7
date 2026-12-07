package com.example.wearg7.storage

import com.example.wearg7.protocol.*
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock

/**
 * Modelos de contraejemplo, no backend ni cifrado. Cada llamada a finish representa
 * la E/S final ya iniciada que no coopera con el Job. Se exploran intercalados sin
 * dormir, usar un dispositivo ni asumir que una API Android tenga estas garantías.
 */
class PublicationBoundaryModelTest {
    private class Disk {
        var active = 1
        var receipt = false
        fun prepareFinalWrite(): () -> Unit = { active = 2 }
        fun prepareReceiptWrite(): () -> Unit = { receipt = true }
        fun restartLoad(): Int = if (receipt) active else 1
    }

    @Test fun finalReceiptHasTheSameRaceAsTheActivePointer() {
        for (boundary in listOf("cancel", "local", "global")) {
            var now = if (boundary == "global") 119_000L else 0L
            val attempt = AuthenticationAttempt(1, now = { now }, startedAtMs = 0)
            attempt.beginPersistence()
            val disk = Disk()
            disk.active = 2 // Dato ya preparado; falta el marcador final.
            attempt.remainingMs(5_000)
            val finalIo = disk.prepareReceiptWrite()
            when (boundary) {
                "cancel" -> attempt.cancel()
                "local" -> now = 5_000
                else -> now = 120_000
            }
            if (boundary != "cancel") {
                val failure = runCatching { attempt.remainingMs(5_000) }.exceptionOrNull() as ConnectionFailure
                assertEquals(if (boundary == "global") FailureCategory.AuthenticationTimeout else FailureCategory.StorageTimeout, failure.category)
            }
            finalIo()
            assertFalse(attempt.publishSuccess(1))
            assertEquals("Un recibo local rechazado no evita seleccionar el marcador tardío al reiniciar", 2, disk.restartLoad())
        }
    }

    @Test fun checkingAfterWriteAndRollingBackLeavesACrashWindow() {
        val disk = Disk()
        val finish = disk.prepareFinalWrite()
        // Cancelación ganadora mientras la E/S permanece retenida.
        finish()
        // Caída antes de que el trabajador pueda comprobar vigencia y restaurar.
        val recoveredBeforeRollback = disk.active
        disk.active = 1
        assertEquals(2, recoveredBeforeRollback)
        assertEquals(1, disk.active)
    }

    @Test fun separateGenerationFileIsNotAnAtomicFenceWithThePublicationWrite() {
        val disk = Disk()
        var generation = 1
        val capturedGeneration = generation
        val finish = if (capturedGeneration == generation) disk.prepareFinalWrite() else error("No autorizado")
        generation = 2
        disk.active = 3 // Otro intento publica mientras la E/S antigua está retenida.
        finish()
        assertNotEquals(capturedGeneration, generation)
        assertEquals(2, disk.active)
    }

    @Test fun holdingTheArbitrationLockThroughIoAlsoBlocksTheCancellationArbiter() {
        val gate = ReentrantLock()
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val worker = Thread {
            gate.lock()
            try { entered.countDown(); check(release.await(5, TimeUnit.SECONDS)) }
            finally { gate.unlock() }
        }.apply { isDaemon = true }
        try {
            worker.start()
            assertTrue(entered.await(5, TimeUnit.SECONDS))
            val admitted = gate.tryLock()
            if (admitted) gate.unlock()
            assertFalse("El árbitro no puede decidir cancelación mientras la E/S conserva su mismo bloqueo", admitted)
        } finally {
            release.countDown()
            worker.join(5_000)
        }
        assertFalse(worker.isAlive)
        assertTrue(gate.tryLock())
        gate.unlock()
    }
}
