package com.example.wearg7
import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.*
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.*
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.wearg7.nightscout.NightscoutProcess
import com.example.wearg7.nightscout.NightscoutSettingsViewModel
import com.example.wearg7.nightscout.UploadStatus
import com.example.wearg7.nightscout.statusFor
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.wearg7.protocol.*
import com.example.wearg7.service.G7ConnectionService
import com.example.wearg7.service.FollowupPrerequisites
import com.example.wearg7.service.MissedReadingNotification
import com.example.wearg7.storage.StorageStatus
import com.example.wearg7.ui.*
import com.example.wearg7.logging.*

class MainActivity:ComponentActivity() {
    private val viewModel:MainViewModel by viewModels {
        MainViewModel.Factory(applicationContext,
            BuildConfig.DEBUG && intent.getBooleanExtra(G7ConnectionService.DEBUG_FAIL_PROMOTION, false))
    }
    private val nightscoutProcess by lazy { NightscoutProcess.get(applicationContext) }
    private val nightscout: NightscoutSettingsViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val process = nightscoutProcess
                return NightscoutSettingsViewModel(process.store, process.connection::check,
                    SystemClock::elapsedRealtime) as T
            }
        }
    }
    private val followupIssue = MutableStateFlow<FollowupPrerequisites.Issue?>(null)
    private val readingAlertsAllowed = MutableStateFlow(false)
    private val alertPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshReadingAlerts()
    }

    private fun refreshReadingAlerts() {
        readingAlertsAllowed.value = MissedReadingNotification.isEnabled(this)
    }

    private fun enableReadingAlerts() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permission = Manifest.permission.POST_NOTIFICATIONS
            val prefs = getPreferences(MODE_PRIVATE)
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED &&
                (!prefs.getBoolean("reading_alert_permission_requested", false) ||
                    shouldShowRequestPermissionRationale(permission))) {
                prefs.edit { putBoolean("reading_alert_permission_requested", true) }
                alertPermission.launch(permission)
                return
            }
        }
        MissedReadingNotification.openSettings(this)
    }

    private fun refreshPrerequisites() {
        viewModel.refresh(checks())
        followupIssue.value = FollowupPrerequisites(applicationContext).issue()
    }

    private var requested=mutableSetOf<String>()
    private var observing=false
    private val bluetoothChanges=object:BroadcastReceiver() {
        override fun onReceive(context:Context,intent:Intent) {
            refreshPrerequisites()
            if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) viewModel.restoreFollowup()
        }
    }
    private val permissionLauncher=registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val current = checks()
        viewModel.permissionResult(current)
        viewModel.restoreFollowup()
    }
    private fun permissions():Array<String> = if(Build.VERSION.SDK_INT>=31) arrayOf(Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    private fun checks():ConnectionPrerequisites {
        val missing=permissions().filter { ContextCompat.checkSelfPermission(this,it)!=PackageManager.PERMISSION_GRANTED }
        val available=packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        val adapter=getSystemService(BluetoothManager::class.java)?.adapter
        val enabled=try { adapter?.isEnabled == true } catch(_:SecurityException) { false }
        val location=Build.VERSION.SDK_INT>=31 || getSystemService(LocationManager::class.java).isLocationEnabled
        val permanent=missing.any { it in requested && !shouldShowRequestPermissionRationale(it) }
        return ConnectionPrerequisites(missing.isEmpty(),permanent,!permanent && missing.any { shouldShowRequestPermissionRationale(it) },available && adapter!=null,enabled,location)
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState); enableEdgeToEdge()
        requested.addAll(savedInstanceState?.getStringArrayList("requestedPermissions") ?: emptyList())
        setContent {
            G7Theme {
                var showNightscout by remember { mutableStateOf(false) }
                val closeNightscout = { nightscout.reset(); showNightscout = false }
                val state by viewModel.state.collectAsStateWithLifecycle()
                val ui by viewModel.uiState.collectAsStateWithLifecycle()
                val periodic by viewModel.periodic.collectAsStateWithLifecycle()
                val storage by viewModel.storageStatus.collectAsStateWithLifecycle()
                val forgetState by viewModel.sensorForgetState.collectAsStateWithLifecycle()
                val searchNotice by viewModel.searchNoticeVisible.collectAsStateWithLifecycle()
                val issue by followupIssue.collectAsStateWithLifecycle()
                val alertsAllowed by readingAlertsAllowed.collectAsStateWithLifecycle()
                val nightscoutSettings by nightscoutProcess.store.settings.collectAsStateWithLifecycle()
                val publication by nightscoutProcess.publisher.publication.collectAsStateWithLifecycle()
                val reading = if (periodic != null) periodic?.latestReading
                    else (state as? G7ConnectionState.Glucose)?.presentation?.latestReading
                val nightscoutStatus = when (publication.statusFor(reading, nightscoutSettings)) {
                    UploadStatus.Sending -> stringResource(R.string.nightscout_sending)
                    UploadStatus.Sent -> stringResource(R.string.nightscout_sent)
                    UploadStatus.Unconfirmed -> stringResource(R.string.nightscout_unconfirmed)
                    UploadStatus.NotSent -> stringResource(R.string.nightscout_not_sent)
                    null -> null
                }
                val action = periodic?.let {
                    when {
                        it.phase == PeriodicPhase.Stopped -> stoppedFollowupAction(it.recovery, storage, issue?.recovery)
                        it.phase == PeriodicPhase.Recovering && it.recovery == Recovery.BluetoothSettings -> it.recovery
                        else -> null
                    }
                }
                val pausedAction = periodic?.takeIf { it.phase == PeriodicPhase.Paused &&
                    it.recovery !in listOf(Recovery.None, Recovery.Retry) }?.recovery
                val generation by viewModel.readingGeneration.collectAsStateWithLifecycle()
                val presentedGeneration = generation
                G7App(state,ui,viewModel::onPinChanged,onConnect={
                    val recovery = if (viewModel.periodic.value?.phase == PeriodicPhase.Stopped) {
                        refreshPrerequisites()
                        when (val current = viewModel.stoppedAction(followupIssue.value?.recovery)) {
                            Recovery.Retry -> if (viewModel.restoreFollowup(retry = true)) null else viewModel.primaryAction(checks())
                            Recovery.EditCode -> { viewModel.edit(); null }
                            else -> current
                        }
                    } else if (viewModel.periodic.value?.phase == PeriodicPhase.Paused) {
                        when (pausedAction) {
                            Recovery.EditCode -> { viewModel.editFollowupPairing(); null }
                            else -> pausedAction
                        }
                    } else if (viewModel.periodic.value?.phase == PeriodicPhase.Recovering &&
                        viewModel.periodic.value?.recovery == Recovery.BluetoothSettings) Recovery.BluetoothSettings
                    else viewModel.primaryAction(checks())
                    handleRecovery(recovery)
                },onCancel=viewModel::cancel,onEdit=viewModel::edit,periodic=periodic,
                    onFirstPresented={reading -> viewModel.firstReadingPresented(presentedGeneration,reading)},
                    stoppedAction=action ?: pausedAction, onNightscout = { showNightscout = true },
                    onPauseFollowup=viewModel::pauseFollowup, onResumeFollowup=viewModel::resumeFollowup,
                    nightscoutStatus = nightscoutStatus,
                    onEnableReadingAlerts = if (alertsAllowed) null else ::enableReadingAlerts,
                    forgetState = forgetState,
                    onForgetSensor = viewModel::forgetSensor,
                    canForgetSensor = periodic?.phase?.let {
                        it != PeriodicPhase.Pausing && it != PeriodicPhase.Resuming
                    } ?: (!ui.isBusy && (
                        storage in listOf(StorageStatus.HistoricalConfirmed, StorageStatus.PreviousRecovered,
                            StorageStatus.Pending, StorageStatus.Unresolved) ||
                            (state as? G7ConnectionState.Glucose)?.presentation?.latestReading != null
                    )),
                    onOpenBluetooth = { openSettings(Settings.ACTION_BLUETOOTH_SETTINGS) })
                if (searchNotice) {
                    BluetoothSearchNotice(
                        onSearch = { handleRecovery(viewModel.confirmSearch(checks())) },
                        onDismiss = viewModel::dismissSearchNotice,
                    )
                }
                if (showNightscout) {
                    val form by nightscout.form.collectAsStateWithLifecycle()
                    Dialog(onDismissRequest = closeNightscout,
                        properties = DialogProperties(usePlatformDefaultWidth = false)) {
                        androidx.compose.foundation.layout.Box {
                            NightscoutSettingsScreen(form, nightscout, closeNightscout)
                        }
                    }
                }
            }
        }
    }
    private fun handleRecovery(recovery: Recovery?) {
        when (recovery) {
            Recovery.FollowupAlarmSettings -> openSettings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, true)
            Recovery.ApplicationSettings -> openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, true)
            Recovery.BluetoothSettings -> openSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
            Recovery.LocationSettings -> openSettings(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            Recovery.RequestPermissions -> {
                requested.addAll(permissions())
                permissionLauncher.launch(permissions())
            }
            else -> Unit
        }
    }

    private fun openSettings(action:String,app:Boolean=false) {
        try { startActivity(Intent(action).apply { if(app) data=Uri.parse("package:$packageName") }) }
        catch(_:ActivityNotFoundException) { android.widget.Toast.makeText(this,"No se pueden abrir esos ajustes. Vuelve y revisa los ajustes del reloj.",android.widget.Toast.LENGTH_LONG).show() }
    }
    override fun onStart() {
        super.onStart()
        G7Logger.root.emit(Event.ACTIVITY_START,Phase.LIFECYCLE)
        viewModel.onHostStarted()
        if (!observing) {
            ContextCompat.registerReceiver(this,bluetoothChanges,IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED),ContextCompat.RECEIVER_EXPORTED)
            observing=true
        }
    }
    override fun onResume() {
        super.onResume()
        G7Logger.root.emit(Event.ACTIVITY_RESUME,Phase.LIFECYCLE)
        refreshReadingAlerts()
        refreshPrerequisites()
        viewModel.restoreFollowup()
    }
    override fun onPause() {
        G7Logger.root.emit(Event.ACTIVITY_PAUSE,Phase.LIFECYCLE)
        super.onPause()
    }
    override fun onStop() {
        G7Logger.root.emit(Event.ACTIVITY_STOP,Phase.LIFECYCLE)
        if(isFinishing) viewModel.onHostFinished() else viewModel.onHostStopped()
        super.onStop()
    }
    override fun onDestroy() {
        if(observing) { unregisterReceiver(bluetoothChanges); observing=false }
        super.onDestroy()
    }
    override fun onSaveInstanceState(outState:Bundle) {
        outState.putStringArrayList("requestedPermissions",ArrayList(requested))
        super.onSaveInstanceState(outState)
    }
}
