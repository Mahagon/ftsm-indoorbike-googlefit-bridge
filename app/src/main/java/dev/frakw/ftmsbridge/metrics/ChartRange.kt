package dev.frakw.ftmsbridge.metrics

import kotlin.math.floor

/** A heart never beats at zero, so its chart starts at the full ten below the lowest value. */
internal fun MetricSeries.lowerTen(): Double = floor((points.minOfOrNull { it.value } ?: 0.0) / 10) * 10

/**
 * The full five below the usual riding speed. Setting off, pauses and the slowest moments are left out,
 * because they would squeeze the rest of the ride into the top of the chart.
 */
internal fun MetricSeries.ridingMinimum(): Double {
    val moving = points.map { it.value }.filter { it > 0 }.sorted()
    if (moving.isEmpty()) return 0.0
    val riding = moving.filter { it >= moving[moving.size / 2] / 2 }
    return floor(riding[riding.size / SLOWEST_SHARE] / STEP) * STEP
}

private const val STEP = 5.0

/** One in twenty values may lie below the chart. */
private const val SLOWEST_SHARE = 20
