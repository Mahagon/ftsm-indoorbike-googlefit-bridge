package dev.frakw.ftmsbridge.game

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RiderTest {
    private val preferences = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("rider-test", Context.MODE_PRIVATE)

    @Test
    fun `choice is remembered`() {
        assertEquals(Rider.COURIER, Rider.load(preferences))
        Rider.save(preferences, Rider.BEAR)
        assertEquals(Rider.BEAR, Rider.load(preferences))
    }

    @Test
    fun `an unknown rider falls back to the courier`() {
        preferences.edit { putString("rider", "UNICORN") }
        assertEquals(Rider.COURIER, Rider.load(preferences))
    }

    @Test
    fun `every rider looks different and fits into the picture`() {
        val pictures = Rider.entries.map { riderPicture(it) }
        assertEquals(Rider.entries.size, pictures.map { it.colors.contentHashCode() }.toSet().size)
        for ((rider, picture) in Rider.entries.zip(pictures)) {
            val sky = picture.colors[0]
            val edges = (0 until picture.width).map { picture.colors[it] } +
                (0 until picture.height - 5).flatMap { listOf(picture.colors[it * picture.width], picture.colors[(it + 1) * picture.width - 1]) }
            assertTrue("$rider is cut off", edges.all { it == sky })
        }
    }

    @Test
    fun `heads use only known colours`() {
        for (rider in Rider.entries) {
            val letters = rider.head.rows.joinToString("").toSet() - '.'
            assertEquals("$rider", letters, rider.head.colors.keys)
            assertTrue("$rider", rider.head.glowing.all { it in letters })
        }
    }
}
