package com.example.wearg7.nightscout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class NightscoutForm(
    val url: String = "",
    val token: String = "",
    val enabled: Boolean = false,
    val result: ConnectionResult? = null,
    val notice: String? = null,
    val saving: Boolean = false,
    val mode: NightscoutMode = NightscoutMode.TokenV3,
)

internal class NightscoutSettingsViewModel(
    private val store: NightscoutSettingsStore,
    private val check: suspend (NightscoutSettings, NightscoutDeadline) -> ConnectionResult,
    private val now: () -> Long,
) : ViewModel() {
    private fun storedForm() = store.settings.value?.let {
        NightscoutForm(it.base.toString(), it.token, it.enabled, mode = it.mode)
    } ?: NightscoutForm()

    private val mutable = MutableStateFlow(storedForm())
    val form = mutable.asStateFlow()
    private var proof: Job? = null

    fun edit(url: String, token: String) {
        if (form.value.saving) return
        proof?.cancel()
        mutable.value = NightscoutForm(url, token, form.value.enabled, mode = form.value.mode)
    }

    fun switchMode() {
        val draft = form.value
        if (draft.saving) return
        proof?.cancel()
        val mode = if (draft.mode == NightscoutMode.TokenV3) NightscoutMode.ApiSecretV1 else NightscoutMode.TokenV3
        mutable.value = NightscoutForm(draft.url, enabled = draft.enabled, mode = mode)
    }

    fun save(enabled: Boolean = form.value.enabled) {
        if (form.value.saving) return
        val draft = form.value
        val value = NightscoutSettings.parse(draft.url, draft.token, enabled, draft.mode)
        if (value == null) {
            edit(draft.url, draft.token)
            mutable.value = NightscoutForm(draft.url, draft.token, draft.enabled, validation(draft), mode = draft.mode)
            return
        }
        persist(value)
    }

    fun deactivate() {
        if (form.value.saving) return
        val saved = store.settings.value ?: return
        persist(NightscoutSettings(saved.base, saved.token, false, saved.mode))
    }

    fun clear() {
        if (!form.value.saving) persist(null)
    }

    private fun persist(value: NightscoutSettings?) {
        proof?.cancel()
        val draft = form.value
        mutable.value = NightscoutForm(draft.url, draft.token, draft.enabled, saving = true, mode = draft.mode)
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { store.update(value) }
            mutable.value = if (saved) storedForm() else NightscoutForm(draft.url, draft.token, draft.enabled,
                notice = "No se pudieron guardar los ajustes. Vuelve a intentarlo.", mode = draft.mode)
        }
    }

    fun reset() {
        proof?.cancel()
        if (!form.value.saving) mutable.value = storedForm()
    }

    fun test() {
        val draft = form.value
        if (draft.saving || proof?.isActive == true) return
        val value = NightscoutSettings.parse(draft.url, draft.token, false, draft.mode)
        if (value == null) {
            mutable.value = NightscoutForm(draft.url, draft.token, draft.enabled, validation(draft), mode = draft.mode)
            return
        }
        val checking = NightscoutForm(draft.url, draft.token, draft.enabled, ConnectionResult.Checking, mode = draft.mode)
        mutable.value = checking
        val deadline = NightscoutDeadline(now() + NIGHTSCOUT_TIMEOUT_MS, now)
        proof = viewModelScope.launch {
            val result = withTimeoutOrNull(deadline.remaining()) { check(value, deadline) }
                ?: ConnectionResult.Unreachable
            if (mutable.value === checking)
                mutable.value = NightscoutForm(draft.url, draft.token, draft.enabled, result, mode = draft.mode)
        }
    }

    private fun validation(draft: NightscoutForm) =
        if (NightscoutSettings.url(draft.url) == null) ConnectionResult.InvalidUrl else ConnectionResult.MissingToken
}
