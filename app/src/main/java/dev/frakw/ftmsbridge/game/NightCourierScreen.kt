package dev.frakw.ftmsbridge.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.frakw.ftmsbridge.FullscreenMetricGrid
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.accessibility.LocalReducedMotion
import dev.frakw.ftmsbridge.accessibility.rememberSpokenUnits
import dev.frakw.ftmsbridge.model.BridgeState
import dev.frakw.ftmsbridge.units.LocalUnits
import dev.frakw.ftmsbridge.units.UnitSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** The ride as a game. Sideways it fills the display; upright the live metrics stay visible below it. */
@Composable
internal fun NightCourierScreen(
    state: BridgeState,
    ride: CourierRide,
    onExit: () -> Unit,
    onShowMetrics: () -> Unit,
    onStop: () -> Unit,
    riderSetting: RiderSetting = RiderSetting(),
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(NIGHT)) {
        if (maxWidth > maxHeight) {
            SidewaysGame(state, ride, onExit, onShowMetrics, onStop, riderSetting)
        } else {
            UprightGame(state, ride, onExit, onShowMetrics, onStop, riderSetting)
        }
    }
}

@Composable
private fun SidewaysGame(
    state: BridgeState,
    ride: CourierRide,
    onExit: () -> Unit,
    onShowMetrics: () -> Unit,
    onStop: () -> Unit,
    riderSetting: RiderSetting,
) {
    var controlsVisible by remember { mutableStateOf(true) }
    var taps by remember { mutableIntStateOf(0) }
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(taps, controlsVisible) {
        // Android lets people ask for more time to act.
        val controlsMillis = accessibility?.calculateRecommendedTimeoutMillis(CONTROLS_MILLIS, containsIcons = true, containsText = true, containsControls = true)
            ?: CONTROLS_MILLIS
        if (controlsVisible) {
            delay(controlsMillis)
            controlsVisible = false
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = stringResource(R.string.courier_show_controls),
            ) {
                taps++
                controlsVisible = !controlsVisible
            },
    ) {
        GameCanvas(state, ride, riderSetting.rider, sideways = true, Modifier.fillMaxSize())
        AnimatedVisibility(controlsVisible, Modifier.align(Alignment.Center), enter = fadeIn(), exit = fadeOut()) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                GameControls(onExit, onShowMetrics, riderSetting)
                StopButton(state, onStop, Modifier.heightIn(min = 56.dp))
            }
        }
    }
}

@Composable
private fun UprightGame(
    state: BridgeState,
    ride: CourierRide,
    onExit: () -> Unit,
    onShowMetrics: () -> Unit,
    onStop: () -> Unit,
    riderSetting: RiderSetting,
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    val seconds = state.startedAt?.let { (now - it.toEpochMilli()).coerceAtLeast(0) / 1_000 } ?: 0
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), Arrangement.spacedBy(12.dp, Alignment.End)) {
            GameControls(onExit, onShowMetrics, riderSetting)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val scale = max(1, constraints.maxWidth / UPRIGHT_WIDTH)
            val height = with(LocalDensity.current) { (CourierRenderer.HEIGHT * scale).toDp() }
            GameCanvas(state, ride, riderSetting.rider, sideways = false, Modifier.fillMaxWidth().height(height))
        }
        FullscreenMetricGrid(state, seconds, Modifier.fillMaxWidth().weight(1f).padding(horizontal = 12.dp))
        StopButton(state, onStop, Modifier.fillMaxWidth().padding(horizontal = 12.dp).heightIn(min = 64.dp))
    }
}

@Composable
private fun GameControls(onExit: () -> Unit, onShowMetrics: () -> Unit, riderSetting: RiderSetting) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (choosing) RiderDialog(riderSetting) { choosing = false }
    FilledTonalIconButton(onClick = { choosing = true }) {
        Icon(Icons.Rounded.Face, contentDescription = stringResource(R.string.rider_title))
    }
    FilledTonalIconButton(onClick = onShowMetrics) {
        Icon(Icons.Rounded.Speed, contentDescription = stringResource(R.string.courier_show_metrics))
    }
    FilledTonalIconButton(onClick = onExit) {
        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.exit_fullscreen))
    }
}

