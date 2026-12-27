package dev.frakw.ftmsbridge.game

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import dev.frakw.ftmsbridge.R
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
                resources.getString(R.string.courier_new_ground) +
                resources.getString(R.string.courier_delivered) +
                resources.getString(R.string.courier_goal, 12.34)
            for (word in words.map { it.uppercase(locale) }) {
                assertTrue("missing letters in $word", PixelFont.supports(word))
                assertTrue("$word is too wide", PixelFont.width(word, 2) <= 216)
            }
        }
    }
}
