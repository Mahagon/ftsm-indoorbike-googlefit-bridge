package dev.frakw.ftmsbridge.game.landscape

import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.game.Ambient
import dev.frakw.ftmsbridge.game.GLOW
import dev.frakw.ftmsbridge.game.GroundPalette
import dev.frakw.ftmsbridge.game.HousePalette
import dev.frakw.ftmsbridge.game.Landscape
import dev.frakw.ftmsbridge.game.PixelScreen
import dev.frakw.ftmsbridge.game.View
import dev.frakw.ftmsbridge.game.eachCell
import dev.frakw.ftmsbridge.game.hash
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.stars
import kotlin.math.ceil
import kotlin.math.sin

internal object RedCanyon : Landscape {
    override val nameRes = R.string.courier_red_canyon
    override val ambient = Ambient(0.5, 0.4, 0.58)
    override val ground = GroundPalette(grass = 0xc87848, path = 0xa85c40, pebble = 0xd88c5c, soil = 0x542c38)
    override val house = HousePalette(wall = 0xd09468, roof = 0x9c4c38, trim = 0x64302c, door = 0x3c8c8c)
    override val foreground = 0x180810

    private class Mesas(
        val parallax: Double,
        val gap: Int,
        val base: Int,
        val rock: Int,
        val band: Int,
        val edge: Int,
        val height: Int,
        val variation: Int,
        val seed: Int,
    )

    private val sky = intArrayOf(0x120c30, 0x2c1448, 0x582058, 0x943c58, 0xd87050)
    private val farMesas = Mesas(0.07, 88, 106, 0x742c50, 0x80345a, 0x944060, 24, 30, 3)
    private val nearMesas = Mesas(0.2, 132, 112, 0x4c1c3c, 0x5c2444, 0x702c4c, 22, 40, 13)
    private val blossoms = arrayOf(
        0 to 1.0,
        -3 to 0.72,
        3 to 0.42,
        -1 to 0.24,
        -11 to 0.82,
        -14 to 0.6,
        12 to 0.94,
        15 to 0.72,
    )

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 104)
        screen.stars(view.time, 70, 60, 0xfff0e0, 0x9c70a8)
        screen.moon(0xffd8a0, 0xe8a878, 0x90405c)
        screen.rect(0, 104, screen.width, screen.height - 104, 0x54243c)
        mesas(screen, view, farMesas)
        mesas(screen, view, nearMesas)
    }

    private fun mesas(screen: PixelScreen, view: View, layer: Mesas) = screen.eachCell(view.camera, layer.parallax, layer.gap, layer.gap) { i, cell ->
        val wide = layer.gap * (0.5 + hash(i, layer.seed) * 0.42)
        val tall = snap(layer.height + hash(i, layer.seed + 1) * layer.variation)
        val x = cell + hash(i, layer.seed + 2) * layer.gap * 0.3
        for (row in 0 until tall + 12) {
            val step = when {
                row < tall * 0.45 -> 0.0
                row < tall * 0.55 -> 3.0
                else -> 3 + (row - tall * 0.55) * 0.8
            }
            val rough = snap(hash(i * 40 + row / 4, layer.seed) * 2)
            val left = snap(x - step - rough)
            val width = snap(wide + step * 2 + rough)
            screen.rect(left, layer.base - tall + row, width, 1, if (row % 9 < 2) layer.band else layer.rock)
            screen.rect(left + width - 4, layer.base - tall + row, 4, 1, layer.edge)
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        if (hash(seed, 31) > 0.35) {
            cactus(screen, x, y, 34 + hash(seed, 10) * 22)
        } else {
            boulder(screen, x - 9, y, 6)
            boulder(screen, x + 2, y, 9)
            boulder(screen, x + 13, y, 5)
        }
    }

    private fun boulder(screen: PixelScreen, x: Double, y: Double, radius: Int) {
        screen.disc(x, y - radius * 0.5, radius.toDouble(), 0x94503c, 0.9f)
        screen.disc(x + 2, y - radius * 0.7, radius * 0.5, 0xc87c54, 0.9f)
    }

    private fun cactus(screen: PixelScreen, x: Double, y: Double, tall: Double) {
        screen.rect(x - 11, y - tall * 0.45, 10, 5, 0x4c8460, 0.9f)
        screen.rect(x + 1, y - tall * 0.6, 11, 5, 0x4c8460, 0.9f)
        stem(screen, x - 11, y - tall * 0.8, y - tall * 0.45 + 4)
        stem(screen, x + 12, y - tall * 0.92, y - tall * 0.6 + 4)
        stem(screen, x, y - tall, y + 1)
    }

    private fun stem(screen: PixelScreen, x: Double, top: Double, bottom: Double) {
        val length = ceil(bottom - top).toInt()
        screen.rect(x - 3, top + 1, 6, length, 0x4c8460, 0.9f)
        screen.rect(x - 2, top, 4, 1, 0x4c8460, 0.9f)
        screen.rect(x + 1, top + 1, 1, length, 0x78b478, 0.9f)
        screen.rect(x - 2, top + 3, 1, length - 3, 0x346450, 0.9f)
    }

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val tall = 34 + hash(seed, 10) * 22
        cactus(screen, x, y, tall)
        blossoms.forEachIndexed { index, (offset, share) ->
            val top = y - tall * share - 1
            screen.disc(x + offset, top, 2.0, if (index % 2 != 0) 0xff70b0 else 0xffd060, GLOW)
            screen.px(x + offset, top, 0xffffff, GLOW)
        }
        screen.light(x, y - 28, 46 + 4 * sin(time * 2 + seed), 0xff80a8, 0.75)
    }
}
