package dev.frakw.ftmsbridge.metrics

import org.junit.Assert.assertEquals
import org.junit.Test

class ChartRangeTest {
    @Test
    fun `the heart rate chart starts at a full ten`() {
        assertEquals(90.0, series(128.0, 97.0).lowerTen(), 0.0)
        assertEquals(0.0, series().lowerTen(), 0.0)
    }

    private fun series(vararg values: Double) = MetricSeries(
        average = values.average(),
        maximum = values.maxOrNull() ?: 0.0,
        points = values.mapIndexed { index, value -> MetricPoint(index * 1_000L, value) },
    )
}
