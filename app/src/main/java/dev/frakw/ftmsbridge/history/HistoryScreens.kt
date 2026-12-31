package dev.frakw.ftmsbridge.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.accessibility.rememberSpokenUnits
import dev.frakw.ftmsbridge.accessibility.topBarHeight
import dev.frakw.ftmsbridge.data.WorkoutEntity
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
internal fun syncColor(workout: WorkoutEntity) = when {
    workout.synced -> MaterialTheme.colorScheme.primary
    workout.syncError != null -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

internal fun syncIcon(workout: WorkoutEntity) = when {
    workout.synced -> Icons.Rounded.CheckCircle
    workout.syncError != null -> Icons.Rounded.Error
    else -> Icons.Rounded.Schedule
}

internal fun WorkoutEntity.durationSeconds(): Long? = endedAtMillis?.let { Duration.ofMillis((it - startedAtMillis).coerceAtLeast(0)).seconds }

internal fun formatDuration(workout: WorkoutEntity): String {
    val seconds = workout.durationSeconds() ?: return "—"
    return "%02d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60)
}

internal fun formatDateTime(millis: Long): String = DateTimeFormatter
    .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
    .withLocale(Locale.getDefault())
    .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
