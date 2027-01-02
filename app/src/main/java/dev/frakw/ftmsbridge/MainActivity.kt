package dev.frakw.ftmsbridge

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.frakw.ftmsbridge.accessibility.LocalReducedMotion
import dev.frakw.ftmsbridge.accessibility.rememberReducedMotion
import dev.frakw.ftmsbridge.ftms.BLUETOOTH_PERMISSIONS
import dev.frakw.ftmsbridge.ftms.hasBluetoothPermissions
import dev.frakw.ftmsbridge.game.CourierSummaryScreen
import dev.frakw.ftmsbridge.game.CourierViewModel
import dev.frakw.ftmsbridge.game.NightCourierScreen
import dev.frakw.ftmsbridge.game.Rider
import dev.frakw.ftmsbridge.game.RiderSetting
import dev.frakw.ftmsbridge.heartrate.HeartRateActions
import dev.frakw.ftmsbridge.history.HistoryRoute
import dev.frakw.ftmsbridge.history.HistoryViewModel
import dev.frakw.ftmsbridge.history.WorkoutDetailRoute
import dev.frakw.ftmsbridge.model.BridgeState
import dev.frakw.ftmsbridge.model.ConnectionState
import dev.frakw.ftmsbridge.progress.ProgressScreen
import dev.frakw.ftmsbridge.recording.RecordingService
import dev.frakw.ftmsbridge.retention.RetentionScreen
import dev.frakw.ftmsbridge.retention.RetentionViewModel
import dev.frakw.ftmsbridge.retention.TrainingRetentionManager
import dev.frakw.ftmsbridge.speech.SpokenUpdateSetting
import dev.frakw.ftmsbridge.speech.SpokenUpdates
import dev.frakw.ftmsbridge.speech.displayPreferences
import dev.frakw.ftmsbridge.units.LocalUnits
import dev.frakw.ftmsbridge.units.UnitPreference
import dev.frakw.ftmsbridge.units.UnitSystem
import dev.frakw.ftmsbridge.units.phoneLocale
import dev.frakw.ftmsbridge.update.UpdateViewModel

class MainActivity : ComponentActivity() {
    private val app get() = application as BridgeApplication
    private val displayPreferences by lazy { displayPreferences() }
    private var afterBluetoothPermission: (() -> Unit)? = null
    private var updateViewModel: UpdateViewModel? = null
    private val requestedPermissions = (BLUETOOTH_PERMISSIONS + Manifest.permission.POST_NOTIFICATIONS).toTypedArray()