@Composable
private fun StopButton(state: BridgeState, onStop: () -> Unit, modifier: Modifier) {
    Button(
        onClick = onStop,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Icon(Icons.Rounded.Stop, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(if (state.monitoringEnabled) R.string.finish_now else R.string.stop_save))
    }
}

@Composable
private fun GameCanvas(state: BridgeState, ride: CourierRide, rider: Rider, sideways: Boolean, modifier: Modifier) {
    val latest by rememberUpdatedState(state)
    val locale = Locale.forLanguageTag(LocalLocale.current.toLanguageTag())
    val units = LocalUnits.current
    val text = courierText(ride, locale, units)
    val description = gameDescription(state, ride)
    val still = LocalReducedMotion.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val cutout = WindowInsets.displayCutout
    BoxWithConstraints(modifier.clipToBounds().semantics { contentDescription = description }) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val inset = if (sideways) max(cutout.getLeft(density, direction), cutout.getRight(density, direction)) else 0
        val surface = remember(width, height, inset, text, rider) { GameSurface(width, height, inset, sideways, text, rider) }
        val game = remember(ride) { CourierGame(ride, latest.bikeInput(System.currentTimeMillis())) }
        var frame by remember(surface) { mutableStateOf(surface.blank) }
        LaunchedEffect(surface, game, lifecycle, units, still) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                withContext(Dispatchers.Default) {
                    var previous = System.nanoTime()
                    while (isActive) {
                        val started = System.nanoTime()
                        val input = latest.bikeInput(System.currentTimeMillis())
                        var seconds = ((started - previous) / 1e9).coerceAtMost(if (still) LONGEST_STILL else LONGEST_STEP)
                        while (seconds > 0) {
                            game.step(seconds.coerceAtMost(LONGEST_STEP), input)
                            seconds -= LONGEST_STEP
                        }
                        previous = started
                        frame = surface.draw(game, latest.hud(game, input, locale, sideways, units), still)
                        val spent = (System.nanoTime() - started) / 1_000_000
                        delay(((if (still) STILL_FRAME_MILLIS else FRAME_MILLIS) - spent).coerceAtLeast(1))
                    }
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            drawImage(
                image = frame,
                dstOffset = IntOffset(0, height - surface.scaledHeight),
                dstSize = IntSize(surface.scaledWidth, surface.scaledHeight),
                filterQuality = FilterQuality.None,
            )
        }
    }
}

/** Scales the game by a whole number so every pixel has the same size. Rows that do not fit are cut off at the top. */
private class GameSurface(width: Int, height: Int, inset: Int, sideways: Boolean, text: CourierText, rider: Rider) {
    private val scale = if (sideways) ceilDiv(height, CourierRenderer.HEIGHT) else max(1, width / UPRIGHT_WIDTH)
    private val screen = PixelScreen(max(1, ceilDiv(width, scale)), CourierRenderer.HEIGHT)
    private val renderer = CourierRenderer(
        screen = screen,
        text = text,
        margin = if (sideways) max(ROUNDED_CORNER, ceilDiv(inset, scale) + 2) else 6,
        cropTop = (ceilDiv(CourierRenderer.HEIGHT * scale - height, scale)).coerceAtLeast(0),
        rider = rider,
    )

    // The display may still read the last frames, so they are not drawn over straight away.
    private val bitmaps = List(3) { createBitmap(screen.width, screen.height) }
    private val images = bitmaps.map { it.asImageBitmap() }
    private val opaque = IntArray(screen.colors.size)
    private var turn = 0

    val scaledWidth = screen.width * scale
    val scaledHeight = screen.height * scale
    val blank get() = images[0]

    fun draw(game: CourierGame, hud: CourierHud, still: Boolean) = run {
        if (still) renderer.renderStill(game, hud) else renderer.render(game, hud)
        for (i in opaque.indices) opaque[i] = screen.colors[i] or OPAQUE
        turn = (turn + 1) % bitmaps.size
        bitmaps[turn].setPixels(opaque, 0, screen.width, 0, 0, screen.width, screen.height)
        images[turn]
    }

