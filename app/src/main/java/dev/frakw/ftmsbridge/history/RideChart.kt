package dev.frakw.ftmsbridge.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.accessibility.largeText
import dev.frakw.ftmsbridge.accessibility.rememberSpokenUnits
import dev.frakw.ftmsbridge.metrics.chartDescription
import dev.frakw.ftmsbridge.metrics.drawSeries
import dev.frakw.ftmsbridge.metrics.formatElapsed
import dev.frakw.ftmsbridge.metrics.lowerTen

/** The effort above the heart rate on one time axis. Touching either shows all values of that moment. */
@Composable
internal fun RideChartCard(details: WorkoutDetails, readings: Map<RideMetric, MetricReading>) {
    val choices = details.effortMetrics()
    var chosen by rememberSaveable { mutableStateOf<RideMetric?>(null) }
    var inspected by rememberSaveable { mutableStateOf<Long?>(null) }
    val effort = chosen?.takeIf { it in choices } ?: details.defaultEffort()
    val panels = listOfNotNull(effort?.let(readings::get), readings[RideMetric.HEART_RATE]).filter { it.series.points.isNotEmpty() }
    if (panels.isEmpty()) return

    val start = details.workout.startedAtMillis
    val end = details.workout.endedAtMillis ?: panels.maxOf { it.series.points.last().timestampMillis }
    val duration = (end - start).coerceAtLeast(1)
    val labelWidth = 64.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.9f)
    Card(Modifier.fillMaxWidth()) {
        // Slightly narrower margins than the other cards, so that the German labels fit on one line.
        Column(Modifier.padding(horizontal = 12.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (metric in choices) {
                    FilterChip(
                        selected = metric == effort,
                        onClick = { chosen = metric },
                        label = { Text(readings.getValue(metric).label) },
                        modifier = Modifier.semantics { role = Role.RadioButton },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    )
                }
            }
            InspectedValues(readings.values, inspected, duration, start)
            for (panel in panels) {
                val isHeartRate = panel === readings[RideMetric.HEART_RATE]
                if (isHeartRate) Text(panel.label, style = MaterialTheme.typography.labelLarge)
                ChartPanel(
                    reading = panel,
                    minimum = if (isHeartRate) panel.series.lowerTen() else 0.0,
                    color = if (isHeartRate) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    height = if (isHeartRate) 90.dp else 140.dp,
                    labelWidth = labelWidth,
                    startedAtMillis = start,
                    durationMillis = duration,
                    inspected = inspected,
                    onInspect = { inspected = it },
                    modifier = Modifier.testTag(if (isHeartRate) HEART_RATE_CHART_TAG else EFFORT_CHART_TAG),
                )
            }
            Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.width(labelWidth))
                Row(Modifier.weight(1f), Arrangement.SpaceBetween) {
                    Text(formatElapsed(0), style = MaterialTheme.typography.labelSmall)
                    Text(formatElapsed(duration), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/** Stands above the charts, where the hand does not cover it. */
@Composable
private fun InspectedValues(readings: Collection<MetricReading>, inspected: Long?, durationMillis: Long, startedAtMillis: Long) {
    val tolerance = inspectionTolerance(durationMillis)
    val values = readings.mapNotNull { reading -> inspected?.let { reading.series.valueAt(it, tolerance) }?.let { reading to it } }
    val text = when {
        inspected == null -> stringResource(R.string.chart_touch_hint)
        else -> (listOf(formatElapsed(inspected - startedAtMillis)) + values.map { (reading, value) -> reading.format(value) }.ifEmpty { listOf(stringResource(R.string.no_data)) }).joinToString(" · ")
    }
    val spokenTime = inspected?.let { rememberSpokenUnits().duration((it - startedAtMillis) / 1_000) }
    Text(
        text,
        modifier = Modifier.testTag(INSPECTED_VALUES_TAG).semantics {
            if (values.isNotEmpty()) contentDescription = values.joinToString(prefix = "$spokenTime: ") { (reading, value) -> reading.speak(value) }
        },
        // The charts below must not jump while a finger moves over them.
        minLines = if (largeText()) 3 else 1,
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun ChartPanel(
    reading: MetricReading,
    minimum: Double,
    color: Color,
    height: Dp,
    labelWidth: Dp,
    startedAtMillis: Long,
    durationMillis: Long,
    inspected: Long?,
    onInspect: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val cursorColor = MaterialTheme.colorScheme.onSurface
    val maximum = reading.series.maximum.coerceAtLeast(minimum + 1)
    val description = chartDescription(reading.series, startedAtMillis, startedAtMillis + durationMillis, reading.speak)
    Row(Modifier.fillMaxWidth().height(height).semantics(mergeDescendants = true) { contentDescription = "${reading.label}: $description" }) {
        Column(Modifier.width(labelWidth).fillMaxHeight().padding(end = 8.dp), Arrangement.SpaceBetween, Alignment.End) {
            Text(reading.format(maximum), style = MaterialTheme.typography.labelSmall)
            Text(reading.formatNumber(minimum), style = MaterialTheme.typography.labelSmall)
        }
        Canvas(modifier.weight(1f).fillMaxHeight().inspectable { onInspect(startedAtMillis + (it * durationMillis).toLong()) }) {
            drawSeries(reading.series.points, startedAtMillis, durationMillis, minimum, maximum, color, gridColor)
            if (inspected != null) {
                val x = (inspected - startedAtMillis).toFloat() / durationMillis * size.width
                drawLine(cursorColor, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
            }
        }
    }
}

/** Reports taps and sideways drags as a fraction of the width. Upward and downward drags still scroll the page. */
@Composable
private fun Modifier.inspectable(onInspect: (Float) -> Unit): Modifier {
    val report by rememberUpdatedState(onInspect)
    return this
        .pointerInput(Unit) { detectTapGestures { report((it.x / size.width).coerceIn(0f, 1f)) } }
        .pointerInput(Unit) {
            detectHorizontalDragGestures { change, _ ->
                change.consume()
                report((change.position.x / size.width).coerceIn(0f, 1f))
            }
        }
}

internal const val EFFORT_CHART_TAG = "effort_chart"
internal const val HEART_RATE_CHART_TAG = "heart_rate_chart"
internal const val INSPECTED_VALUES_TAG = "inspected_values"
