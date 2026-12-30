package dev.frakw.ftmsbridge.export

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import dev.frakw.ftmsbridge.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class ExportActions(
    val onShare: () -> Unit = {},
    val onSave: (startedAtMillis: Long) -> Unit = {},
)

@Composable
internal fun rememberExportActions(workoutId: String, export: RideExport): ExportActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(RideExport.MIME_TYPE)) { target ->
        if (target != null) {
            scope.launch {
                context.reportFailure {
                    export.save(workoutId, target)
                    toast(R.string.export_saved)
                }
            }
        }
    }
    return remember(workoutId, export, context) {
        ExportActions(
            onShare = { scope.launch { context.reportFailure { share(export, workoutId) } } },
            onSave = { startedAtMillis -> saveLauncher.launch(tcxFileName(startedAtMillis)) },
        )
    }
}

private suspend fun Context.share(export: RideExport, workoutId: String) {
    val uri = export.shareable(workoutId)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = RideExport.MIME_TYPE
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(send, getString(R.string.export_share)))
}

private suspend fun Context.reportFailure(action: suspend Context.() -> Unit) = try {
    action()
} catch (error: CancellationException) {
    throw error
} catch (_: Exception) {
    toast(R.string.export_failed)
}

private fun Context.toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
