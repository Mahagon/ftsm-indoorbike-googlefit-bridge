package dev.frakw.ftmsbridge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.frakw.ftmsbridge.data.WorkoutEntity
import dev.frakw.ftmsbridge.data.target
import dev.frakw.ftmsbridge.model.WorkoutTarget
import dev.frakw.ftmsbridge.units.LocalUnits
import dev.frakw.ftmsbridge.units.UnitSystem
import java.util.Locale

internal enum class TargetKind { DURATION, DISTANCE }

internal fun parseTarget(kind: TargetKind, input: String, units: UnitSystem): WorkoutTarget? = when (kind) {
    TargetKind.DURATION -> input.trim().toLongOrNull()
        ?.takeIf { it in 1..Long.MAX_VALUE / 60 }
        ?.let { WorkoutTarget.Duration(it * 60) }

    TargetKind.DISTANCE -> input.trim().replace(',', '.').toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0 && it <= Double.MAX_VALUE / 10_000 }
        ?.let { WorkoutTarget.Distance(units.toMeters(it)) }
}

internal fun targetProgress(target: WorkoutTarget?, durationSeconds: Long, distanceMeters: Double): Float? = when (target) {
    is WorkoutTarget.Duration -> (durationSeconds.toDouble() / target.seconds).toFloat().coerceIn(0f, 1f)
    is WorkoutTarget.Distance -> (distanceMeters / target.meters).toFloat().coerceIn(0f, 1f)
    null -> null
}

internal fun targetReached(workout: WorkoutEntity): Boolean? = when (val target = workout.target()) {
    is WorkoutTarget.Duration -> workout.endedAtMillis?.let { end ->
        (end - workout.startedAtMillis).coerceAtLeast(0) / 1_000 >= target.seconds
    }

    is WorkoutTarget.Distance -> workout.distanceMeters >= target.meters

    null -> null
}

internal fun formatTarget(target: WorkoutTarget, units: UnitSystem): String = when (target) {
    is WorkoutTarget.Duration -> "${target.seconds / 60} min"
    is WorkoutTarget.Distance -> units.formatDistance(target.meters, Locale.getDefault())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TargetEditor(current: WorkoutTarget?, onTargetChanged: (WorkoutTarget?) -> Unit) {
    val units = LocalUnits.current
    var kind by rememberSaveable { mutableStateOf(current.kind()) }
    var input by rememberSaveable { mutableStateOf(current.inputValue(units)) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(current, units) {
        if (current != null) {
            kind = current.kind()
            input = current.inputValue(units)
            invalid = false
        }
    }
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.session_target), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.target_next_only), style = MaterialTheme.typography.bodySmall)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = kind == TargetKind.DURATION,
                    onClick = {
                        kind = TargetKind.DURATION
                        input = ""
                        invalid = false
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text(stringResource(R.string.duration)) }
                SegmentedButton(
                    selected = kind == TargetKind.DISTANCE,
                    onClick = {
                        kind = TargetKind.DISTANCE
                        input = ""
                        invalid = false
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text(stringResource(R.string.distance)) }
            }
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    invalid = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = {
                    val distance = if (units == UnitSystem.IMPERIAL) R.string.miles else R.string.kilometers
                    Text(stringResource(if (kind == TargetKind.DURATION) R.string.minutes else distance))
                },
                suffix = { Text(if (kind == TargetKind.DURATION) stringResource(R.string.minutes_short) else units.distanceUnit) },
                singleLine = true,
                isError = invalid,
                supportingText = if (invalid) {
                    { Text(stringResource(if (kind == TargetKind.DURATION) R.string.invalid_minutes else R.string.invalid_distance)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (kind == TargetKind.DURATION) KeyboardType.Number else KeyboardType.Decimal,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val target = parseTarget(kind, input, units)
                        invalid = target == null
                        if (target != null) onTargetChanged(target)
                    },
                ) { Text(stringResource(if (current == null) R.string.set_target else R.string.update_target)) }
                if (current != null) {
                    TextButton(
                        onClick = {
                            input = ""
                            invalid = false
                            onTargetChanged(null)
                        },
                    ) { Text(stringResource(R.string.clear)) }
                }
            }
        }
    }
}

private fun WorkoutTarget?.kind() = if (this is WorkoutTarget.Distance) TargetKind.DISTANCE else TargetKind.DURATION

private fun WorkoutTarget?.inputValue(units: UnitSystem): String = when (this) {
    is WorkoutTarget.Duration -> (seconds / 60).toString()
    is WorkoutTarget.Distance -> String.format(Locale.US, "%.2f", units.distance(meters)).trimEnd('0').trimEnd('.')
    null -> ""
}
