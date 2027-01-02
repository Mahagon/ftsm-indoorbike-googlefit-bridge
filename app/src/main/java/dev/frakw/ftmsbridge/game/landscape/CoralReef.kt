package dev.frakw.ftmsbridge.game.landscape

import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.game.Ambient
import dev.frakw.ftmsbridge.game.GLOW
import dev.frakw.ftmsbridge.game.GroundPalette
import dev.frakw.ftmsbridge.game.HousePalette
import dev.frakw.ftmsbridge.game.Landscape
import dev.frakw.ftmsbridge.game.PixelScreen
import dev.frakw.ftmsbridge.game.Ridge
import dev.frakw.ftmsbridge.game.UNLIT
import dev.frakw.ftmsbridge.game.View
import dev.frakw.ftmsbridge.game.eachCell
import dev.frakw.ftmsbridge.game.hash
import dev.frakw.ftmsbridge.game.mix
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.moonX
import dev.frakw.ftmsbridge.game.ridge
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.taper
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal object CoralReef : Landscape {
    override val nameRes = R.string.courier_coral_reef
    override val ambient = Ambient(0.38, 0.6, 0.68)
    override val ground = GroundPalette(grass = 0xe0c898, path = 0xc8b090, pebble = 0xff9c98, soil = 0x2c5068)
    override val house = HousePalette(wall = 0xe8d0c0, roof = 0xe07870, trim = 0x38646c, door = 0xf0b850)
    override val foreground = 0x04141c

    private val sky = intArrayOf(0x062038, 0x083c58, 0x0c5870, 0x147888, 0x38a098)
    private val farReef = Ridge(0.07, 108, 24, 0.035, 3, 0x0c5068)
    private val nearReef = Ridge(0.22, 113, 18, 0.05, 8, 0x083850)
    private val fish = arrayOf("...###...", "#.######.", "#########", "#.######.", "...##....")
    private val fishColors = intArrayOf(0xffb048, 0xff7c78, 0xf4e488, 0x90e8e8)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 112)
        screen.moon(0xd8fff0, 0xa8e0d8, 0x2c94a4)
        rays(screen, view.time)
        screen.ridge(view.camera, farReef)
        screen.eachCell(view.camera, 0.11, 360, 90) { i, x -> wreck(screen, x + 60 + hash(i, 1) * 90) }
        school(screen, view)
        screen.ridge(view.camera, nearReef)
        screen.eachCell(view.camera, 0.3, 46, 20) { i, x -> kelp(screen, x + hash(i, 2) * 26, 114.0, 20 + hash(i, 3) * 26, i, view.time, 0x0c5458, 0x147068, UNLIT) }
    }

    /** Moonlight falling through the surface. */
    private fun rays(screen: PixelScreen, time: Double) {
        for (ray in -2..2) {
            val sway = sin(time * 0.3 + ray * 2) * 5
            for (y in 24 until 110) {
                val middle = screen.moonX + ray * (16 + y * 0.42) - (y - 24) * 0.5 + sway
                val half = 2 + (y - 24) / 14
                for (k in -half..half) screen.dither(snap(middle) + k, y, 0x58b8b8, 0.34 * (1 - (y - 24) / 90.0))
            }
        }
    }

    private fun wreck(screen: PixelScreen, x: Double) {
        val wood = 0x0a4058
        for (row in 0 until 20) screen.rect(x - 34 + row * 0.9 + row * row * 0.02, 88.0 + row, 70 - snap(row * 1.5), 1, if (row % 5 == 0) 0x10546c else wood)
        screen.rect(x + 26, 80.0, 13, 9, wood)
        for (k in 0 until 4) screen.rect(x - 20 + k * 12, 94.0, 4, 3, 0x1c7c8c)
        screen.line(x - 8, 88.0, x - 15, 52.0, wood, UNLIT, 2)
        screen.line(x - 24, 64.0, x - 1, 61.0, wood)
        for (k in 0 until 7) screen.line(x - 23 + k * 3, 64.0, x - 22 + k * 3, 70 + hash(k, 5) * 11, wood)
        screen.line(x + 14, 88.0, x + 11, 66.0, wood, UNLIT, 2)
    }

    private fun school(screen: PixelScreen, view: View) = screen.eachCell(view.camera * 0.5 + view.time * 9, 1.0, 64, 30) { i, cell ->
        val color = fishColors[Math.floorMod(i, fishColors.size)]
        for (k in 0 until 1 + (hash(i, 7) * 4).toInt()) {
            val x = cell + hash(i, k + 10) * 34
            val y = 54 + hash(i, k + 20) * 34 + sin(view.time * 1.4 + i + k) * 3
            fish.forEachIndexed { row, line -> line.forEachIndexed { column, pixel -> if (pixel == '#') screen.px(x - column, y + row, if (column % 4 == 2) mix(color, 0xffffff, 0.4) else color) } }
            screen.px(x - 7, y + 1, 0x102030)
        }
    }

    private fun kelp(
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
        for (row in 0 until tall.toInt()) {
            val bend = sin(row * 0.13 + time * 1.1 + seed) * (row / tall) * 5
            screen.rect(x + bend, y - row, 2, 1, dark, material)
            if (row % 5 < 3) screen.rect(x + bend + (if (row / 5 % 2 == 0) 2 else -4), y - row, 4, 1, light, material)
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.6 -> fan(screen, x, y, if (hash(seed, 12) > 0.5) 0xf07890 else 0xc080d8)
            kind > 0.3 -> for (k in -1..1) kelp(screen, x + k * 10, y + 1, 40 - abs(k) * 12 + hash(seed, k + 20) * 14, seed + k, time, 0x3c8c60, 0x80c068, 0.9f)
            else -> tubes(screen, x, y, seed)
        }
    }

    private fun fan(screen: PixelScreen, x: Double, y: Double, color: Int) {
        screen.rect(x - 1, y - 10, 4, 11, mix(color, 0, 0.3), 0.9f)
        branch(screen, x, y - 9, -PI / 2, 15.0, 3, color)
    }

    private fun branch(screen: PixelScreen, x: Double, y: Double, angle: Double, length: Double, depth: Int, color: Int) {
        val endX = x + cos(angle) * length
        val endY = y + sin(angle) * length
        screen.line(x, y, endX, endY, color, 0.9f, if (depth > 1) 3 else 2)
        if (depth == 0) {
            screen.rect(endX, endY, 2, 2, mix(color, 0xffffff, 0.5), 0.9f)
            return
        }
        for (side in -1..1) branch(screen, endX, endY, angle + side * 0.6, length * 0.68, depth - 1, color)
    }

    private fun tubes(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        for (k in intArrayOf(1, 3, 0, 2)) {
            val tall = 12 + snap(hash(seed, k + 20) * 20)
            screen.taper(x - 14 + k * 9, y - tall, tall + 1, 5.0, 3.0, 0xd89048, 0xf8c070, 0.9f)
            screen.rect(x - 17 + k * 9, y - tall, 7, 2, 0x783c40, 0.9f)
        }
    }

    /** An open clam with a shining pearl. */
    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        for (rib in -4..4) {
            val angle = rib * 0.3
            val length = 31 - abs(rib) * 1.5
            screen.line(x, y - 9, x + sin(angle) * length, y - 9 - cos(angle) * length, if (rib % 2 == 0) 0xf0a0c8 else 0xc878b0, 0.9f, 5)
            screen.disc(x + sin(angle) * length + 2, y - 9 - cos(angle) * length + 2, 3.0, 0xffc8e0, 0.9f)
        }
        for (row in 0 until 11) screen.rect(x - 22 + row * 1.2, y - 9 + row, 46 - snap(row * 2.4), 1, if (row < 2) 0xffd8e8 else 0xc878b0, 0.9f)
        screen.disc(x + 1, y - 17, 7.0, 0xe8fff8, GLOW)
        screen.disc(x - 1, y - 19, 2.5, 0xffffff, GLOW)
        for (k in 0 until 5) {
            val rise = wrap(time * 9 + k * 11 + seed, 50.0)
            screen.ring(x + sin(rise * 0.2 + k) * 7, y - 24 - rise, 1, 0xb0fff0, GLOW)
        }
        screen.light(x, y - 18, 58 + 3 * sin(time * 2 + seed), 0xa0ffe8, 0.9)
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until (26 * strength).toInt()) {
            val rise = wrap(hash(i, 71) * 120 + view.time * (9 + hash(i, 73) * 12), 104.0)
            val x = wrap(hash(i, 72) * screen.width - view.camera * 0.7 + sin(view.time * 2 + i) * 3, screen.width + 12.0) - 6
            if (i % 4 == 0) screen.ring(x, 124 - rise, 2, 0x80d8d8, GLOW) else screen.px(x, 124 - rise, 0xa8f0e8, GLOW)
        }
    }
}
