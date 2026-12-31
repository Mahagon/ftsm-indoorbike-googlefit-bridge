package dev.frakw.ftmsbridge

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.frakw.ftmsbridge.heartrate.HeartRateActions
import dev.frakw.ftmsbridge.heartrate.HeartRateSensor
import dev.frakw.ftmsbridge.heartrate.HeartRateSheet
import dev.frakw.ftmsbridge.heartrate.HeartRateState
import dev.frakw.ftmsbridge.heartrate.HeartRateStatus
import dev.frakw.ftmsbridge.metrics.METRIC_CHART_END_TIME_TAG
import dev.frakw.ftmsbridge.metrics.MetricPoint
import dev.frakw.ftmsbridge.metrics.MetricSeries
import dev.frakw.ftmsbridge.metrics.WorkoutMetricSnapshot
import dev.frakw.ftmsbridge.model.BridgeState
import dev.frakw.ftmsbridge.model.ConnectionState
import dev.frakw.ftmsbridge.model.DiscoveredBike
import dev.frakw.ftmsbridge.model.IndoorBikeSample
import dev.frakw.ftmsbridge.retention.RetentionStatus
import dev.frakw.ftmsbridge.units.LocalUnits
import dev.frakw.ftmsbridge.units.UnitPreference
import dev.frakw.ftmsbridge.units.UnitSystem
import dev.frakw.ftmsbridge.units.UnitsDialog
import dev.frakw.ftmsbridge.update.UpdateUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class ExpressiveUiInstrumentedTest {
    @get:Rule
    val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun disconnectedHomePrioritizesConnectionActions() {
        compose.setContent {
            FtmsBridgeTheme(dynamicColor = false) {
                TestHome(BridgeState())
            }
        }

        compose.onAllNodesWithText(context.getString(R.string.connection_not_connected))[0].assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.connect_last_bike)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.scan)).assertIsDisplayed()
    }

    @Test
    fun readyHomeShowsMetricsAndStartsWorkout() {
        var started = false
        val bike = DiscoveredBike("Studio Bike", "00:11:22:33:44:55", -48)
        val state = BridgeState(
            connection = ConnectionState.READY,
            bike = bike,
            latest = IndoorBikeSample(Instant.now(), 24.5, 88.0, 210, 4_200, 600),
            distanceMeters = 4_200.0,
        )
        compose.setContent {
            FtmsBridgeTheme(dynamicColor = false) {
                TestHome(state, onStart = { started = true })
            }
        }

        compose.onNodeWithText(String.format(context.resources.configuration.locales[0], "%.1f", 24.5)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.start_workout)).performClick()
        assertTrue(started)
    }

    @Test
    fun targetEditorOpensFromRideHome() {
        compose.setContent {
            FtmsBridgeTheme(dynamicColor = false) {
                TestHome(BridgeState())
            }
        }

        compose.onNodeWithText(context.getString(R.string.session_target)).performClick()
        compose.onNodeWithText(context.getString(R.string.minutes)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.distance)).assertIsDisplayed()
    }

    @Test
    fun privacyOpensFromUtilitiesMenu() {
        var opened = false
        compose.setContent {
            FtmsBridgeTheme(dynamicColor = false) {
                TestHome(BridgeState(), onPrivacy = { opened = true })
            }
        }

        compose.onNodeWithContentDescription(context.getString(R.string.more_options)).performClick()
        compose.onNodeWithText(context.getString(R.string.privacy_title)).performClick()
        assertTrue(opened)
    }

    @Test
    fun diagnosticsExplainsSharedData() {
        compose.setContent {
            FtmsBridgeTheme(dynamicColor = false) {
                TestHome(BridgeState())
            }
        }

        compose.onNodeWithContentDescription(context.getString(R.string.more_options)).performClick()
        compose.onNodeWithText(context.getString(R.string.diagnostics)).performClick()
        compose.onNodeWithText(context.getString(R.string.diagnostics_share_privacy)).assertIsDisplayed()
    }

    @Test
    fun fullscreenDashboardFitsPortraitWithoutScrolling() {
        assertFullscreenDashboardFits(DpSize(412.dp, 892.dp))
    }

    @Test
    fun fullscreenDashboardFitsLandscapeWithoutScrolling() {
        assertFullscreenDashboardFits(DpSize(892.dp, 412.dp))
    }

    @Test
    fun heartRateFitsPortrait() = assertHeartRateFits(DpSize(412.dp, 892.dp))

    @Test
    fun heartRateFitsLandscape() = assertHeartRateFits(DpSize(892.dp, 412.dp))

    private fun assertHeartRateFits(size: DpSize) {
        assertFullscreenDashboardFits(size, HeartRateState(bpm = 128, measuredAtMillis = System.currentTimeMillis() + 4_000))
        compose.onNodeWithText(context.getString(R.string.heart_rate)).assertIsDisplayed()
        compose.onNodeWithText("128").assertIsDisplayed()
        compose.onNodeWithText("bpm").assertIsDisplayed()
    }

    @Test
    fun heartRateChartSharesTheTimeAxisUpright() {
        assertFullscreenDashboardFits(DpSize(412.dp, 892.dp), HeartRateState(bpm = 128, measuredAtMillis = System.currentTimeMillis() + 4_000), charted = true)
        compose.onNodeWithTag(LIVE_HEART_RATE_CHART_TAG).assertIsDisplayed()
    }

    @Test
    fun heartRateChartIsLeftOutSideways() {
        assertFullscreenDashboardFits(DpSize(892.dp, 412.dp), HeartRateState(bpm = 128, measuredAtMillis = System.currentTimeMillis() + 4_000), charted = true)
        compose.onNodeWithTag(LIVE_HEART_RATE_CHART_TAG).assertDoesNotExist()
    }

    @Test
    fun rideTilesFitTheStartScreen() {
        val now = Instant.now()
        val state = BridgeState(
            connection = ConnectionState.RECORDING,
            bike = DiscoveredBike("Studio Bike", "00:11:22:33:44:55", -48),
            latest = IndoorBikeSample(now, 24.5, 88.0, 210, null, null, heartRateBpm = 117),
            recordingId = "ride",
            startedAt = now.minusSeconds(60),
            distanceMeters = 1_230.0,
        )
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(412.dp, 892.dp))) {
                FtmsBridgeTheme(dynamicColor = false) { TestHome(state) }
            }
        }
        for (label in listOf(R.string.speed, R.string.cadence, R.string.power, R.string.heart_rate, R.string.duration, R.string.distance)) {
            compose.onNodeWithText(context.getString(label)).assertIsDisplayed()
        }
    }

    @Test
    fun heartRateOfTheBikeNeedsNoSensor() {
        val bike = IndoorBikeSample(Instant.now().plusSeconds(4), 24.5, 88.0, 210, null, null, heartRateBpm = 117)
        val state = BridgeState(connection = ConnectionState.RECORDING, latest = bike, recordingId = "ride", startedAt = Instant.now())
        compose.setContent { FtmsBridgeTheme(dynamicColor = false) { ExpressiveFullscreenMetricsScreen(state, {}, {}) } }
        compose.onNodeWithText("117").assertIsDisplayed()
    }

    @Test
    fun heartRateSetupSelectsSensor() {
        val strap = HeartRateSensor("Strap", "AA")
        var heartRate by mutableStateOf(HeartRateState(status = HeartRateStatus.SCANNING, found = listOf(strap)))
        var closed = false
        val actions = HeartRateActions(
            onSelect = { heartRate = HeartRateState(HeartRateStatus.CONNECTED, sensor = it, bpm = 72, measuredAtMillis = System.currentTimeMillis() + 4_000) },
            onClose = { closed = true },
        )
        var open by mutableStateOf(true)
        compose.setContent {
            FtmsBridgeTheme(dynamicColor = false) {
                if (open) HeartRateSheet(heartRate, actions) {}
            }
        }

        compose.onNodeWithText("Strap").performClick()
        compose.onNodeWithText("72 bpm").assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.heart_rate_connected)).assertIsDisplayed()
        open = false
        compose.waitForIdle()
        assertTrue(closed)
    }

    @Test
    fun milesReplaceKilometersEverywhere() {
        val now = Instant.now()
        val speed = MetricSeries(16.09344, 32.18688, listOf(MetricPoint(now.toEpochMilli(), 32.18688)))
        val state = BridgeState(
            connection = ConnectionState.RECORDING,
            latest = IndoorBikeSample(now, 24.14016, 88.0, 210, null, null),
            recordingId = "ride",
            startedAt = now.minusSeconds(60),
            distanceMeters = 3_218.688,
            workoutMetrics = WorkoutMetricSnapshot(speedKph = speed),
        )
        val locale = context.resources.configuration.locales[0]
        compose.setContent {
            CompositionLocalProvider(LocalUnits provides UnitSystem.IMPERIAL) {
                FtmsBridgeTheme(dynamicColor = false) { ExpressiveFullscreenMetricsScreen(state, {}, {}) }
            }
        }
        compose.onNodeWithText(String.format(locale, "%.1f", 15.0)).assertIsDisplayed()
        compose.onNodeWithText(String.format(locale, "%.1f mph", 20.0)).assertIsDisplayed()
        compose.onNodeWithText(String.format(locale, "%.2f", 2.0)).assertIsDisplayed()
        compose.onNodeWithText("mi").assertIsDisplayed()
        compose.onAllNodesWithText("km", substring = true).assertCountEquals(0)
    }

    @Test
    fun unitsCanBeChosen() {
        var choice by mutableStateOf(UnitPreference.AUTOMATIC)
        compose.setContent { FtmsBridgeTheme(dynamicColor = false) { UnitsDialog(choice, { choice = it }, {}) } }
        compose.onNodeWithText(context.getString(R.string.miles)).performClick()
        compose.waitForIdle()
        assertEquals(UnitPreference.MILES, choice)
        compose.onNodeWithText(context.getString(R.string.miles)).assertIsSelected()
    }

    private fun assertFullscreenDashboardFits(size: DpSize, heartRate: HeartRateState = HeartRateState(), charted: Boolean = false) {
        val now = Instant.now()
        val speed = MetricSeries(
            average = 22.0,
            maximum = 31.0,
            points = listOf(
                MetricPoint(now.minusSeconds(60).toEpochMilli(), 18.0),
                MetricPoint(now.toEpochMilli(), 24.5),
            ),
        )
        val state = BridgeState(
            connection = ConnectionState.RECORDING,
            bike = DiscoveredBike("Studio Bike", "00:11:22:33:44:55", -48),
            latest = IndoorBikeSample(now, 24.5, 88.0, 210, 1_230, 60),
            recordingId = "test-recording",
            startedAt = now.minusSeconds(60),
            distanceMeters = 1_230.0,
            workoutMetrics = WorkoutMetricSnapshot(
                speedKph = speed,
                cadenceRpm = MetricSeries(82.0, 94.0, speed.points),
                powerWatts = MetricSeries(195.0, 235.0, speed.points),
                heartRateBpm = if (charted) MetricSeries(120.0, 128.0, speed.points.map { it.copy(value = it.value + 100) }) else null,
            ),
            heartRate = heartRate,
        )

        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(size)) {
                FtmsBridgeTheme(dynamicColor = false) {
                    ExpressiveFullscreenMetricsScreen(state = state, onExit = {}, onStop = {})
                }
            }
        }

        compose.onNodeWithText(String.format(context.resources.configuration.locales[0], "%.1f", 24.5)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.cadence)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.power)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.duration)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.distance)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.stop_save)).assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.exit_fullscreen)).assertIsDisplayed()
        compose.onAllNodesWithText(context.getString(R.string.average)).assertCountEquals(1)
        compose.onAllNodesWithText(context.getString(R.string.maximum)).assertCountEquals(1)
        val locale = context.resources.configuration.locales[0]
        compose.onAllNodesWithText(String.format(locale, "%.1f km/h", speed.maximum)).assertCountEquals(1)
        compose.onNodeWithText(String.format(locale, "%.1f", 0.0)).assertDoesNotExist()
        compose.onNodeWithText("00:00").assertDoesNotExist()
        compose.onNodeWithTag(METRIC_CHART_END_TIME_TAG, useUnmergedTree = true).assertIsDisplayed()
        compose.onAllNodes(hasScrollAction()).assertCountEquals(0)
    }

    @androidx.compose.runtime.Composable
    private fun TestHome(
        state: BridgeState,
        onStart: () -> Unit = {},
        onPrivacy: () -> Unit = {},
    ) {
        ExpressiveBridgeScreen(
            state = state,
            onConnectSetup = {},
            onScan = {},
            onConnect = {},
            onStart = onStart,
            onStop = {},
            onMonitoringChanged = {},
            onTargetChanged = {},
            onHealthPermissions = {},
            onPrivacy = onPrivacy,
            onHistory = {},
            retentionStatus = RetentionStatus(loading = false),
            onRetention = {},
            updateState = UpdateUiState(),
            updatesEnabled = false,
            updateInstallAllowed = true,
            onCheckUpdates = {},
            onStartUpdate = {},
            onDismissUpdate = {},
            onInstallUpdate = {},
            onShareDiagnostics = {},
        )
    }
}