    private fun ceilDiv(value: Int, by: Int) = max(1, -Math.floorDiv(-value, by))
}

internal fun BridgeState.bikeInput(nowMillis: Long): BikeInput {
    val sample = latest?.takeIf { nowMillis - it.timestamp.toEpochMilli() < STALE_MILLIS }
    return BikeInput(
        distanceMeters = distanceMeters,
        elapsedSeconds = startedAt?.let { (nowMillis - it.toEpochMilli()).coerceAtLeast(0) / 1_000.0 } ?: 0.0,
        speedKph = sample?.speedKph,
        cadenceRpm = sample?.cadenceRpm,
        powerWatts = sample?.powerWatts,
        heartRateBpm = heartRate.bpmAt(nowMillis, latest),
    )
}

internal fun BridgeState.hud(game: CourierGame, input: BikeInput, locale: Locale, sideways: Boolean, units: UnitSystem): CourierHud {
    val seconds = input.elapsedSeconds.toInt()
    val clock = "%d:%02d".format(seconds / 60, seconds % 60)
    // Upright, the metric tiles below the game already show these numbers.
    if (!sideways) return CourierHud(clock, distance = "", stats = "", gap = "")
    val stats = listOfNotNull(
        input.speedKph?.let { units.formatSpeed(it, locale).uppercase(Locale.ROOT) },
        // The heart needs the room, and the rider feels the cadence anyway.
        input.cadenceRpm?.takeIf { input.heartRateBpm == null }?.let { "%d RPM".format(it.roundToInt()) },
        input.powerWatts?.let { "$it W" },
    )
    return CourierHud(
        clock = clock,
        distance = units.formatDistance(distanceMeters, locale).uppercase(Locale.ROOT),
        stats = stats.joinToString("  "),
        gap = units.formatShortDistance(game.rideMeters - game.ghostMeters, locale, signed = true).uppercase(Locale.ROOT),
        heartRate = input.heartRateBpm?.toString().orEmpty(),
    )
}

@Composable
private fun gameDescription(state: BridgeState, ride: CourierRide): String {
    val spoken = rememberSpokenUnits()
    val seconds = state.startedAt?.let { (System.currentTimeMillis() - it.toEpochMilli()).coerceAtLeast(0) / 1_000.0 } ?: 0.0
    val gap = state.distanceMeters - ride.ghost.distanceAfter(seconds)
    val place = stringResource(if (gap >= 0) R.string.spoken_ahead_of_ghost else R.string.spoken_behind_ghost, spoken.shortDistance(abs(gap)))
    return listOf(stringResource(R.string.courier_game_description), spoken.distance(state.distanceMeters), place).joinToString(". ")
}

@Composable
private fun courierText(ride: CourierRide, locale: Locale, units: UnitSystem): CourierText {
    val names = LANDSCAPES.map { stringResource(it.nameRes).uppercase(locale) }
    val ghostBeaten = stringResource(R.string.courier_ghost_beaten).uppercase(locale)
    val delivered = stringResource(R.string.courier_delivered).uppercase(locale)
    val goal = stringResource(R.string.courier_goal, units.formatDistance(ride.ghost.distanceMeters, locale)).uppercase(locale)
    return remember(names, ghostBeaten, delivered, goal, units) { CourierText(names, ghostBeaten, delivered, goal, units) }
}

private val NIGHT = Color(0xff0a1424)
internal const val OPAQUE = 0xff000000.toInt()
private const val UPRIGHT_WIDTH = 216
private const val ROUNDED_CORNER = 12
private const val FRAME_MILLIS = 33L
private const val STILL_FRAME_MILLIS = 1_000L
private const val LONGEST_STEP = 0.1
private const val LONGEST_STILL = 2.0
private const val STALE_MILLIS = 5_000L
private const val CONTROLS_MILLIS = 4_000L
