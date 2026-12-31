package dev.frakw.ftmsbridge.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.accessibility.largeText
import dev.frakw.ftmsbridge.accessibility.rememberSpokenUnits
import dev.frakw.ftmsbridge.data.WorkoutEntity
import dev.frakw.ftmsbridge.data.target
import dev.frakw.ftmsbridge.export.ExportActions
import dev.frakw.ftmsbridge.export.RideExport
import dev.frakw.ftmsbridge.export.rememberExportActions
import dev.frakw.ftmsbridge.formatTarget
import dev.frakw.ftmsbridge.health.HealthConnectVerificationIssue
import dev.frakw.ftmsbridge.metrics.MetricSeries
import dev.frakw.ftmsbridge.targetReached
import dev.frakw.ftmsbridge.units.LocalUnits
import java.util.Locale

@Composable
fun WorkoutDetailRoute(
    workoutId: String,
    viewModel: HistoryViewModel,
    export: RideExport,
    onBack: () -> Unit,
    onRetrySync: () -> Unit,
) {
    val detailsFlow = remember(workoutId) { viewModel.details(workoutId) }
    val details by detailsFlow.collectAsStateWithLifecycle(initialValue = null)
    val verification by viewModel.healthVerification.collectAsStateWithLifecycle()
    val deletion by viewModel.deletionState.collectAsStateWithLifecycle()
    LaunchedEffect(deletion) {
        if (deletion == DeletionState.DELETED) {
            viewModel.resetDeletion()
            onBack()
        }
    }
    WorkoutDetailScreen(
        details = details,
        verification = verification,
        onBack = onBack,
        onRetrySync = onRetrySync,
        onVerifyHealthConnect = { viewModel.verifyHealthConnect(workoutId) },
        deletion = deletion,
        deletionActions = DeletionActions(
            onDelete = { viewModel.delete(workoutId) },
            onDeleteOnlyInApp = { viewModel.deleteOnlyInApp(workoutId) },
            onCancel = viewModel::resetDeletion,
        ),
        exportActions = rememberExportActions(workoutId, export),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun WorkoutDetailScreen(
    details: WorkoutDetails?,
    verification: HealthVerificationState,
    onBack: () -> Unit,
    onRetrySync: () -> Unit,
    onVerifyHealthConnect: () -> Unit,
    deletion: DeletionState = DeletionState.IDLE,
    deletionActions: DeletionActions = DeletionActions(),
    exportActions: ExportActions = ExportActions(),
) {
    var confirmDeletion by rememberSaveable { mutableStateOf(false) }
    var exporting by rememberSaveable { mutableStateOf(false) }
    var healthDetails by rememberSaveable { mutableStateOf(false) }
    if (confirmDeletion) {
        DeleteWorkoutDialog(
            onConfirm = {
                confirmDeletion = false
                deletionActions.onDelete()
            },
            onDismiss = { confirmDeletion = false },
        )
    }
    if (exporting && details != null) {
        ExportDialog(exportActions, details.workout.startedAtMillis) { exporting = false }
    }
    if (deletion == DeletionState.HEALTH_CONNECT_FAILED) DeletionFailedDialog(deletionActions)
    // Large text has no room for the date up here, so the summary shows it instead.
    val title = if (details == null || largeText()) stringResource(R.string.workout_details) else formatDateTime(details.workout.startedAtMillis)
    Scaffold(
        topBar = {
            HistoryTopBar(title, onBack) {
                if (details != null) {
                    DetailActions(
                        canExport = details.hasSamples,
                        canDelete = deletion != DeletionState.DELETING,
                        onExport = { exporting = true },
                        onDelete = { confirmDeletion = true },
                    )
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (details == null) {
                item {
                    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        LoadingIndicator()
                        Text(stringResource(R.string.loading_workout), modifier = Modifier.padding(top = 12.dp))
                    }
                }
            } else {
                item { SummaryCard(details.workout) }
                if (details.hasSamples) item { RideChartCard(details, rememberReadings(details)) }
                if (details.hasMetrics) item { StatisticsCard(rememberReadings(details).values) }
                if (!details.hasSamples) {
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Text(
                                stringResource(if (details.hasMetrics) R.string.charts_removed else R.string.detailed_metrics_unavailable),
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }
                item {
                    HealthConnectCard(
                        workout = details.workout,
                        verification = verification,
                        expanded = healthDetails,
                        onExpandedChange = { healthDetails = it },
                        onRetrySync = onRetrySync,
                        onVerify = onVerifyHealthConnect,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailActions(canExport: Boolean, canDelete: Boolean, onExport: () -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val exportInMenu = largeText()
    if (canExport && !exportInMenu) {
        IconButton(onClick = onExport) { Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.export_title)) }
    }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (canExport && exportInMenu) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.export_title)) },
                    onClick = {
                        expanded = false
                        onExport()
                    },
                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.delete_workout)) },
                onClick = {
                    expanded = false
                    onDelete()
                },
                enabled = canDelete,
                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
            )
        }
    }
}

