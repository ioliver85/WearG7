package com.example.wearg7.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.wearg7.storage.AuthenticationProcessProvider
import kotlinx.coroutines.*

internal class FollowupBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                val sessions = FollowupSessionStore.process(app)
                val prerequisites = FollowupPrerequisites(app)
                if (!sessions.canRestore || prerequisites.issue(allowRadioOff = true) != null) return@launch
                val sensor = withTimeoutOrNull(5_000) {
                    AuthenticationProcessProvider.get(app).confirmedSensor()
                } ?: return@launch
                if (sessions.canRestore && sessions.matchesRestore(sensor) &&
                    prerequisites.issue(allowRadioOff = true) == null) {
                    G7ConnectionService.requestRestore(app, fromBoot = true)
                }
            } catch (_: RuntimeException) {
                // La actividad puede reevaluar el arranque si el sistema lo rechaza.
            } finally {
                pending.finish()
            }
        }
    }
}
