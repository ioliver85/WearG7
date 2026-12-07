package com.example.wearg7.storage

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class CredentialStore(
    context: Context,
) {
    private val prefs = EncryptedSharedPreferences.create(
        context,
        "wearg7_credentials",
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    /** Formato legado no confirmado; no se usa para publicación de autenticación. */
    internal fun save(credentials: G7Credentials) {
        prefs.edit()
            .putString(KeySharedKey, encode(credentials.sharedKey))
            .putString(KeyDeviceAddress, credentials.deviceAddress)
            .putString(KeyDeviceName, credentials.deviceName)
            .remove(KeySchema)
            .remove(KeyTrust)
            .apply()
    }

    fun load(): G7Credentials? {
        val sharedKey = prefs.getString(KeySharedKey, null)?.let(::decode) ?: return null
        return G7Credentials(
            sharedKey = sharedKey,
            deviceAddress = prefs.getString(KeyDeviceAddress, null),
            deviceName = prefs.getString(KeyDeviceName, null),
        )
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    fun loadRecord(): CredentialRecord? {
        val credentials = load() ?: return null
        return CredentialRecord.decode(credentials, if (prefs.contains(KeySchema)) prefs.getInt(KeySchema, 0) else null, prefs.getString(KeyTrust, null))
    }

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun decode(value: String): ByteArray = Base64.decode(value, Base64.NO_WRAP)

    private companion object {
        const val KeySchema = "credential_schema"
        const val KeyTrust = "credential_trust"
        const val KeySharedKey = "shared_key"
        const val KeyDeviceAddress = "device_address"
        const val KeyDeviceName = "device_name"
    }
}
