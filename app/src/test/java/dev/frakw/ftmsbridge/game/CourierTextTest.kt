package dev.frakw.ftmsbridge.game

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.units.UnitSystem
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CourierTextTest {
    @Test
    fun `pixel font covers every translated word and fits upright`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (locale in listOf(Locale.ENGLISH, Locale.GERMAN)) {
            val configuration = Configuration(context.resources.configuration).apply { setLocale(locale) }
            val resources = context.createConfigurationContext(configuration).resources
            val words = LANDSCAPES.map { resources.getString(it.nameRes) } +
                resources.getString(R.string.courier_ghost_beaten) +
                resources.getString(R.string.courier_delivered) +
                UnitSystem.entries.flatMap { units ->
                    val text = CourierText(emptyList(), "", "", "", units)
                    val goal = resources.getString(R.string.courier_goal, units.formatDistance(12_340.0, locale))
                    listOf(goal, text.gate(12), units.formatSpeed(38.5, locale), units.formatShortDistance(-1_234.0, locale, signed = true))
                }
            for (word in words.map { it.uppercase(locale) }) {
                assertTrue("missing letters in $word", PixelFont.supports(word))
                assertTrue("$word is too wide", PixelFont.width(word, 2) <= 216)
            }
        }
    }
}
