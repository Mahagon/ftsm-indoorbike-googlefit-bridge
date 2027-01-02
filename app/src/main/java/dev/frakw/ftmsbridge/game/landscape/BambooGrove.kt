package dev.frakw.ftmsbridge.game.landscape

import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.game.Ambient
import dev.frakw.ftmsbridge.game.GLOW
import dev.frakw.ftmsbridge.game.GroundPalette
import dev.frakw.ftmsbridge.game.HousePalette
import dev.frakw.ftmsbridge.game.Landscape
import dev.frakw.ftmsbridge.game.PixelScreen
import dev.frakw.ftmsbridge.game.UNLIT
import dev.frakw.ftmsbridge.game.View
import dev.frakw.ftmsbridge.game.dome
import dev.frakw.ftmsbridge.game.eachCell
import dev.frakw.ftmsbridge.game.hash
import dev.frakw.ftmsbridge.game.mix
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.moonX
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

internal object BambooGrove : Landscape {
    override val nameRes = R.string.courier_bamboo_grove
    override val ambient = Ambient(0.46, 0.6, 0.56)
    override val ground = GroundPalette(grass = 0x90c070, path = 0xa09c78, pebble = 0xd8d8b0, soil = 0x304840)
    override val house = HousePalette(wall = 0xe0dcc0, roof = 0x48605c, trim = 0x5c4838, door = 0xb85848)
    override val foreground = 0x061410

    private class Stand(val parallax: Double, val gap: Int, val wide: Int, val stalk: Int, val edge: Int, val leaf: Int, val seed: Int)

