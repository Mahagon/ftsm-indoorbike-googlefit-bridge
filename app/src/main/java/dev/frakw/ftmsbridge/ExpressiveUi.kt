package dev.frakw.ftmsbridge

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeExtendedFloatingActionButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.frakw.ftmsbridge.accessibility.largeText
import dev.frakw.ftmsbridge.accessibility.rememberSpokenUnits
import dev.frakw.ftmsbridge.accessibility.topBarHeight
import dev.frakw.ftmsbridge.game.RiderDialog
import dev.frakw.ftmsbridge.game.RiderSetting
import dev.frakw.ftmsbridge.heartrate.HeartRateActions
import dev.frakw.ftmsbridge.heartrate.HeartRateSheet
import dev.frakw.ftmsbridge.heartrate.rememberHeartRate
import dev.frakw.ftmsbridge.metrics.MetricChart
import dev.frakw.ftmsbridge.metrics.MetricSeries
import dev.frakw.ftmsbridge.metrics.lowerTen
import dev.frakw.ftmsbridge.metrics.ridingMinimum
import dev.frakw.ftmsbridge.model.BridgeState
import dev.frakw.ftmsbridge.model.ConnectionState
import dev.frakw.ftmsbridge.model.WorkoutTarget
import dev.frakw.ftmsbridge.retention.RetentionStatus
import dev.frakw.ftmsbridge.retention.RetentionWarning
import dev.frakw.ftmsbridge.speech.SpokenUpdateSetting
import dev.frakw.ftmsbridge.speech.SpokenUpdatesDialog
import dev.frakw.ftmsbridge.units.LocalUnits
import dev.frakw.ftmsbridge.units.UnitPreference
import dev.frakw.ftmsbridge.units.UnitsDialog
import dev.frakw.ftmsbridge.update.UpdateStatus
import dev.frakw.ftmsbridge.update.UpdateUiState
import dev.frakw.ftmsbridge.update.releaseNotePoints
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExpressiveBridgeScreen(
    state: BridgeState,
    onConnectSetup: () -> Unit,
    onScan: () -> Unit,
    onConnect: (String) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onMonitoringChanged: (Boolean) -> Unit,
    onTargetChanged: (WorkoutTarget?) -> Unit,
    onHealthPermissions: () -> Unit,
    onPrivacy: () -> Unit,
    onHistory: () -> Unit,
    retentionStatus: RetentionStatus,
    onRetention: () -> Unit,
    updateState: UpdateUiState,
    updatesEnabled: Boolean,
    updateInstallAllowed: Boolean,
    onCheckUpdates: () -> Unit,
    onStartUpdate: () -> Unit,
    onDismissUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onShareDiagnostics: () -> Unit,
    heartRateActions: HeartRateActions = HeartRateActions(),
    unitPreference: UnitPreference = UnitPreference.AUTOMATIC,
    onUnitPreferenceChanged: (UnitPreference) -> Unit = {},
    spokenUpdates: SpokenUpdateSetting = SpokenUpdateSetting(),
    riderSetting: RiderSetting = RiderSetting(),
) {
    var targetSheet by remember { mutableStateOf(false) }
    var diagnosticsSheet by remember { mutableStateOf(false) }
    var heartRateSheet by remember { mutableStateOf(false) }
    var unitsDialog by remember { mutableStateOf(false) }
    var riderDialog by remember { mutableStateOf(false) }
    var spokenUpdatesDialog by remember { mutableStateOf(false) }
    var utilitiesExpanded by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.startedAt) {
        while (state.startedAt != null) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val duration = state.startedAt?.let {
        Duration.between(it, Instant.ofEpochMilli(now)).seconds.coerceAtLeast(0)
    } ?: 0

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        // Large text has no room for this line. The card below says the same.
                        if (!largeText()) {
                            Text(
                                expressiveStateLabel(state),
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onHistory) {
                        Icon(Icons.Rounded.History, contentDescription = stringResource(R.string.history))
                    }
                    Box {
                        IconButton(onClick = { utilitiesExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more_options))
                        }
                        DropdownMenu(expanded = utilitiesExpanded, onDismissRequest = { utilitiesExpanded = false }) {
                            UtilityItem(Icons.Rounded.MonitorHeart, R.string.heart_rate_monitor) {
                                utilitiesExpanded = false
                                heartRateSheet = heartRateActions.onOpen()
                            }
                            UtilityItem(Icons.Rounded.RecordVoiceOver, R.string.spoken_updates) {
                                utilitiesExpanded = false
                                spokenUpdatesDialog = true
                            }
                            UtilityItem(Icons.Rounded.Straighten, R.string.units) {
                                utilitiesExpanded = false
                                unitsDialog = true
                            }
                            UtilityItem(Icons.Rounded.Face, R.string.rider_title) {
                                utilitiesExpanded = false
                                riderDialog = true
                            }
                            UtilityItem(Icons.Rounded.HealthAndSafety, R.string.health_permissions) {
                                utilitiesExpanded = false
                                onHealthPermissions()
                            }
                            UtilityItem(Icons.Rounded.PrivacyTip, R.string.privacy_title) {
                                utilitiesExpanded = false
                                onPrivacy()
                            }
                            if (updatesEnabled) {
                                UtilityItem(Icons.Rounded.SystemUpdate, R.string.check_updates) {
                                    utilitiesExpanded = false
                                    onCheckUpdates()
                                }
                            }
                            UtilityItem(Icons.Rounded.Storage, R.string.storage) {
                                utilitiesExpanded = false
                                onRetention()
                            }
                            UtilityItem(Icons.Rounded.BugReport, R.string.diagnostics) {
                                utilitiesExpanded = false
                                diagnosticsSheet = true
                            }
                        }
                    }
                },
                expandedHeight = topBarHeight(),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            when {
                shouldShowStartWorkout(state) -> RideActionFab(false, onStart)
                state.recordingId != null -> RideActionFab(true, onStop, state.monitoringEnabled)
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = if (largeText()) 176.dp else 116.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                ConnectionHero(state, onConnectSetup, onScan)
            }
            if (state.connection == ConnectionState.SCANNING) {
                item {
                    Text(stringResource(R.string.nearby_bikes), style = MaterialTheme.typography.titleLarge)
                }
                items(state.devices, key = { it.address }) { bike ->
                    ElevatedCard(onClick = { onConnect(bike.address) }, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.DirectionsBike, contentDescription = null)
                            Column(Modifier.weight(1f)) {
                                Text(bike.name, style = MaterialTheme.typography.titleMedium)
                                Text("${bike.address} · ${bike.signalDbm} dBm", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            retentionStatus.warning?.let { warning ->
                item { RetentionAlert(warning, onRetention) }
            }
            if (updatesEnabled && updateState.status != UpdateStatus.IDLE) {
                item {
                    ExpressiveUpdateCard(
                        state = updateState,
                        installAllowed = updateInstallAllowed,
                        onDownload = onStartUpdate,
                        onLater = onDismissUpdate,
                        onRetry = onCheckUpdates,
                        onInstall = onInstallUpdate,
                    )
                }
            }
            item { MonitoringCard(state.monitoringEnabled, onMonitoringChanged) }
            if (state.recordingId == null) {
                item { TargetActionCard(state.target) { targetSheet = true } }
            }
            if (state.connection in setOf(ConnectionState.READY, ConnectionState.RECORDING, ConnectionState.FINALIZING)) {
                item { RideMetricGrid(state, duration, rememberHeartRate(state.heartRate, state.latest)) }
            }
        }
    }

    if (targetSheet) {
        ModalBottomSheet(onDismissRequest = { targetSheet = false }) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
                TargetEditor(state.target) {
                    onTargetChanged(it)
                    targetSheet = false
                }
            }
        }
    }
    if (diagnosticsSheet) {
        DiagnosticsSheet(state, onShareDiagnostics) { diagnosticsSheet = false }
    }
    if (heartRateSheet) {
        HeartRateSheet(state.heartRate, heartRateActions) { heartRateSheet = false }
    }
    if (spokenUpdatesDialog) {
        SpokenUpdatesDialog(spokenUpdates) { spokenUpdatesDialog = false }
    }
    if (riderDialog) {
        RiderDialog(riderSetting) { riderDialog = false }
    }
    if (unitsDialog) {
        UnitsDialog(unitPreference, onSelect = onUnitPreferenceChanged) { unitsDialog = false }
    }
}

