package dev.frakw.ftmsbridge.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.accessibility.rememberSpokenUnits
import dev.frakw.ftmsbridge.accessibility.topBarHeight
import dev.frakw.ftmsbridge.data.WorkoutEntity
import dev.frakw.ftmsbridge.data.target
import dev.frakw.ftmsbridge.export.ExportActions
import dev.frakw.ftmsbridge.export.RideExport
import dev.frakw.ftmsbridge.export.rememberExportActions
import dev.frakw.ftmsbridge.formatTarget
import dev.frakw.ftmsbridge.health.HealthConnectVerificationIssue
import dev.frakw.ftmsbridge.metrics.MetricChart
import dev.frakw.ftmsbridge.metrics.MetricSeries
import dev.frakw.ftmsbridge.metrics.formatElapsed
import dev.frakw.ftmsbridge.targetReached
import dev.frakw.ftmsbridge.units.LocalUnits
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun HistoryRoute(
    viewModel: HistoryViewModel,
    onBack: () -> Unit,
    onProgress: () -> Unit,
    onWorkout: (String) -> Unit,
) {
    val page by viewModel.page.collectAsStateWithLifecycle()
    HistoryScreen(page, viewModel::loadMore, onBack, onWorkout, onProgress)
}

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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun HistoryScreen(
    page: WorkoutPage,
    onLoadMore: () -> Unit,
    onBack: () -> Unit,
    onWorkout: (String) -> Unit,
    onProgress: () -> Unit = {},
) {
    val spoken = rememberSpokenUnits()
    val locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())
    val units = LocalUnits.current
    Scaffold(topBar = { HistoryTopBar(stringResource(R.string.exercise_history), onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (page.isLoading) {
                item {
                    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        LoadingIndicator()
                        Text(stringResource(R.string.loading_history), modifier = Modifier.padding(top = 12.dp))
                    }
                }
            } else if (page.workouts.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.AutoMirrored.Rounded.DirectionsBike, contentDescription = null, modifier = Modifier.padding(bottom = 12.dp))
                        Text(stringResource(R.string.no_workouts), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            if (page.workouts.isNotEmpty()) {
                item {
                    FilledTonalButton(onClick = onProgress, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                        Text(stringResource(R.string.progress))
                    }
                }
            }
            items(page.workouts, key = { it.id }) { workout ->
                ElevatedCard(
                    onClick = { onWorkout(workout.id) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.DirectionsBike, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(formatDateTime(workout.startedAtMillis), style = MaterialTheme.typography.titleMedium)
                            DetailRow(stringResource(R.string.duration), formatDuration(workout), workout.durationSeconds()?.let(spoken::duration))
                            DetailRow(stringResource(R.string.distance), units.formatDistance(workout.distanceMeters, locale), spoken.distance(workout.distanceMeters))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(syncIcon(workout), contentDescription = null, tint = syncColor(workout))
                                Text(syncLabel(workout), color = syncColor(workout), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
            if (page.hasMore) {
                item {
                    Button(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.load_more)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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
    val spoken = rememberSpokenUnits()
    val resources = LocalResources.current
    val units = LocalUnits.current
    val locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())
    if (confirmDeletion) {
        DeleteWorkoutDialog(
            onConfirm = {
                confirmDeletion = false
                deletionActions.onDelete()
            },
            onDismiss = { confirmDeletion = false },
        )
    }
    if (deletion == DeletionState.HEALTH_CONNECT_FAILED) DeletionFailedDialog(deletionActions)
    Scaffold(
        topBar = {
            HistoryTopBar(stringResource(R.string.workout_details), onBack) {
                if (details != null) {
                    IconButton(onClick = { confirmDeletion = true }, enabled = deletion != DeletionState.DELETING) {
                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete_workout))
                    }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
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
                val workout = details.workout
                item {
                    ElevatedCard(
                        Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DetailRow(stringResource(R.string.started), formatDateTime(workout.startedAtMillis))
                            DetailRow(stringResource(R.string.ended), workout.endedAtMillis?.let(::formatDateTime) ?: "—")
                            DetailRow(stringResource(R.string.duration), formatDuration(workout), workout.durationSeconds()?.let(spoken::duration))
                            DetailRow(stringResource(R.string.distance), units.formatDistance(workout.distanceMeters, locale), spoken.distance(workout.distanceMeters))
                            workout.caloriesKcal?.let {
                                DetailRow(stringResource(R.string.calories), String.format(locale, "%.0f kcal", it))
                            }
                            workout.target()?.let { target ->
                                DetailRow(stringResource(R.string.target), formatTarget(target, units))
                                DetailRow(
                                    stringResource(R.string.target_result),
                                    stringResource(if (targetReached(workout) == true) R.string.reached else R.string.not_reached),
                                )
                            }
                        }
                    }
                }
                if (details.hasSamples || details.hasMetrics) {
                    item {
                        MetricCard(stringResource(R.string.speed), details.speedKph?.let(units::speed), units.speedUnit, workout.startedAtMillis, workout.endedAtMillis) { spoken.speed(units.toKph(it)) }
                    }
                    item {
                        MetricCard(stringResource(R.string.cadence), details.cadenceRpm, "rpm", workout.startedAtMillis, workout.endedAtMillis, spoken::cadence)
                    }
                    item {
                        MetricCard(stringResource(R.string.power), details.powerWatts, "W", workout.startedAtMillis, workout.endedAtMillis, spoken::power)
                    }
                    if (details.heartRateBpm != null) {
                        item {
                            MetricCard(stringResource(R.string.heart_rate), details.heartRateBpm, "bpm", workout.startedAtMillis, workout.endedAtMillis) {
                                resources.getString(R.string.spoken_heart_rate, "%.0f".format(locale, it))
                            }
                        }
                    }
                }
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
                if (details.hasSamples) {
                    item { ExportCard(exportActions, workout.startedAtMillis) }
                }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.health_connect), style = MaterialTheme.typography.titleMedium)
                            Text(syncLabel(workout), color = syncColor(workout))
                            workout.syncError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            if (!workout.synced) {
                                Button(onClick = onRetrySync) { Text(stringResource(R.string.retry_save)) }
                            }
                            Button(
                                onClick = onVerifyHealthConnect,
                                enabled = verification !is HealthVerificationState.Loading,
                            ) {
                                Text(
                                    stringResource(
                                        if (verification is HealthVerificationState.Loading) {
                                            R.string.verifying_health_connect
                                        } else {
                                            R.string.verify_health_connect
                                        },
                                    ),
                                )
                            }
                            HealthVerificationResult(workout.id, verification)
                            Text(stringResource(R.string.health_google_hint), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportCard(actions: ExportActions, startedAtMillis: Long) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.export_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.export_hint))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = actions.onShare) { Text(stringResource(R.string.export_share)) }
                OutlinedButton(onClick = { actions.onSave(startedAtMillis) }) { Text(stringResource(R.string.export_save)) }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryTopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
            }
        },
        actions = actions,
        expandedHeight = topBarHeight(),
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable
private fun MetricCard(
    label: String,
    series: MetricSeries?,
    unit: String,
    startedAtMillis: Long,
    endedAtMillis: Long?,
    speak: (Double) -> String,
) {
    val locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            if (series == null) {
                Text(stringResource(R.string.no_data))
            } else {
                DetailRow(stringResource(R.string.average), String.format(locale, "%.1f %s", series.average, unit), speak(series.average))
                DetailRow(stringResource(R.string.maximum), String.format(locale, "%.1f %s", series.maximum, unit), speak(series.maximum))
                if (series.points.isNotEmpty()) {
                    MetricChart(
                        series = series,
                        unit = unit,
                        startedAtMillis = startedAtMillis,
                        endedAtMillis = endedAtMillis ?: series.points.last().timestampMillis,
                        speak = speak,
                    )
                }
            }
        }
    }
}

@Composable
internal fun DetailRow(label: String, value: String, spoken: String? = null) {
    val modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { if (spoken != null) contentDescription = "$label: $spoken" }
    FlowRow(modifier, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun syncLabel(workout: WorkoutEntity): String = stringResource(
    syncLabelResource(workout),
)

internal fun syncLabelResource(workout: WorkoutEntity): Int = when {
    workout.synced -> R.string.saved_health_connect
    workout.syncError != null -> R.string.save_failed
    else -> R.string.save_pending
}

@Composable
private fun syncColor(workout: WorkoutEntity) = when {
    workout.synced -> MaterialTheme.colorScheme.primary
    workout.syncError != null -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun syncIcon(workout: WorkoutEntity) = when {
    workout.synced -> Icons.Rounded.CheckCircle
    workout.syncError != null -> Icons.Rounded.Error
    else -> Icons.Rounded.Schedule
}

private fun WorkoutEntity.durationSeconds(): Long? = endedAtMillis?.let { Duration.ofMillis((it - startedAtMillis).coerceAtLeast(0)).seconds }

internal fun formatDuration(workout: WorkoutEntity): String {
    val seconds = workout.durationSeconds() ?: return "—"
    return "%02d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60)
}

private fun formatDateTime(millis: Long): String = DateTimeFormatter
    .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
    .withLocale(Locale.getDefault())
    .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
