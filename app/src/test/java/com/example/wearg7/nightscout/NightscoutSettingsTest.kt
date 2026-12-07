package com.example.wearg7.nightscout

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.*
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class NightscoutSettingsTest {
    @Test fun settingsValidateAndFailedSavePreservesEffectiveRevision() {
        for (url in listOf("http://example.test", "https://user@example.test", "https://example.test/?token=secret",
            "https://example.test/#fragment", "https://")) assertNull(NightscoutSettings.url(url))
        assertNull(NightscoutSettings.parse("https://example.test", "", true))
        var persisted: NightscoutSettings? = null
        var writable = true
        val store = NightscoutSettingsStore({ persisted }) { value ->
            if (writable) persisted = value
            writable
        }
        assertNull(store.settings.value)
        val active = requireNotNull(NightscoutSettings.parse("https://example.test/prefix", "test", true))
        assertTrue(store.update(active))
        assertSame(active, NightscoutSettingsStore({ persisted }, { true }).settings.value)
        writable = false
        assertFalse(store.update(null))
        assertSame(active, store.settings.value)
        writable = true
        assertTrue(store.update(null))
        assertNull(persisted)
        assertNull(store.settings.value)
    }

    @Test fun editingWhileCheckingDiscardsResultAndPreservesSavedSettings() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val saved = requireNotNull(NightscoutSettings.parse("https://example.test", "saved", true))
            val store = NightscoutSettingsStore({ saved }, { error("Unexpected persistence") })
            val model = NightscoutSettingsViewModel(store, { draft, _ ->
                assertEquals("draft", draft.token)
                withContext(NonCancellable) { delay(50) }
                ConnectionResult.Confirmed
            }) { testScheduler.currentTime }
            model.edit("https://draft.example", "draft")
            model.test()
            runCurrent()
            assertEquals(ConnectionResult.Checking, model.form.value.result)
            model.edit("https://new.example", "new")
            advanceTimeBy(51)
            runCurrent()
            assertEquals("https://new.example", model.form.value.url)
            assertNull(model.form.value.result)
            assertSame(saved, store.settings.value)
            assertTrue(model.form.value.enabled)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
