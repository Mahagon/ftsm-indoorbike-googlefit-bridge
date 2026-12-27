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
import dev.frakw.ftmsbridge.game.water
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

internal object SilverLake : Landscape {
    override val nameRes = R.string.courier_silver_lake
    override val ambient = Ambient(0.36, 0.5, 0.68)
    override val ground = GroundPalette(grass = 0x5c9c74, path = 0x7c7868, pebble = 0xa8a48c, soil = 0x2c4048)
    override val house = HousePalette(wall = 0x88a0a0, roof = 0x34586c, trim = 0x34444c, door = 0xb86048)
    override val foreground = 0x061418

    private val sky = intArrayOf(0x081430, 0x0e2448, 0x163c60, 0x24607c, 0x4c9494)
    private val ridge = Ridge(0.04, 88, 34, 0.013, 2, 0x1c4a64)
    private val shorePine = PineLook(0x103044, 0x18405a, UNLIT)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 88)
        screen.stars(view.time, 70, 64, 0xe8f8ff, 0x6090b0)
        screen.moon(0xf0f0dc, 0xc8d0c0, 0x5094a0)
        screen.ridge(view.camera, ridge)
        screen.eachCell(view.camera, 0.08, 7, 12) { i, x ->
            screen.pine(x + hash(i, 1) * 4, 89.0, 6 + hash(i, 2) * 9, 6, shorePine, i)
        }
        screen.water(view.camera, view.time, 89, 0x143c58, 0x347890, 0xf0f0c8)
        screen.eachCell(view.camera, 0.25, 170, 40) { i, x ->
            sailboat(screen, x + hash(i, 5) * 60, 98 + snap(sin(view.time * 1.5 + i)))
        }
    }

    private fun sailboat(screen: PixelScreen, x: Double, y: Int) {
        val deck = y.toDouble()
        for (k in 0 until 4) screen.rect(x - 12 + k, deck + k, 24 - k * 2, 1, 0x3c2c34)
        screen.rect(x, deck - 24, 1, 24, 0x3c2c34)
        for (k in 0 until 20) screen.rect(x + 2, deck - 23 + k, ceil(1 + k * 0.55).toInt(), 1, 0xa8c0c0)
        screen.rect(x - 9, deck - 4, 2, 3, 0xffd870, GLOW)
        screen.rect(x - 9, deck + 5, 2, 4, 0xa88850, GLOW)
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) = if (hash(seed, 31) > 0.45) birch(screen, x, y, seed) else reeds(screen, x, y, seed)

    private fun birch(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        val tall = 52 + (hash(seed, 10) * 22).toInt()
        val lean = (hash(seed, 32) - 0.5) * 8
        for (k in 0 until 7) {
            val cx = x + lean + (hash(seed, k + 40) - 0.5) * 30
            val cy = y - tall - (hash(seed, k + 50) - 0.35) * 16
            screen.disc(cx, cy, 7.0, 0x3c7c6c, 0.8f)
            for (q in 0 until 16) {
                screen.px(cx + (hash(seed * 9 + k, q) - 0.3) * 10, cy - hash(seed * 9 + k, q + 20) * 6, 0x74b888, 0.8f)
            }
        }
        for (k in 0..tall) {
            screen.rect(x + lean * k / tall, y - k, 3, 1, if (hash(seed, k) > 0.8) 0x40444c else 0xd0d4cc, 0.9f)
        }
    }

    private fun reeds(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        for (k in 0 until 11) {
            val tall = 14 + hash(seed, k) * 18
            val foot = x + k * 2 - 10
            val tip = foot + (hash(k, seed) - 0.5) * 6
            screen.line(foot, y, tip, y - tall, 0x6c9c64, 0.9f)
            if (k % 3 == 0) screen.rect(tip, y - tall - 4, 2, 6, 0x8c5c3c, 0.9f)
        }
    }

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        for (offset in intArrayOf(-11, 0, 12)) flower(screen, x + offset, y, 14 + hash(seed, offset + 60) * 20, seed + offset, time)
    }

    private fun flower(screen: PixelScreen, x: Double, y: Double, tall: Double, seed: Int, time: Double) {
        val head = x + sin(time * 1.4 + seed) * 2
        screen.line(x, y, head, y - tall, 0x4c9878, 0.9f, 2)
        for (k in -3..3) {
            val angle = k * 0.42 - PI / 2
            val reach = 11 - abs(k)
            val color = if (k % 2 != 0) 0x60b8ff else 0xc8f0ff
            screen.line(head, y - tall, head + cos(angle) * reach, y - tall + sin(angle) * reach, color, GLOW, 2)
        }
        screen.disc(head, y - tall, 2.0, 0xfff4c0, GLOW)
        screen.light(x, y - tall, 42.0, 0x60b8ff, 0.75)
    }
}
