package com.example.wearg7.nightscout

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URI

internal enum class NightscoutMode { TokenV3, ApiSecretV1 }

internal class NightscoutSettings(
    val base: HttpUrl,
    val token: String,
    val enabled: Boolean,
    val mode: NightscoutMode = NightscoutMode.TokenV3,
) {
    companion object {
        fun url(value: String): HttpUrl? {
            val uri = try { URI(value.trim()) } catch (_: java.net.URISyntaxException) { return null }
            if (!uri.scheme.equals("https", true) || uri.host == null ||
                uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null) return null
            return uri.toString().toHttpUrlOrNull()
        }

        fun parse(url: String, token: String, enabled: Boolean, mode: NightscoutMode = NightscoutMode.TokenV3): NightscoutSettings? {
            val base = url(url) ?: return null
            val credential = token.trim()
            if (credential.isEmpty() || credential.any { it.isISOControl() || (mode == NightscoutMode.TokenV3 && it.isWhitespace()) } ||
                credential == "." || credential == "..") return null
            return NightscoutSettings(base, credential, enabled, mode)
        }
    }
}
