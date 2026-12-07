package com.example.wearg7.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.ParcelUuid
import android.os.SystemClock
import android.util.Log
import androidx.core.content.IntentCompat
import com.example.wearg7.BuildConfig
import com.example.wearg7.bluetooth.G7GattUuids
import com.example.wearg7.bluetooth.RecoveryTarget
import com.example.wearg7.bluetooth.SensorCandidate
import com.example.wearg7.protocol.AdvertisementWake
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred

internal class FollowupAdvertisement(
    private val context: Context,
    private val target: RecoveryTarget,
) {
    @SuppressLint("MissingPermission")
    suspend fun await(windowDue: (Long, Long) -> Long?): AdvertisementWake? {
        val scanner = try {
            scanner(context)
        } catch (_: RuntimeException) {
            null
        }
        if (scanner == null) {
            if (BuildConfig.DEBUG) Log.d(TAG, "advertisement_scan_unavailable=true")
            return null
        }
        stopPreviousScan(context, scanner)
        val token = UUID.randomUUID().toString()
        val pending = PendingIntent.getBroadcast(
            context, 0, deliveryIntent(context).putExtra(TOKEN, token), PendingIntent.FLAG_MUTABLE,
        )
        val result = CompletableDeferred<AdvertisementWake?>()
        val registeredAt = SystemClock.elapsedRealtime()
        val summary = if (BuildConfig.DEBUG) ScanSummary() else null
        val receive: (Intent) -> Unit = { intent ->
            if (intent.getStringExtra(TOKEN) == token) completeResult(intent, result, registeredAt, windowDue, summary)
        }
        receiver = receive
        var scanning = false
        try {
            val filter = ScanFilter.Builder()
                .setServiceUuid(ParcelUuid(G7GattUuids.AdvertisingService))
                .setDeviceAddress(target.endpointKey)
                .build()
            val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_POWER).build()
            val status = scanner.startScan(listOf(filter), settings, pending)
            scanning = status == 0
            if (BuildConfig.DEBUG) Log.d(TAG, "advertisement_scan_status=$status")
            if (!scanning) return null
            return result.await()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: RuntimeException) {
            if (BuildConfig.DEBUG) Log.d(TAG, "advertisement_scan_failed=true")
            return null
        } finally {
            if (receiver === receive) receiver = null
            if (scanning) stopScan(scanner, pending) else pending.cancel()
            if (summary != null) Log.d(TAG, summary.line(registeredAt))
        }
    }

    @SuppressLint("MissingPermission")
    private fun completeResult(
        intent: Intent,
        result: CompletableDeferred<AdvertisementWake?>,
        registeredAt: Long,
        windowDue: (Long, Long) -> Long?,
        summary: ScanSummary?,
    ) {
        if (!result.isActive) return
        summary?.let { it.deliveries++ }
        if (intent.hasExtra(BluetoothLeScanner.EXTRA_ERROR_CODE)) {
            if (BuildConfig.DEBUG) Log.d(TAG, "advertisement_delivery_error=true")
            result.complete(null)
            return
        }
        val delivered = SystemClock.elapsedRealtime()
        try {
            val reports = IntentCompat.getParcelableArrayListExtra(
                intent, BluetoothLeScanner.EXTRA_LIST_SCAN_RESULT, ScanResult::class.java,
            ).orEmpty()
            summary?.let { it.reports += reports.size }
            for (report in reports) {
                if (!report.isConnectable) {
                    summary?.let { it.nonConnectable++ }
                    continue
                }
                val observed = report.timestampNanos / 1_000_000
                if (observed !in registeredAt..delivered || report.device.address != target.endpointKey) {
                    summary?.let { it.otherRejected++ }
                    continue
                }
                val due = windowDue(observed, delivered)
                if (due == null) {
                    summary?.let {
                        if (windowDue(observed, observed) != null) it.late++ else it.otherRejected++
                    }
                    continue
                }
                val wake = AdvertisementWake(SensorCandidate(target.endpointKey, report.device), due)
                summary?.accepted = true
                if (BuildConfig.DEBUG) Log.d(TAG, "advertisement_offset_ms=${delivered - due}")
                result.complete(wake)
                return
            }
        } catch (_: RuntimeException) {
            result.complete(null)
        }
    }

    private class ScanSummary {
        var deliveries = 0
        var reports = 0
        var nonConnectable = 0
        var late = 0
        var otherRejected = 0
        var accepted = false

        fun line(registeredAt: Long): String =
            "advertisement_summary registered_elapsed_ms=$registeredAt deliveries=$deliveries reports=$reports " +
                "late=$late non_connectable=$nonConnectable other_rejected=$otherRejected accepted=$accepted"
    }

    companion object {
        private const val TAG = "WearG7Followup"
        private const val ACTION = "com.example.wearg7.followup.ADVERTISEMENT"
        private const val TOKEN = "scan_token"
        // El servicio y el receptor usan el hilo principal.
        private var receiver: ((Intent) -> Unit)? = null

        private fun deliveryIntent(context: Context) =
            Intent(context, FollowupAdvertisementReceiver::class.java).setAction(ACTION)

        @SuppressLint("MissingPermission")
        private fun scanner(context: Context) =
            context.getSystemService(BluetoothManager::class.java)?.adapter?.bluetoothLeScanner

        @SuppressLint("MissingPermission")
        private fun stopScan(scanner: BluetoothLeScanner?, pending: PendingIntent) {
            try {
                scanner?.stopScan(pending)
            } catch (_: RuntimeException) {
                if (BuildConfig.DEBUG) Log.d(TAG, "advertisement_stop_denied=true")
            } finally {
                pending.cancel()
            }
        }

        private fun stopPreviousScan(context: Context, scanner: BluetoothLeScanner?) {
            val pending = PendingIntent.getBroadcast(
                context, 0, deliveryIntent(context), PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_NO_CREATE,
            )
            if (pending != null) stopScan(scanner, pending)
        }

        fun deliver(context: Context, intent: Intent) {
            if (intent.action != ACTION) return
            val active = receiver
            if (active != null) {
                active(intent)
            } else {
                val scanner = try {
                    scanner(context)
                } catch (_: RuntimeException) {
                    null
                }
                stopPreviousScan(context, scanner)
            }
        }
    }
}

class FollowupAdvertisementReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = FollowupAdvertisement.deliver(context, intent)
}
