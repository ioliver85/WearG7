package com.example.wearg7.nightscout

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class NightscoutSettingsStore(
    read: () -> NightscoutSettings?,
    private val persist: (NightscoutSettings?) -> Boolean,
) {
    private val mutable = MutableStateFlow(runCatching(read).getOrNull())
    val settings = mutable.asStateFlow()

    @Synchronized
    fun update(value: NightscoutSettings?): Boolean {
        if (!runCatching { persist(value) }.getOrDefault(false)) return false
        mutable.value = value
        return true
    }

    companion object {
        fun encrypted(context: Context): NightscoutSettingsStore {
            val prefs by lazy {
                EncryptedSharedPreferences.create(
                    context, "wearg7_nightscout",
                    MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                )
            }
            return NightscoutSettingsStore(
                read = {
                    NightscoutSettings.parse(
                        prefs.getString("url", "").orEmpty(), prefs.getString("token", "").orEmpty(),
                        prefs.getBoolean("enabled", false),
                        if (prefs.getBoolean("api_secret_v1", false)) NightscoutMode.ApiSecretV1 else NightscoutMode.TokenV3,
                    )
                },
                persist = { value ->
                    val editor = prefs.edit()
                    if (value == null) editor.clear()
                    else editor.putString("url", value.base.toString()).putString("token", value.token)
                        .putBoolean("enabled", value.enabled)
                        .putBoolean("api_secret_v1", value.mode == NightscoutMode.ApiSecretV1)
                    editor.commit()
                },
            )
        }
    }
}