@Composable
private fun UtilityItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: Int, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(label)) },
        onClick = onClick,
        leadingIcon = { Icon(icon, contentDescription = null) },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectionHero(state: BridgeState, onConnectSetup: () -> Unit, onScan: () -> Unit) {
    val busy = state.connection in setOf(ConnectionState.SCANNING, ConnectionState.CONNECTING, ConnectionState.FINALIZING)
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLargeIncreased,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        // Once connected there is nothing left to do here, so the card makes room for the ride.
        val slim = state.connection == ConnectionState.READY || state.connection == ConnectionState.RECORDING
        val iconSize = if (slim) 36.dp else 52.dp
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = if (slim) 12.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (busy) {
                    LoadingIndicator(Modifier.size(iconSize), color = MaterialTheme.colorScheme.primary)
                } else {
                    val color = MaterialTheme.colorScheme.onPrimaryContainer
                    Box(Modifier.size(iconSize).background(color.copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                        Icon(
                            if (state.connection == ConnectionState.ERROR) Icons.Rounded.Warning else Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            tint = if (slim) color else color.copy(alpha = 0.38f),
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    val announce = largeText()
                    Text(
                        expressiveStateLabel(state),
                        modifier = Modifier.semantics { if (announce) liveRegion = LiveRegionMode.Polite },
                        style = if (slim) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    // The line above already names a connected bike.
                    state.bike?.takeUnless { slim }?.let { Text(it.name, style = MaterialTheme.typography.bodyLarge) }
                }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (state.connection == ConnectionState.DISCONNECTED || state.connection == ConnectionState.ERROR) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val connectWidth = if (largeText()) Modifier.fillMaxWidth() else Modifier.weight(1f)
                    Button(onClick = onConnectSetup, modifier = connectWidth) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.connect_last_bike))
                    }
                    FilledTonalButton(onClick = onScan) {
                        Icon(Icons.AutoMirrored.Rounded.BluetoothSearching, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.scan))
                    }
                }
            }
        }
    }
}

