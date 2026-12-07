package com.example.wearg7.nightscout

import android.content.Context
import android.os.PowerManager
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.Instant

internal class NightscoutProcess private constructor(context: Context) {
    val store = NightscoutSettingsStore.encrypted(context)
    private val transport = NightscoutTransport()
    private val auth = NightscoutAuth(transport) { Instant.now().epochSecond }
    val connection = NightscoutConnectionTestClient(transport, auth)
    val publisher = NightscoutPublisher(
        store, CoroutineScope(SupervisorJob() + Dispatchers.IO), SystemClock::elapsedRealtime,
        keepAwake = { duration ->
            val power = context.getSystemService(PowerManager::class.java)
            val lock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "WearG7:Nightscout")
            lock.setReferenceCounted(false)
            lock.acquire(duration)
            AutoCloseable { if (lock.isHeld) lock.release() }
        },
        exchange = { settings, deadline -> auth.exchange(settings, deadline).first },
        usable = auth::usable,
        send = NightscoutEntries(transport)::post,
    )

    companion object {
        private var instance: NightscoutProcess? = null

        @Synchronized
        fun get(context: Context): NightscoutProcess =
            instance ?: NightscoutProcess(context.applicationContext).also { instance = it }
    }
}
