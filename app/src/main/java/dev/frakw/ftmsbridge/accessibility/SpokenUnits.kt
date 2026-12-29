package dev.frakw.ftmsbridge.accessibility

import android.content.res.Resources
import android.icu.text.MeasureFormat
import android.icu.text.NumberFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalResources
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.units.LocalUnits
import dev.frakw.ftmsbridge.units.UnitSystem
import java.util.Locale

/** Writes measurements out in words, because screen readers stumble over "km/h" and "00:10:05". */
internal class SpokenUnits(private val locale: Locale, private val units: UnitSystem) {
    private val imperial get() = units == UnitSystem.IMPERIAL

    fun speed(kph: Double) = say(units.speed(kph), 1, if (imperial) MeasureUnit.MILE_PER_HOUR else MeasureUnit.KILOMETER_PER_HOUR)

    fun distance(meters: Double) = say(units.distance(meters), 2, if (imperial) MeasureUnit.MILE else MeasureUnit.KILOMETER)

    fun wholeDistance(count: Int) = say(count.toDouble(), 0, if (imperial) MeasureUnit.MILE else MeasureUnit.KILOMETER)

    fun shortDistance(meters: Double) = say(units.shortDistance(meters), 0, if (imperial) MeasureUnit.FOOT else MeasureUnit.METER)

    fun cadence(rpm: Double) = say(rpm, 0, MeasureUnit.forIdentifier("revolution-per-minute"))

    fun power(watts: Double) = say(watts, 0, MeasureUnit.WATT)

    fun duration(seconds: Long): String {
        val parts = listOf(
            Measure(seconds / 3_600, MeasureUnit.HOUR),
            Measure(seconds / 60 % 60, MeasureUnit.MINUTE),
            Measure(seconds % 60, MeasureUnit.SECOND),
        )
        val spoken = parts.filter { it.number.toLong() > 0 }.ifEmpty { parts.takeLast(1) }
        return MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE).formatMeasures(*spoken.toTypedArray())
    }

    private fun say(value: Double, digits: Int, unit: MeasureUnit): String {
        val numbers = NumberFormat.getInstance(locale).apply {
            minimumFractionDigits = digits
            maximumFractionDigits = digits
        }
        return MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE, numbers).formatMeasures(Measure(value, unit))
    }
}

@Composable
internal fun rememberSpokenUnits(): SpokenUnits {
    val locale = LocalResources.current.textLocale()
    val units = LocalUnits.current
    return remember(locale, units) { SpokenUnits(locale, units) }
}

/** The language the texts of the app are really in. On a French phone, for example, that is English. */
internal fun Resources.textLocale(): Locale {
    val language = getString(R.string.text_language)
    return configuration.locales[0].takeIf { it.language == language } ?: Locale.forLanguageTag(language)
}
