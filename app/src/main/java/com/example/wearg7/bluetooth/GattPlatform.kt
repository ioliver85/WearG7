package com.example.wearg7.bluetooth

import java.util.UUID
import com.example.wearg7.protocol.ConnectionFailure
interface GattEvents {
    fun connected()
    fun discovered(valid: Boolean)
    fun completed(kind: String, characteristic: UUID?, descriptor: UUID?, success: Boolean)
    fun notification(characteristic: UUID, value: ByteArray)
    fun failed(failure: ConnectionFailure? = null)
}
interface GattPlatform {
    var events: GattEvents?
    fun connect(): Boolean
    fun discover(): Boolean
    fun subscribe(characteristic: UUID): Boolean
    fun write(characteristic: UUID, value: ByteArray): Boolean
    /** false indica rechazo síncrono de la escritura por Android. */
    fun writeFirstCertificateRequest(value: ByteArray): Boolean = write(G7GattUuids.Authentication, value)
    fun disconnect()
    fun close()
}

/** Ownership survives callbacks that arrive before connect() returns or after cancellation. */
internal class GattHandleOwner<T : Any>(private val release: (T) -> Unit) {
    private val gate = Any()
    private var closed = false
    private var current: T? = null
    private val released = mutableSetOf<T>()
    fun bind(value: T): Boolean {
        val accepted = synchronized(gate) {
            if(closed) false else if(current == null || current === value) { current=value; true } else false
        }
        if(!accepted) releaseOnce(value)
        return accepted
    }
    fun get(): T? = synchronized(gate) { if(closed) null else current }
    fun close() {
        val value = synchronized(gate) { closed=true; val old=current; current=null; old }
        if(value != null) releaseOnce(value)
    }
    private fun releaseOnce(value:T) {
        if(synchronized(gate) { released.add(value) }) release(value)
    }
}

