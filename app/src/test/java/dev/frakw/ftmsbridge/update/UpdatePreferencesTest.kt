package dev.frakw.ftmsbridge.update

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpdatePreferencesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val preferences = UpdatePreferences(context)

    @Test
    fun `download survives a restart until it is cleared`() {
        val changes = listOf(VersionNotes("v1.2.3", "- \"New\"\n- Äpfel"), VersionNotes("v1.2.2", "- Old"))
        val release = ReleaseInfo("v1.2.3", 1_002_003, "Title", changes, "app.apk", "https://example.com/apk", "https://example.com/sum")
        preferences.saveDownload(7, release, "abc")
        assertEquals(SavedDownload(7, release, "abc"), UpdatePreferences(context).download())
        preferences.clearDownload()
        assertNull(UpdatePreferences(context).download())
    }

    @Test
    fun `check time and dismissed release are remembered`() {
        preferences.lastCheck = 42
        preferences.dismiss("v1.2.3", at = 1_000)
        val restarted = UpdatePreferences(context)
        assertEquals(42, restarted.lastCheck)
        assertTrue(restarted.isDismissed("v1.2.3", now = 2_000))
        assertFalse(restarted.isDismissed("v1.2.4", now = 2_000))
        assertFalse(restarted.isDismissed("v1.2.3", now = 1_000 + UpdatePreferences.CHECK_INTERVAL))
    }
}
