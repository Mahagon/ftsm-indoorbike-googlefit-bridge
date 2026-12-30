package dev.frakw.ftmsbridge.recording

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import dev.frakw.ftmsbridge.ftms.BLUETOOTH_PERMISSIONS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RecordingServiceTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `does not start without the Bluetooth permissions`() {
        RecordingService.start(application)
        assertNull(shadowOf(application).nextStartedService)
    }

    @Test
    fun `starts once the Bluetooth permissions are granted`() {
        shadowOf(application).grantPermissions(*BLUETOOTH_PERMISSIONS.toTypedArray())
        RecordingService.start(application)
        assertEquals(RecordingService::class.java.name, shadowOf(application).nextStartedService.component?.className)
    }
}