@Composable
private fun SummaryCard(workout: WorkoutEntity) {
    val spoken = rememberSpokenUnits()
    val units = LocalUnits.current
    val locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())
    val target = workout.target()?.let {
        stringResource(if (targetReached(workout) == true) R.string.target_was_reached else R.string.target_was_missed, formatTarget(it, units))
    }
    val extras = listOfNotNull(workout.caloriesKcal?.let { String.format(locale, "%.0f kcal", it) }, target)
    ElevatedCard(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (largeText()) Text(formatDateTime(workout.startedAtMillis))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BigNumber(stringResource(R.string.duration), formatDuration(workout), workout.durationSeconds()?.let(spoken::duration))
                BigNumber(stringResource(R.string.distance), units.formatDistance(workout.distanceMeters, locale), spoken.distance(workout.distanceMeters))
            }
            if (extras.isNotEmpty()) Text(extras.joinToString(" · "))
        }
    }
}

@Composable
private fun BigNumber(label: String, value: String, spoken: String?) {
    Column(Modifier.semantics(mergeDescendants = true) { if (spoken != null) contentDescription = "$label: $spoken" }) {
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** A metric with everything needed to write and say its values. */
internal class MetricReading(
    val label: String,
    val series: MetricSeries,
    private val unit: String,
    private val digits: Int,
    private val locale: Locale,
    val speak: (Double) -> String,
) {
    fun formatNumber(value: Double): String = String.format(locale, "%.${digits}f", value)

    fun format(value: Double): String = "${formatNumber(value)} $unit"
}

@Composable
private fun rememberReadings(details: WorkoutDetails): Map<RideMetric, MetricReading> {
    val spoken = rememberSpokenUnits()
    val resources = LocalResources.current
    val units = LocalUnits.current
    val locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())
    return remember(details, spoken, resources, units, locale) {
        RideMetric.entries.mapNotNull { metric ->
            details.series(metric)?.let { series ->
                metric to when (metric) {
                    RideMetric.POWER -> MetricReading(resources.getString(R.string.power), series, "W", 0, locale, spoken::power)

                    RideMetric.SPEED -> MetricReading(resources.getString(R.string.speed), units.speed(series), units.speedUnit, 1, locale) { spoken.speed(units.toKph(it)) }

                    RideMetric.CADENCE -> MetricReading(resources.getString(R.string.cadence), series, "rpm", 0, locale, spoken::cadence)

                    RideMetric.HEART_RATE -> MetricReading(resources.getString(R.string.heart_rate), series, "bpm", 0, locale) {
                        resources.getString(R.string.spoken_heart_rate, "%.0f".format(locale, it))
                    }
                }
            }
        }.toMap()
    }
}

/** A table where it fits, otherwise the values stand below each other. */
@Composable
private fun StatisticsCard(readings: Collection<MetricReading>) {
    val average = stringResource(R.string.average)
    val maximum = stringResource(R.string.maximum)
    Card(Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.padding(16.dp)) {
            val stacked = maxWidth < TABLE_WIDTH * LocalDensity.current.fontScale
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!stacked) StatisticsRow("", average, maximum, MaterialTheme.typography.labelMedium, Modifier.clearAndSetSemantics {})
                for (reading in readings) {
                    val series = reading.series
                    val description = "${reading.label}: $average ${reading.speak(series.average)}, $maximum ${reading.speak(series.maximum)}"
                    val modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = description }
                    if (stacked) {
                        Column(modifier.fillMaxWidth()) {
                            Text(reading.label, style = MaterialTheme.typography.titleMedium)
                            Text("$average: ${reading.format(series.average)}")
                            Text("$maximum: ${reading.format(series.maximum)}")
                        }
                    } else {
                        StatisticsRow(reading.label, reading.format(series.average), reading.format(series.maximum), MaterialTheme.typography.bodyLarge, modifier)
                    }
                }
            }
        }
    }
}

/** Room for "Geschwindigkeit" and two values at the normal text size. */
private val TABLE_WIDTH = 320.dp

@Composable
private fun StatisticsRow(label: String, average: String, maximum: String, style: TextStyle, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.weight(1.5f))
        Text(average, Modifier.weight(1f), textAlign = TextAlign.End, style = style)
        Text(maximum, Modifier.weight(1f), textAlign = TextAlign.End, style = style)
    }
}

