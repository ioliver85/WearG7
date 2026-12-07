package com.example.wearg7.nightscout

import com.google.gson.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.security.MessageDigest
import java.time.Instant

internal enum class UploadResult { Confirmed, Deduplicated, Rejected, TokenRejected, Indeterminate }

internal class NightscoutEntries(private val transport: NightscoutTransport) {
    suspend fun post(
        settings: NightscoutSettings, jwt: NightscoutJwt?, value: Int, date: Long, deadline: NightscoutDeadline,
    ): UploadResult {
        val v1 = settings.mode == NightscoutMode.ApiSecretV1
        val entry = JsonObject().apply {
            addProperty("type", "sgv")
            addProperty("sgv", value)
            addProperty("units", "mg")
            addProperty("date", date)
            if (v1) {
                addProperty("device", "WearG7")
                addProperty("dateString", Instant.ofEpochMilli(date).toString())
            } else addProperty("app", "WearG7")
        }
        val payload = if (v1) "[$entry]" else entry.toString()
        val body = object : RequestBody() {
            override fun contentType() = "application/json; charset=utf-8".toMediaType()
            override fun isOneShot() = true
            override fun writeTo(sink: BufferedSink) { sink.writeUtf8(payload) }
        }
        val builder = Request.Builder()
        val request = if (v1) {
            val hash = MessageDigest.getInstance("SHA-1").digest(settings.token.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
            builder.url(settings.base.endpoint("api/v1/entries")).header("api-secret", hash)
        } else {
            builder.url(settings.base.endpoint("api/v3/entries")).bearer(requireNotNull(jwt).token)
        }.post(body).build()
        val response = transport.execute(request, deadline) ?: return UploadResult.Indeterminate
        val json = response.json
        return when {
            v1 && response.code in 200..299 -> UploadResult.Confirmed
            response.code == 201 && json?.number("status") == 201L &&
                !json.string("identifier").isNullOrBlank() -> UploadResult.Confirmed
            response.code == 200 && json?.get("isDeduplication")?.let {
                it.isJsonPrimitive && it.asJsonPrimitive.isBoolean && it.asBoolean
            } == true && !json.string("deduplicatedIdentifier").isNullOrBlank() -> UploadResult.Deduplicated
            response.code == 401 -> UploadResult.TokenRejected
            response.code in 400..499 -> UploadResult.Rejected
            else -> UploadResult.Indeterminate
        }
    }
}
