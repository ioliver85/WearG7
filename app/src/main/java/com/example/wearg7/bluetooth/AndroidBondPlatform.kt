package com.example.wearg7.bluetooth

import android.bluetooth.BluetoothDevice
import android.content.*
import android.os.Build
import androidx.core.content.ContextCompat

/** El receptor solo acepta el objetivo vinculado a esta instancia; nunca registra su identidad. */
internal class AndroidBondPlatform(context: Context, private val target: BluetoothDevice) : BondPlatform {
    private val context = context.applicationContext
    override fun observe(changed: (BondState) -> Unit, failed: (Exception) -> Unit): AutoCloseable {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != BluetoothDevice.ACTION_BOND_STATE_CHANGED) return
                @Suppress("DEPRECATION")
                val device = if (Build.VERSION.SDK_INT >= 33)
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                else intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
                if (device != target) return
                try { changed(read()) } catch (error: Exception) { failed(error) }
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED), ContextCompat.RECEIVER_EXPORTED)
        return AutoCloseable { context.unregisterReceiver(receiver) }
    }
    override fun read(): BondState = when (target.bondState) {
        BluetoothDevice.BOND_NONE -> BondState.None
        BluetoothDevice.BOND_BONDING -> BondState.Bonding
        BluetoothDevice.BOND_BONDED -> BondState.Bonded
        else -> error("Estado de vínculo desconocido")
    }
    override fun request(): Boolean =
        if (Build.VERSION.SDK_INT >= 37) target.createBond(BluetoothDevice.TRANSPORT_LE) else target.createBond()
    override fun cancelOwnRequest() {
        if (Build.VERSION.SDK_INT >= 37 && target.bondState == BluetoothDevice.BOND_BONDING &&
            !target.cancelBondProcess() && target.bondState == BluetoothDevice.BOND_BONDING
        ) throw IllegalStateException("Android no canceló la vinculación pendiente")
    }
}