@Composable
private fun MonitoringCard(enabled: Boolean, onChanged: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = enabled, role = Role.Switch, onValueChange = onChanged)
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Rounded.DirectionsBike, contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.background_monitoring), style = MaterialTheme.typography.titleMedium.copy(hyphens = Hyphens.Auto))
                Text(stringResource(R.string.reconnect_automatically), style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = enabled, onCheckedChange = null)
        }
    }
}

@Composable
private fun TargetActionCard(target: WorkoutTarget?, onClick: () -> Unit) {
    val units = LocalUnits.current
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.session_target), style = MaterialTheme.typography.titleMedium)
                Text(
                    target?.let { formatTarget(it, units) } ?: stringResource(R.string.target_next_only),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (largeText()) TargetAction(target)
            }
            if (!largeText()) TargetAction(target)
        }
    }
}

@Composable
private fun TargetAction(target: WorkoutTarget?) = Text(
    stringResource(if (target == null) R.string.set_target else R.string.update_target),
    color = MaterialTheme.colorScheme.primary,
)

@Composable
private fun RideActionFab(stopping: Boolean, onClick: () -> Unit, monitoring: Boolean = false) {
    LargeExtendedFloatingActionButton(
        onClick = onClick,
        containerColor = if (stopping) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (stopping) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Icon(if (stopping) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, contentDescription = null)
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(
                when {
                    !stopping -> R.string.start_workout
                    monitoring -> R.string.finish_now
                    else -> R.string.stop_save
                },
            ),
            style = if (largeText()) MaterialTheme.typography.titleMedium else LocalTextStyle.current,
        )
    }
}

@Composable
private fun RetentionAlert(warning: RetentionWarning, onClick: () -> Unit) {
    val message = when (warning) {
        RetentionWarning.BACKUP_BLOCKED -> R.string.retention_warning_backup_blocked
        RetentionWarning.BACKUP_TARGET -> R.string.retention_warning_backup_target
        RetentionWarning.PROTECTED_LIMIT -> R.string.retention_warning_protected
    }
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Column {
                Text(stringResource(R.string.backup_warning), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(message), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveUpdateCard(
    state: UpdateUiState,
    installAllowed: Boolean,
    onDownload: () -> Unit,
    onLater: () -> Unit,
    onRetry: () -> Unit,
    onInstall: () -> Unit,
) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.app_update), style = MaterialTheme.typography.titleLarge)
            }
            state.release?.let { release ->
                Text(stringResource(R.string.update_available, release.title), style = MaterialTheme.typography.titleMedium)
            }
            state.message?.let {
                Text(it, color = if (state.status == UpdateStatus.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            }
            when (state.status) {
                UpdateStatus.CHECKING -> Row(verticalAlignment = Alignment.CenterVertically) {
                    LoadingIndicator(Modifier.size(36.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.checking_updates))
                }

                UpdateStatus.DOWNLOADING -> {
                    Text(stringResource(R.string.downloading_progress, state.progress?.let { "$it%" } ?: ""))
                    state.progress?.let { LinearWavyProgressIndicator(progress = { it / 100f }, modifier = Modifier.fillMaxWidth()) }
                }

                UpdateStatus.AVAILABLE -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onDownload) { Text(stringResource(R.string.update)) }
                    TextButton(onClick = onLater) { Text(stringResource(R.string.later)) }
                }

                UpdateStatus.READY -> {
                    Button(onClick = onInstall, enabled = installAllowed) { Text(stringResource(R.string.install)) }
                    if (!installAllowed) Text(stringResource(R.string.finish_before_install), style = MaterialTheme.typography.bodySmall)
                }

                UpdateStatus.UP_TO_DATE -> TextButton(onClick = onLater) { Text(stringResource(R.string.dismiss)) }

                UpdateStatus.ERROR -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = if (state.release == null) onRetry else onDownload) { Text(stringResource(R.string.retry)) }
                    TextButton(onClick = onLater) { Text(stringResource(R.string.dismiss)) }
                }

                UpdateStatus.IDLE -> Unit
            }
            // Below the buttons, which stay in reach however many versions there are.
            state.release?.let { release ->
                val language = LocalLocale.current.language
                val changes = remember(release.changes, language) {
                    release.changes.map { it.tag.removePrefix("v") to releaseNotePoints(it.text, language) }.filter { it.second.isNotEmpty() }
                }
                ReleaseChanges(changes)
            }
        }
    }
}

