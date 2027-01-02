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
import dev.frakw.ftmsbridge.game.eachCell
import dev.frakw.ftmsbridge.game.hash
import dev.frakw.ftmsbridge.game.mix
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.sprite
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.taper
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal object Fairground : Landscape {
    override val nameRes = R.string.courier_fairground
    override val ambient = Ambient(0.5, 0.42, 0.7)
    override val ground = GroundPalette(grass = 0x6c9078, path = 0xa08898, pebble = 0xffd070, soil = 0x302448)
    override val house = HousePalette(wall = 0xf0dcc0, roof = 0xd04c5c, trim = 0x48386c, door = 0x48a0b0)
    override val foreground = 0x0a0618

    private const val WHEEL = 31
    private val sky = intArrayOf(0x0c0c2c, 0x1c1450, 0x381c68, 0x682c78, 0xa84878)
    private val bulbs = intArrayOf(0xff6878, 0xffd060, 0x60e8d0, 0xa890ff)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 106)
        screen.stars(view.time, 46, 54, 0xf8f0ff, 0x7860a8)
        screen.moon(0xfff0d0, 0xe0c8c0, 0x6c4490)
        for (k in 0 until 3) firework(screen, view.time + k * 1.7, k)
        screen.eachCell(view.camera, 0.07, 290, 60) { _, x -> ferrisWheel(screen, x + 70, view.time) }
        coaster(screen, view)
        screen.eachCell(view.camera, 0.3, 88, 50) { i, x -> bigTop(screen, x + hash(i, 1) * 30, 20 + hash(i, 2) * 8, i) }
        screen.rect(0, 110, screen.width, 26, 0x1c1038)
    }

    private fun firework(screen: PixelScreen, time: Double, lane: Int) {
        val round = floor(time / 5).toInt() * 7 + lane
        val age = wrap(time, 5.0)
        if (age > 2.2) return
        val x = (0.1 + hash(round, 5) * 0.5) * screen.width
        val y = 44 + hash(round, 6) * 16
        val color = bulbs[Math.floorMod(round, bulbs.size)]
        if (age < 0.6) {
            screen.rect(x, 104 - (104 - y) * age / 0.6, 1, 4, 0xffe8b0)
            return
        }
        val spread = sqrt((age - 0.6) / 1.6)
        for (k in 0 until 36) {
            val reach = (if (k % 3 == 0) 12 else 22) * spread
            if (spread > 0.75 && (k + snap(age * 12)) % 3 == 0) continue
            val angle = k * PI / 18
            screen.px(x + cos(angle) * reach, y + sin(angle) * reach * 0.9 + spread * spread * 5, if (spread < 0.5) mix(color, 0xffffff, 0.5) else color)
        }
    }

    private fun ferrisWheel(screen: PixelScreen, x: Double, time: Double) {
        val frame = 0x4c3880
        val middle = 68.0
        for (side in intArrayOf(-1, 1)) screen.line(x, middle, x + side * 17, 112.0, frame, UNLIT, 2)
        screen.ring(x, middle, WHEEL, 0x7454a8)
        screen.ring(x, middle, WHEEL - 4, frame)
        for (k in 0 until 12) {
            val angle = time * 0.25 + k * PI / 6
            val tipX = x + cos(angle) * WHEEL
            val tipY = middle + sin(angle) * WHEEL
            screen.line(x, middle, tipX, tipY, frame)
            screen.px(x + cos(angle) * 15, middle + sin(angle) * 15, 0xffe8a0)
            val color = bulbs[k % bulbs.size]
            screen.rect(tipX - 3, tipY + 1, 7, 2, color)
            screen.rect(tipX - 2, tipY + 3, 5, 3, mix(color, 0x1c1038, 0.4))
        }
        for (k in 0 until 48) {
            val on = Math.floorMod(k - snap(time * 6), 4) != 0
            if (on) screen.px(x + cos(k * PI / 24) * WHEEL, middle + sin(k * PI / 24) * WHEEL, 0xfff0b8)
        }
        screen.disc(x, middle, 3.0, 0xffd060)
    }

    private fun track(u: Double) = 92 - 13 * sin(u * 0.035) - 7 * sin(u * 0.081 + 1)

    private fun coaster(screen: PixelScreen, view: View) {
        val offset = floor(view.camera * 0.16).toInt()
        for (x in 0 until screen.width) {
            val u = x + offset
            val y = track(u.toDouble())
            screen.rect(x.toDouble(), y, 1, 2, 0xc06090)
            if (Math.floorMod(u, 9) == 0) screen.rect(x, snap(y) + 2, 1, 112 - snap(y), 0x483070)
            if (Math.floorMod(u, 9) == 0) screen.line(x.toDouble(), y + 10, x + 9.0, 110.0, 0x3c2860)
        }
        val head = wrap(view.time * 46 - offset, screen.width + 160.0) - 60
        for (car in 0 until 5) {
            val x = head - car * 9
            val y = track(x + offset)
            screen.rect(x - 4, y - 5, 8, 5, bulbs[car % bulbs.size])
            screen.rect(x - 1, y - 8, 3, 3, 0xf0c0a0)
        }
    }

    private fun bigTop(screen: PixelScreen, x: Double, half: Double, seed: Int) {
        val cloth = if (seed % 2 == 0) 0x6c2c5c else 0x2c4880
        for (row in 0 until 32) {
            val reach = if (row < 18) half * (0.08 + 0.92 * (row / 18.0).pow(1.3)) else half * 0.9
            for (k in -snap(reach)..snap(reach)) {
                val stripe = floor(k / reach * 3.5 + 0.5).toInt()
                screen.px(x + k, 82.0 + row, if (stripe % 2 == 0) cloth else 0x9c7ca8)
            }
        }
        screen.rect(x, 75.0, 1, 8, 0x9c7ca8)
        screen.rect(x + 1, 75.0, 6, 3, 0xffd060)
        screen.taper(x, 102.0, 12, 1.0, 5.0, 0xffc060, 0xffe0a0)
        for (k in -3..3) screen.px(x + k * half * 0.3, 101.0, 0xfff0b8)
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.6 -> balloons(screen, x, y, seed, time)
            kind > 0.3 -> popcorn(screen, x, y)
            else -> pennants(screen, x, y, time)
        }
    }

    private fun balloons(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        screen.rect(x - 7, y - 12, 15, 11, 0x4880a8, 0.9f)
        screen.rect(x - 8, y - 14, 17, 2, 0xf0d8b0, 0.9f)
        for (side in intArrayOf(-5, 5)) screen.disc(x + side, y - 1, 3.0, 0x483c50, 0.9f)
        for (k in 0 until 6) {
            val cx = x + (k - 2.5) * 7 + sin(time * 1.2 + k + seed) * 2
            val cy = y - 42 - hash(seed, k) * 17
            screen.line(x, y - 14, cx, cy + 6, 0xc8b8c8, 0.9f)
            screen.disc(cx, cy, 5.0, mix(bulbs[k % bulbs.size], 0x503048, 0.15), 0.9f)
            screen.rect(cx + 1, cy - 3, 2, 2, 0xffffff, 0.9f)
        }
    }

    private fun popcorn(screen: PixelScreen, x: Double, y: Double) {
        for (k in 0 until 6) screen.rect(x - 15 + k * 5, y - 15, 5, 14, if (k % 2 == 0) 0xd84c5c else 0xf4e8d8, 0.9f)
        for (side in intArrayOf(-13, 11)) screen.rect(x + side, y - 34, 2, 20, 0xe0b860, 0.9f)
        screen.rect(x - 11, y - 29, 22, 14, 0xffe0a0, GLOW)
        for (k in 0 until 9) screen.disc(x - 9 + k * 2.3, y - 18 - hash(k, 3) * 4, 2.0, 0xfff8e0, GLOW)
        for (k in 0 until 7) screen.rect(x - 17 + k * 5, y - 40, 5, if (k % 2 == 0) 7 else 6, if (k % 2 == 0) 0xd84c5c else 0xf4e8d8, 0.9f)
        for (side in intArrayOf(-9, 9)) screen.disc(x + side, y - 2, 4.0, 0xe0b860, 0.9f)
        screen.light(x, y - 22, 32.0, 0xffd080, 0.5)
    }

    private fun pennants(screen: PixelScreen, x: Double, y: Double, time: Double) {
        for (side in intArrayOf(-21, 21)) screen.rect(x + side, y - 46, 2, 47, 0xa88870, 0.9f)
        for (k in 0 until 6) {
            val cx = x - 19 + k * 7
            val cy = y - 45 + sin((k + 0.5) / 6 * PI) * 7
            screen.rect(cx, cy, 7, 1, 0xf0e0d0, 0.9f)
            for (row in 0 until 6) screen.rect(cx + row * 0.5 + sin(time * 4 + k) * row * 0.15, cy + 1 + row, 6 - row, 1, bulbs[k % bulbs.size], 0.9f)
        }
    }

    /** A small carousel. Its horses pass behind the middle pole. */
    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        screen.rect(x - 24, y - 5, 49, 6, 0xd04c70, 0.9f)
        screen.rect(x - 24, y - 6, 49, 1, 0xffe0a0, GLOW)
        for (near in booleanArrayOf(false, true)) {
            if (near) screen.rect(x - 4, y - 42, 9, 36, 0xf8d078, GLOW)
            for (k in 0 until 5) {
                val angle = time * 0.9 + k * PI * 2 / 5
                if ((sin(angle) > 0) == near) horse(screen, x + cos(angle) * 18, y - 20 + sin(time * 3 + k * 2) * 3, y, if (near) 0xffffff else 0xc0a0c8)
            }
        }
        for (row in 0 until 15) {
            val reach = 3 + row * 1.6
            for (k in -snap(reach)..snap(reach)) screen.px(x + k, y - 57 + row, if (floor(k / reach * 3.5 + 0.5).toInt() % 2 == 0) 0xe05070 else 0xfff0d8, 0.95f)
        }
        for (k in 0 until 13) screen.rect(x - 25 + k * 4, y - 42, 2, 2, if ((k + snap(time * 4)) % 2 == 0) 0xfff4b0 else 0xff9060, GLOW)
        screen.disc(x, y - 59, 2.0, 0xffd060, GLOW)
        screen.light(x, y - 34, 62 + 2 * sin(time * 4 + seed), 0xffc070, 0.9)
    }

    private val horseShape = arrayOf("......##.", ".....####", "#.#####..", "#######..", ".#####...", ".#..##...", ".#...#...")

    private fun horse(screen: PixelScreen, x: Double, y: Double, ground: Double, color: Int) {
        screen.line(x, ground - 42, x, ground - 7, 0xe8b850, GLOW)
        screen.sprite(horseShape, x - 5, y, color, GLOW)
        screen.rect(x - 1, y + 2, 3, 2, 0xe05070, GLOW)
    }
}
