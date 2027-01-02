package dev.frakw.ftmsbridge.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.frakw.ftmsbridge.FtmsBridgeTheme
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.model.BridgeState
import dev.frakw.ftmsbridge.model.ConnectionState
import dev.frakw.ftmsbridge.model.IndoorBikeSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class NightCourierInstrumentedTest {
    @get:Rule
    val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun sidewaysGameShowsControls() {
        var stopped = false
        showGame(DpSize(892.dp, 412.dp)) { stopped = true }
        compose.onNodeWithContentDescription(context.getString(R.string.courier_show_metrics)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.stop_save)).performClick()
        assertTrue(stopped)
    }

    @Test
    fun uprightGameKeepsLiveMetrics() {
        showGame(DpSize(412.dp, 892.dp)) {}
        compose.onNodeWithContentDescription(context.getString(R.string.courier_game_description), substring = true).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.cadence)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.power)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.stop_save)).assertIsDisplayed()
    }

    @Test
    fun riderCanBeChangedDuringTheRide() {
        var rider by mutableStateOf(Rider.COURIER)
        showGame(DpSize(412.dp, 892.dp), { RiderSetting(rider) { rider = it } }) {}
        compose.onNodeWithContentDescription(context.getString(R.string.rider_title)).performClick()
        compose.onNodeWithText(context.getString(R.string.rider_courier)).assertIsSelected()
        compose.onNodeWithText(context.getString(R.string.rider_pirate)).performScrollTo().performClick().assertIsSelected()
        assertEquals(Rider.PIRATE, rider)
        compose.onNodeWithText(context.getString(R.string.close)).performClick()
        compose.onNodeWithText(context.getString(R.string.rider_pirate)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.stop_save)).assertIsDisplayed()
    }

    @Test
    fun summaryShowsResultAndCloses() {
        var summary by mutableStateOf<CourierSummary?>(CourierSummary(800.0, 1_900.0, 3, Ghost(600.0, 5.0)))
        compose.setContent {
            FtmsBridgeTheme(dynamicColor = false) {
                summary?.let { CourierSummaryScreen(it) { summary = null } }
            }
        }
        compose.onNodeWithText(context.getString(R.string.courier_summary_beaten)).assertIsDisplayed()
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.courier_summary_letters, 3, 3)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.courier_continue)).performClick()
        compose.onNodeWithText(context.getString(R.string.courier_summary_beaten)).assertDoesNotExist()
    }

    private fun showGame(size: DpSize, rider: () -> RiderSetting = { RiderSetting() }, onStop: () -> Unit) {
        val now = Instant.now()
        val state = BridgeState(
            connection = ConnectionState.RECORDING,
            latest = IndoorBikeSample(now, 18.0, 62.0, 110, 450, 90),
            recordingId = "ride",
            startedAt = now.minusSeconds(90),
            distanceMeters = 450.0,
        )
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(size)) {
                FtmsBridgeTheme(dynamicColor = false) {
                    NightCourierScreen(state, CourierRide("ride", 0.0, Ghost(600.0, 5.0)), {}, {}, onStop, rider())
                }
            }
        }
    }
}
