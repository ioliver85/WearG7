package com.example.wearg7.nightscout

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

internal const val NIGHTSCOUT_TIMEOUT_MS = 15_000L
internal class NightscoutDeadline(private val until: Long, private val now: () -> Long) {
    fun remaining() = (until - now()).coerceAtLeast(0)
}

internal class NightscoutResponse(val code: Int, val json: JsonObject?)

internal class NightscoutTransport(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build(),
) {
    suspend fun execute(request: Request, deadline: NightscoutDeadline): NightscoutResponse? {
        val remaining = deadline.remaining()
        if (remaining == 0L) return null
        return suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            call.timeout().timeout(remaining, TimeUnit.MILLISECONDS)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) = continuation.resume(null)

                override fun onResponse(call: Call, response: Response) {
                    val result = response.use {
                        try {
                            val source = response.body?.source()
                            val json = if (source == null || source.request(65_537L)) null
                            else runCatching { JsonParser.parseString(source.readUtf8()).asJsonObject }.getOrNull()
                            NightscoutResponse(response.code, json)
                        } catch (_: IOException) {
                            null
                        }
                    }
                    continuation.resume(result)
                }
            })
        }
    }
}

internal fun HttpUrl.endpoint(path: String, segment: String? = null): HttpUrl {
    val builder = newBuilder()
    if (pathSegments.last() == "") builder.removePathSegment(pathSegments.lastIndex)
    builder.addPathSegments(path)
    if (segment != null) builder.addPathSegment(segment)
    return builder.build()
}

internal fun Request.Builder.bearer(token: String) = header("Authorization", "Bearer $token")
internal fun JsonObject.obj(key: String) = get(key)?.takeIf { it.isJsonObject }?.asJsonObject
internal fun JsonObject.string(key: String) =
    get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
internal fun JsonObject.number(key: String) =
    get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asString?.toLongOrNull()
