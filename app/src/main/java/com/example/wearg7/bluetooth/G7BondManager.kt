package com.example.wearg7.bluetooth

import com.example.wearg7.logging.*
import android.bluetooth.BluetoothDevice
import com.example.wearg7.protocol.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class G7BondManager {
    fun bondState(device: BluetoothDevice): Int = device.bondState
}

/** Un controlador por sesión/objetivo; el cierre invalida callbacks ya despachados. */
internal class ObservedBondController(private val platform: BondPlatform, private val trace: TraceContext = TraceContext.None) : BondController {
    private val gate = Any()
    private val mutable = MutableStateFlow(BondState.None)
    private val closedFlow = MutableStateFlow(false)
    private val failure = MutableStateFlow<Exception?>(null)
    private val requests = Mutex()
    private var requested = false
    private var registration: AutoCloseable? = null
    override val state = mutable.asStateFlow()

    init {
        try {
            registration = platform.observe(
                changed = { value -> synchronized(gate) {
                    if (!closedFlow.value) {
                        if (requested && mutable.value == BondState.Bonding && value == BondState.None)
                            failure.value = ConnectionFailure(ConnectionStage.Bonding, FailureCategory.BondFailed)
                        mutable.value = value
                    }
                } },
                failed = { error -> synchronized(gate) { if (!closedFlow.value) failure.value = mapped(error) } },
            )
            synchronized(gate) { mutable.value = platform.read() }
        } catch (error: Exception) {
            close()
            throw mapped(error)
        }
    }

    override suspend fun ensureBonded() {
        trace.emit(Event.BOND_STATE,Phase.BONDING,Outcome.STARTED)
        try {
            requests.withLock {
                while (true) {
                    val inheritedRequest = synchronized(gate) {
                        checkOpen()
                        mutable.value = platform.read()
                        if (!requested && mutable.value == BondState.None) {
                            requested = true
                            if (!platform.request()) {
                                requested = false
                                throw ConnectionFailure(ConnectionStage.Bonding, FailureCategory.BondFailed)
                            }
                            mutable.value = platform.read()
                        }
                        !requested && mutable.value == BondState.Bonding
                    }
                    if (!inheritedRequest) break
                    waitForState { it != BondState.Bonding }
                }
                waitForState { it == BondState.Bonded }
            }
            trace.emit(Event.BOND_STATE,Phase.BONDING,Outcome.COMPLETED)
        } catch(error: Exception) {
            val e = mapped(error)
            trace.emit(Event.BOND_STATE,Phase.BONDING,if(e is CancellationException) Outcome.CANCELLED else Outcome.FAILED,(e as? ConnectionFailure)?.diagnosticReason())
            throw e
        }
    }

    private fun checkOpen() {
        if (closedFlow.value) throw CancellationException("Controlador cerrado")
        failure.value?.let { throw it }
    }

    private suspend fun waitForState(predicate: (BondState) -> Boolean) {
        combine(mutable, closedFlow, failure) { _, _, _ ->
            synchronized(gate) {
                checkOpen()
                mutable.value
            }
        }.first(predicate)
    }

    override fun close() {
        val observer = synchronized(gate) {
            if (closedFlow.value) return
            closedFlow.value = true
            registration.also { registration = null }
        }
        trace.emit(Event.RESOURCE_CLOSE,Phase.BONDING,Outcome.STARTED)
        try { if (requested && platform.read() == BondState.Bonding) platform.cancelOwnRequest() }
        catch (_: Exception) { trace.emit(Event.RESOURCE_CLOSE,Phase.BONDING,Outcome.FAILED,Reason.PLATFORM) }
        catch (_: LinkageError) { trace.emit(Event.RESOURCE_CLOSE,Phase.BONDING,Outcome.FAILED,Reason.PLATFORM) }
        finally {
            try { observer?.close(); trace.emit(Event.RESOURCE_CLOSE,Phase.BONDING,Outcome.COMPLETED) }
            catch(e: Exception) { trace.emit(Event.RESOURCE_CLOSE,Phase.BONDING,Outcome.FAILED,Reason.PLATFORM); throw e }
        }
    }

    private fun mapped(error: Exception): Exception = when (error) {
        is ConnectionFailure, is CancellationException -> error
        is SecurityException -> ConnectionFailure(ConnectionStage.Bonding, FailureCategory.Permissions, Recovery.RequestPermissions)
        else -> ConnectionFailure(ConnectionStage.Bonding, FailureCategory.BondFailed)
    }
}
