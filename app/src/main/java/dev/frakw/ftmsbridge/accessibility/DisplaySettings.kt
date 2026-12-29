package dev.frakw.ftmsbridge.accessibility

import android.content.Context
import android.provider.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect

/** From this font scale on, screens give up side by side layouts and scroll instead. */
private const val LARGE_TEXT = 1.2f

@Composable
@ReadOnlyComposable
internal fun largeText(): Boolean = LocalDensity.current.fontScale >= LARGE_TEXT

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@ReadOnlyComposable
internal fun topBarHeight(): Dp = if (largeText()) 112.dp else TopAppBarDefaults.TopAppBarExpandedHeight

val LocalReducedMotion = staticCompositionLocalOf { false }

/** Follows the phone's "Remove animations" setting, which may change while the app is in the background. */
@Composable
internal fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    var reduced by remember { mutableStateOf(context.animationsRemoved()) }
    LifecycleResumeEffect(context) {
        reduced = context.animationsRemoved()
        onPauseOrDispose { }
    }
    return reduced
}

internal fun Context.animationsRemoved(): Boolean = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
