package dev.frakw.ftmsbridge.units

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.frakw.ftmsbridge.metrics.MetricPoint
import dev.frakw.ftmsbridge.metrics.MetricSeries
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UnitsTest {
    @Test
    fun `formats both systems`() {
        assertEquals("5.00 km", UnitSystem.METRIC.formatDistance(5_000.0, Locale.US))
        assertEquals("3.11 mi", UnitSystem.IMPERIAL.formatDistance(5_000.0, Locale.US))
        assertEquals("32,2 km/h", UnitSystem.METRIC.formatSpeed(32.18688, Locale.GERMANY))
        assertEquals("20.0 mph", UnitSystem.IMPERIAL.formatSpeed(32.18688, Locale.US))
        assertEquals("-100 m", UnitSystem.METRIC.formatShortDistance(-100.0, Locale.US, signed = true))
        assertEquals("+0 m", UnitSystem.METRIC.formatShortDistance(-0.3, Locale.US, signed = true))
        assertEquals("+328 ft", UnitSystem.IMPERIAL.formatShortDistance(100.0, Locale.US, signed = true))
    }

    @Test
    fun `converts the whole speed series`() {
        val series = MetricSeries(16.09344, 32.18688, listOf(MetricPoint(1, 32.18688)))
        val miles = UnitSystem.IMPERIAL.speed(series)
        assertEquals(10.0, miles.average, 1e-9)
        assertEquals(20.0, miles.maximum, 1e-9)
        assertEquals(20.0, miles.points.single().value, 1e-9)
        assertEquals(series, UnitSystem.METRIC.speed(series))
    }

    @Test
    fun `automatic follows the region and a choice overrides it`() {
        assertEquals(UnitSystem.IMPERIAL, UnitPreference.AUTOMATIC.resolve(Locale.US))
        assertEquals(UnitSystem.IMPERIAL, UnitPreference.AUTOMATIC.resolve(Locale.UK))
        assertEquals(UnitSystem.METRIC, UnitPreference.AUTOMATIC.resolve(Locale.GERMANY))
        assertEquals(UnitSystem.METRIC, UnitPreference.AUTOMATIC.resolve(Locale.CANADA))
        assertEquals(UnitSystem.METRIC, UnitPreference.KILOMETERS.resolve(Locale.US))
        assertEquals(UnitSystem.IMPERIAL, UnitPreference.MILES.resolve(Locale.GERMANY))
    }

    @Test
    fun `choice is remembered`() {
        val preferences = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("units-test", Context.MODE_PRIVATE)
        assertEquals(UnitPreference.AUTOMATIC, UnitPreference.load(preferences))
        UnitPreference.save(preferences, UnitPreference.MILES)
        assertEquals(UnitPreference.MILES, UnitPreference.load(preferences))
    }
}