/** Lists the points of each version, newest first. After a long break the older versions stay folded, so the rest of the screen is not pushed too far down. */
@Composable
private fun ReleaseChanges(changes: List<Pair<String, List<String>>>) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    val shown = if (showAll) changes else changes.take(VERSIONS_SHOWN)
    for ((version, points) in shown) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // The line above already names a single version.
            if (changes.size > 1) Text(version, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
            ReleaseNotes(points)
        }
    }
    val hidden = changes.size - shown.size
    if (hidden > 0) TextButton(onClick = { showAll = true }) { Text(pluralStringResource(R.plurals.show_older_versions, hidden, hidden)) }
}

private const val VERSIONS_SHOWN = 3

@Composable
private fun ReleaseNotes(points: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        points.forEach { point ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("•", modifier = Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.bodyMedium)
                Text(point, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiagnosticsSheet(state: BridgeState, onShare: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.diagnostics), style = MaterialTheme.typography.headlineSmall)
                    FilledTonalIconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.dismiss))
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.raw_packet), style = MaterialTheme.typography.titleMedium)
                        Text(state.rawPacket ?: stringResource(R.string.no_packet), fontFamily = FontFamily.Monospace)
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.diagnostics_share_privacy),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            item {
                OutlinedButton(onClick = onShare, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.share_diagnostics))
                }
            }
            if (state.diagnostics.isNotEmpty()) item { HorizontalDivider() }
            items(state.diagnostics) { line ->
                Text(line, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExpressiveFullscreenMetricsScreen(state: BridgeState, onExit: () -> Unit, onStop: () -> Unit, onShowGame: (() -> Unit)? = null) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.startedAt) {
        while (state.startedAt != null) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val duration = state.startedAt?.let {
        Duration.between(it, Instant.ofEpochMilli(now)).seconds.coerceAtLeast(0)
    } ?: 0
    BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp)) {
        val landscape = maxWidth > maxHeight
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    expressiveStateLabel(state),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    color = MaterialTheme.colorScheme.primary,
                    style = if (largeText()) LocalTextStyle.current else MaterialTheme.typography.titleMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (onShowGame != null) {
                        FilledTonalIconButton(onClick = onShowGame) {
                            Icon(Icons.Rounded.SportsEsports, contentDescription = stringResource(R.string.courier_show_game))
                        }
                    }
                    FilledTonalIconButton(onClick = onExit) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.exit_fullscreen))
                    }
                }
            }
            if (largeText()) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FullscreenSpeedGraphCard(state = state, now = now, modifier = Modifier.fillMaxWidth(), chartHeight = 160.dp)
                    MetricList(state, duration)
                }
            } else if (landscape) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FullscreenSpeedGraphCard(
                        state = state,
                        now = now,
                        modifier = Modifier.weight(1.45f).fillMaxHeight(),
                    )
                    FullscreenMetricGrid(
                        state = state,
                        duration = duration,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FullscreenSpeedGraphCard(
                        state = state,
                        now = now,
                        modifier = Modifier.fillMaxWidth().weight(2f),
                        showHeartRate = true,
                    )
                    FullscreenMetricGrid(
                        state = state,
                        duration = duration,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    )
                }
            }
            if (state.recordingId != null) {
                Button(
                    onClick = onStop,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (state.monitoringEnabled) R.string.finish_now else R.string.stop_save))
                }
            }
        }
    }
}

