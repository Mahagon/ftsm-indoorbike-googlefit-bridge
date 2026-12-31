package dev.frakw.ftmsbridge.metrics

import kotlin.math.floor

/** A heart never beats at zero, so its chart starts at the full ten below the lowest value. */
internal fun MetricSeries.lowerTen(): Double = floor((points.minOfOrNull { it.value } ?: 0.0) / 10) * 10
