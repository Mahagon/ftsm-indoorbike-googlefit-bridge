package dev.frakw.ftmsbridge.units

import android.icu.util.LocaleData
import android.icu.util.ULocale
import androidx.compose.runtime.staticCompositionLocalOf
import dev.frakw.ftmsbridge.metrics.MetricPoint
import dev.frakw.ftmsbridge.metrics.MetricSeries
import java.util.Locale
import kotlin.math.roundToLong

/** Units for display. Rides are always stored and exported in metric units. */
enum class UnitSystem(
    val distanceUnit: String,
    val speedUnit: String,
    private val shortUnit: String,
    private val metersPerUnit: Double,
    private val metersPerShortUnit: Double,
) {
    METRIC("km", "km/h", "m", 1_000.0, 1.0),
    IMPERIAL("mi", "mph", "ft", 1_609.344, 0.3048),
    ;

    fun distance(meters: Double): Double = meters / metersPerUnit

    fun toMeters(distance: Double): Double = distance * metersPerUnit

    fun speed(kph: Double): Double = kph * 1_000 / metersPerUnit

    fun toKph(speed: Double): Double = speed * metersPerUnit / 1_000

    fun speed(series: MetricSeries): MetricSeries = if (this == METRIC) {
        series
    } else {
        MetricSeries(speed(series.average), speed(series.maximum), series.points.map { MetricPoint(it.timestampMillis, speed(it.value)) })
    }

    fun formatDistance(meters: Double, locale: Locale): String = String.format(locale, "%.2f %s", distance(meters), distanceUnit)

    fun formatSpeed(kph: Double, locale: Locale): String = String.format(locale, "%.1f %s", speed(kph), speedUnit)

    fun shortDistance(meters: Double): Double = meters / metersPerShortUnit

    /** Meters or feet, for gaps that are too small for the large unit. */
    fun formatShortDistance(meters: Double, locale: Locale, signed: Boolean = false): String = String.format(locale, if (signed) "%+d %s" else "%d %s", shortDistance(meters).roundToLong(), shortUnit)

    companion object {
        /** British roads use miles as well, although the country is otherwise metric. */
        fun of(locale: Locale): UnitSystem = when (LocaleData.getMeasurementSystem(ULocale.forLocale(locale))) {
            LocaleData.MeasurementSystem.US, LocaleData.MeasurementSystem.UK -> IMPERIAL
            else -> METRIC
        }
    }
}

val LocalUnits = staticCompositionLocalOf { UnitSystem.METRIC }
