package dev.frakw.ftmsbridge

import android.accessibilityservice.AccessibilityService
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.frakw.ftmsbridge.ftms.hasBluetoothPermissions
import dev.frakw.ftmsbridge.model.ConnectionState
import org.junit.Assert.assertNotEquals
import org.junit.Assume.assumeFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BluetoothPermissionInstrumentedTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun scanAsksForMissingPermissionsInsteadOfCrashing() {
        val activity = compose.activity
        assumeFalse(activity.hasBluetoothPermissions())
        compose.onNodeWithText(activity.getString(R.string.scan)).performClick()
        try {
            // Android's permission dialog covers the app.
            compose.waitUntil(10_000) { activity.lifecycle.currentState == Lifecycle.State.STARTED }
            val controller = (activity.application as BridgeApplication).controller
            assertNotEquals(ConnectionState.SCANNING, controller.state.value.connection)
        } finally {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
        }
    }
}
