package com.example.wearg7.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.*
import android.content.Context
import android.os.ParcelUuid
import com.example.wearg7.logging.*
import com.example.wearg7.protocol.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*

class G7Scanner(context: Context, private val timeouts: ConnectionTimeouts = ConnectionTimeouts()) : DiagnosticCandidateScanner {
    private val adapter=context.getSystemService(BluetoothManager::class.java)?.adapter
    @SuppressLint("MissingPermission")
    private fun scanResults(
        trace: TraceContext = G7Logger.root, connectableOnly: Boolean = false,
    ): Flow<SensorCandidate> = callbackFlow {
        val scanner=adapter?.bluetoothLeScanner ?: throw ConnectionFailure(ConnectionStage.Scanning,FailureCategory.BluetoothOff,Recovery.BluetoothSettings)
        val scan=ScanDiagnostics(trace)
        var heartbeat: Job? = null
        val callback=object: ScanCallback() {
            private fun accept(result: ScanResult) {
                if (connectableOnly && !result.isConnectable) return
                if(result.scanRecord?.serviceUuids?.contains(ParcelUuid(G7GattUuids.AdvertisingService)) != true) return
                try { val candidate=SensorCandidate(result.device.address,result.device); scan.candidate(candidate.key); trySend(candidate) }
                catch(_: SecurityException) { close(ConnectionFailure(ConnectionStage.Scanning,FailureCategory.Permissions,Recovery.ApplicationSettings)) }
            }
            override fun onScanResult(type:Int,result:ScanResult) = accept(result)
            override fun onBatchScanResults(results:MutableList<ScanResult>) { results.forEach(::accept) }
            override fun onScanFailed(errorCode:Int) {
                trace.emit(Event.SCAN_RESULT, Phase.SEARCH, Outcome.FAILED, Reason.PLATFORM, status=errorCode)
                close(ConnectionFailure(ConnectionStage.Scanning,FailureCategory.Platform))
            }
        }
        try {
            scan.start()
            scanner.startScan(listOf(ScanFilter.Builder().setServiceUuid(ParcelUuid(G7GattUuids.AdvertisingService)).build()),ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),callback)
            heartbeat = if(scan.enabled) launch { scan.heartbeat() } else null
            awaitClose { }
        } finally {
            heartbeat?.cancel()
            try { scanner.stopScan(callback) }
            catch(_: Exception) { trace.emit(Event.RESOURCE_CLOSE, Phase.CLEANUP, Outcome.FAILED, Reason.PLATFORM) }
            scan.close()
        }
    }
    override suspend fun findInitialSensor(budget: ManualSearchBudget, trace: TraceContext): ScanOutcome =
        selectInitialCandidate(scanResults(trace, connectableOnly = true), budget)
    override suspend fun findEnrollmentRetry(previous: RecoveryTarget, trace: TraceContext): ScanOutcome =
        selectEnrollmentCandidate(scanResults(trace, connectableOnly = true), previous, android.os.SystemClock::elapsedRealtime)
    override suspend fun findSensor(trace: TraceContext): ScanOutcome = selectCandidates(scanResults(trace), timeouts.scanMs)
    override suspend fun findSensor(target: RecoveryTarget, trace: TraceContext): ScanOutcome = selectTargetCandidates(scanResults(trace), target, timeouts.scanMs)
    override suspend fun awaitSensor(target: RecoveryTarget, trace: TraceContext): ScanOutcome =
        awaitTargetCandidate(scanResults(trace), target)
    override suspend fun findSensor(): ScanOutcome = selectCandidates(scanResults(), timeouts.scanMs)
    override suspend fun findInitialSensor(budget: ManualSearchBudget): ScanOutcome =
        findInitialSensor(budget, G7Logger.root)
    override suspend fun findSensor(target: RecoveryTarget): ScanOutcome = selectTargetCandidates(scanResults(), target, timeouts.scanMs)
}
