package dev.frakw.ftmsbridge.history

import dev.frakw.ftmsbridge.metrics.MetricPoint
import dev.frakw.ftmsbridge.metrics.MetricSeries
import kotlin.math.abs

/** In the order the ride details show them. */
internal enum class RideMetric { POWER, SPEED, CADENCE, HEART_RATE }

internal fun WorkoutDetails.series(metric: RideMetric): MetricSeries? = when (metric) {
    RideMetric.POWER -> powerWatts
    RideMetric.SPEED -> speedKph
    RideMetric.CADENCE -> cadenceRpm
    RideMetric.HEART_RATE -> heartRateBpm
}

/** What the rider can choose for the upper chart. The heart rate has a chart of its own. */
internal fun WorkoutDetails.effortMetrics(): List<RideMetric> = (RideMetric.entries - RideMetric.HEART_RATE).filter { !series(it)?.points.isNullOrEmpty() }

/** Power comes first because it also shows the resistance, but some bikes only ever report zero. */
internal fun WorkoutDetails.defaultEffort(): RideMetric? = effortMetrics().let { metrics ->
    metrics.firstOrNull { (series(it)?.maximum ?: 0.0) > 0 } ?: metrics.firstOrNull()
}

/** The value closest to [timestampMillis], or null if nothing was measured around that time. */
internal fun MetricSeries.valueAt(timestampMillis: Long, toleranceMillis: Long): Double? {
    val found = points.binarySearchBy(timestampMillis) { it.timestampMillis }
    if (found >= 0) return points[found].value
    val next = -found - 1
    return listOfNotNull(points.getOrNull(next - 1), points.getOrNull(next))
        .minByOrNull { it.distanceTo(timestampMillis) }
        ?.takeIf { it.distanceTo(timestampMillis) <= toleranceMillis }
        ?.value
}

/** Long rides keep fewer points, so they lie further apart. */
internal fun inspectionTolerance(durationMillis: Long): Long = maxOf(MINIMUM_TOLERANCE_MILLIS, durationMillis / 100)

private fun MetricPoint.distanceTo(millis: Long) = abs(timestampMillis - millis)

private const val MINIMUM_TOLERANCE_MILLIS = 5_000L
