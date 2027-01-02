package dev.frakw.ftmsbridge.game

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Also writes every picture to build/reports/night-courier, which is the quickest way to look at a new landscape. */
class CourierRendererTest {
    private val text = CourierText(LANDSCAPES.indices.map { "LANDSCAPE $it" }, "GHOST BEATEN!", "DELIVERED", "GHOST STOPS AT 0.50 KM")

    @Test
    fun `every landscape draws a full and distinct picture`() {
        val pictures = LANDSCAPES.indices.map { index ->
            val start = index * 1_000.0
            listOf(40.0 to 5_000.0, 122.0 to 5_000.0, 128.0 to 5_000.0, 700.0 to 600.0).map { (meters, ghost) ->
                picture("landscape-$index-${meters.toInt()}", start, meters, ghost)
            }
        }
        pictures.flatten().forEach { assertTrue("picture is almost empty", it.toSet().size > 60) }
        assertEquals(LANDSCAPES.size, pictures.map { it.first().contentHashCode() }.toSet().size)
    }

    @Test
    fun `borders between landscapes draw`() {
        for (index in LANDSCAPES.indices) picture("border-$index", index * 1_000.0 + 900, 97.0, 5_000.0)
    }

    @Test
    fun `ghost finish and upright size draw`() {
        picture("ghost", 0.0, 499.0, 500.0)
        picture("upright", 2_000.0, 300.0, 5_000.0, width = 216, margin = 6, sideways = false)
        picture("crop", 3_000.0, 300.0, 5_000.0, cropTop = 6)
    }

    @Test
    fun `heart rate draws beside the stats`() {
        val hud = CourierHud("1:42", "0.30 KM", "28.0 KM/H  210 W", "-112 M", heartRate = "128")
        val with = picture("heart", 0.0, 300.0, 5_000.0, hud = hud)
        val without = picture("no-heart", 0.0, 300.0, 5_000.0, hud = CourierHud(hud.clock, hud.distance, hud.stats, hud.gap))
        assertTrue(!with.contentEquals(without))
    }

    @Test
    fun `the same moment always looks the same`() {
        assertArrayEquals(picture("again", 4_000.0, 300.0, 200.0), picture("again", 4_000.0, 300.0, 200.0))
    }

    @Test
    fun `a still picture changes only its numbers until it is replaced`() {
        val screen = PixelScreen(303, CourierRenderer.HEIGHT)
        val renderer = CourierRenderer(screen, text, 12, 1)
        fun input(seconds: Double) = BikeInput(200 + seconds * 6, seconds, speedKph = 21.6, cadenceRpm = 60.0, powerWatts = 110)
        val game = CourierGame(CourierRide("ride", 0.0, Ghost(5_000.0, 5.0)), input(0.0))
        var seconds = 0.0

        fun after(wait: Int): IntArray {
            repeat(wait * 10) {
                seconds += 0.1
                game.step(0.1, input(seconds))
            }
            renderer.renderStill(game, CourierHud("0:%02d".format(seconds.toInt()), "", "", ""))
            return screen.colors.copyOf()
        }

        // Rows without numbers or messages.
        fun IntArray.scenery() = copyOfRange(303 * 50, 303 * 115)
        val first = after(1)
        val later = after(5)
        assertArrayEquals(first.scenery(), later.scenery())
        assertTrue("numbers stand still", !first.contentEquals(later))
        assertTrue("picture is never replaced", !after(CourierRenderer.STILL_SECONDS.toInt()).scenery().contentEquals(first.scenery()))
    }

    @Test
    fun `a very long journey still draws`() {
        picture("far", 1_000_000.0, 40.0, 500.0)
    }

    private fun picture(
        name: String,
        start: Double,
        meters: Double,
        ghostMeters: Double,
        width: Int = 303,
        margin: Int = 12,
        cropTop: Int = 1,
        sideways: Boolean = true,
        hud: CourierHud? = null,
    ): IntArray {
        val screen = PixelScreen(width, CourierRenderer.HEIGHT)
        val before = (meters - 12).coerceAtLeast(0.0)
        fun input(seconds: Double) = BikeInput(before + seconds * 5, 98 + seconds, speedKph = 18.0, cadenceRpm = 62.0, powerWatts = 110, heartRateBpm = 128)
        val game = CourierGame(CourierRide("ride", start, Ghost(ghostMeters, 5.0)), input(0.0))
        var frame = 0
        while (game.rideMeters < meters) game.step(1 / 30.0, input(frame++ / 30.0))
        val shown = hud ?: if (sideways) CourierHud("1:42", "%.2f KM".format(java.util.Locale.US, meters / 1_000), "18.0 KM/H  62 RPM  110 W", "-12 M") else CourierHud("1:42", "", "", "")
        CourierRenderer(screen, text, margin, cropTop).render(game, shown)
        save(name, screen)
        return screen.colors
    }

    private fun save(name: String, screen: PixelScreen) {
        val folder = File("build/reports/night-courier").apply { mkdirs() }
        val header = "P6 ${screen.width} ${screen.height} 255\n".toByteArray()
        val pixels = ByteArray(screen.colors.size * 3) { (screen.colors[it / 3] shr (16 - it % 3 * 8)).toByte() }
        File(folder, "$name.ppm").writeBytes(header + pixels)
    }
}
