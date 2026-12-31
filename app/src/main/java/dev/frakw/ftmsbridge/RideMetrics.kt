package dev.frakw.ftmsbridge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import dev.frakw.ftmsbridge.accessibility.largeText
import dev.frakw.ftmsbridge.accessibility.rememberSpokenUnits
import dev.frakw.ftmsbridge.heartrate.rememberHeartRate
import dev.frakw.ftmsbridge.metrics.formatElapsed
import dev.frakw.ftmsbridge.model.BridgeState
import dev.frakw.ftmsbridge.model.WorkoutTarget
import dev.frakw.ftmsbridge.units.LocalUnits
import java.util.Locale

/** One measurement: [value] and [unit] are shown, [spoken] is what a screen reader says. */
private class Reading(
    val label: String,
    val value: String?,
    val unit: String?,
    val spoken: String?,
    val target: String? = null,
    val progress: Float? = null,
)

private class Readings(
    val speed: Reading,
    val cadence: Reading,
    val power: Reading,
    val heartRate: Reading?,
    val duration: Reading,
    val distance: Reading,
) {
    val measured get() = listOfNotNull(cadence, power, heartRate)
    val totals get() = listOf(duration, distance)
}

@Composable
private fun readings(state: BridgeState, seconds: Long, heartRate: Int?, target: WorkoutTarget? = null): Readings {
    val units = LocalUnits.current
    val spoken = rememberSpokenUnits()
    val locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())
    val latest = state.latest
    val targetText = target?.let { formatTarget(it, units) }
    val progress = target?.let { targetProgress(it, seconds, state.distanceMeters) }
    val timed = target is WorkoutTarget.Duration
    val measured = target is WorkoutTarget.Distance
    return Readings(
        speed = Reading(
            stringResource(R.string.speed),
            latest?.speedKph?.let { String.format(locale, "%.1f", units.speed(it)) },
            units.speedUnit,
            latest?.speedKph?.let(spoken::speed),
        ),
        cadence = Reading(
            stringResource(R.string.cadence),
            latest?.cadenceRpm?.let { String.format(locale, "%.0f", it) },
            "rpm",
            latest?.cadenceRpm?.let(spoken::cadence),
        ),
        power = Reading(stringResource(R.string.power), latest?.powerWatts?.toString(), "W", latest?.powerWatts?.let { spoken.power(it.toDouble()) }),
        heartRate = heartRate?.let {
            Reading(stringResource(R.string.heart_rate), it.toString(), "bpm", stringResource(R.string.spoken_heart_rate, it.toString()))
        },
        duration = Reading(
            stringResource(R.string.duration),
            formatElapsed(seconds * 1_000),
            null,
            spoken.duration(seconds),
            targetText.takeIf { timed },
            progress.takeIf { timed },
        ),
        distance = Reading(
            stringResource(R.string.distance),
            String.format(locale, "%.2f", units.distance(state.distanceMeters)),
            units.distanceUnit,
            spoken.distance(state.distanceMeters),
            targetText.takeIf { measured },
            progress.takeIf { measured },
        ),
    )
}

/** As low as its content, because it shares the scrolling start screen with other cards. */
@Composable
internal fun RideMetricGrid(state: BridgeState, duration: Long, heartRate: Int?) {
    val readings = readings(state, duration, heartRate, state.target)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricTile(readings.speed, Modifier.fillMaxWidth(), prominent = true)
        if (largeText()) {
            MetricList(readings)
        } else {
            MetricRow(readings.measured, Modifier.height(IntrinsicSize.Min))
            MetricRow(readings.totals, Modifier.height(IntrinsicSize.Min))
        }
    }
}

/** Fills the height it is given with numbers as large as possible, to be read from the saddle. */
@Composable
internal fun FullscreenMetricGrid(state: BridgeState, duration: Long, modifier: Modifier = Modifier) {
    val readings = readings(state, duration, rememberHeartRate(state.heartRate, state.latest))
    if (largeText()) {
        Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) { MetricList(readings) }
        return
    }
    BoxWithConstraints(modifier) {
        val width = maxWidth
        val together = listOf(readings.measured, readings.totals)
        val apart = listOfNotNull(listOf(readings.cadence, readings.power), readings.heartRate?.let(::listOf), readings.totals)
        val rows = listOf(together, apart).maxBy { rows -> numberSize(rows.first(), width, rowHeight(maxHeight, rows.size)).value }
        val height = rowHeight(maxHeight, rows.size)
        Column(verticalArrangement = Arrangement.spacedBy(TILE_GAP)) {
            for (row in rows) MetricRow(row, Modifier.height(height), numberSize(row, width, height))
        }
    }
}

