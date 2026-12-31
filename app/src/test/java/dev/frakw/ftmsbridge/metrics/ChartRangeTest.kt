package dev.frakw.ftmsbridge.metrics

import org.junit.Assert.assertEquals
import org.junit.Test

class ChartRangeTest {
    @Test
    fun `the heart rate chart starts at a full ten`() {
        assertEquals(90.0, series(128.0, 97.0).lowerTen(), 0.0)
        assertEquals(0.0, series().lowerTen(), 0.0)
    }

    @Test
    fun `the speed chart ignores setting off and pauses`() {
        val start = (0..12).map { it * 2.0 }
        val riding = List(300) { 22.0 + it % 5 }
        val pause = List(60) { 0.0 }
        assertEquals(20.0, series(*(start + riding + pause + riding).toDoubleArray()).ridingMinimum(), 0.0)
    }

    @Test
    fun `slow intervals stay in the speed chart`() {
        val intervals = List(100) { 30.0 } + List(100) { 17.0 }
        assertEquals(15.0, series(*intervals.toDoubleArray()).ridingMinimum(), 0.0)
    }

    @Test
    fun `a ride that has not started begins at zero`() {
        assertEquals(0.0, series().ridingMinimum(), 0.0)
        assertEquals(0.0, series(0.0, 0.0).ridingMinimum(), 0.0)
    }

    private fun series(vararg values: Double) = MetricSeries(
        average = values.average(),
        maximum = values.maxOrNull() ?: 0.0,
        points = values.mapIndexed { index, value -> MetricPoint(index * 1_000L, value) },
    )
}
