package com.example.wearg7.nightscout

import com.example.wearg7.glucose.ValidatedReading
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class NightscoutPublisherTest {
    private fun reading(sequence: Int) = ValidatedReading(
        1, null, null, Instant.ofEpochMilli(1234), Instant.ofEpochMilli(1234),
        0, 0, sequence.toLong(), sequence, 24,
    )

    @Test fun duplicateMarkerSurvivesSettingsChangeAndFailuresDoNotReplay() = runTest {
        val first = requireNotNull(NightscoutSettings.parse("https://first.example", "test", false))
        val second = requireNotNull(NightscoutSettings.parse("https://second.example", "test", true))
        val store = NightscoutSettingsStore({ first }, { true })
        val posted = mutableListOf<String>()
        val publisher = NightscoutPublisher(store, backgroundScope, { testScheduler.currentTime },
            keepAwake = { AutoCloseable {} },
            exchange = { _, _ -> NightscoutJwt("jwt", 999) },
            usable = { it },
            send = { settings, _, glucose, date, _ ->
                assertEquals(24, glucose)
                assertEquals(1234L, date)
                posted += settings.base.host
                UploadResult.Indeterminate
            })
        publisher.admit("endpoint", reading(1), 0, false)
        assertTrue(store.update(second))
        publisher.admit("endpoint", reading(1), 0, true)
        publisher.admit("endpoint", reading(2), 0, true)
        runCurrent()
        publisher.admit("endpoint", reading(2), 0, true)
        runCurrent()
        assertEquals(listOf("second.example"), posted)
        publisher.admit("endpoint", reading(3), 0, true)
        runCurrent()
        assertEquals(listOf("second.example", "second.example"), posted)
        store.update(null)
        publisher.admit("endpoint", reading(4), 0, true)
        runCurrent()
        assertEquals(2, posted.size)
    }

    @Test fun reportsOnlyTheExactReadingAndCurrentSettings() = runTest {
        val settings = requireNotNull(NightscoutSettings.parse("https://example.test", "test", true))
        val store = NightscoutSettingsStore({ settings }, { true })
        var response = CompletableDeferred<UploadResult>()
        val publisher = NightscoutPublisher(store, backgroundScope, { testScheduler.currentTime },
            keepAwake = { AutoCloseable {} },
            exchange = { _, _ -> NightscoutJwt("jwt", 999) },
            usable = { it },
            send = { _, _, _, _, _ -> response.await() })
        val first = reading(1)
        val second = reading(2)
        val third = reading(3)
        publisher.admit("endpoint", first, 0, false)
        assertEquals(UploadStatus.Sending, publisher.publication.value.statusFor(first, settings))
        assertEquals(UploadStatus.NotSent, publisher.publication.value.statusFor(second, settings))
        response.complete(UploadResult.Deduplicated)
        runCurrent()
        assertEquals(UploadStatus.Sent, publisher.publication.value.statusFor(first, settings))

        response = CompletableDeferred()
        publisher.admit("endpoint", second, 0, true)
        runCurrent()
        publisher.admit("endpoint", third, 0, true)
        runCurrent()
        response.complete(UploadResult.Rejected)
        runCurrent()
        assertEquals(UploadStatus.NotSent, publisher.publication.value.statusFor(second, settings))
        assertEquals(UploadStatus.Unconfirmed, publisher.publication.value.statusFor(third, settings))

        val replacement = requireNotNull(NightscoutSettings.parse("https://other.example", "test", true))
        store.update(replacement)
        assertEquals(UploadStatus.NotSent, publisher.publication.value.statusFor(third, replacement))
        runCurrent()
        assertNull(publisher.publication.value)
    }

    @Test fun forgettingCancelsTheUploadAndKeepsNightscoutConfigured() = runTest {
        val settings = requireNotNull(NightscoutSettings.parse("https://example.test", "test", true))
        val store = NightscoutSettingsStore({ settings }, { true })
        var sends = 0
        var cancellations = 0
        val publisher = NightscoutPublisher(store, backgroundScope, { testScheduler.currentTime },
            keepAwake = { AutoCloseable {} },
            exchange = { _, _ -> NightscoutJwt("jwt", 999) },
            usable = { it },
            send = { _, _, _, _, _ ->
                sends++
                try {
                    awaitCancellation()
                } finally {
                    cancellations++
                }
            })
        publisher.admit("endpoint", reading(3), 0, true)
        runCurrent()
        assertEquals(1, sends)

        publisher.forgetReading()
        runCurrent()
        assertEquals(1, cancellations)
        assertNull(publisher.publication.value)
        assertSame(settings, store.settings.value)

        publisher.admit("endpoint", reading(1), 0, true)
        runCurrent()
        assertEquals(2, sends)
    }

    @Test fun deadlineIncludesDispatchDelayAndReleasesAwakeLeaseOnTimeout() = runTest {
        val settings = requireNotNull(NightscoutSettings.parse("https://example.test", "test", true))
        val store = NightscoutSettingsStore({ settings }, { true })
        var leases = 0
        var releases = 0
        var network = 0
        val publisher = NightscoutPublisher(store, backgroundScope, { testScheduler.currentTime },
            keepAwake = { duration ->
                assertEquals(1000L, duration)
                leases++
                AutoCloseable { releases++ }
            },
            exchange = { _, _ -> NightscoutJwt("jwt", 999) },
            usable = { it },
            send = { _, _, _, _, deadline ->
                network++
                assertEquals(1000L, deadline.remaining())
                awaitCancellation()
            })
        advanceTimeBy(15_000)
        val expired = reading(1)
        publisher.admit("endpoint", expired, 0, true)
        runCurrent()
        assertEquals(UploadStatus.Unconfirmed, publisher.publication.value.statusFor(expired, settings))
        assertEquals(0, leases)
        assertEquals(0, network)
        val pending = reading(2)
        publisher.admit("endpoint", pending, 1000, true)
        runCurrent()
        assertEquals(1, network)
        assertEquals(1, leases)
        advanceTimeBy(1000)
        runCurrent()
        assertEquals(1, releases)
        assertEquals(UploadStatus.Unconfirmed, publisher.publication.value.statusFor(pending, settings))
    }
}