    private val sky = intArrayOf(0x0c2428, 0x14403c, 0x246050, 0x489070, 0xa0c890)
    private val stands = listOf(
        Stand(0.06, 11, 2, 0x307058, 0x3c8064, 0x3c7c60, 2),
        Stand(0.15, 23, 4, 0x1c5448, 0x347458, 0x2c6850, 5),
        Stand(0.32, 52, 6, 0x103834, 0x24584c, 0x184c40, 9),
    )

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 104)
        screen.stars(view.time, 30, 50, 0xe8fff0, 0x589880)
        screen.moon(0xf8f8d8, 0xd0dcb8, 0x509078)
        for (stand in stands) {
            stalks(screen, view, stand)
            mist(screen, view, stand)
        }
    }

    private fun stalks(screen: PixelScreen, view: View, stand: Stand) = screen.eachCell(view.camera, stand.parallax, stand.gap, 24) { i, cell ->
        val x = cell + hash(i, stand.seed) * stand.gap * 0.7
        // The moon shines through a clearing in every layer.
        if (abs(x - screen.moonX) > 20 + stand.wide) {
            screen.rect(x, 0.0, stand.wide, screen.height, stand.stalk)
            screen.rect(x + stand.wide - 1, 0.0, 1, screen.height, stand.edge)
            val joint = (hash(i, stand.seed + 1) * 14).toInt()
            for (y in joint until screen.height step 9 + stand.wide * 2) screen.rect(x - 1, y.toDouble(), stand.wide + 2, 1, stand.edge)
            for (k in 0 until 3) leaves(screen, x + stand.wide / 2, 28 + hash(i, k + 30) * 44, stand.wide + 4, i + k, stand.leaf, UNLIT)
        }
    }

    private fun leaves(screen: PixelScreen, x: Double, y: Double, length: Int, seed: Int, color: Int, material: Float) {
        for (k in 0 until 4) {
            val side = if ((k + seed) % 2 == 0) 1 else -1
            screen.line(x, y, x + side * length, y + k * 2 + 1, color, material, if (k % 2 == 0) 2 else 1)
        }
    }

    private fun mist(screen: PixelScreen, view: View, stand: Stand) {
        for (y in 84 until 112) {
            val amount = 0.34 - abs(y - 100) / 40.0
            for (x in 0 until screen.width) screen.dither(x, y, 0x88b898, amount + 0.12 * sin((x + view.camera * stand.parallax) * 0.03 + view.time * 0.3 + stand.seed))
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.45 -> for (k in -2..2) stalk(screen, x + k * 8, y, 52 + hash(seed, k + 20) * 24, seed + k, time, 0x689848, 0xa0c868, 0.9f)
            kind > 0.2 -> panda(screen, x, y, time + seed)
            else -> cairn(screen, x, y)
        }
    }

    private fun stalk(
        screen: PixelScreen,
        x: Double,
        y: Double,
        tall: Double,
        seed: Int,
        time: Double,
        dark: Int,
        light: Int,
        material: Float,
    ) {
        for (row in 0..tall.toInt()) {
            val sway = (row / tall).pow(2) * (sin(time * 0.8 + seed) * 2 + (hash(seed, 3) - 0.5) * 14)
            screen.rect(x + sway - 1, y - row, 3, 1, if (row % 10 == 9) light else dark, material)
            screen.rect(x + sway + 1, y - row, 1, 1, light, material)
            if (row > tall * 0.45 && row % 9 == 0) leaves(screen, x + sway, y - row, 9, seed + row / 9, if (row % 2 == 0) light else dark, material)
        }
    }

    private fun panda(screen: PixelScreen, x: Double, y: Double, time: Double) {
        val white = 0xf0f0e4
        val black = 0x383848
        val chew = if (sin(time * 5) > 0) 1 else 0
        screen.disc(x, y - 9, 11.0, white, 0.9f)
        for (side in intArrayOf(-1, 1)) {
            screen.disc(x + side * 9, y - 3, 4.5, black, 0.9f)
            screen.disc(x + side * 6.5, y - 30, 3.2, black, 0.9f)
        }
        screen.disc(x, y - 23, 8.5, white, 0.9f)
        for (side in intArrayOf(-1, 1)) {
            screen.disc(x + side * 3.5, y - 24, 2.0, black, 0.9f)
            screen.px(x + side * 3.5, y - 24, white, 0.9f)
        }
        screen.rect(x - 1, y - 21, 3, 2, black, 0.9f)
        screen.rect(x - 1, y - 18, 3, 1 + chew, 0x884c50, 0.9f)
        screen.line(x - 9, y - 14, x + 3, y - 13, black, 0.9f, 4)
        screen.line(x + 2, y - 8.0 - chew, x + 9, y - 27.0 - chew, 0x80b050, 0.9f, 2)
        leaves(screen, x + 9, y - 27.0 - chew, 6, 0, 0xa0c868, 0.9f)
    }

    private fun cairn(screen: PixelScreen, x: Double, y: Double) {
        for (k in 0 until 4) {
            val half = 11.0 - k * 2.5
            screen.dome(x + k % 2, y - 6 - k * 6, half, 4, 0x748078, 0xa0aca0, 0.9f)
            screen.rect(x + k % 2 - half, y - 2 - k * 6, snap(half * 2) + 1, 2, 0x58645c, 0.9f)
        }
    }

    /** The shining bamboo of the old tale about the moon princess. */
    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        for (k in intArrayOf(-2, 2, -1, 1)) stalk(screen, x + k * 9, y, 42 + hash(seed, k + 20) * 20, seed + k, time, 0x689848, 0xa0c868, 0.9f)
        for (row in 0 until 58) {
            val joint = row % 14 == 13
            // One section shines brightest, fading towards its ends.
            val shine = max(0.0, 1 - abs(row - 21) / 8.0)
            screen.rect(x - 3, y - row, 7, 1, if (joint) 0xf0ffb0 else mix(0xb8e860, 0xfffce0, shine), GLOW)
            screen.rect(x - 3, y - row, 2, 1, mix(0x80c048, 0xf0f0a0, shine), GLOW)
        }
        leaves(screen, x, y - 57, 13, seed, 0xd0ff80, GLOW)
        leaves(screen, x, y - 46, 10, seed + 1, 0xd0ff80, GLOW)
        for (k in 0 until 6) screen.px(x + sin(time + k * 2) * 16, y - 10 - wrap(time * 6 + k * 9, 52.0), 0xf8ffb0, GLOW)
        screen.light(x, y - 24, 60 + 3 * sin(time * 1.6 + seed), 0xc8ff78, 0.85)
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until (20 * strength).toInt()) {
            val y = wrap(hash(i, 71) * 150 + view.time * 9, 144.0) - 4
            val x = wrap(hash(i, 72) * screen.width - view.camera * 0.9 + sin(view.time * 1.4 + i) * 12, screen.width + 12.0) - 6
            screen.line(x, y, x + 3, y + sin(view.time * 3 + i) * 2, if (i % 2 == 0) 0xb0d880 else 0x70a860, 1f)
        }
    }
}
