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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

internal object WindmillFields : Landscape {
    override val nameRes = R.string.courier_windmill_fields
    override val ambient = Ambient(0.44, 0.42, 0.62)
    override val ground = GroundPalette(grass = 0xd0a848, path = 0x90704c, pebble = 0xc09c68, soil = 0x443040)
    override val house = HousePalette(wall = 0xd0b890, roof = 0xa86038, trim = 0x64402c, door = 0x486898)
    override val foreground = 0x140c18

    private val sky = intArrayOf(0x14102c, 0x261c4c, 0x443068, 0x74507c, 0xb87c78)
    private val farRidge = Ridge(0.05, 100, 20, 0.009, 1, 0x5c4470)
    private val nearRidge = Ridge(0.12, 106, 18, 0.012, 3, 0x483860)
    private val balloons = intArrayOf(0xff7058, 0xffb848, 0x58c8b8)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 100)
        screen.stars(view.time, 60, 60, 0xfff0e0, 0x8c78a8)
        screen.moon(0xf8e4b0, 0xdcbc84, 0x80608c)
        screen.ridge(view.camera, farRidge)
        screen.ridge(view.camera, nearRidge)
        screen.eachCell(view.camera, 0.3, 112, 40) { i, x ->
            windmill(screen, x + hash(i, 1) * 40, 54 + snap(hash(i, 2) * 12), view.time * 0.7 + i)
        }
        val offset = floor(view.camera * 0.6).toInt()
        for (x in 0 until screen.width) {
            val tall = 3 + hash(x + offset, 3) * 5
            screen.rect(x, snap(108 - tall), 1, 30, if (tall > 6) 0xa07c50 else 0x7c5c50, 0.4f)
        }
    }

    private fun windmill(screen: PixelScreen, x: Double, top: Int, angle: Double) {
        val hub = top.toDouble()
        for (y in top until 108) {
            val half = 5 + snap((y - top) / 9.0)
            screen.rect(x - half, y.toDouble(), half * 2, 1, 0x302444)
            screen.rect(x + half - 3, y.toDouble(), 3, 1, 0x44325c)
        }
        screen.disc(x, hub, 5.0, 0x201830)
        screen.rect(x - 2, 82.0, 4, 5, 0xffc868, GLOW)
        screen.rect(x - 2, 96.0, 4, 5, 0xffc868, GLOW)
        for (blade in 0 until 4) {
            val dx = cos(angle + blade * PI / 2)
            val dy = sin(angle + blade * PI / 2)
            screen.line(x, hub, x + dx * 27, hub + dy * 27, 0x201830)
            for (q in 7 until 27 step 2) {
                screen.line(x + dx * q, hub + dy * q, x + dx * q - dy * 5, hub + dy * q + dx * 5, 0x9c7c90)
            }
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.7 -> {
                screen.disc(x, y - 10, 11.0, 0xc89840, 0.9f)
                screen.ring(x, y - 10, 8, 0x94682c, 0.9f)
                screen.ring(x, y - 10, 4, 0x94682c, 0.9f)
            }

            kind > 0.55 -> scarecrow(screen, x, y)

            else -> for (k in 0 until 30) {
                val tall = 15 + hash(seed, k) * 11
                val foot = x + k * 1.6 - 24
                val tip = foot + sin(time * 1.6 + k * 0.16 + seed) * 2 + 2
                screen.line(foot, y + 1, tip, y - tall, 0xa87c38, 0.9f)
                screen.rect(tip, y - tall - 3, 2, 5, 0xf0c860, 0.9f)
            }
        }
    }

    private fun scarecrow(screen: PixelScreen, x: Double, y: Double) {
        screen.rect(x, y - 34, 2, 35, 0x6c4830, 0.9f)
        screen.rect(x - 11, y - 25, 24, 2, 0x6c4830, 0.9f)
        screen.rect(x - 5, y - 26, 12, 14, 0x9c4048, 0.9f)
        screen.disc(x + 1, y - 32, 4.0, 0xd8b070, 0.9f)
        screen.rect(x - 6, y - 36, 14, 2, 0x4c3428, 0.9f)
        screen.rect(x - 3, y - 41, 8, 5, 0x4c3428, 0.9f)
    }

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val middle = y - 50 + sin(time + seed) * 3
        val color = balloons[(hash(seed, 33) * balloons.size).toInt()]
        for (row in -14..17) {
            val half = if (row < 4) sqrt(max(0.0, 196.0 - row * row)) else 13.4 - (row - 4) * 0.75
            for (k in -snap(half)..half.toInt()) {
                val stripe = floor((k / (half + 0.1) + 1) * 2.5).toInt() % 2 != 0
                screen.px(x + k, middle + row, if (stripe) 0xfff0c0 else color, GLOW)
            }
        }
        screen.line(x - 3, middle + 18, x - 3, middle + 22, 0x40283c, 0.9f)
        screen.line(x + 3, middle + 18, x + 3, middle + 22, 0x40283c, 0.9f)
        screen.rect(x - 4, middle + 22, 9, 6, 0x9c6840, 0.9f)
        screen.line(x, middle + 28, x + 2, y, 0x9c8878, 0.9f)
        screen.light(x, middle + 10, 56.0, color, 0.75)
    }
}
