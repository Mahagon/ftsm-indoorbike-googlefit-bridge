package dev.frakw.ftmsbridge.history

import dev.frakw.ftmsbridge.data.WorkoutEntity
import dev.frakw.ftmsbridge.metrics.MetricPoint
import dev.frakw.ftmsbridge.metrics.MetricSeries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RideMetricTest {
    @Test
    fun `power is shown first`() {
        assertEquals(RideMetric.POWER, details(speed = series(20.0), power = series(150.0)).defaultEffort())
    }

    @Test
    fun `speed replaces missing power`() {
        assertEquals(RideMetric.SPEED, details(speed = series(20.0)).defaultEffort())
    }

    @Test
    fun `speed replaces power that is always zero`() {
        val details = details(speed = series(20.0), power = series(0.0))
        assertEquals(RideMetric.SPEED, details.defaultEffort())
        assertEquals(listOf(RideMetric.POWER, RideMetric.SPEED), details.effortMetrics())
    }

    @Test
    fun `summaries without points cannot be charted`() {
        assertNull(details(power = MetricSeries(150.0, 200.0, emptyList())).defaultEffort())
    }

    @Test
    fun `the closest value is found`() {
        val series = MetricSeries(0.0, 0.0, listOf(MetricPoint(1_000, 10.0), MetricPoint(2_000, 20.0), MetricPoint(3_000, 30.0)))
        assertEquals(20.0, series.valueAt(2_000, 5_000))
        assertEquals(20.0, series.valueAt(2_400, 5_000))
        assertEquals(30.0, series.valueAt(2_600, 5_000))
        assertEquals(10.0, series.valueAt(0, 5_000))
        assertEquals(30.0, series.valueAt(4_000, 5_000))
    }

    @Test
    fun `a gap in the recording has no value`() {
        val series = MetricSeries(0.0, 0.0, listOf(MetricPoint(0, 10.0), MetricPoint(60_000, 20.0)))
        assertNull(series.valueAt(30_000, 5_000))
        assertNull(MetricSeries(0.0, 0.0, emptyList()).valueAt(0, 5_000))
    }

    @Test
    fun `the tolerance grows with the ride`() {
        assertEquals(5_000L, inspectionTolerance(60_000))
        assertEquals(36_000L, inspectionTolerance(3_600_000))
    }

    private fun series(value: Double) = MetricSeries(value, value, listOf(MetricPoint(1, value)))

    private fun details(speed: MetricSeries? = null, power: MetricSeries? = null) = WorkoutDetails(WorkoutEntity(id = "ride", startedAtMillis = 0), true, speed, null, power, null)
}
