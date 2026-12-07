package com.example.wearg7.nightscout

import okhttp3.Request

internal class NightscoutConnectionTestClient(
    private val transport: NightscoutTransport, private val auth: NightscoutAuth,
) {
    suspend fun check(settings: NightscoutSettings, deadline: NightscoutDeadline): ConnectionResult {
        if (settings.mode == NightscoutMode.ApiSecretV1) {
            val request = Request.Builder().url(settings.base.endpoint("api/v1/status.json")).build()
            val response = transport.execute(request, deadline) ?: return ConnectionResult.Unreachable
            return when (response.code) {
                200 -> if (!response.json?.string("version").isNullOrBlank())
                    ConnectionResult.ReachableWithoutWriteCheck else ConnectionResult.Incompatible
                in 500..599 -> ConnectionResult.Unreachable
                else -> ConnectionResult.Incompatible
            }
        }
        val (jwt, failure) = auth.exchange(settings, deadline)
        jwt ?: return failure
        val status = Request.Builder().url(settings.base.endpoint("api/v3/status"))
        val anonymous = transport.execute(status.build(), deadline) ?: return ConnectionResult.Unreachable
        when (anonymous.code) {
            401, 403 -> Unit
            in 500..599 -> return ConnectionResult.Unreachable
            200 -> return if (anonymous.json?.number("status") == 200L)
                ConnectionResult.Unconfirmed else ConnectionResult.Incompatible
            else -> return ConnectionResult.Incompatible
        }
        val response = transport.execute(status.bearer(jwt.token).build(), deadline)
            ?: return ConnectionResult.Unreachable
        return when (response.code) {
            200 -> permissions(response)
            401 -> ConnectionResult.TokenRejected
            403 -> ConnectionResult.InsufficientPermission
            in 500..599 -> ConnectionResult.Unreachable
            else -> ConnectionResult.Incompatible
        }
    }

    private fun permissions(response: NightscoutResponse): ConnectionResult {
        val body = response.json ?: return ConnectionResult.Incompatible
        if (body.number("status") != 200L) return ConnectionResult.Unconfirmed
        val permissions = body.obj("result")?.obj("apiPermissions") ?: return ConnectionResult.Unconfirmed
        if (!permissions.has("entries")) return ConnectionResult.InsufficientPermission
        val entries = permissions.string("entries") ?: return ConnectionResult.Unconfirmed
        if (entries.any { it !in "crud" }) return ConnectionResult.Unconfirmed
        return if ('c' in entries) ConnectionResult.Confirmed else ConnectionResult.InsufficientPermission
    }
}
