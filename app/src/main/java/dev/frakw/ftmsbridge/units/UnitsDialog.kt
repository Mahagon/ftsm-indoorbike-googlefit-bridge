package dev.frakw.ftmsbridge.units

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.frakw.ftmsbridge.R

@Composable
internal fun UnitsDialog(current: UnitPreference, onSelect: (UnitPreference) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.units)) },
        text = {
            Column(Modifier.selectableGroup()) {
                for (choice in UnitPreference.entries) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .selectable(selected = choice == current, role = Role.RadioButton) { onSelect(choice) },
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = choice == current, onClick = null)
                        Column {
                            Text(stringResource(choice.label()), style = MaterialTheme.typography.bodyLarge)
                            if (choice == UnitPreference.AUTOMATIC) {
                                Text(stringResource(R.string.units_automatic_hint), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

private fun UnitPreference.label(): Int = when (this) {
    UnitPreference.AUTOMATIC -> R.string.units_automatic
    UnitPreference.KILOMETERS -> R.string.kilometers
    UnitPreference.MILES -> R.string.miles
}
