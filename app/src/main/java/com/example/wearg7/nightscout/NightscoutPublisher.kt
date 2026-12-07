package com.example.wearg7.nightscout

import com.example.wearg7.glucose.ValidatedReading
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal enum class UploadStatus { Sending, Sent, Unconfirmed, NotSent }

internal data class NightscoutPublication(
    private val reading: ValidatedReading,
    private val settings: NightscoutSettings,
    val status: UploadStatus = UploadStatus.Sending,
) {
    fun matches(reading: ValidatedReading, settings: NightscoutSettings): Boolean =
        this.reading === reading && this.settings === settings
}

internal fun NightscoutPublication?.statusFor(
    reading: ValidatedReading?,
    settings: NightscoutSettings?,
): UploadStatus? {
    if (reading == null || settings?.enabled != true) return null
    return this?.takeIf { it.matches(reading, settings) }?.status ?: UploadStatus.NotSent
}

internal class NightscoutPublisher(
    private val store: NightscoutSettingsStore,
    private val scope: CoroutineScope,
    private val now: () -> Long,
    private val keepAwake: (Long) -> AutoCloseable,
    private val exchange: suspend (NightscoutSettings, NightscoutDeadline) -> NightscoutJwt?,
    private val usable: (NightscoutJwt?) -> NightscoutJwt?,
    private val send: suspend (NightscoutSettings, NightscoutJwt?, Int, Long, NightscoutDeadline) -> UploadResult,
) {
    private data class Marker(val endpoint: String, val seconds: Long, val sequence: Int)
    private var marker: Marker? = null
    private var current: Job? = null
    private var jwt: NightscoutJwt? = null
    private var revision: NightscoutSettings? = null
    private val mutablePublication = MutableStateFlow<NightscoutPublication?>(null)
    val publication = mutablePublication.asStateFlow()

    init {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            store.settings.collect { synchronized(this@NightscoutPublisher) { reconcile() } }
        }
    }

    private fun reconcile() {
        val latest = store.settings.value
        if (latest === revision) return
        revision = latest
        mutablePublication.value = null
        current?.cancel()
        current = null
        jwt = null
    }

    @Synchronized
    fun forgetReading() {
        marker = null
        mutablePublication.value = null
        current?.cancel()
        current = null
    }

    @Synchronized
    fun admit(endpoint: String, reading: ValidatedReading, admittedAt: Long, background: Boolean) {
        val previous = marker
        if (previous?.endpoint == endpoint &&
            (reading.sensorMeasurementSeconds <= previous.seconds || reading.sequence <= previous.sequence)) return
        marker = Marker(endpoint, reading.sensorMeasurementSeconds, reading.sequence)
        reconcile()
        val settings = revision?.takeIf { it.enabled } ?: return
        val value = reading.originalGlucoseMgDl ?: return
        val date = reading.measuredAtEstimate.toEpochMilli()
        val deadline = NightscoutDeadline(admittedAt + NIGHTSCOUT_TIMEOUT_MS, now)
        val cached = usable(jwt)
        current?.cancel()
        val pending = NightscoutPublication(reading, settings)
        mutablePublication.value = pending
        current = scope.launch {
            var status = UploadStatus.Unconfirmed
            try {
                val remaining = deadline.remaining()
                if (remaining == 0L) return@launch
                val lease = if (background) keepAwake(remaining) else null
                val result = lease.use {
                    withTimeoutOrNull<UploadResult?>(remaining) {
                        if (store.settings.value !== settings) return@withTimeoutOrNull null
                        val credential = if (settings.mode == NightscoutMode.TokenV3) {
                            val bearer = cached ?: exchange(settings, deadline) ?: return@withTimeoutOrNull null
                            synchronized(this@NightscoutPublisher) {
                                if (store.settings.value === settings) jwt = bearer
                            }
                            bearer
                        } else null
                        ensureActive()
                        if (store.settings.value !== settings) return@withTimeoutOrNull null
                        val result = send(settings, credential, value, date, deadline)
                        if (result == UploadResult.TokenRejected) {
                            synchronized(this@NightscoutPublisher) {
                                if (jwt === credential) jwt = null
                            }
                        }
                        result
                    }
                }
                if (result == UploadResult.Confirmed || result == UploadResult.Deduplicated) {
                    status = UploadStatus.Sent
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // El fallo del envío se aísla del flujo del sensor.
            } finally {
                synchronized(this@NightscoutPublisher) {
                    if (mutablePublication.value === pending && store.settings.value === settings) {
                        mutablePublication.value = pending.copy(status = status)
                    }
                }
            }
        }
    }
}
