package com.example.wearg7.bluetooth

import com.example.wearg7.logging.*
import android.annotation.SuppressLint
import android.bluetooth.*
import android.content.Context
import android.os.SystemClock
import com.example.wearg7.protocol.*
import kotlinx.coroutines.*
import java.util.UUID

class G7GattClient(private val context: Context, private val timeouts: ConnectionTimeouts = ConnectionTimeouts()) : GattConnector {
    override suspend fun connect(candidate: SensorCandidate, progress: (ConnectionStage) -> Unit): SessionConnection = connect(candidate, TraceContext.None, progress)
    @SuppressLint("MissingPermission")
    override suspend fun connect(candidate: SensorCandidate, trace: TraceContext, progress: (ConnectionStage) -> Unit): SessionConnection {
        val device = candidate.handle as BluetoothDevice
        if(device.address != candidate.key) throw ConnectionFailure(ConnectionStage.Connecting, FailureCategory.Ambiguous)
        return open(device, candidate.key, trace, progress)
    }

    @SuppressLint("MissingPermission")
    override suspend fun connectBonded(
        target: RecoveryTarget, deadlineElapsedMs: Long, autoConnect: Boolean, trace: TraceContext,
        progress: (ConnectionStage) -> Unit,
    ): SessionConnection? {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter ?: return null
        val device = adapter.bondedDevices.firstOrNull { it.address == target.endpointKey } ?: return null
        val modeTimeout = if (autoConnect) 30_000L else timeouts.connectMs
        val connectMs = minOf(modeTimeout, deadlineElapsedMs - SystemClock.elapsedRealtime())
        if (connectMs <= 0) throw ConnectionFailure(ConnectionStage.Connecting, FailureCategory.Timeout)
        val event = if (autoConnect) Event.AUTO_CONNECT else Event.DIRECT_BONDED_CONNECT
        trace.emit(event, Phase.CONNECTING, Outcome.STARTED, waitMs = connectMs)
        return open(device, target.endpointKey, trace, progress,
            autoConnect = autoConnect, requiresBond = true, connectMs = connectMs)
    }

    @SuppressLint("MissingPermission")
    private suspend fun open(
        device: BluetoothDevice, endpoint: String, trace: TraceContext, progress: (ConnectionStage) -> Unit,
        autoConnect: Boolean = false, requiresBond: Boolean = false, connectMs: Long = timeouts.connectMs,
    ): SessionConnection {
        currentCoroutineContext().ensureActive()
        val name = device.name
        val bond = ObservedBondController(AndroidBondPlatform(context.applicationContext, device), trace)
        val platform = AndroidGattPlatform(context, device, trace, autoConnect, requiresBond)
        val session = GattSession(platform, timeouts.copy(connectMs = connectMs), endpoint, name, bond, trace)
        try {
            session.open(progress)
            currentCoroutineContext().ensureActive()
            return session
        } catch (e: Exception) {
            withContext(NonCancellable) { session.closeAndAwait() }
            throw e
        }
    }
}

