package com.example.wearg7.nightscout

import okhttp3.Request

internal enum class ConnectionResult {
    Checking, Confirmed, InvalidUrl, MissingToken, Unreachable, Incompatible, TokenRejected,
    InsufficientPermission, Unconfirmed, ReachableWithoutWriteCheck,
}

internal class NightscoutJwt(val token: String, val expiresAt: Long)
internal class NightscoutAuth(private val transport: NightscoutTransport, private val epochSeconds: () -> Long) {
    suspend fun exchange(settings: NightscoutSettings, deadline: NightscoutDeadline): Pair<NightscoutJwt?, ConnectionResult> {
        val request = Request.Builder().url(settings.base.endpoint("api/v2/authorization/request", settings.token)).build()
        val response = transport.execute(request, deadline)
            ?: return null to ConnectionResult.Unreachable
        when (response.code) {
            401 -> return null to ConnectionResult.TokenRejected
            in 500..599 -> return null to ConnectionResult.Unreachable
            200 -> Unit
            else -> return null to ConnectionResult.Incompatible
        }
        val body = response.json ?: return null to ConnectionResult.Incompatible
        val token = body.string("token")?.takeIf { it.isNotEmpty() && it.all { c -> c in '!'..'~' } }
        val issued = body.number("iat")
        val expiration = body.number("exp")
        if (token == null || issued == null || expiration == null ||
            expiration <= issued || expiration <= epochSeconds()) return null to ConnectionResult.Unconfirmed
        return NightscoutJwt(token, expiration) to ConnectionResult.Confirmed
    }

    fun usable(jwt: NightscoutJwt?) = jwt?.takeIf { it.expiresAt > epochSeconds() }
}