    private val bluetoothLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        if (hasBluetoothPermissions()) {
            (afterBluetoothPermission ?: app.controller::reconnectLastBike)()
        }
        afterBluetoothPermission = null
    }

    private val healthLauncher = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { granted ->
        if (granted.containsAll(app.healthWriter.permissions)) app.controller.retryHealthSync()
    }

    private val installSourceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (packageManager.canRequestPackageInstalls()) launchUpdateInstaller()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        TrainingRetentionManager.schedule(this)
        app.controller.retryHealthSync()
        setContent {
            var unitPreference by remember { mutableStateOf(UnitPreference.load(displayPreferences)) }
            var rider by remember { mutableStateOf(Rider.load(displayPreferences)) }
            val riderSetting = RiderSetting(rider) {
                rider = it
                Rider.save(displayPreferences, it)
            }
            var spokenUpdates by remember { mutableStateOf(SpokenUpdates.isEnabled(this)) }
            ThemeWithUnits(unitPreference.resolve(phoneLocale())) {
                val state by app.controller.state.collectAsStateWithLifecycle()
                val historyViewModel = viewModel { HistoryViewModel(app.database.workouts(), app.healthWriter, app.workoutDeletion) }
                val retentionViewModel = viewModel { RetentionViewModel(app.retention) }
                val retentionStatus by retentionViewModel.status.collectAsStateWithLifecycle()
                val courierViewModel = viewModel { CourierViewModel(app.database.workouts(), app.controller.state) }
                val courier by courierViewModel.state.collectAsStateWithLifecycle()
                val updater = viewModel { UpdateViewModel(application) }
                updateViewModel = updater
                val updateState by updater.state.collectAsStateWithLifecycle()
                var destination by rememberSaveable { mutableStateOf(DESTINATION_MAIN) }
                var selectedWorkout by rememberSaveable { mutableStateOf<String?>(null) }
                var detailOrigin by rememberSaveable { mutableStateOf(DESTINATION_HISTORY) }
                val openWorkout = { id: String, origin: String ->
                    selectedWorkout = id
                    detailOrigin = origin
                    destination = DESTINATION_DETAIL
                }
                var fullscreen by rememberSaveable { mutableStateOf(false) }
                var showGame by rememberSaveable { mutableStateOf(displayPreferences.getBoolean(KEY_SHOW_GAME, true)) }
                val chooseGame = { enabled: Boolean ->
                    showGame = enabled
                    displayPreferences.edit { putBoolean(KEY_SHOW_GAME, enabled) }
                }
                var fullscreenHandledRecordingId by rememberSaveable { mutableStateOf<String?>(null) }
                val keepScreenAwake = shouldKeepScreenAwake(state.connection)
                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { updater.automaticCheck() }
                LaunchedEffect(state.recordingId, state.connection) {
                    val recordingId = state.recordingId
                    if (recordingId == null) {
                        if (fullscreenHandledRecordingId != null) {
                            fullscreen = false
                            fullscreenHandledRecordingId = null
                        }
                        if (!canShowFullscreen(state.connection)) fullscreen = false
                    } else if (recordingId != fullscreenHandledRecordingId) {
                        fullscreenHandledRecordingId = recordingId
                        fullscreen = true
                    }
                }
                DisposableEffect(fullscreen) {
                    val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                    if (fullscreen) {
                        insetsController.systemBarsBehavior =
                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        insetsController.hide(WindowInsetsCompat.Type.systemBars())
                    } else {
                        insetsController.show(WindowInsetsCompat.Type.systemBars())
                    }
                    onDispose {
                        if (fullscreen) insetsController.show(WindowInsetsCompat.Type.systemBars())
                    }
                }
                DisposableEffect(keepScreenAwake) {
                    if (keepScreenAwake) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    onDispose {
                        if (keepScreenAwake) {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                }
                BackHandler(fullscreen) { fullscreen = false }
                BackHandler(!fullscreen && destination != DESTINATION_MAIN) {
                    destination = when (destination) {
                        DESTINATION_DETAIL -> detailOrigin
                        DESTINATION_PROGRESS -> DESTINATION_HISTORY
                        else -> DESTINATION_MAIN
                    }
                }
                val ride = courier.ride
                val summary = courier.summary
                if (fullscreen && showGame && ride != null) {
                    NightCourierScreen(
                        state = state,
                        ride = ride,
                        onExit = { fullscreen = false },
                        onShowMetrics = { chooseGame(false) },
                        onStop = app.controller::stopWorkout,
                        riderSetting = riderSetting,
                    )
                } else if (fullscreen) {
                    ExpressiveFullscreenMetricsScreen(
                        state = state,
                        onExit = { fullscreen = false },
                        onStop = app.controller::stopWorkout,
                        onShowGame = { chooseGame(true) },
                    )
                } else if (showGame && summary != null) {
                    BackHandler(onBack = courierViewModel::dismissSummary)
                    CourierSummaryScreen(summary, courierViewModel::dismissSummary)
                } else {
                    when (destination) {
                        DESTINATION_HISTORY -> HistoryRoute(
                            viewModel = historyViewModel,
                            onBack = { destination = DESTINATION_MAIN },
                            onProgress = { destination = DESTINATION_PROGRESS },
                            onWorkout = { openWorkout(it, DESTINATION_HISTORY) },
                        )

                        DESTINATION_PROGRESS -> {
                            val progress by historyViewModel.progress.collectAsStateWithLifecycle()
                            ProgressScreen(
                                progress = progress,
                                onBack = { destination = DESTINATION_HISTORY },
                                onWorkout = { openWorkout(it, DESTINATION_PROGRESS) },
                            )
                        }

                        DESTINATION_DETAIL -> selectedWorkout?.let { workoutId ->
                            WorkoutDetailRoute(
                                workoutId = workoutId,
                                viewModel = historyViewModel,
                                export = app.rideExport,
                                onBack = { destination = detailOrigin },
                                onRetrySync = { healthLauncher.launch(app.healthWriter.requestedPermissions) },
                            )
                        }

                        DESTINATION_RETENTION -> RetentionScreen(
                            status = retentionStatus,
                            onSave = retentionViewModel::saveHours,
                            onBack = { destination = DESTINATION_MAIN },
                        )

                        else -> ExpressiveBridgeScreen(
                            state = state,
                            onConnectSetup = ::ensureBluetooth,
                            onScan = { withBluetoothPermissions(app.controller::scan) },
                            onConnect = app.controller::connect,
                            onStart = {
                                if (hasBluetoothPermissions()) {
                                    healthLauncher.launch(app.healthWriter.requestedPermissions)
                                    app.controller.startWorkout()
                                } else {
                                    ensureBluetooth()
                                }
                            },
                            onStop = app.controller::stopWorkout,
                            onMonitoringChanged = ::setMonitoringEnabled,
                            onTargetChanged = app.controller::setNextWorkoutTarget,
                            onHealthPermissions = { healthLauncher.launch(app.healthWriter.requestedPermissions) },
                            onPrivacy = { startActivity(Intent(this, PrivacyActivity::class.java)) },
                            onHistory = { destination = DESTINATION_HISTORY },
                            retentionStatus = retentionStatus,
                            onRetention = { destination = DESTINATION_RETENTION },
                            updateState = updateState,
                            updatesEnabled = !BuildConfig.DEBUG,
                            updateInstallAllowed = state.recordingId == null && state.connection != ConnectionState.FINALIZING,
                            onCheckUpdates = updater::manualCheck,
                            onStartUpdate = updater::startDownload,
                            onDismissUpdate = updater::dismiss,
                            onInstallUpdate = ::requestUpdateInstall,
                            onShareDiagnostics = { shareDiagnostics(state) },
                            heartRateActions = heartRateActions,
                            unitPreference = unitPreference,
                            onUnitPreferenceChanged = {
                                unitPreference = it
                                UnitPreference.save(displayPreferences, it)
                            },
                            riderSetting = riderSetting,
                            spokenUpdates = SpokenUpdateSetting(spokenUpdates) {
                                spokenUpdates = it
                                SpokenUpdates.setEnabled(this, it)
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // After a reboot the service starts by itself, and Android 17 then does not let it turn down the music for
        // spoken updates. Starting it again from the visible app lifts that.
        if (app.controller.state.value.monitoringEnabled && hasBluetoothPermissions()) RecordingService.start(this)
    }

    private val heartRateActions by lazy {
        HeartRateActions(
            onOpen = {
                if (hasBluetoothPermissions()) {
                    app.heartRate.openSetup()
                    true
                } else {
                    bluetoothLauncher.launch(requestedPermissions)
                    false
                }
            },
            onClose = app.heartRate::closeSetup,
            onScan = app.heartRate::scan,
            onSelect = app.heartRate::select,
            onForget = app.heartRate::forget,
        )
    }

    private fun withBluetoothPermissions(action: () -> Unit) {
        if (hasBluetoothPermissions()) {
            action()
        } else {
            afterBluetoothPermission = action
            bluetoothLauncher.launch(requestedPermissions)
        }
    }

    private fun ensureBluetooth() = withBluetoothPermissions(app.controller::reconnectLastBike)

    private fun setMonitoringEnabled(enabled: Boolean) {
        if (enabled) {
            withBluetoothPermissions { app.controller.setMonitoringEnabled(true) }
        } else {
            app.controller.setMonitoringEnabled(false)
        }
    }

    private fun requestUpdateInstall() {
        val updater = updateViewModel ?: return
        val state = app.controller.state.value
        if (state.recordingId != null || state.connection == ConnectionState.FINALIZING) return
        if (updater.readyFile() == null) return
        if (!packageManager.canRequestPackageInstalls()) {
            installSourceLauncher.launch(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:$packageName".toUri()),
            )
            return
        }
        launchUpdateInstaller()
    }

    private fun launchUpdateInstaller() {
        val state = app.controller.state.value
        if (state.recordingId != null || state.connection == ConnectionState.FINALIZING) return
        val file = updateViewModel?.readyFile() ?: return
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        startActivity(
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, UpdateViewModel.APK_MIME)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    private fun shareDiagnostics(state: BridgeState) {
        val body = buildString {
            appendLine(getString(R.string.diagnostics_report_title))
            appendLine(getString(R.string.diagnostics_bike, state.bike))
            appendLine(getString(R.string.diagnostics_state, state.connection))
            appendLine(getString(R.string.diagnostics_last_packet, state.rawPacket))
            state.diagnostics.forEach(::appendLine)
        }
        startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, getString(R.string.diagnostics_subject))
                    putExtra(Intent.EXTRA_TEXT, body)
                },
                getString(R.string.share_diagnostics_chooser),
            ),
        )
    }

    companion object {
        private const val KEY_SHOW_GAME = "show_game"
        private const val DESTINATION_MAIN = "main"
        private const val DESTINATION_HISTORY = "history"
        private const val DESTINATION_PROGRESS = "progress"
        private const val DESTINATION_DETAIL = "detail"
        private const val DESTINATION_RETENTION = "retention"
    }
}

internal fun shouldKeepScreenAwake(connection: ConnectionState): Boolean = connection == ConnectionState.READY || connection == ConnectionState.RECORDING

internal fun canShowFullscreen(connection: ConnectionState): Boolean = connection == ConnectionState.RECORDING

internal fun shouldShowStartWorkout(state: BridgeState): Boolean = state.connection == ConnectionState.READY && state.recordingId == null

@Composable
private fun ThemeWithUnits(units: UnitSystem, content: @Composable () -> Unit) = CompositionLocalProvider(
    LocalUnits provides units,
    LocalReducedMotion provides rememberReducedMotion(),
) {
    FtmsBridgeTheme(content = content)
}
