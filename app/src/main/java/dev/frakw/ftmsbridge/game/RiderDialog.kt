package dev.frakw.ftmsbridge.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import dev.frakw.ftmsbridge.R

/** The setting for the rider in the game, with the way to change it. */
internal class RiderSetting(val rider: Rider = Rider.COURIER, val onSelect: (Rider) -> Unit = {})

@Composable
internal fun RiderDialog(setting: RiderSetting, onDismiss: () -> Unit) {
    // Large names need the whole width.
    val columns = if (LocalDensity.current.fontScale > 1.3f) 1 else 2
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rider_title)) },
        text = {
            Column(Modifier.selectableGroup().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in Rider.entries.chunked(columns)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (rider in row) RiderCard(rider, rider == setting.rider, { setting.onSelect(rider) }, Modifier.weight(1f))
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun RiderCard(rider: Rider, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.semantics { role = Role.RadioButton },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.secondaryContainer else colors.surfaceContainerHighest,
        contentColor = if (selected) colors.onSecondaryContainer else colors.onSurface,
        border = if (selected) BorderStroke(3.dp, colors.primary) else null,
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
            RiderPicture(rider)
            Text(stringResource(rider.nameRes), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun RiderPicture(rider: Rider) {
    val picture = remember(rider) { riderPicture(rider).toImage() }
    // A whole number of display pixels for each pixel of the picture keeps them all the same size.
    val size = with(LocalDensity.current) { (PICTURE_SIZE * (96.dp.roundToPx() / PICTURE_SIZE).coerceAtLeast(1)).toDp() }
    Canvas(Modifier.size(size).clip(RoundedCornerShape(10.dp))) {
        drawImage(picture, dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()), filterQuality = FilterQuality.None)
    }
}

/** The [rider] on the bike in front of a plain evening sky. */
internal fun riderPicture(rider: Rider): PixelScreen {
    val screen = PixelScreen(PICTURE_SIZE, PICTURE_SIZE)
    screen.rect(0, 0, PICTURE_SIZE, PICTURE_SIZE, 0x7090b8)
    screen.rect(0, PICTURE_SIZE - 5, PICTURE_SIZE, 5, 0x4c7058)
    screen.cyclist(rider, PICTURE_SIZE / 2.0, PICTURE_SIZE - 6.0, Pose(0.0, 1.0, 0.3, 0.4, 50.0), ghost = false)
    return screen
}

private fun PixelScreen.toImage(): ImageBitmap {
    val opaque = IntArray(colors.size) { colors[it] or OPAQUE }
    return createBitmap(width, height).apply { setPixels(opaque, 0, width, 0, 0, width, height) }.asImageBitmap()
}

private const val PICTURE_SIZE = 54