/** Android object ownership is separate from callback completion. */
@SuppressLint("MissingPermission")
private class AndroidGattPlatform(
    private val context: Context, private val device: BluetoothDevice, private val trace: TraceContext,
    private val autoConnect: Boolean,
    private val requiresBond: Boolean,
) : GattPlatform {
    @Volatile override var events: GattEvents? = null
    private val owner = GattHandleOwner<BluetoothGatt> { value ->
        try { value.disconnect() } catch(_: Exception) { trace.emit(Event.RESOURCE_CLOSE,Phase.CLEANUP,Outcome.FAILED,Reason.PLATFORM) }
        finally { try { value.close() } catch(_: Exception) { trace.emit(Event.RESOURCE_CLOSE,Phase.CLEANUP,Outcome.FAILED,Reason.PLATFORM) } }
    }
    private fun bind(value: BluetoothGatt): Boolean = owner.bind(value)
    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            trace.emit(Event.PLATFORM_RESULT,Phase.CONNECTING, status=status)
            if(!bind(g)) return
            if(status != BluetoothGatt.GATT_SUCCESS || newState == BluetoothProfile.STATE_DISCONNECTED) events?.failed()
            else if(newState == BluetoothProfile.STATE_CONNECTED) events?.connected()
        }
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            trace.emit(Event.PLATFORM_RESULT,Phase.SERVICES,status=status)
            if(!bind(g)) return
            try {
            val snapshot=g.services.map { DiscoveredService(it.uuid,it.characteristics.map { c -> c.uuid }.toSet()) }
            val valid=status == BluetoothGatt.GATT_SUCCESS && G7GattUuids.validateDexcomServices(snapshot) is DexcomServiceValidation.Valid
            val capable=listOf(G7GattUuids.Authentication,G7GattUuids.CryptoData).all { uuid ->
                val c=g.getService(G7GattUuids.MainService)?.getCharacteristic(uuid)
                c != null && G7ChannelPolicy.supported(uuid, c.properties, c.getDescriptor(GattSession.Cccd) != null)
            }
            events?.discovered(valid && capable)
            } catch(_: SecurityException) {
                events?.failed(ConnectionFailure(ConnectionStage.Services, FailureCategory.Permissions, Recovery.ApplicationSettings))
            } catch(_: Exception) {
                events?.failed(ConnectionFailure(ConnectionStage.Services, FailureCategory.Platform))
            }
        }
        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
            if(status != BluetoothGatt.GATT_SUCCESS) trace.emit(Event.PLATFORM_RESULT,Phase.AUTHENTICATION,Outcome.FAILED,Reason.PLATFORM,status=status)
            if(bind(g)) events?.completed("write",c.uuid,null,status == BluetoothGatt.GATT_SUCCESS)
        }
        override fun onDescriptorWrite(g: BluetoothGatt,d: BluetoothGattDescriptor,status: Int) {
            if(status != BluetoothGatt.GATT_SUCCESS) trace.emit(Event.PLATFORM_RESULT,Phase.AUTHENTICATION,Outcome.FAILED,Reason.PLATFORM,status=status)
            if(bind(g)) events?.completed("descriptor",d.characteristic.uuid,d.uuid,status == BluetoothGatt.GATT_SUCCESS)
        }
        override fun onCharacteristicChanged(g: BluetoothGatt,c: BluetoothGattCharacteristic,value: ByteArray) {
            if(bind(g)) events?.notification(c.uuid,value)
        }
        @Deprecated("Legacy callback")
        override fun onCharacteristicChanged(g: BluetoothGatt,c: BluetoothGattCharacteristic) {
            onCharacteristicChanged(g,c,c.value ?: byteArrayOf())
        }
    }
    override fun connect(): Boolean {
        if (requiresBond && device.bondState != BluetoothDevice.BOND_BONDED) {
            throw ConnectionFailure(ConnectionStage.Connecting, FailureCategory.Disconnected)
        }
        val value = device.connectGatt(context, autoConnect, callback, BluetoothDevice.TRANSPORT_LE) ?: return false
        return bind(value)
    }
    override fun discover(): Boolean = owner.get()?.discoverServices() == true
    private fun characteristic(uuid: UUID): BluetoothGattCharacteristic? = owner.get()?.getService(G7GattUuids.MainService)?.getCharacteristic(uuid)
    override fun subscribe(characteristic: UUID): Boolean {
        val g=owner.get() ?: return false
        val c=characteristic(characteristic) ?: return false
        val d=c.getDescriptor(GattSession.Cccd) ?: return false
        if(!g.setCharacteristicNotification(c,true)) return false
        if (!G7ChannelPolicy.supported(characteristic, c.properties, true)) return false
        d.value=if(characteristic == G7GattUuids.Authentication) BluetoothGattDescriptor.ENABLE_INDICATION_VALUE else BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        return g.writeDescriptor(d)
    }
    override fun write(characteristic: UUID, value: ByteArray): Boolean {
        val g = owner.get() ?: return false
        val c = characteristic(characteristic) ?: return false
        return submitWrite(g, c, characteristic, value)
    }

    override fun writeFirstCertificateRequest(value: ByteArray): Boolean {
        val g = owner.get() ?: throw ConnectionFailure(ConnectionStage.Certificates, FailureCategory.Disconnected)
        val uuid = G7GattUuids.Authentication
        val c = g.getService(G7GattUuids.MainService)?.getCharacteristic(uuid)
            ?: throw ConnectionFailure(ConnectionStage.Certificates, FailureCategory.Incompatible)
        return submitWrite(g, c, uuid, value)
    }

    private fun submitWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, characteristic: UUID, value: ByteArray): Boolean {
        c.writeType=when(G7ChannelPolicy.writePolicy(characteristic)) {
            GattWritePolicy.WithResponse -> BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            GattWritePolicy.WithoutResponse -> BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        }
        c.value=value
        return g.writeCharacteristic(c)
    }
    override fun disconnect() { /* release() performs disconnect and close together. */ }
    override fun close() {
        owner.close()
    }
}
