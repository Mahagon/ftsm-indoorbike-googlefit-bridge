package dev.frakw.ftmsbridge

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.frakw.ftmsbridge.data.WorkoutEntity
import dev.frakw.ftmsbridge.export.ExportActions
import dev.frakw.ftmsbridge.history.DeletionActions
import dev.frakw.ftmsbridge.history.EFFORT_CHART_TAG
import dev.frakw.ftmsbridge.history.HEART_RATE_CHART_TAG
import dev.frakw.ftmsbridge.history.HealthVerificationState
import dev.frakw.ftmsbridge.history.INSPECTED_VALUES_TAG
import dev.frakw.ftmsbridge.history.WorkoutDetailScreen
import dev.frakw.ftmsbridge.history.WorkoutDetails
import dev.frakw.ftmsbridge.metrics.MetricPoint
import dev.frakw.ftmsbridge.metrics.MetricSeries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkoutDetailInstrumentedTest {
    @get:Rule
    val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val locale get() = context.resources.configuration.locales[0]

    @Test
    fun oneEffortChartCanBeSwitched() {
        show()
        compose.onNodeWithTag(EFFORT_CHART_TAG, useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag(HEART_RATE_CHART_TAG, useUnmergedTree = true).assertIsDisplayed()
        compose.onAllNodesWithText(text(R.string.power))[0].assertIsSelected()
        compose.onAllNodesWithText(text(R.string.cadence))[0].performClick().assertIsSelected()
    }

    @Test
    fun touchingEitherChartShowsAllValues() {
        show()
        compose.onNodeWithText(text(R.string.chart_touch_hint)).assertIsDisplayed()
        for (chart in listOf(EFFORT_CHART_TAG, HEART_RATE_CHART_TAG)) {
            compose.onNodeWithTag(chart, useUnmergedTree = true).performTouchInput { click(centerRight) }
            assertValues(200)
            compose.onNodeWithTag(chart, useUnmergedTree = true).performTouchInput { click(centerLeft) }
            assertValues(100)
        }
    }

    @Test
    fun draggingSidewaysMovesTheMoment() {
        show()
        compose.onNodeWithTag(EFFORT_CHART_TAG, useUnmergedTree = true).performTouchInput { swipe(centerLeft, centerRight) }
        assertValues(200)
    }

    @Test
    fun draggingUpwardsScrollsInsteadOfInspecting() {
        show(WORKOUT.copy(syncError = "Permission denied"))
        val chart = compose.onNodeWithTag(EFFORT_CHART_TAG, useUnmergedTree = true)
        val before = chart.fetchSemanticsNode().positionInRoot.y
        chart.performTouchInput { swipe(bottomCenter, topCenter) }
        compose.waitForIdle()
        assertTrue("The page did not scroll", chart.fetchSemanticsNode().positionInRoot.y < before)
        compose.onNodeWithTag(INSPECTED_VALUES_TAG).assertTextEquals(text(R.string.chart_touch_hint))
    }

    @Test
    fun exportAndDeletionAreInTheTopBar() {
        var shared = 0
        var deleted = 0
        show(exportActions = ExportActions(onShare = { shared++ }), deletionActions = DeletionActions(onDelete = { deleted++ }))
        compose.onNodeWithContentDescription(text(R.string.export_title)).performClick()
        compose.onNodeWithText(text(R.string.export_share)).performClick()
        assertEquals(1, shared)
        compose.onNodeWithContentDescription(text(R.string.more_options)).performClick()
        compose.onNodeWithText(text(R.string.delete_workout)).performClick()
        compose.onNodeWithText(text(R.string.delete)).performClick()
        assertEquals(1, deleted)
    }

    @Test
    fun savedRideHidesTheHealthConnectDetails() {
        show(WORKOUT.copy(synced = true))
        scrollTo(R.string.saved_health_connect)
        compose.onAllNodesWithText(text(R.string.retry_save)).assertCountEquals(0)
        compose.onAllNodesWithText(text(R.string.verify_health_connect)).assertCountEquals(0)
        compose.onNodeWithText(text(R.string.saved_health_connect)).performClick()
        compose.onNodeWithText(text(R.string.verify_health_connect)).assertExists()
    }

    @Test
    fun failedSaveShowsTheReasonAndCanBeRetried() {
        var retried = 0
        show(WORKOUT.copy(syncError = "Permission denied"), onRetry = { retried++ })
        scrollTo(R.string.save_failed)
        compose.onNodeWithText(text(R.string.retry_save)).performScrollTo()
        compose.onNodeWithText("Permission denied").assertExists()
        compose.onNodeWithText(text(R.string.retry_save)).performClick()
        assertEquals(1, retried)
    }

    @Test
    fun rideWithoutSamplesKeepsItsStatistics() {
        val summary = MetricSeries(150.0, 200.0, emptyList())
        compose.setContent {
            FtmsBridgeTheme(dynamicColor = false) {
                WorkoutDetailScreen(WorkoutDetails(WORKOUT, false, null, null, summary, null), HealthVerificationState.Idle, {}, {}, {})
            }
        }
        compose.onAllNodesWithText("150 W").assertCountEquals(1)
        compose.onNodeWithText(text(R.string.charts_removed)).assertIsDisplayed()
        compose.onNodeWithContentDescription(text(R.string.export_title)).assertDoesNotExist()
        compose.onNodeWithTag(EFFORT_CHART_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    private fun assertValues(watts: Int) {
        val speed = String.format(locale, "%.1f km/h", watts / 10.0)
        compose.onNodeWithTag(INSPECTED_VALUES_TAG).assertTextContains("· $watts W · $speed · ${watts / 2} rpm · ${watts / 2 + 40} bpm", substring = true)
    }

    private fun scrollTo(label: Int) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text(label)))
    }

    private fun text(id: Int) = context.getString(id)

    private fun show(
        workout: WorkoutEntity = WORKOUT,
        exportActions: ExportActions = ExportActions(),
        deletionActions: DeletionActions = DeletionActions(),
        onRetry: () -> Unit = {},
    ) = compose.setContent {
        FtmsBridgeTheme(dynamicColor = false) {
            val details = WorkoutDetails(workout, true, series { it / 10 }, series { it / 2 }, series { it }, series { it / 2 + 40 })
            WorkoutDetailScreen(details, HealthVerificationState.Idle, {}, onRetry, {}, deletionActions = deletionActions, exportActions = exportActions)
        }
    }

    /** Power rises from 100 to 200 W within ten minutes, and the other values follow it. */
    private fun series(value: (Double) -> Double) = MetricSeries(
        average = value(150.0),
        maximum = value(200.0),
        points = (0..600).map { MetricPoint(WORKOUT.startedAtMillis + it * 1_000L, value(if (it < 300) 100.0 else 200.0)) },
    )

    private companion object {
        val WORKOUT = WorkoutEntity(id = "ride", startedAtMillis = 1_798_539_000_000, endedAtMillis = 1_798_539_600_000, distanceMeters = 4_640.0)
    }
}
