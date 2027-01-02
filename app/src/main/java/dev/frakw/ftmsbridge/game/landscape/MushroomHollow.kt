package dev.frakw.ftmsbridge.game.landscape

import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.game.Ambient
import dev.frakw.ftmsbridge.game.GLOW
import dev.frakw.ftmsbridge.game.GroundPalette
import dev.frakw.ftmsbridge.game.HousePalette
import dev.frakw.ftmsbridge.game.Landscape
import dev.frakw.ftmsbridge.game.PixelScreen
import dev.frakw.ftmsbridge.game.Ridge
import dev.frakw.ftmsbridge.game.View
import dev.frakw.ftmsbridge.game.dome
import dev.frakw.ftmsbridge.game.eachCell
import dev.frakw.ftmsbridge.game.hash
import dev.frakw.ftmsbridge.game.mix
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.ridge
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.taper
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

internal object MushroomHollow : Landscape {
    override val nameRes = R.string.courier_mushroom_hollow
    override val ambient = Ambient(0.46, 0.42, 0.7)
    override val ground = GroundPalette(grass = 0x58a890, path = 0x74608c, pebble = 0xd890c8, soil = 0x2c2448)
    override val house = HousePalette(wall = 0xe8d8c0, roof = 0xc04858, trim = 0x5c3c50, door = 0x58a890)
    override val foreground = 0x0c0820

    private val sky = intArrayOf(0x0c1030, 0x18204c, 0x2c2c6c, 0x4c3880, 0x7c4c90)
    private val hills = Ridge(0.22, 112, 14, 0.03, 4, 0x241c4c)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 104)
        screen.stars(view.time, 60, 60, 0xf0e8ff, 0x7c74b0)
        screen.moon(0xf0e4f8, 0xc8bce0, 0x6c58a8)
        screen.eachCell(view.camera, 0.06, 86, 60) { i, x -> giant(screen, x + hash(i, 1) * 40, 50 + hash(i, 2) * 22, 24 + hash(i, 3) * 14, 0x3c3478, 0x50448c, null) }
        screen.eachCell(view.camera, 0.14, 130, 60) { i, x -> giant(screen, x + hash(i, 4) * 60, 62 + hash(i, 5) * 18, 20 + hash(i, 6) * 12, 0x342868, 0x6c3c80, 0x70d8c8) }
        screen.ridge(view.camera, hills)
    }

    private fun giant(screen: PixelScreen, x: Double, top: Double, half: Double, stem: Int, cap: Int, spots: Int?) {
        val rows = snap(half * 0.62)
        screen.taper(x, top + rows, 112 - snap(top) - rows, half * 0.14, half * 0.26, stem, mix(stem, cap, 0.5))
        screen.rect(x - half * 0.8, top + rows, snap(half * 1.6), 2, stem)
        screen.dome(x, top, half, rows, cap, mix(cap, 0xffffff, 0.1))
        if (spots == null) return
        for (k in 0 until 6) screen.rect(x + (k - 2.5) * half * 0.27, top + rows * (0.72 - 0.35 * sin((k + 0.5) / 6 * PI)), 2, 2, spots)
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.45 -> toadstool(screen, x, y, 26 + hash(seed, 10) * 18, 15.0, if (kind > 0.7) 0xd84c58 else 0xd88848)
            kind > 0.2 -> for (k in 0 until 4) toadstool(screen, x - 17 + k * 11, y, 9 + hash(seed, k) * 13, 6.0, 0xb08878)
            else -> fern(screen, x, y)
        }
    }

    private fun toadstool(screen: PixelScreen, x: Double, y: Double, tall: Double, half: Double, color: Int) {
        val rows = snap(half * 0.8)
        screen.taper(x, y - tall, snap(tall) + 1, half * 0.16, half * 0.3, 0xc8b8b0, 0xf0e4d4, 0.9f)
        screen.rect(x - half * 0.8, y - tall, snap(half * 1.6) + 1, 2, 0x8c7080, 0.9f)
        screen.dome(x, y - tall - rows, half, rows, color, mix(color, 0xffffff, 0.2), 0.9f)
        for (k in 0 until 4) screen.disc(x + (k - 1.5) * half * 0.48, y - tall - rows * (if (k % 2 == 0) 0.3 else 0.62), half / 10, 0xfff0e0, 0.9f)
    }

    /** Curled tips, because young ferns look more like a fairy tale than open ones. */
    private fun fern(screen: PixelScreen, x: Double, y: Double) {
        for (k in -2..2) {
            val tall = 26.0 - abs(k) * 5
            for (row in 0 until tall.toInt()) screen.rect(x + k * 4 + k * (row / tall).pow(2) * 6, y - row, 2, 1, if (row % 3 == 0) 0x80c8a0 else 0x489078, 0.9f)
            screen.ring(x + k * 10 + 2, y - tall - 1, 3, 0x80c8a0, 0.9f)
        }
    }

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        for (k in -1..1) {
            val color = if ((seed + k) % 2 == 0) 0x50e8d8 else 0xf078e0
            val tall = 36 + hash(seed, k + 20) * 16 - abs(k) * 20
            val half = 15.0 - abs(k) * 6
            val cx = x + k * 17
            val rows = snap(half * 0.75)
            screen.taper(cx, y - tall, snap(tall) + 1, half * 0.14, half * 0.24, mix(color, 0x403868, 0.6), mix(color, 0xffffff, 0.3), GLOW)
            screen.dome(cx, y - tall - rows, half, rows, color, mix(color, 0xffffff, 0.5), GLOW)
            for (drop in -2..2) {
                val fall = wrap(time * 7 + drop * 5 + seed, 16.0)
                screen.rect(cx + drop * half * 0.36, y - tall + fall, 1, 2, mix(color, 0xffffff, 0.4), GLOW)
            }
            screen.light(cx, y - tall, 30 + half + 3 * sin(time * 2 + k), color, 0.6)
        }
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until (40 * strength).toInt()) {
            val y = 124 - wrap(hash(i, 71) * 110 + view.time * (3 + hash(i, 73) * 5), 100.0)
            val x = wrap(hash(i, 72) * screen.width - view.camera * 0.6 + sin(view.time + i) * 9, screen.width + 12.0) - 6
            if (sin(view.time * 2 + i) > -0.4) screen.px(x, y, if (i % 2 == 0) 0x88f0e0 else 0xf0a0e8, GLOW)
        }
    }
}