@Composable
private fun ExportDialog(actions: ExportActions, startedAtMillis: Long, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.export_title)) },
        text = { Text(stringResource(R.string.export_hint), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    actions.onShare()
                },
            ) { Text(stringResource(R.string.export_share)) }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    actions.onSave(startedAtMillis)
                },
            ) { Text(stringResource(R.string.export_save)) }
        },
    )
}

/** One line while all is well. A ride that is not saved yet also shows the error and the button to try again. */
@Composable
private fun HealthConnectCard(
    workout: WorkoutEntity,
    verification: HealthVerificationState,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onRetrySync: () -> Unit,
    onVerify: () -> Unit,
) {
    val failed = !workout.synced && workout.syncError != null
    val colors = if (failed) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer) else CardDefaults.cardColors()
    val toggleLabel = stringResource(if (expanded) R.string.hide_details else R.string.show_details)
    Card(Modifier.fillMaxWidth(), colors = colors) {
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = toggleLabel, role = Role.Button) { onExpandedChange(!expanded) }.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(syncIcon(workout), contentDescription = null, tint = if (failed) LocalContentColor.current else syncColor(workout))
            Text(syncLabel(workout), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
        }
        if (!workout.synced) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                workout.syncError?.let { Text(it) }
                Button(onClick = onRetrySync) { Text(stringResource(R.string.retry_save)) }
            }
        }
        if (expanded) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val loading = verification is HealthVerificationState.Loading
                OutlinedButton(onClick = onVerify, enabled = !loading) {
                    Text(stringResource(if (loading) R.string.verifying_health_connect else R.string.verify_health_connect))
                }
                HealthVerificationResult(workout.id, verification)
                Text(stringResource(R.string.health_google_hint), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun HealthVerificationResult(
    workoutId: String,
    state: HealthVerificationState,
) {
    val units = LocalUnits.current
    val locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())
    when (state) {
        is HealthVerificationState.Result -> if (state.workoutId == workoutId) {
            val result = state.verification
            Text(
                stringResource(
                    if (result.verified) R.string.health_connect_verified else R.string.health_connect_mismatch,
                ),
                color = if (result.verified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
            DetailRow(stringResource(R.string.health_session_records), result.sessionCount.toString())
            DetailRow(stringResource(R.string.health_exercise_type), result.exerciseType?.toString() ?: "—")
            DetailRow(stringResource(R.string.health_record_version), result.sessionVersion?.toString() ?: "—")
            DetailRow(stringResource(R.string.health_distance_records), result.distanceRecordCount.toString())
            DetailRow(
                stringResource(R.string.health_distance_comparison),
                String.format(
                    locale,
                    "%.2f / %.2f %s",
                    units.distance(result.storedDistanceMeters),
                    units.distance(result.expectedDistanceMeters),
                    units.distanceUnit,
                ),
            )
            if (result.issues.isNotEmpty()) {
                result.issues.forEach { issue ->
                    Text(stringResource(issue.labelResource()), color = MaterialTheme.colorScheme.error)
                }
            }
        }

        is HealthVerificationState.Error -> if (state.workoutId == workoutId) {
            Text(stringResource(R.string.health_connect_verification_failed, state.message), color = MaterialTheme.colorScheme.error)
        }

        HealthVerificationState.Idle,
        is HealthVerificationState.Loading,
        -> Unit
    }
}

private fun HealthConnectVerificationIssue.labelResource(): Int = when (this) {
    HealthConnectVerificationIssue.SESSION_MISSING -> R.string.health_issue_session_missing
    HealthConnectVerificationIssue.SESSION_DUPLICATED -> R.string.health_issue_session_duplicated
    HealthConnectVerificationIssue.SESSION_TYPE_MISMATCH -> R.string.health_issue_session_type
    HealthConnectVerificationIssue.SESSION_INTERVAL_MISMATCH -> R.string.health_issue_session_interval
    HealthConnectVerificationIssue.SESSION_VERSION_MISMATCH -> R.string.health_issue_session_version
    HealthConnectVerificationIssue.DISTANCE_MISSING -> R.string.health_issue_distance_missing
    HealthConnectVerificationIssue.DISTANCE_UNEXPECTED -> R.string.health_issue_distance_unexpected
    HealthConnectVerificationIssue.DISTANCE_TOTAL_MISMATCH -> R.string.health_issue_distance_total
    HealthConnectVerificationIssue.DISTANCE_VERSION_MISMATCH -> R.string.health_issue_distance_version
}