@Composable
private fun FullscreenSpeedGraphCard(state: BridgeState, now: Long, modifier: Modifier = Modifier, chartHeight: Dp? = null, showHeartRate: Boolean = false) {
    val spoken = rememberSpokenUnits()
    val units = LocalUnits.current
    val locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())
    val series = state.workoutMetrics.speedKph
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val chartModifier = Modifier.fillMaxWidth().then(chartHeight?.let(Modifier::height) ?: Modifier.weight(1f))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                CurrentSpeed(state.latest?.speedKph)
                if (series != null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        FullscreenGraphStatistic(stringResource(R.string.average), units.formatSpeed(series.average, locale), spoken.speed(series.average))
                        FullscreenGraphStatistic(stringResource(R.string.maximum), units.formatSpeed(series.maximum, locale), spoken.speed(series.maximum))
                    }
                }
            }
            if (series == null) {
                Box(chartModifier, contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_data))
                }
            } else {
                LiveCharts(series, state.workoutMetrics.heartRateBpm.takeIf { showHeartRate }, state.startedAt?.toEpochMilli() ?: now, now, chartModifier)
            }
        }
    }
}

@Composable
private fun CurrentSpeed(speedKph: Double?) {
    val units = LocalUnits.current
    val locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())
    val label = stringResource(R.string.speed)
    val description = "$label: ${speedKph?.let(rememberSpokenUnits()::speed) ?: stringResource(R.string.no_data)}"
    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = description }) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                speedKph?.let { String.format(locale, "%.1f", units.speed(it)) } ?: "—",
                modifier = Modifier.alignByBaseline(),
                style = if (largeText()) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(units.speedUnit, style = MaterialTheme.typography.labelLarge, modifier = Modifier.alignByBaseline())
        }
    }
}

/** The heart rate goes below the speed if there is one and enough height for both. */
@Composable
private fun LiveCharts(speedKph: MetricSeries, heartRateBpm: MetricSeries?, startedAtMillis: Long, now: Long, modifier: Modifier) {
    val spoken = rememberSpokenUnits()
    val units = LocalUnits.current
    val resources = LocalResources.current
    val locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())
    val speed = remember(speedKph, units) { units.speed(speedKph) }
    BoxWithConstraints(modifier) {
        val heartRate = heartRateBpm?.takeIf { maxHeight >= 180.dp }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            MetricChart(
                series = speed,
                startedAtMillis = startedAtMillis,
                endedAtMillis = now,
                minimum = remember(speed) { speed.ridingMinimum() },
                lineColor = MaterialTheme.colorScheme.primary,
                speak = { spoken.speed(units.toKph(it)) },
                modifier = Modifier.weight(1.6f),
                showEndTime = heartRate == null,
            )
            if (heartRate != null) {
                Text(stringResource(R.string.heart_rate), style = MaterialTheme.typography.labelMedium)
                MetricChart(
                    series = heartRate,
                    startedAtMillis = startedAtMillis,
                    endedAtMillis = now,
                    minimum = heartRate.lowerTen(),
                    lineColor = MaterialTheme.colorScheme.tertiary,
                    speak = { resources.getString(R.string.spoken_heart_rate, "%.0f".format(locale, it)) },
                    modifier = Modifier.weight(1f).testTag(LIVE_HEART_RATE_CHART_TAG),
                )
            }
        }
    }
}

internal const val LIVE_HEART_RATE_CHART_TAG = "live_heart_rate_chart"

@Composable
private fun FullscreenGraphStatistic(
    label: String,
    value: String,
    spoken: String,
) {
    Column(Modifier.semantics(mergeDescendants = true) { contentDescription = "$label: $spoken" }) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun expressiveStateLabel(state: BridgeState): String = when (state.connection) {
    ConnectionState.DISCONNECTED -> stringResource(R.string.connection_not_connected)
    ConnectionState.SCANNING -> stringResource(R.string.connection_scanning)
    ConnectionState.CONNECTING -> stringResource(R.string.connection_connecting)
    ConnectionState.READY -> stringResource(R.string.connection_ready, state.bike?.name.orEmpty())
    ConnectionState.RECORDING -> stringResource(R.string.connection_recording, state.bike?.name.orEmpty())
    ConnectionState.FINALIZING -> stringResource(R.string.connection_saving)
    ConnectionState.ERROR -> stringResource(R.string.connection_problem)
}
