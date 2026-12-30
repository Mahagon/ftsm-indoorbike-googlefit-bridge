package dev.frakw.ftmsbridge.export

import dev.frakw.ftmsbridge.data.SampleEntity
import dev.frakw.ftmsbridge.data.WorkoutWithSamples
import java.time.Instant
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Writes a finished ride as Training Center XML, which Strava, Garmin Connect and most training sites can import.
 * The order of the elements is fixed by Garmin's schema.
 */
internal fun WorkoutWithSamples.writeTcx(out: Appendable) {
    val endMillis = requireNotNull(workout.endedAtMillis) { "Only completed workouts can be exported" }
    val start = time(workout.startedAtMillis)
    val points = samples.filter { it.timestampMillis in workout.startedAtMillis..endMillis }.sortedBy { it.timestampMillis }
    val heartRates = points.mapNotNull { it.heartRateBpm }.filter { it in HEART_RATES }

    out.line("""<?xml version="1.0" encoding="UTF-8"?>""")
    out.line("""<TrainingCenterDatabase xmlns="$TCX_NAMESPACE" xmlns:x="$EXTENSION_NAMESPACE">""")
    out.line("""<Activities><Activity Sport="Biking"><Id>$start</Id><Lap StartTime="$start">""")
    out.line("<TotalTimeSeconds>${decimal((endMillis - workout.startedAtMillis) / 1_000.0)}</TotalTimeSeconds>")
    out.line("<DistanceMeters>${decimal(workout.distanceMeters)}</DistanceMeters>")
    points.mapNotNull { it.speedKph }.maxOrNull()?.let { out.line("<MaximumSpeed>${metersPerSecond(it)}</MaximumSpeed>") }
    out.line("<Calories>${(workout.caloriesKcal ?: 0.0).roundToInt().coerceIn(0, MAX_SHORT)}</Calories>")
    if (heartRates.isNotEmpty()) {
        out.line("<AverageHeartRateBpm><Value>${heartRates.average().roundToInt()}</Value></AverageHeartRateBpm>")
        out.line("<MaximumHeartRateBpm><Value>${heartRates.max()}</Value></MaximumHeartRateBpm>")
    }
    out.line("<Intensity>Active</Intensity><TriggerMethod>Manual</TriggerMethod>")
    if (points.isNotEmpty()) {
        out.line("<Track>")
        points.forEach { out.line(trackpoint(it, workout.distanceMeters)) }
        out.line("</Track>")
    }
    out.line("</Lap><Notes>Indoor ride recorded with FTMS Bike Bridge</Notes></Activity></Activities>")
    out.line("</TrainingCenterDatabase>")
}

private fun trackpoint(sample: SampleEntity, totalMeters: Double) = buildString {
    append("<Trackpoint><Time>${time(sample.timestampMillis)}</Time>")
    sample.sessionDistanceMeters?.let { append("<DistanceMeters>${decimal(it.coerceIn(0.0, totalMeters))}</DistanceMeters>") }
    sample.heartRateBpm?.takeIf { it in HEART_RATES }?.let { append("<HeartRateBpm><Value>$it</Value></HeartRateBpm>") }
    sample.cadenceRpm?.let { append("<Cadence>${it.roundToInt().coerceIn(0, MAX_CADENCE)}</Cadence>") }
    if (sample.speedKph != null || sample.powerWatts != null) {
        append("<Extensions><x:TPX>")
        sample.speedKph?.let { append("<x:Speed>${metersPerSecond(it)}</x:Speed>") }
        sample.powerWatts?.let { append("<x:Watts>${it.coerceIn(0, MAX_SHORT)}</x:Watts>") }
        append("</x:TPX></Extensions>")
    }
    append("</Trackpoint>")
}

private fun Appendable.line(text: String) {
    append(text).append('\n')
}

private fun time(millis: Long): String = Instant.ofEpochMilli(millis).toString()

private fun metersPerSecond(kph: Double) = decimal(kph / 3.6)

/** XML needs a point as the decimal separator, whatever the phone's language is. */
private fun decimal(value: Double): String = String.format(Locale.ROOT, "%.3f", value)

private const val TCX_NAMESPACE = "http://www.garmin.com/xmlschemas/TrainingCenterDatabase/v2"
private const val EXTENSION_NAMESPACE = "http://www.garmin.com/xmlschemas/ActivityExtension/v2"
private const val MAX_SHORT = 65_535
private const val MAX_CADENCE = 254
private val HEART_RATES = 1..255
