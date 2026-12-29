package dev.frakw.ftmsbridge.accessibility

import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import dev.frakw.ftmsbridge.metrics.MetricPoint
import dev.frakw.ftmsbridge.metrics.MetricSeries
import dev.frakw.ftmsbridge.metrics.thirds
import dev.frakw.ftmsbridge.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SpokenUnitsTest {
    private val english = SpokenUnits(Locale.US, UnitSystem.METRIC)
    private val german = SpokenUnits(Locale.GERMANY, UnitSystem.METRIC)
    private val miles = SpokenUnits(Locale.US, UnitSystem.IMPERIAL)

    @Test
    fun `measurements are written out`() {
        assertEquals("24.1 kilometers per hour", english.speed(24.1))
        assertEquals("24,1 Kilometer pro Stunde", german.speed(24.1))
        assertEquals("20.0 miles per hour", miles.speed(32.18688))
        assertEquals("1.00 miles", miles.distance(1_609.344))
        assertEquals("328 feet", miles.shortDistance(100.0))
        assertEquals("88 revolutions per minute", english.cadence(88.0))
        assertEquals("146 Watt", german.power(146.0))
    }

    @Test
    fun `duration leaves out empty parts`() {
        assertEquals("10 minutes, 5 seconds", english.duration(605))
        assertEquals("1 hour, 1 second", english.duration(3_601))
        assertEquals("0 seconds", english.duration(0))
    }

    @Test
    fun `chart is told in thirds`() {
        val points = listOf(0L to 10.0, 10L to 20.0, 40L to 30.0, 90L to 40.0).map { (time, value) -> MetricPoint(time, value) }
        val series = MetricSeries(25.0, 40.0, points)
        assertEquals(listOf(15.0, 30.0, 40.0), series.thirds(0, 90))
        assertNull(series.thirds(0, 1_000))
        assertNull(series.thirds(5, 5))
    }

    @Test
    fun `removed animations are noticed`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(context.animationsRemoved())
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        assertTrue(context.animationsRemoved())
    }
}
