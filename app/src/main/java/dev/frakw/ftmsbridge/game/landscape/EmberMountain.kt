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
import dev.frakw.ftmsbridge.game.eachCell
import dev.frakw.ftmsbridge.game.hash
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.ridge
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

internal object EmberMountain : Landscape {
    override val nameRes = R.string.courier_ember_mountain
    override val ambient = Ambient(0.56, 0.4, 0.5)
    override val ground = GroundPalette(grass = 0x74606c, path = 0x5c4850, pebble = 0xc86840, soil = 0x2c1c28)
    override val house = HousePalette(wall = 0x74686c, roof = 0x5c2c30, trim = 0x34242c, door = 0xc87838)
    override val foreground = 0x10060a

    private const val VOLCANO = 66
    private val sky = intArrayOf(0x100818, 0x240c24, 0x481428, 0x842c2c, 0xd06030)
    private val farRidge = Ridge(0.05, 106, 26, 0.03, 2, 0x44182c)
    private val nearRidge = Ridge(0.16, 110, 18, 0.045, 5, 0x2c1020)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 106)
        screen.stars(view.time, 40, 46, 0xffe0c8, 0x885060)
        screen.moon(0xffc890, 0xe09870, 0x7c3038)
        screen.eachCell(view.camera, 0.03, 460, 160) { i, x -> volcano(screen, x + 80, view.time, i) }
        screen.ridge(view.camera, farRidge)
        screen.ridge(view.camera, nearRidge)
        lava(screen, view)
    }

    private fun volcano(screen: PixelScreen, x: Double, time: Double, seed: Int) {
        for (k in 0 until 16) {
            val age = wrap(time * 0.05 + k / 16.0, 1.0)
            val radius = 4 + age * 10
            val cx = x + age * 46 + sin(age * 7 + k) * 4
            screen.disc(cx, 40 - age * 30, radius, if (age < 0.3) 0x743038 else 0x3c1c30)
        }
        for (dy in -24..24) {
            for (dx in -34..34) screen.dither(snap(x) + dx, 40 + dy, 0xb84430, 0.7 * (1 - hypot(dx * 0.7, dy.toDouble()) / 24))
        }
        for (row in 0 until VOLCANO) {
            val half = snap(10 + row * 0.8 + (row * row) * 0.009)
            for (k in -half..half) {
                val rough = hash((k + 200) / 3, row / 4 + seed)
                val color = when {
                    abs(k) > half - 2 && row < 34 -> if (row < 16) 0xd06038 else 0x94403c
                    k > half * 0.25 + rough * 6 -> 0x5c2030
                    else -> 0x34121f
                }
                screen.px(x + k, 42.0 + row, color)
            }
        }
        screen.rect(x - 9, 41.0, 19, 3, 0xffc050, GLOW)
        for (stream in 0 until 3) {
            val length = 34 + (hash(stream, seed) * 24).toInt()
            for (row in 0 until length) {
                val position = x + (stream - 1) * (5 + row * 0.55) + sin(row * 0.22 + stream * 2) * 2.5
                val wide = 5 - row * 4 / length
                val hot = sin(row * 0.5 - time * 3 + stream) > 0
                screen.rect(position - wide / 2, 43.0 + row, wide, 1, if (hot) 0xffb048 else 0xf06030, GLOW)
            }
        }
    }

    private fun lava(screen: PixelScreen, view: View) {
        val offset = floor(view.camera * 0.4).toInt()
        for (y in 104 until screen.height) {
            for (x in 0 until screen.width) {
                val u = x + offset
                val crust = sin(u * 0.09 + y * 1.7) + sin(u * 0.041 - y * 0.8 + view.time * 0.4)
                screen.px(
                    x,
                    y,
                    if (y == 104 || crust > 1.1) {
                        0xffc858
                    } else if (crust > 0.2) {
                        0xf07030
                    } else {
                        0xa83028
                    },
                )
            }
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) = if (hash(seed, 31) > 0.5) charredTree(screen, x, y, seed) else basalt(screen, x, y, seed)

    private fun charredTree(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        val tall = 44 + hash(seed, 10) * 20
        val lean = (hash(seed, 11) - 0.5) * 12
        for (k in 0..tall.toInt()) screen.rect(x + lean * k / tall - 2, y - k, if (k < tall * 0.5) 5 else 3, 1, if (k % 6 == 0) 0x3c2c38 else 0x5c4850, 0.9f)
        for (k in 0 until 6) {
            val side = if (k % 2 == 0) -1 else 1
            val foot = tall * (0.45 + k * 0.1)
            val reach = 17 - k * 2
            val elbowX = x + lean * foot / tall + side * reach * 0.6
            screen.line(x + lean * foot / tall, y - foot, elbowX, y - foot - 4, 0x5c4850, 0.9f, 2)
            screen.line(elbowX, y - foot - 4, elbowX + side * reach * 0.4, y - foot - 12, 0x5c4850, 0.9f)
        }
    }

    private fun basalt(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        for (k in 0 until 6) {
            val left = x - 21 + k * 7
            val tall = 10 + snap(hash(seed, k + 20) * 14 + sin(k * PI / 5) * 16)
            screen.rect(left, y - tall, 7, tall + 2, 0x54444e, 0.9f)
            screen.rect(left + 5, y - tall, 2, tall + 2, 0x74606a, 0.9f)
            screen.rect(left, y - tall, 1, tall + 2, 0x30222c, 0.9f)
            screen.rect(left + 1, y - tall, 5, 2, 0x8c7880, 0.9f)
        }
    }

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        for (offset in intArrayOf(-13, 1, 14)) fireLily(screen, x + offset, y, 16 + hash(seed, offset + 60) * 24, seed + offset, time)
    }

    private fun fireLily(screen: PixelScreen, x: Double, y: Double, tall: Double, seed: Int, time: Double) {
        screen.line(x, y, x, y - tall, 0x8c4438, 0.9f, 2)
        for (k in 0 until 3) screen.line(x, y - 2 - k * 4, x + (if (k % 2 == 0) -7 else 7), y - 7 - k * 4, 0x8c4438, 0.9f)
        for (row in 0 until 15) {
            val flicker = sin(time * 8 + row * 0.7 + seed) * row * 0.1
            val half = snap(sin((row + 2) / 17.0 * PI) * (6 - row * 0.12))
            for (q in -half..half) {
                val color = when {
                    abs(q) < half * 0.4 && row < 9 -> 0xfff0a0
                    abs(q) < half * 0.8 -> 0xffb040
                    else -> 0xf05c30
                }
                screen.px(x + 1 + q + flicker, y - tall - row + 2, color, GLOW)
            }
        }
        screen.light(x, y - tall - 5, 42 + 4 * sin(time * 7 + seed), 0xff8038, 0.7)
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until (44 * strength).toInt()) {
            val y = 140 - wrap(hash(i, 71) * 150 + view.time * (10 + hash(i, 73) * 16), 130.0)
            val x = wrap(hash(i, 72) * screen.width - view.camera * 0.7 + sin(view.time * 1.5 + i) * 8, screen.width + 12.0) - 6
            if (sin(view.time * 5 + i * 2) > -0.5) screen.px(x, y, if (i % 3 == 0) 0xffd070 else 0xf07038, GLOW)
        }
    }
}
