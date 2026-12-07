package com.example.wearg7.storage

import java.io.File
import java.io.IOException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PreparedCandidateCatalogTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test fun liveCandidatesAreProtectedAcrossBackendInstancesAndAbandonedOnesAreRemoved() {
        val root = temporary.newFolder()
        val first = PreparedCandidateCatalog(root)
        val second = PreparedCandidateCatalog(root)
        val abandoned = first.reserve()
        val live = second.reserve()
        first.abandon(abandoned)
        val removed = mutableListOf<String>()
        val result = second.recover { removed += it.storageName; true }
        assertEquals(listOf(abandoned.storageName), removed)
        assertEquals(1, result.removed)
        assertTrue(File(root, live.storageName).exists())
        second.abandon(live)
        assertEquals(1, first.recover { true }.removed)
    }

    @Test fun freshRegistryRecoversPreviouslyOwnedCataloguedSlots() {
        val root = temporary.newFolder()
        val previousProcess = PreparedCandidateCatalog(root, CandidateLeaseRegistry())
        val slot = previousProcess.reserve()
        // Simula pérdida de propiedad en memoria, no reinicio real de Android.
        val nextProcess = PreparedCandidateCatalog(root, CandidateLeaseRegistry())
        assertEquals(1, nextProcess.recover { assertEquals(slot.storageName, it.storageName); true }.removed)
        assertFalse(File(root, slot.storageName).exists())
    }

    @Test fun failedOrInterruptedDeletionKeepsMarkerForRetry() {
        val root = temporary.newFolder()
        val catalog = PreparedCandidateCatalog(root)
        val slot = catalog.reserve()
        catalog.abandon(slot)
        assertEquals(1, catalog.recover { false }.failed)
        assertEquals(1, catalog.recover { throw IOException("Fallo sintético") }.failed)
        assertTrue(File(root, slot.storageName).exists())
        assertEquals(1, catalog.recover { true }.removed)
    }

    @Test fun eachPassHasABoundedNumberOfVisitedEntries() {
        val root = temporary.newFolder()
        val catalog = PreparedCandidateCatalog(root)
        repeat(6) { catalog.abandon(catalog.reserve()) }
        var deleted = 0
        repeat(3) {
            val result = catalog.recover(2) { deleted++; true }
            assertEquals(2, result.scanned)
            assertEquals(2, result.removed)
        }
        assertEquals(6, deleted)
    }

    @Test fun unrelatedFilesDirectoriesAndPreviousCredentialsAreNotDeleted() {
        val root = temporary.newFolder()
        val previous = temporary.newFile("wearg7_credentials.xml").apply { writeText("synthetic_previous") }
        File(root, "wearg7_credentials").writeText("foreign")
        File(root, "wearg7_prepared_not-a-uuid").writeText("foreign")
        File(root, "wearg7_prepared_00000000-0000-0000-0000-000000000001").mkdir()
        val catalog = PreparedCandidateCatalog(root)
        assertEquals(0, catalog.recover { error("No debe borrar una entrada extraña") }.removed)
        assertEquals("synthetic_previous", previous.readText())
        assertEquals(3, root.listFiles()!!.size)
        assertFalse(PreparedCandidateCatalog.validName("../wearg7_credentials"))
    }
}
