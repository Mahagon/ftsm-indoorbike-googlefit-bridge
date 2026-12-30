package dev.frakw.ftmsbridge.history

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.frakw.ftmsbridge.R

data class DeletionActions(
    val onDelete: () -> Unit = {},
    val onDeleteOnlyInApp: () -> Unit = {},
    val onCancel: () -> Unit = {},
)

@Composable
internal fun DeleteWorkoutDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.delete_workout_question)) },
    text = { Text(stringResource(R.string.delete_workout_text)) },
    confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete)) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
)

@Composable
internal fun DeletionFailedDialog(actions: DeletionActions) = AlertDialog(
    onDismissRequest = actions.onCancel,
    title = { Text(stringResource(R.string.delete_failed_title)) },
    text = { Text(stringResource(R.string.delete_failed_text)) },
    confirmButton = { TextButton(onClick = actions.onDeleteOnlyInApp) { Text(stringResource(R.string.delete_only_in_app)) } },
    dismissButton = { TextButton(onClick = actions.onCancel) { Text(stringResource(R.string.cancel)) } },
)
