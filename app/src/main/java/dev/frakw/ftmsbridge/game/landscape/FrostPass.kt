package dev.frakw.ftmsbridge.game.landscape

import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.game.Ambient
import dev.frakw.ftmsbridge.game.GLOW
import dev.frakw.ftmsbridge.game.GroundPalette
import dev.frakw.ftmsbridge.game.HousePalette
import dev.frakw.ftmsbridge.game.Landscape
import dev.frakw.ftmsbridge.game.PineLook
import dev.frakw.ftmsbridge.game.PixelScreen
import dev.frakw.ftmsbridge.game.Ridge
import dev.frakw.ftmsbridge.game.UNLIT
import dev.frakw.ftmsbridge.game.View
import dev.frakw.ftmsbridge.game.eachCell
import dev.frakw.ftmsbridge.game.hash
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.pine
import dev.frakw.ftmsbridge.game.ridge
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sin

internal object FrostPass : Landscape {
    override val nameRes = R.string.courier_frost_pass
    override val ambient = Ambient(0.42, 0.5, 0.8)
    override val ground = GroundPalette(grass = 0xf0f8ff, path = 0xb8cce4, pebble = 0xffffff, soil = 0x7c90b8)
    override val house = HousePalette(wall = 0x9c7458, roof = 0x5c4458, trim = 0x4c3438, door = 0xb84848)
    override val foreground = 0x0c1230
    override val snow = 0xe8f4ff

    private val sky = intArrayOf(0x070a24, 0x0c1438, 0x14244c, 0x203c64, 0x345c7c)
    private val farRidge = Ridge(0.05, 102, 54, 0.014, 2, 0x283c6c, 0xa8c4e8)
    private val nearRidge = Ridge(0.12, 108, 34, 0.024, 5, 0x20305c, 0x7c9ccc)
    private val farPine = PineLook(0x182850, 0x243c68, UNLIT, 0x5474a8)
    private val nearPine = PineLook(0x2c5470, 0x48809c, 0.85f, 0xe0f0ff)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 104)
        screen.stars(view.time, 90, 76, 0xf0f8ff, 0x7088b8)
        for (band in 0 until 3) aurora(screen, view, band)
        screen.moon(0xf4f8ff, 0xc8d4ec, 0x4c74a0)
        screen.ridge(view.camera, farRidge)
        screen.ridge(view.camera, nearRidge)
        screen.eachCell(view.camera, 0.26, 15, 20) { i, x ->
            screen.pine(x + hash(i, 1) * 10, 112.0, 18 + hash(i, 2) * 16, 12, farPine, i)
        }
    }

    private fun aurora(screen: PixelScreen, view: View, band: Int) {
        for (x in 0 until screen.width) {
            val u = x + view.camera * 0.02
            val foot = 50 - band * 8 + 8 * sin(u * 0.02 + view.time * 0.25 + band * 2) + 4 * sin(u * 0.047 - view.time * 0.35 + band)
            val ray = 0.55 + 0.3 * sin(u * 0.21 + view.time * 0.9 + band) + 0.2 * sin(u * 0.47 - view.time * 0.6)
            val length = 20 + 8 * sin(u * 0.05 + band)
            for (k in 0 until ceil(length).toInt()) {
                val color = when {
                    k < length * 0.28 -> 0x8cffc0
                    k < length * 0.6 -> 0x3cc89c
                    else -> 0x6860c8
                }
                screen.dither(x, snap(foot - k), color, ray * 0.6 * (1 - k / length))
            }
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) = screen.pine(x, y, 46 + hash(seed, 10) * 36, 32, nearPine, seed + 7)

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        for (k in 0 until 5) {
            val foot = x + (k - 2) * 7
            val tall = 16 + (hash(seed, k + 20) * 34).toInt()
            val tilt = (k - 2) * 0.16
            for (row in 0 until tall) {
                val half = min(3, (tall - row) / 2)
                for (q in -half..half) {
                    val color = when {
                        q > 0 -> 0x4870c0
                        q == 0 -> 0xe0ffff
                        k % 2 != 0 -> 0x58c8d8
                        else -> 0x7c8cf0
                    }
                    screen.px(foot + tilt * row + q, y - row, color, GLOW)
                }
            }
        }
        screen.light(x, y - 16, 44 + 5 * sin(time * 1.5 + seed), 0x60d8e8, 0.7)
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until (70 * strength).toInt()) {
            val near = i % 4 == 0
            val y = wrap(hash(i, 71) * 150 + view.time * (if (near) 26 else 13), 144.0) - 4
            val drift = hash(i, 72) * screen.width - view.camera * (if (near) 1.1 else 0.4) + sin(view.time + i) * 5
            screen.px(wrap(drift, screen.width + 12.0) - 6, y, if (near) 0xffffff else 0x90a8d0, if (near) GLOW else UNLIT)
        }
    }
}
