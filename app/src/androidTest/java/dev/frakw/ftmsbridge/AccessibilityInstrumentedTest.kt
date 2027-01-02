package dev.frakw.ftmsbridge

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.then
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.frakw.ftmsbridge.accessibility.LocalReducedMotion
import dev.frakw.ftmsbridge.accessibility.SpokenUnits
import dev.frakw.ftmsbridge.data.MetricSummary
import dev.frakw.ftmsbridge.data.WorkoutEntity
import dev.frakw.ftmsbridge.game.CourierRide
import dev.frakw.ftmsbridge.game.CourierSummary
import dev.frakw.ftmsbridge.game.CourierSummaryScreen
import dev.frakw.ftmsbridge.game.Ghost
import dev.frakw.ftmsbridge.game.NightCourierScreen
import dev.frakw.ftmsbridge.game.RiderDialog
import dev.frakw.ftmsbridge.game.RiderSetting
import dev.frakw.ftmsbridge.heartrate.HeartRateState
import dev.frakw.ftmsbridge.history.DeleteWorkoutDialog
import dev.frakw.ftmsbridge.history.DeletionActions
import dev.frakw.ftmsbridge.history.DeletionFailedDialog
import dev.frakw.ftmsbridge.history.HealthVerificationState
import dev.frakw.ftmsbridge.history.HistoryScreen
import dev.frakw.ftmsbridge.history.WorkoutDetailScreen
import dev.frakw.ftmsbridge.history.WorkoutDetails
import dev.frakw.ftmsbridge.history.WorkoutPage
import dev.frakw.ftmsbridge.metrics.MetricPoint
import dev.frakw.ftmsbridge.metrics.MetricSeries
import dev.frakw.ftmsbridge.metrics.WorkoutMetricSnapshot
import dev.frakw.ftmsbridge.model.BridgeState
import dev.frakw.ftmsbridge.model.ConnectionState
import dev.frakw.ftmsbridge.model.DiscoveredBike
import dev.frakw.ftmsbridge.model.IndoorBikeSample
import dev.frakw.ftmsbridge.progress.ProgressScreen
import dev.frakw.ftmsbridge.progress.rideProgress
import dev.frakw.ftmsbridge.retention.RetentionScreen
import dev.frakw.ftmsbridge.retention.RetentionStatus
import dev.frakw.ftmsbridge.speech.SpokenUpdateSetting
import dev.frakw.ftmsbridge.speech.SpokenUpdatesDialog
import dev.frakw.ftmsbridge.speech.Voice
import dev.frakw.ftmsbridge.speech.VoiceStatus
import dev.frakw.ftmsbridge.units.UnitPreference
import dev.frakw.ftmsbridge.units.UnitSystem
import dev.frakw.ftmsbridge.units.UnitsDialog
import dev.frakw.ftmsbridge.update.ReleaseInfo
import dev.frakw.ftmsbridge.update.UpdateStatus
import dev.frakw.ftmsbridge.update.UpdateUiState
import dev.frakw.ftmsbridge.update.VersionNotes
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Every screen must stay readable with large text and pass Google's accessibility checks. */
@RunWith(AndroidJUnit4::class)
class AccessibilityInstrumentedTest {
    @get:Rule
    val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun home() = assertReadable(2f) { Home(ride()) }

    @Test
    fun homeDisconnected() = assertReadable(2f) { Home(BridgeState()) }

    @Test
    fun homeAtNormalSize() = assertReadable(1f) { Home(ride()) }

    @Test
    fun updateCard() = assertReadable(2f) { Home(BridgeState(), UPDATE) }

    @Test
    fun updateCardOnSmallPhoneInGerman() {
        assertReadable(1.15f, SMALL) { German { Home(BridgeState(), UPDATE) } }
        compose.onNodeWithText("Zweiter Punkt mit etwas mehr Text, damit er über mehrere Zeilen geht").assertIsDisplayed()
        compose.onNodeWithText("First point").assertDoesNotExist()
    }

