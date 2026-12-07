package com.example.wearg7.support

import java.security.SecureRandom
import java.util.ArrayDeque
import kotlinx.coroutines.CompletableDeferred
import com.example.wearg7.bluetooth.BondController
import com.example.wearg7.bluetooth.BondState
import com.example.wearg7.storage.CredentialWriter
import com.example.wearg7.storage.G7Credentials
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.CancellationException

class AuthenticationTestClock(var milliseconds: Long = 0) {
    fun now(): Long = milliseconds
}

/** Solo datos sintéticos. Cada petición consume una muestra completa. */
class ScriptedSecureRandom(vararg samples: ByteArray) : SecureRandom() {
    private val pending = ArrayDeque(samples.toList())
    var requests = 0; private set
    override fun nextBytes(bytes: ByteArray) {
        check(pending.isNotEmpty()) { "Faltan muestras sintéticas" }
        val sample = pending.removeFirst()
        require(sample.size == bytes.size)
        sample.copyInto(bytes)
        requests++
    }
}

class AuthenticationEventProbe {
    val entered = CompletableDeferred<Unit>()
    val release = CompletableDeferred<Unit>()
    suspend fun hold() { entered.complete(Unit); release.await() }
}

class FakeBondController(initial: BondState = BondState.None) : BondController {
    override val state = MutableStateFlow(initial)
    private val closed = MutableStateFlow(false)
    private var registered = false
    var registrations = 0; private set
    var unregisters = 0; private set
    var callbacks = 0; private set
    var lateCallbacks = 0; private set
    var requests = 0; private set
    var closes = 0; private set
    override suspend fun ensureBonded() {
        check(!closed.value)
        if (!registered) { registered = true; registrations++ }
        if (state.value == BondState.None) { requests++; state.value = BondState.Bonding }
        combine(state, closed) { value, isClosed ->
            if (isClosed) throw CancellationException("Controlador de prueba cerrado")
            value
        }.first { it == BondState.Bonded }
    }
    fun emitBond(value: BondState) {
        callbacks++
        if (closed.value) { lateCallbacks++; return }
        state.value = value
    }
    override fun close() {
        if (closed.value) return
        closed.value = true
        closes++
        if (registered) { registered = false; unregisters++ }
    }
}

class CountingCredentialWriter : CredentialWriter {
    var saves = 0; private set
    override suspend fun publish(publication: com.example.wearg7.storage.ConfirmedPublication) { saves++; completePublication(publication) }
}
