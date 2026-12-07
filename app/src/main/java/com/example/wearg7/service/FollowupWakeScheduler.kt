package com.example.wearg7.service

import android.app.AlarmManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import com.example.wearg7.BuildConfig
import com.example.wearg7.protocol.FollowupPlatformFailure
import com.example.wearg7.protocol.FollowupResult
import com.example.wearg7.protocol.Recovery
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

internal class FollowupWakeScheduler(context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val power = context.getSystemService(PowerManager::class.java)
    private val handler = Handler(Looper.getMainLooper())

    private val mainExecutor = context.mainExecutor

    suspend fun await(due: Long) = awaitAlarm(due, allowWhileIdle = false)

    suspend fun awaitFallback(due: Long) = awaitAlarm(due, allowWhileIdle = true)

    private suspend fun awaitAlarm(due: Long, allowWhileIdle: Boolean) {
        if (due <= SystemClock.elapsedRealtime()) return
        suspendCancellableCoroutine { continuation ->
            val listener = AlarmManager.OnAlarmListener {
                if (BuildConfig.DEBUG) Log.d(TAG, "alarm_delay_ms=${SystemClock.elapsedRealtime() - due}")
                if (continuation.isActive) continuation.resume(Unit)
            }
            try {
                val exactWhileIdle = if (allowWhileIdle && Build.VERSION.SDK_INT >= 37) {
                    { alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, due, TAG, mainExecutor, listener) }
                } else null
                val mode = armFollowupAlarm(exactWhileIdle) {
                    alarms.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, due, TAG, listener, handler)
                }
                if (BuildConfig.DEBUG) Log.d(TAG, "alarm_pending=true alarm_mode=$mode due_elapsed_ms=$due")
                continuation.invokeOnCancellation {
                    alarms.cancel(listener)
                    if (BuildConfig.DEBUG) Log.d(TAG, "alarm_cancelled_elapsed_ms=${SystemClock.elapsedRealtime()}")
                }
            } catch (_: SecurityException) {
                continuation.resumeWithException(FollowupPlatformFailure(
                    "El reloj no permite programar la próxima lectura.",
                    if (Build.VERSION.SDK_INT in 31..33) Recovery.FollowupAlarmSettings else Recovery.Retry
                ))
            }
        }
    }

    suspend fun acquire(timeout: Long, read: suspend () -> FollowupResult): FollowupResult {
        val lock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "WearG7:Followup")
        lock.setReferenceCounted(false)
        val started = SystemClock.elapsedRealtime()
        try {
            lock.acquire(timeout)
            return read()
        } catch (_: SecurityException) {
            throw FollowupPlatformFailure("El reloj impide mantener activa la conexión del sensor.", Recovery.Retry)
        } finally {
            if (lock.isHeld) lock.release()
            if (BuildConfig.DEBUG) Log.d(TAG, "active_ms=${SystemClock.elapsedRealtime() - started}")
        }
    }

    private companion object {
        const val TAG = "WearG7Followup"
    }
}

internal enum class FollowupAlarmMode { Exact, ExactWhileIdle }

internal fun armFollowupAlarm(exactWhileIdle: (() -> Unit)?, exact: () -> Unit): FollowupAlarmMode {
    if (exactWhileIdle != null) {
        try {
            exactWhileIdle()
            return FollowupAlarmMode.ExactWhileIdle
        } catch (_: NoSuchMethodError) {
            // La API puede faltar en una compilación del sistema.
        } catch (_: RuntimeException) {
            // El servicio del sistema puede rechazar la variante para Doze.
        }
    }
    exact()
    return FollowupAlarmMode.Exact
}