private fun rowHeight(height: Dp, rows: Int): Dp = (height - TILE_GAP * (rows - 1)) / rows

/** The largest size at which every number of the [row] fits. All get the same one, so that the row looks calm. */
@Composable
private fun numberSize(row: List<Reading>, width: Dp, height: Dp): TextUnit = with(LocalDensity.current) {
    val narrow = row.size > 2
    val tile = (width - TILE_GAP * (row.size - 1)) / row.size - tilePadding(narrow) * 2 - NUMBER_MARGIN
    val widest = row.minOf { reading ->
        val unit = reading.unit?.let { UNIT_GAP + 9.dp * fontScale * it.length } ?: 0.dp
        (tile - unit) / reading.widthInEm()
    }
    val label = 20.dp * fontScale
    val highest = (height - VERTICAL_PADDING * 2 - NUMBER_MARGIN - label) / LINE_HEIGHT
    minOf(widest, highest).coerceIn(16.dp, 72.dp).toSp()
}

/** Counts at least three digits, or the numbers would shrink whenever the power passes 100 W. */
private fun Reading.widthInEm(): Float {
    val text = value.orEmpty()
    val digits = text.count(Char::isDigit)
    return maxOf(digits, 3) * 0.62f + (text.length - digits) * 0.32f
}

/** The tiles below each other, for large text. The caller scrolls. */
@Composable
internal fun MetricList(state: BridgeState, duration: Long) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    MetricList(readings(state, duration, rememberHeartRate(state.heartRate, state.latest)))
}

@Composable
private fun MetricList(readings: Readings) {
    for (reading in readings.totals + readings.measured) {
        MetricTile(reading, Modifier.fillMaxWidth())
    }
}

@Composable
private fun MetricRow(row: List<Reading>, modifier: Modifier, numberSize: TextUnit = TextUnit.Unspecified) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TILE_GAP)) {
        for (reading in row) {
            MetricTile(reading, Modifier.weight(1f).fillMaxHeight(), narrow = row.size > 2, numberSize = numberSize)
        }
    }
}

private fun tilePadding(narrow: Boolean): Dp = if (narrow) 6.dp else 12.dp

private val TILE_GAP = 10.dp
private val UNIT_GAP = 6.dp
private val VERTICAL_PADDING = 8.dp

/** Keeps the numbers away from the rounded edges. */
private val NUMBER_MARGIN = 8.dp
private const val LINE_HEIGHT = 1.2f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MetricTile(reading: Reading, modifier: Modifier, prominent: Boolean = false, narrow: Boolean = false, numberSize: TextUnit = TextUnit.Unspecified) {
    val progress = reading.progress
    val target = reading.target?.let {
        stringResource(if (progress != null && progress >= 1f) R.string.target_reached_value else R.string.target_value, it)
    }
    val description = listOfNotNull("${reading.label}: ${reading.spoken ?: stringResource(R.string.no_data)}", target).joinToString(", ")
    Card(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = description
            if (progress != null) progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
        },
        colors = CardDefaults.cardColors(
            containerColor = if (prominent) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        shape = if (prominent) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = tilePadding(narrow), vertical = VERTICAL_PADDING),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(reading.label, style = if (narrow) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge, softWrap = false)
            Row(horizontalArrangement = Arrangement.spacedBy(UNIT_GAP)) {
                val style = if (prominent) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineMedium
                Text(
                    reading.value ?: "—",
                    modifier = Modifier.alignByBaseline(),
                    style = if (numberSize.isSpecified) style.copy(fontSize = numberSize, lineHeight = numberSize * LINE_HEIGHT) else style,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif,
                    textAlign = TextAlign.Center,
                )
                reading.unit?.let { Text(it, style = MaterialTheme.typography.labelLarge, modifier = Modifier.alignByBaseline()) }
            }
            if (target != null && progress != null) {
                Text(target, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                LinearWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            }
        }
    }
}