    @Test
    fun updateCardListsSkippedVersions() {
        val changes = (5 downTo 1).map { VersionNotes("v1.2.$it", "- Point of $it") }
        val update = UPDATE.copy(release = UPDATE.release?.copy(changes = changes))
        assertReadable(1f) { Home(BridgeState(), update) }
        compose.onNodeWithText(context.getString(R.string.update)).assertIsDisplayed()
        for (version in 3..5) compose.onNodeWithText("Point of $version").assertIsDisplayed()
        compose.onNodeWithText("Point of 2").assertDoesNotExist()
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.show_older_versions, 2, 2)).performClick()
        for (version in 1..5) compose.onNodeWithText("1.2.$version").assertIsDisplayed()
        compose.onNodeWithText("Point of 1").assertIsDisplayed()
    }

    @Test
    fun liveDataUpright() = assertReadable(2f) { LiveData() }

    @Test
    fun liveDataSideways() = assertReadable(2f, SIDEWAYS) { LiveData() }

    @Test
    fun liveDataUprightSlightlyLarger() = assertReadable(1.15f) { LiveData() }

    @Test
    fun liveDataSidewaysSlightlyLarger() = assertReadable(1.15f, SIDEWAYS) { LiveData() }

    @Test
    fun liveDataOnSmallPhoneInGerman() = assertReadable(1.15f, SMALL) { German { LiveData() } }

    @Test
    fun homeOnSmallPhoneInGerman() = assertReadable(1.15f, SMALL) { German { Home(ride()) } }

    @Test
    fun liveDataAtNormalSize() = assertReadable(1f) { LiveData() }

    @Test
    fun gameUpright() = assertReadable(2f) { Game() }

    @Test
    fun gameSideways() = assertReadable(2f, SIDEWAYS) { Game() }

    @Test
    fun gameSummary() = assertReadable(2f) { CourierSummaryScreen(CourierSummary(2_400.0, 3_900.0, 9, GHOST)) {} }

    @Test
    fun history() = assertReadable(2f) { HistoryScreen(WorkoutPage(listOf(WORKOUT), hasMore = true, isLoading = false), {}, {}, {}) }

    @Test
    fun progress() = assertReadable(2f) {
        val rides = listOf(WORKOUT, WORKOUT.copy(id = "stronger", powerWatts = MetricSummary(150.0, 300.0)))
        ProgressScreen(rideProgress(rides, LocalDate.of(2026, 12, 30), ZoneOffset.UTC, DayOfWeek.MONDAY), {}, {})
    }

    @Test
    fun workoutDetails() = assertReadable(2f) {
        val series = requireNotNull(ride().workoutMetrics.speedKph)
        WorkoutDetailScreen(WorkoutDetails(WORKOUT, true, series, series, series, series), HealthVerificationState.Idle, {}, {}, {})
    }

    @Test
    fun workoutDetailsAtNormalSize() = assertReadable(1f) {
        val series = requireNotNull(ride().workoutMetrics.speedKph)
        WorkoutDetailScreen(WorkoutDetails(WORKOUT, true, series, series, series, series), HealthVerificationState.Idle, {}, {}, {})
    }

    @Test
    fun workoutDetailsOnSmallPhoneInGerman() = assertReadable(1.15f, SMALL) {
        val series = requireNotNull(ride().workoutMetrics.speedKph)
        German { WorkoutDetailScreen(WorkoutDetails(WORKOUT, true, series, series, series, series), HealthVerificationState.Idle, {}, {}, {}) }
    }

    @Test
    fun workoutDetailsWithoutSamples() = assertReadable(2f) {
        val summary = MetricSeries(150.0, 200.0, emptyList())
        val failed = WORKOUT.copy(syncError = "Permission denied", caloriesKcal = 245.0)
        WorkoutDetailScreen(WorkoutDetails(failed, false, summary, summary, summary, summary), HealthVerificationState.Idle, {}, {}, {})
    }

    @Test
    fun deleteWorkout() = assertReadable(2f) { DeleteWorkoutDialog({}, {}) }

    @Test
    fun deleteWorkoutFailed() = assertReadable(2f) { DeletionFailedDialog(DeletionActions()) }

    @Test
    fun units() = assertReadable(2f) { UnitsDialog(UnitPreference.AUTOMATIC, {}, {}) }

    @Test
    fun riders() = assertReadable(2f) { RiderDialog(RiderSetting()) {} }

    @Test
    fun spokenUpdates() = assertReadable(2f) { SpokenUpdatesDialog(SpokenUpdateSetting(enabled = true), FakeVoice(VoiceStatus.UNAVAILABLE)) {} }

    @Test
    fun spokenUpdatesPlayAnExampleWhenTurnedOn() {
        val voice = FakeVoice(VoiceStatus.READY)
        var enabled by mutableStateOf(false)
        show(1f, UPRIGHT) { SpokenUpdatesDialog(SpokenUpdateSetting(enabled) { enabled = it }, voice) {} }
        compose.onNodeWithText(context.getString(R.string.spoken_updates_switch)).assertIsOff().performClick()
        compose.onNodeWithText(context.getString(R.string.spoken_updates_switch)).assertIsOn()
        assertEquals(1, voice.said)
        compose.onNodeWithText(context.getString(R.string.spoken_updates_try)).performClick()
        assertEquals(2, voice.said)
        compose.onNodeWithText(context.getString(R.string.spoken_updates_no_voice)).assertDoesNotExist()
    }

    @Test
    fun target() = assertReadable(2f) { TargetEditor(null) {} }

    @Test
    fun retention() = assertReadable(2f) { RetentionScreen(RetentionStatus(loading = false), {}, {}) }

    @Test
    fun tilesAreReadAsOneSentence() {
        show(1f, UPRIGHT) { LiveData() }
        val spoken = SpokenUnits(context.resources.configuration.locales[0], UnitSystem.METRIC)
        for ((label, value) in listOf(
            R.string.speed to spoken.speed(23.6),
            R.string.cadence to spoken.cadence(88.0),
            R.string.power to spoken.power(146.0),
            R.string.distance to spoken.distance(4_640.0),
            R.string.heart_rate to context.getString(R.string.spoken_heart_rate, "128"),
        )) {
            compose.onNodeWithContentDescription("${context.getString(label)}: $value").assertIsDisplayed()
        }
    }

    @Test
    fun missingValueIsSaid() {
        show(1f, UPRIGHT) { ExpressiveFullscreenMetricsScreen(ride().copy(latest = null), {}, {}) }
        compose.onNodeWithContentDescription("${context.getString(R.string.power)}: ${context.getString(R.string.no_data)}").assertIsDisplayed()
    }

    @Test
    fun gameStandsStillWhenAnimationsAreRemoved() {
        show(1f, SIDEWAYS) { CompositionLocalProvider(LocalReducedMotion provides true) { Game() } }
        Thread.sleep(1_500)
        compose.mainClock.advanceTimeBy(6_000)
        val before = scenery()
        Thread.sleep(2_500)
        compose.mainClock.advanceTimeBy(100)
        assertArrayEquals(before, scenery())
    }

    /** The middle of the picture, without the numbers at the top and bottom. */
    private fun scenery(): IntArray {
        val picture = compose.onRoot().captureToImage().toPixelMap()
        val rows = picture.height * 2 / 5 until picture.height * 7 / 10
        return rows.flatMap { y -> (0 until picture.width step 3).map { x -> picture[x, y].toArgb() } }.toIntArray()
    }

    /** German words are longer, for example "Trittfrequenz". */
    @Composable
    private fun German(content: @Composable () -> Unit) = DeviceConfigurationOverride(DeviceConfigurationOverride.Locales(LocaleList("de-DE")), content)

    @Composable
    private fun LiveData() = ExpressiveFullscreenMetricsScreen(ride(), {}, {}, {})

    @Composable
    private fun Game() = NightCourierScreen(ride(), CourierRide("ride", 0.0, GHOST), {}, {}, {})

    @Composable
    private fun Home(state: BridgeState, update: UpdateUiState = UpdateUiState()) = ExpressiveBridgeScreen(
        state = state,
        onConnectSetup = {},
        onScan = {},
        onConnect = {},
        onStart = {},
        onStop = {},
        onMonitoringChanged = {},
        onTargetChanged = {},
        onHealthPermissions = {},
        onPrivacy = {},
        onHistory = {},
        retentionStatus = RetentionStatus(loading = false),
        onRetention = {},
        updateState = update,
        updatesEnabled = true,
        updateInstallAllowed = true,
        onCheckUpdates = {},
        onStartUpdate = {},
        onDismissUpdate = {},
        onInstallUpdate = {},
        onShareDiagnostics = {},
    )

    private fun show(fontScale: Float, size: DpSize, content: @Composable () -> Unit) = compose.setContent {
        DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(size) then DeviceConfigurationOverride.FontScale(fontScale)) {
            FtmsBridgeTheme(dynamicColor = false) { Surface { content() } }
        }
    }

    private fun assertReadable(fontScale: Float, size: DpSize = UPRIGHT, content: @Composable () -> Unit) {
        show(fontScale, size, content)
        val problems = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .mapNotNull(::problem)
        assertEquals("Not readable", emptyList<String>(), problems)
        // A sideways layout is squeezed onto an upright screen here, which makes every button look too small.
        if (size == SIDEWAYS) return
        compose.enableAccessibilityChecks()
        compose.onAllNodes(isRoot())[0].tryPerformAccessibilityChecks()
    }

    private fun problem(node: SemanticsNode): String? {
        val layout = mutableListOf<TextLayoutResult>().also { node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(it) }.firstOrNull() ?: return null
        val text = layout.layoutInput.text.text
        val brokenWord = layout.layoutInput.style.hyphens != Hyphens.Auto && (0 until layout.lineCount - 1).any { line -> text[layout.getLineEnd(line) - 1].let { !it.isWhitespace() && it !in "-·" } }
        val hiddenLines = layout.multiParagraph.height > node.size.height + 1
        return when {
            text.isEmpty() -> null
            brokenWord -> "$text: broken inside a word"
            hiddenLines || layout.isLineEllipsized(layout.lineCount - 1) -> "$text: cut off"
            else -> null
        }
    }

    private fun ride(): BridgeState {
        val now = Instant.now()
        val points = (0L..600L step 6).map { MetricPoint(now.minusSeconds(600 - it).toEpochMilli(), 20.0 + it % 50 / 10.0) }
        return BridgeState(
            connection = ConnectionState.RECORDING,
            bike = DiscoveredBike("Indoor Bike", "00:11:22:33:44:55", -48),
            latest = IndoorBikeSample(now, 23.6, 88.0, 146, null, null),
            recordingId = "ride",
            startedAt = now.minusSeconds(600),
            distanceMeters = 4_640.0,
            workoutMetrics = WorkoutMetricSnapshot(speedKph = MetricSeries(22.0, 25.0, points)),
            heartRate = HeartRateState(bpm = 128, measuredAtMillis = now.toEpochMilli() + 4_000),
        )
    }

    private class FakeVoice(status: VoiceStatus) : Voice {
        override val status = MutableStateFlow(status)
        var said = 0

        override fun prepare() = Unit

        override fun say(text: String) {
            said++
        }

        override fun release() = Unit
    }

    private companion object {
        val UPRIGHT = DpSize(412.dp, 892.dp)
        val SMALL = DpSize(360.dp, 680.dp)
        val SIDEWAYS = DpSize(892.dp, 412.dp)
        val GHOST = Ghost(2_000.0, 5.0)
        val NOTES = """
            - First point
            - Second point with a little more text, so that it takes more than one line

            <details>
            <summary>Deutsch</summary>

            - Erster Punkt
            - Zweiter Punkt mit etwas mehr Text, damit er über mehrere Zeilen geht

            </details>
        """.trimIndent()
        val UPDATE = UpdateUiState(UpdateStatus.AVAILABLE, ReleaseInfo("v1.2.3", 1_002_003, "v1.2.3", listOf(VersionNotes("v1.2.3", NOTES)), "app.apk", "", ""))
        val WORKOUT = WorkoutEntity(id = "ride", startedAtMillis = 1_798_539_000_000, endedAtMillis = 1_798_539_600_000, distanceMeters = 4_640.0)
    }
}
