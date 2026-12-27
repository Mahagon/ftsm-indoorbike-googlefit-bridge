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
import dev.frakw.ftmsbridge.game.water
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

internal object WhaleCoast : Landscape {
    override val nameRes = R.string.courier_whale_coast
    override val ambient = Ambient(0.4, 0.48, 0.7)
    override val ground = GroundPalette(grass = 0xb8b078, path = 0xc8a878, pebble = 0xf0d8a8, soil = 0x5c5060)
    override val house = HousePalette(wall = 0xd8d4c8, roof = 0x386088, trim = 0x44546c, door = 0xd8a040)
    override val foreground = 0x0a1020

    private const val WHALE_EVERY = 900.0
    private val sky = intArrayOf(0x0a0e30, 0x14204c, 0x24406c, 0x406c8c, 0x7ca4a0)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 90)
        screen.stars(view.time, 80, 66, 0xf0f8ff, 0x7090b8)
        screen.moon(0xf8f0d0, 0xd8d0b0, 0x5880a0)
        screen.water(view.camera, view.time, 90, 0x1c3c64, 0x4c84a4, 0xf8f0d0)
        screen.eachCell(view.camera, 0.1, 300, 180) { i, x -> lighthouse(screen, x + 110, view.time * 0.7 + i) }
        for (row in 0 until 3) {
            for (x in 0 until screen.width) {
                if (sin((x + view.camera * 0.5) * 0.05 + row * 2 + view.time * 0.6) > 0.1) {
                    screen.px(x, 99 + row * 5 + snap(sin(x * 0.07 + view.time + row) * 1.5), 0xa8d0d8)
                }
            }
        }
        if (view.newGround) {
            whale(screen, screen.width + 60 - wrap(view.camera * 0.36, WHALE_EVERY), 44 + 4 * sin(view.time * 1.1), view.time)
        }
    }

    private fun lighthouse(screen: PixelScreen, x: Double, angle: Double) {
        val direction = cos(angle)
        val length = 170 * abs(direction)
        for (k in 6 until max(6, length.toInt())) {
            val spread = (k * 0.09).toInt()
            for (q in -spread..spread) screen.dither(snap(x + sign(direction) * k), 37 + q, 0xf0e8b0, 0.6 * (1 - k / length))
        }
        for (k in 0 until 14) screen.rect(x - 14 - k, 84 + k * 0.8, 28 + k * 2, 2, 0x243048)
        for (row in 0 until 42) {
            val half = 4 + row / 11
            val red = row / 8 % 2 != 0
            screen.rect(x - half, 43.0 + row, half * 2, 1, if (red) 0xc05058 else 0xd8d0c8)
            screen.rect(x - half, 43.0 + row, 2, 1, if (red) 0x883850 else 0xa09cb0)
        }
        screen.rect(x - 6, 41.0, 12, 2, 0x283048)
        screen.rect(x - 3, 34.0, 6, 7, 0xfff0a0, GLOW)
        screen.rect(x - 4, 31.0, 8, 3, 0x283048)
    }

    private fun whale(screen: PixelScreen, x: Double, y: Double, time: Double) {
        for (i in -34..34) {
            val half = sqrt(max(0.0, 1 - (i / 34.0).pow(2))) * (if (i < 0) 12.0 else 12 - i * 0.22)
            for (row in -half.toInt()..half.toInt()) {
                val color = when {
                    row > 4 -> 0xc8f0ff
                    row < -half + 2 -> 0x90d0f0
                    else -> 0x4c88c8
                }
                screen.px(x + i, y + row, color, GLOW)
            }
        }
        for (i in 0 until 7) screen.line(x - 28 + i * 4, y + 6, x - 25 + i * 4, y + 10, 0x80b8e0, GLOW)
        val beat = sin(time * 2.2) * 5
        screen.line(x + 31, y - 1, x + 46, y - 10 + beat, 0x4c88c8, GLOW, 3)
        screen.line(x + 31, y, x + 47, y + 3 + beat, 0x4c88c8, GLOW, 3)
        screen.line(x - 6, y + 8, x + 3, y + 19 - beat, 0x3c70b0, GLOW, 4)
        screen.rect(x - 25, y - 1, 2, 2, 0x101830, GLOW)
        for (i in 0 until 12) {
            if (sin(time * 3 + i) > 0) screen.px(x + 40 + hash(i, 1) * 50, y - 14 + hash(i, 2) * 28, 0xc8f0ff, GLOW)
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) = if (hash(seed, 31) > 0.4) palm(screen, x, y, seed, time) else boat(screen, x, y)

    private fun palm(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val tall = 46 + (hash(seed, 10) * 18).toInt()
        val lean = 8 + hash(seed, 32) * 10
        for (k in 0..tall) {
            screen.rect(x + lean * (k.toDouble() / tall).pow(2) - 1, y - k, 4, 1, if (k % 5 == 0) 0x64483c else 0xa07c58, 0.9f)
        }
        val crownX = x + lean
        val crownY = y - tall
        for (frond in 0 until 7) {
            val angle = -PI * frond / 6
            val sway = sin(time * 1.2 + seed + frond) * 1.5
            for (k in 0 until 22) {
                val leafY = crownY + sin(angle) * k * 0.7 + k * k * 0.035 + sway * k / 22
                screen.rect(crownX + cos(angle) * k, leafY, 1, 4 - k / 7, if (k % 3 != 0) 0x3c8468 else 0x68b480, 0.9f)
            }
        }
        screen.disc(crownX, crownY + 3, 2.0, 0x7c5038, 0.9f)
    }

    private fun boat(screen: PixelScreen, x: Double, y: Double) {
        for (row in 0 until 11) {
            screen.rect(x - 8 - row * 1.3, y - 11 + row, 16 + snap(row * 2.6), 1, if (row % 4 == 3) 0x7c3c40 else 0xb85c50, 0.9f)
        }
        screen.rect(x - 8, y - 12, 17, 1, 0xf0d8a8, 0.9f)
    }

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        jellyfish(screen, x - 12, y - 30, 8, 0xff90c8, seed, time)
        jellyfish(screen, x + 10, y - 50, 10, 0x70e0e8, seed + 2, time)
    }

    private fun jellyfish(screen: PixelScreen, x: Double, y: Double, radius: Int, color: Int, seed: Int, time: Double) {
        val middle = y + sin(time * 1.3 + seed) * 5
        for (row in 0 until radius) {
            val half = snap(sqrt(1 - (1 - row.toDouble() / radius).pow(2)) * radius)
            screen.rect(x - half, middle - radius + row, half * 2 + 1, 1, if (row < 3) 0xffffff else color, GLOW)
        }
        for (k in -2..2) {
            for (row in 0 until 14) screen.px(x + k * 3 + sin(time * 3 + row * 0.5 + k) * 1.6, middle + row, color, GLOW)
        }
        screen.light(x, middle, 42.0, color, 0.6)
    }
}
