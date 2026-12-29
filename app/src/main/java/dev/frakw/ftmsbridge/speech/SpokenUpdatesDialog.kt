package dev.frakw.ftmsbridge.speech

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.units.LocalUnits

class SpokenUpdateSetting(val enabled: Boolean = false, val onChange: (Boolean) -> Unit = {})

@Composable
internal fun SpokenUpdatesDialog(setting: SpokenUpdateSetting, onDismiss: () -> Unit) {
    val context = LocalContext.current
    SpokenUpdatesDialog(setting, remember(context) { PhoneVoice(context) }, onDismiss)
}

@Composable
internal fun SpokenUpdatesDialog(setting: SpokenUpdateSetting, voice: Voice, onDismiss: () -> Unit) {
    val status by voice.status.collectAsStateWithLifecycle()
    val example = LocalResources.current.announcement(mark = 3, seconds = 500, averageKph = 21.6, LocalUnits.current)
    DisposableEffect(voice) {
        voice.prepare()
        onDispose(voice::release)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.spoken_updates)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .toggleable(value = setting.enabled, role = Role.Switch) {
                            setting.onChange(it)
                            if (it) voice.say(example)
                        },
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.spoken_updates_switch),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Switch(checked = setting.enabled, onCheckedChange = null)
                }
                Text(stringResource(R.string.spoken_updates_hint))
                if (status == VoiceStatus.UNAVAILABLE) {
                    Text(stringResource(R.string.spoken_updates_no_voice), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
        dismissButton = {
            TextButton(onClick = { voice.say(example) }, enabled = status != VoiceStatus.UNAVAILABLE) {
                Text(stringResource(R.string.spoken_updates_try))
            }
        },
    )
}
