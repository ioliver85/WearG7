package com.example.wearg7.nightscout

import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test

class NightscoutHttpTest {
    private fun json(code: Int, body: String) = MockResponse().setResponseCode(code).setBody(body)
    private fun auth() = json(200, """{"token":"jwt","iat":10,"exp":99}""")

    @Test fun connectionChecksOnlyPermissionsAndUsesDraftToken() = runBlocking {
        MockWebServer().use { server ->
            val transport = NightscoutTransport()
            val check = NightscoutConnectionTestClient(transport, NightscoutAuth(transport) { 20 })
            val settings = NightscoutSettings(server.url("/prefix/"), "draft+token", false)
            for ((permissions, expected) in listOf(
                """{"entries":"c"}""" to ConnectionResult.Confirmed,
                """{"entries":"r"}""" to ConnectionResult.InsufficientPermission,
                "{}" to ConnectionResult.InsufficientPermission,
                "null" to ConnectionResult.Unconfirmed,
            )) {
                server.enqueue(auth())
                server.enqueue(json(401, "{}"))
                server.enqueue(json(200, """{"status":200,"result":{"apiPermissions":$permissions}}"""))
                assertEquals(expected, check.check(settings, NightscoutDeadline(15_000) { 0 }))
                assertEquals("/prefix/api/v2/authorization/request/draft+token", server.takeRequest().path)
                val anonymous = server.takeRequest()
                assertEquals("GET", anonymous.method)
                assertNull(anonymous.getHeader("Authorization"))
                val authorized = server.takeRequest()
                assertEquals("GET", authorized.method)
                assertEquals("Bearer jwt", authorized.getHeader("Authorization"))
            }
            server.enqueue(json(401, "{}"))
            assertEquals(ConnectionResult.TokenRejected, check.check(settings, NightscoutDeadline(15_000) { 0 }))
            server.enqueue(json(404, "{}"))
            assertEquals(ConnectionResult.Incompatible, check.check(settings, NightscoutDeadline(15_000) { 0 }))
            server.enqueue(auth())
            server.enqueue(json(200, """{"status":200}"""))
            assertEquals(ConnectionResult.Unconfirmed, check.check(settings, NightscoutDeadline(15_000) { 0 }))
        }
    }

    @Test fun sendsOriginalGlucoseAndNeverFollowsRedirect() = runBlocking {
        MockWebServer().use { server ->
            val entries = NightscoutEntries(NightscoutTransport())
            val settings = NightscoutSettings(server.url("/"), "synthetic", true)
            val jwt = NightscoutJwt("jwt", 99)
            val deadline = NightscoutDeadline(15_000) { 0 }
            server.enqueue(json(201, """{"status":201,"identifier":"synthetic"}"""))
            assertEquals(UploadResult.Confirmed, entries.post(settings, jwt, 24, 123456L, deadline))
            val request = server.takeRequest()
            assertEquals("/api/v3/entries", request.path)
            assertEquals("POST", request.method)
            assertEquals("Bearer jwt", request.getHeader("Authorization"))
            val payload = JsonParser.parseString(request.body.readUtf8()).asJsonObject
            assertEquals(setOf("type", "sgv", "units", "date", "app"), payload.keySet())
            assertEquals(24, payload.get("sgv").asInt)
            assertEquals(123456L, payload.get("date").asLong)
            server.enqueue(json(200, """{"status":200,"isDeduplication":true,"deduplicatedIdentifier":"existing"}"""))
            assertEquals(UploadResult.Deduplicated, entries.post(settings, jwt, 24, 123456L, deadline))
            server.enqueue(json(403, "{}"))
            assertEquals(UploadResult.Rejected, entries.post(settings, jwt, 24, 123456L, deadline))
            server.enqueue(json(307, "{}").setHeader("Location", "/other"))
            assertEquals(UploadResult.Indeterminate, entries.post(settings, jwt, 24, 123456L, deadline))
            server.enqueue(json(503, "{}").setHeader("Retry-After", "0"))
            assertEquals(UploadResult.Indeterminate, entries.post(settings, jwt, 24, 123456L, deadline))
            assertEquals(UploadResult.Indeterminate,
                entries.post(settings, jwt, 24, 123456L, NightscoutDeadline(0) { 0 }))
            assertEquals(5, server.requestCount)
        }
    }

    @Test fun apiSecretModeChecksStatusAndPostsWithHashedSecret() = runBlocking {
        MockWebServer().use { server ->
            val transport = NightscoutTransport()
            val settings = NightscoutSettings(server.url("/prefix/"), "abc", true, NightscoutMode.ApiSecretV1)
            val deadline = NightscoutDeadline(15_000) { 0 }
            val connection = NightscoutConnectionTestClient(transport, NightscoutAuth(transport) { 20 })
            server.enqueue(json(200, """{"version":"0.1.0"}"""))
            assertEquals(ConnectionResult.ReachableWithoutWriteCheck, connection.check(settings, deadline))
            val check = server.takeRequest()
            assertEquals("GET", check.method)
            assertEquals("/prefix/api/v1/status.json", check.path)
            assertNull(check.getHeader("api-secret"))

            val entries = NightscoutEntries(transport)
            server.enqueue(json(200, "[]"))
            assertEquals(UploadResult.Confirmed, entries.post(settings, null, 24, 123456L, deadline))
            val post = server.takeRequest()
            assertEquals("POST", post.method)
            assertEquals("/prefix/api/v1/entries", post.path)
            assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", post.getHeader("api-secret"))
            assertNull(post.getHeader("Authorization"))
            val entry = JsonParser.parseString(post.body.readUtf8()).asJsonArray.single().asJsonObject
            assertEquals(24, entry.get("sgv").asInt)
            assertEquals(123456L, entry.get("date").asLong)
        }
    }
}
