package dev.frakw.ftmsbridge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.unit.dp
import dev.frakw.ftmsbridge.accessibility.largeText
import dev.frakw.ftmsbridge.accessibility.rememberSpokenUnits
import dev.frakw.ftmsbridge.heartrate.rememberHeartRate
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
)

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
            "%02d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60),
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

@Composable
internal fun RideMetricGrid(state: BridgeState, duration: Long, heartRate: Int?) {
    val readings = readings(state, duration, heartRate, state.target)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricTile(readings.speed, Modifier.fillMaxWidth().heightIn(min = 156.dp), prominent = true)
        if (largeText()) {
            MetricList(readings)
        } else {
            MetricPair(readings.cadence, readings.power, Modifier.height(126.dp))
            readings.heartRate?.let { MetricTile(it, Modifier.fillMaxWidth().height(126.dp)) }
            MetricPair(readings.duration, readings.distance, Modifier.height(138.dp))
        }
    }
}

@Composable
internal fun FullscreenMetricGrid(state: BridgeState, duration: Long, modifier: Modifier = Modifier) {
    val readings = readings(state, duration, rememberHeartRate(state.heartRate, state.latest))
    if (largeText()) {
        Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) { MetricList(readings) }
        return
    }
    BoxWithConstraints(modifier) {
        // Sideways there is no height for a third row, so the heart rate shares the first one.
        val threeRows = readings.heartRate != null && maxHeight >= 330.dp
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricPair(readings.cadence, readings.power, Modifier.weight(1f), readings.heartRate.takeUnless { threeRows })
            if (threeRows) MetricTile(readings.heartRate, Modifier.fillMaxWidth().weight(1f))
            MetricPair(readings.duration, readings.distance, Modifier.weight(1f))
        }
    }
}

/** The tiles below each other, for large text. The caller scrolls. */
@Composable
internal fun MetricList(state: BridgeState, duration: Long) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    MetricList(readings(state, duration, rememberHeartRate(state.heartRate, state.latest)))
}

@Composable
private fun MetricList(readings: Readings) {
    for (reading in listOfNotNull(readings.duration, readings.distance, readings.cadence, readings.power, readings.heartRate)) {
        MetricTile(reading, Modifier.fillMaxWidth())
    }
}

@Composable
private fun MetricPair(first: Reading, second: Reading, modifier: Modifier, third: Reading? = null) {
    val padding = if (third != null) 6.dp else 16.dp
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for (reading in listOfNotNull(first, second, third)) {
            MetricTile(reading, Modifier.weight(1f).fillMaxHeight(), padding = padding)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MetricTile(reading: Reading, modifier: Modifier, prominent: Boolean = false, padding: Dp = 16.dp) {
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
            modifier = Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(reading.label, style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    reading.value ?: "—",
                    style = if (prominent) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif,
                    textAlign = TextAlign.Center,
                )
                reading.unit?.let { Text(it, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 5.dp)) }
            }
            if (target != null && progress != null) {
                Text(target, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                LinearWavyProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            }
        }
    }
}
