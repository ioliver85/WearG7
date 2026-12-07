package com.example.wearg7.storage

import android.content.SharedPreferences
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class FollowupIntentPreferenceTest {
    private val reference = "wearg7_prepared_00000000-0000-0000-0000-000000000001"

    @Test fun oldPauseSurvivesAbsenceOrCorruptionAndNeedsNoReference() {
        for (stored in listOf(null, 1, "2:Active:$reference", "1:Active:")) {
            val decoded = FollowupPausePreference.decode(stored, legacyPaused = true)
            assertEquals(FollowupMode.Paused, decoded.mode)
            assertNull(decoded.reference)
            assertEquals(FollowupMode.Inactive, FollowupPausePreference.decode(stored, false).mode)
        }
    }

    @Test fun migrationReplacesTheLegacyFlagInOneCommitAndRestoresItOnFailure() = runBlocking {
        var stored: Map<String, Any> = mapOf("paused" to true)
        var fail = true
        val commits = mutableListOf<Map<String, Any>>()
        val preferences = proxy<SharedPreferences> { method, _ ->
            when (method) {
                "getAll" -> stored
                "edit" -> {
                    val edited = stored.toMutableMap()
                    proxy<SharedPreferences.Editor> { operation, args ->
                        when (operation) {
                            "putString", "putBoolean" -> { edited[args[0] as String] = args[1]!!; null }
                            "remove" -> { edited.remove(args[0]); null }
                            "commit" -> {
                                stored = edited.toMap()
                                commits += stored
                                (!fail).also { fail = false }
                            }
                            else -> error(operation)
                        }
                    }
                }
                else -> error(method)
            }
        }
        val preference = FollowupPausePreference(preferences)
        val target = FollowupIntent(FollowupMode.Active, reference)
        assertFalse(preference.save(target))
        assertEquals(mapOf("paused" to true), stored)
        assertEquals(FollowupMode.Paused, preference.read().mode)
        assertTrue(preference.save(target))
        assertEquals(setOf("intent"), stored.keys)
        assertEquals(target.mode, preference.read().mode)
        assertEquals(reference, preference.read().reference)
        assertEquals(3, commits.size)
        assertEquals(setOf("intent"), commits.first().keys)
    }

    private inline fun <reified T> proxy(crossinline invoke: (String, Array<out Any?>) -> Any?): T {
        val type = T::class.java
        return type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { self, method, arguments ->
            val result = invoke(method.name, arguments ?: emptyArray())
            if (method.returnType == type) self else result
        })!!
    }

    @Test fun activeRoundTripRequiresExactOpaqueReference() {
        val encoded = FollowupPausePreference.encode(FollowupIntent(FollowupMode.Active, reference))
        val decoded = FollowupPausePreference.decode(encoded, false)
        assertEquals(FollowupMode.Active, decoded.mode)
        assertTrue(decoded.matches(ConfirmedSensor("synthetic", reference)))
        assertFalse(decoded.matches(ConfirmedSensor("synthetic", "replacement")))
        assertEquals(FollowupMode.Inactive, FollowupPausePreference.decode("1:Active:address", false).mode)
    }
}
