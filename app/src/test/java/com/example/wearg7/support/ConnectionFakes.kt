package com.example.wearg7.support
import com.example.wearg7.bluetooth.*
import java.util.UUID
class FakeGattPlatform : GattPlatform {
    override var events: GattEvents? = null
    var connections = 0; var discoveries = 0; var closes = 0; var disconnects = 0
    var subscriptions = 0; private set
    var writes = 0; private set
    var callbacks = 0; private set
    var lateCallbacks = 0; private set
    val writtenValues = mutableListOf<ByteArray>()
    /** Captura el receptor actual para poder entregar un callback antiguo tras cerrar. */
    fun captureCallback(action: (GattEvents) -> Unit): () -> Unit {
        val target = checkNotNull(events)
        return {
            callbacks++
            if (closes > 0) lateCallbacks++
            action(target)
        }
    }
    var rejectWrites = 0
    var automatic = true; var accepted = true; var throwDisconnect = false
    override fun connect(): Boolean { connections++; if(automatic) captureCallback { it.connected() }(); return accepted }
    override fun discover(): Boolean { discoveries++; if(automatic) captureCallback { it.discovered(true) }(); return accepted }
    override fun subscribe(characteristic: UUID): Boolean { subscriptions++; if(automatic) captureCallback { it.completed("descriptor", characteristic, GattSession.Cccd, true) }(); return accepted }
    override fun write(characteristic: UUID, value: ByteArray): Boolean { writes++; writtenValues += value.copyOf(); if (rejectWrites > 0) { rejectWrites--; return false }; if(automatic) captureCallback { it.completed("write", characteristic, null, true) }(); return accepted }
    override fun disconnect() { disconnects++; if(throwDisconnect) throw SecurityException() }
    override fun close() { closes++ }
}
