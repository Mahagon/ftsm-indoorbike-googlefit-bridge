package dev.frakw.ftmsbridge.heartrate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.model.IndoorBikeSample
import kotlinx.coroutines.delay

/** [onOpen] returns false if the setup cannot open yet, for example while a permission is missing. */
internal class HeartRateActions(
    val onOpen: () -> Boolean = { true },
    val onClose: () -> Unit = {},
    val onScan: () -> Unit = {},
    val onSelect: (HeartRateSensor) -> Unit = {},
    val onForget: () -> Unit = {},
)

/** The current heart rate from the sensor or else the [bike], which disappears by itself when they fall silent. */
@Composable
internal fun rememberHeartRate(state: HeartRateState, bike: IndoorBikeSample? = null): Int? {
    val measuredAtMillis = maxOf(state.measuredAtMillis, bike?.timestamp?.toEpochMilli() ?: 0)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(measuredAtMillis) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    // The clock above can lag behind a measurement that has just arrived.
    return state.bpmAt(maxOf(now, measuredAtMillis), bike)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HeartRateSheet(state: HeartRateState, actions: HeartRateActions, onDismiss: () -> Unit) {
    DisposableEffect(Unit) { onDispose(actions.onClose) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.heart_rate_monitor), style = MaterialTheme.typography.headlineSmall)
            val sensor = state.sensor
            if (state.status == HeartRateStatus.SCANNING || sensor == null) {
                SensorSearch(state, actions)
            } else {
                SelectedSensor(sensor, state, actions)
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun SensorSearch(state: HeartRateState, actions: HeartRateActions) {
    Text(stringResource(R.string.heart_rate_setup_hint), style = MaterialTheme.typography.bodyMedium)
    if (state.status == HeartRateStatus.SCANNING) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
    } else {
        Button(onClick = actions.onScan, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.scan)) }
    }
    for (found in state.found) {
        ElevatedCard(onClick = { actions.onSelect(found) }, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(18.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                Icon(Icons.Rounded.MonitorHeart, contentDescription = null)
                Text(found.name, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun SelectedSensor(sensor: HeartRateSensor, state: HeartRateState, actions: HeartRateActions) {
    val bpm = rememberHeartRate(state)
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(18.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Icon(Icons.Rounded.MonitorHeart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(sensor.name, style = MaterialTheme.typography.titleMedium)
                val connected = state.status == HeartRateStatus.CONNECTED
                Text(
                    stringResource(if (connected) R.string.heart_rate_connected else R.string.connection_connecting),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (bpm != null) Text("$bpm bpm", style = MaterialTheme.typography.headlineSmall)
        }
    }
    Text(stringResource(R.string.heart_rate_with_bike), style = MaterialTheme.typography.bodyMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = actions.onScan, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.heart_rate_change)) }
        OutlinedButton(onClick = actions.onForget, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.heart_rate_forget)) }
    }
}
