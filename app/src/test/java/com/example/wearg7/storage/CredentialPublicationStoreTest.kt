package com.example.wearg7.storage

import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class CredentialPublicationStoreTest {
    private val first = "wearg7_prepared_00000000-0000-0000-0000-000000000001"
    private val second = "wearg7_prepared_00000000-0000-0000-0000-000000000002"
    private fun record() = CredentialRecord.decode(G7Credentials(ByteArray(16), null, null), 2, "RemoteAccepted")
    private class Disk : PublicationPersistence {
        var control: PublicationControl? = null
        val records = mutableMapOf<String, CredentialRecord>()
        var commit = true
        var crash = false
        override fun clearControl(): Boolean {
            control = null // Caché visible aunque el commit falle.
            return commit
        }
        override fun readControl() = control
        override fun readRecord(name: String) = records[name]
        override fun writeControl(control: PublicationControl): Boolean {
            this.control = control // Caché visible aunque el commit falle.
            if (crash) throw java.io.IOException()
            return commit
        }
    }
    @Test fun preparedWithoutControlIsNeverSelected() {
        val disk = Disk(); disk.records[first] = record()
        assertEquals(RecoveryOutcome.Empty, CredentialPublicationStore(disk).recover().outcome)
    }
    @Test fun validControlReturnsReceiptAndRecoveryIsHistorical() {
        val disk = Disk(); disk.records[first] = record()
        val store = CredentialPublicationStore(disk)
        val control = PublicationControl(1, first, null, UUID.randomUUID())
        assertTrue(store.publish(control)!!.control.matches(control))
        assertEquals(RecoveryOutcome.ConfirmedHistorical, CredentialPublicationStore(disk).recover().outcome)
    }
    @Test fun failedCommitCannotUseModifiedCacheAsDurableEvidence() {
        for (throws in listOf(false,true)) {
            val disk = Disk(); disk.records[first] = record(); disk.commit = false; disk.crash = throws
            val store = CredentialPublicationStore(disk)
            assertNull(store.publish(PublicationControl(1, first, null, UUID.randomUUID())))
            assertEquals(RecoveryOutcome.Unresolved, store.recover().outcome)
        }
    }
    @Test fun recoveryFallsBackToPreviousVerifiedRecord() {
        val disk = Disk(); disk.records[first] = record()
        disk.control = PublicationControl(2, second, first, UUID.randomUUID())
        val recovery = CredentialPublicationStore(disk).recover()
        assertEquals(RecoveryOutcome.PreviousRecovered, recovery.outcome)
        assertNotNull(recovery.record)
    }
    @Test fun invalidOrMissingRecordsCannotBePublished() {
        val disk = Disk()
        assertNull(CredentialPublicationStore(disk).publish(PublicationControl(1, first, null, UUID.randomUUID())))
        disk.control = PublicationControl(2, first, second, UUID.randomUUID())
        assertEquals(RecoveryOutcome.Unresolved, CredentialPublicationStore(disk).recover().outcome)
    }
    @Test fun controlCodecRejectsMalformedAndExtraBytes() {
        val control = PublicationControl(1, first, null, UUID.randomUUID())
        val bytes = PublicationControlCodec.encode(control)
        assertTrue(control.matches(PublicationControlCodec.decode(bytes)))
        for (bad in listOf(bytes + byteArrayOf(0), bytes.copyOf(5), ByteArray(513))) {
            assertTrue(runCatching { PublicationControlCodec.decode(bad) }.isFailure)
        }
        assertTrue(runCatching { PublicationControl(0, first, null, UUID.randomUUID()) }.isFailure)
        assertTrue(runCatching { PublicationControl(1, "../invalid", null, UUID.randomUUID()) }.isFailure)
        assertTrue(runCatching { PublicationControl(1, first, first, UUID.randomUUID()) }.isFailure)
    }
    @Test fun publishingAfterFallbackKeepsTheVerifiedPreviousRecord() {
        val disk = Disk(); disk.records[first] = record()
        disk.control = PublicationControl(2, second, first, UUID.randomUUID())
        val third = "wearg7_prepared_00000000-0000-0000-0000-000000000003"
        disk.records[third] = record()
        val store = CredentialPublicationStore(disk)
        assertEquals(RecoveryOutcome.PreviousRecovered, store.recover().outcome)
        assertNotNull(store.publish(PublicationControl(3,third,first,UUID.randomUUID())))
        disk.records.remove(third)
        assertEquals(RecoveryOutcome.PreviousRecovered,CredentialPublicationStore(disk).recover().outcome)
    }

    @Test fun forgettingRemovesCurrentAndFallbackFromRecoveryAndAllowsNewPairing() {
        val disk = Disk()
        disk.records[first] = record()
        disk.records[second] = record()
        disk.control = PublicationControl(2, second, first, UUID.randomUUID())
        val store = CredentialPublicationStore(disk)

        assertTrue(store.forget())
        val reopened = CredentialPublicationStore(disk)
        assertEquals(RecoveryOutcome.Empty, reopened.recover().outcome)
        assertNotNull(reopened.publish(PublicationControl(1, first, null, UUID.randomUUID())))
    }

    @Test fun failedForgetIsUncertainUntilRetried() {
        val disk = Disk()
        disk.records[first] = record()
        disk.control = PublicationControl(1, first, null, UUID.randomUUID())
        val store = CredentialPublicationStore(disk)
        disk.commit = false

        assertFalse(store.forget())
        assertEquals(RecoveryOutcome.Unresolved, store.recover().outcome)
        disk.commit = true
        assertTrue(store.forget())
        assertEquals(RecoveryOutcome.Empty, store.recover().outcome)
    }

    @Test fun cleanupCannotRemoveReferencedRecordsAfterTheirLeaseIsReleased() {
        val dir = java.nio.file.Files.createTempDirectory("publication-catalog").toFile()
        try {
            val catalog = PreparedCandidateCatalog(dir)
            val slot = catalog.reserve(); catalog.abandon(slot)
            var calls = 0
            val result = catalog.recover(32, setOf(slot.storageName)) { calls++; true }
            assertEquals(0,calls); assertEquals(0,result.removed)
            assertEquals(1,catalog.recover(32) { true }.removed)
        } finally { dir.deleteRecursively() }
    }
}
