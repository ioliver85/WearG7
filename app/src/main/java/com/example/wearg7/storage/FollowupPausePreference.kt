package com.example.wearg7.storage

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class FollowupMode { Inactive, Active, Paused }

internal class FollowupIntent(val mode: FollowupMode, val reference: String? = null) {
    fun matches(sensor: ConfirmedSensor) = reference == sensor.reference
    override fun toString() = "FollowupIntent($mode)"
}

internal class FollowupPausePreference(private val preferences: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("wearg7_followup", Context.MODE_PRIVATE))

    fun read(): FollowupIntent {
        val values = preferences.all
        return decode(values[KEY], values[LEGACY] == true)
    }

    suspend fun save(intent: FollowupIntent): Boolean = withContext(Dispatchers.IO) {
        val before = preferences.all
        if (preferences.edit().putString(KEY, encode(intent)).remove(LEGACY).commit()) true
        else {
            // commit también cambia la vista en memoria si falla la escritura.
            val rollback = preferences.edit()
            (before[KEY] as? String)?.let { rollback.putString(KEY, it) } ?: rollback.remove(KEY)
            (before[LEGACY] as? Boolean)?.let { rollback.putBoolean(LEGACY, it) } ?: rollback.remove(LEGACY)
            rollback.commit()
            false
        }
    }

    companion object {
        private const val KEY = "intent"
        private const val LEGACY = "paused"

        internal fun encode(intent: FollowupIntent): String =
            "1:${intent.mode.name}:${intent.reference.orEmpty()}"

        internal fun decode(value: Any?, legacyPaused: Boolean): FollowupIntent {
            val fallback = FollowupIntent(if (legacyPaused) FollowupMode.Paused else FollowupMode.Inactive)
            val fields = (value as? String)?.split(':') ?: return fallback
            if (fields.size != 3 || fields[0] != "1") return fallback
            val mode = FollowupMode.entries.find { it.name == fields[1] } ?: return fallback
            val reference = fields[2].takeIf { it.isNotEmpty() }
            if (reference != null && !PreparedCandidateCatalog.validName(reference)) return fallback
            if (mode == FollowupMode.Active && reference == null) return fallback
            if (mode == FollowupMode.Inactive && reference != null) return fallback
            return FollowupIntent(mode, reference)
        }
    }
}
