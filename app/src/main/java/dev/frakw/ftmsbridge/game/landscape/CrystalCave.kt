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
import dev.frakw.ftmsbridge.game.mix
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.moonX
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

internal object CrystalCave : Landscape {
    override val nameRes = R.string.courier_crystal_cave
    override val ambient = Ambient(0.42, 0.4, 0.66)
    override val ground = GroundPalette(grass = 0x7868a0, path = 0x5c5078, pebble = 0x70d8d0, soil = 0x282040)
    override val house = HousePalette(wall = 0x74688c, roof = 0x345c74, trim = 0x34284c, door = 0xb87848)
    override val foreground = 0x080614

    private class Rock(val parallax: Double, val ceiling: Int, val floor: Int, val frequency: Double, val color: Int, val edge: Int, val seed: Int)

    private val sky = intArrayOf(0x0c1230, 0x142048, 0x203868, 0x30587c)
    private val far = Rock(0.08, 34, 92, 0.05, 0x2c2454, 0x40346c, 3)
    private val near = Rock(0.24, 24, 104, 0.034, 0x1c163a, 0x342a58, 8)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 110)
        screen.stars(view.time, 60, 70, 0xe8f0ff, 0x6080b0)
        screen.moon(0xf0f0e0, 0xc8d0d0, 0x4878a0)
        wall(screen, view)
        rock(screen, view, far)
        pond(screen, view)
        rock(screen, view, near)
        glowworms(screen, view)
    }

    /** Closes the sky except for a hole around the moon, which must stay in place for the transitions. */
    private fun wall(screen: PixelScreen, view: View) {
        val offset = floor(view.camera * 0.04).toInt()
        for (y in 0 until 104) {
            var vein = 0.0
            for (x in 0 until screen.width) {
                val u = x + offset
                // The veins are broad, so every other column is enough and saves a third of the frame.
                if (x == 0 || u and 1 == 0) vein = sin(u * 0.05 + y * 0.12) + sin(u * 0.021 - y * 0.07)
                val dx = x - screen.moonX.toDouble()
                val dy = (y - 42) * 1.25
                val squared = dx * dx + dy * dy
                val rim = squared < 39 * 39
                val edge = if (rim) 31 + 3 * sin(y * 0.33) + 2 * sin(x * 0.4 + y * 0.2) else 0.0
                if (rim && squared < edge * edge) continue
                val color = when {
                    rim && squared < (edge + 2) * (edge + 2) -> 0x7470a8
                    hash(u, y) > 0.9975 -> 0x70c8d8
                    vein > 1.1 -> 0x44387c
                    else -> 0x382e68
                }
                screen.px(x, y, color)
            }
        }
        for (y in 60 until 104) {
            val half = (y - 40) * 0.35
            for (k in -half.toInt()..half.toInt()) screen.dither(screen.moonX - (y - 42) / 2 + k, y, 0x7884b8, 0.3 * (1 - (y - 60) / 44.0))
        }
    }

    private fun rock(screen: PixelScreen, view: View, layer: Rock) {
        val offset = floor(view.camera * layer.parallax).toInt()
        for (x in 0 until screen.width) {
            val u = (x + offset) * layer.frequency
            val spike = abs(sin(u * 2.1 + layer.seed)).pow(5) * 26 + abs(sin(u * 5.3)).pow(4) * 9
            val roof = snap(layer.ceiling - 12 + 6 * sin(u) + spike)
            val open = abs(x - screen.moonX) < 24
            if (!open) {
                screen.rect(x, 0, 1, roof, layer.color)
                screen.rect(x, roof - 2, 1, 2, layer.edge)
            }
            val rise = abs(sin(u * 1.7 + layer.seed * 2)).pow(6) * 20 + 4 * sin(u * 0.8)
            val top = snap(layer.floor - rise)
            screen.rect(x, top, 1, screen.height - top, layer.color)
            screen.rect(x, top, 1, 2, layer.edge)
        }
    }

    private fun pond(screen: PixelScreen, view: View) {
        for (y in 97 until screen.height) {
            for (x in 0 until screen.width) {
                val wave = sin((x + view.camera * 0.15) * 0.2 + y * 2.3 + view.time)
                screen.px(x, y, if (y == 97 || wave > 0.94) 0x58b0c0 else 0x1c4068)
            }
        }
    }

    private fun glowworms(screen: PixelScreen, view: View) = screen.eachCell(view.camera, 0.3, 13, 10) { i, cell ->
        val x = cell + hash(i, 1) * 9
        if (hash(i, 2) < 0.6 && abs(x - screen.moonX) > 30) {
            val length = 6 + hash(i, 3) * 24
            for (k in 0 until length.toInt() step 3) screen.px(x, 28.0 + k, 0x50a8b8)
            if (sin(view.time * 1.5 + i * 2) > -0.6) screen.rect(x, 28 + length, 1, 2, 0xa8fff0)
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) = if (hash(seed, 31) > 0.4) stalagmites(screen, x, y, seed) else mineCart(screen, x, y)

    private fun stalagmites(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        for (k in 0 until 4) {
            val foot = x - 16 + k * 11
            val tall = 16 + (hash(seed, k + 20) * 36).toInt()
            for (row in 0 until tall) {
                val half = snap((row.toDouble() / tall).pow(1.5) * 7 + sin(row * 0.6 + k) * 0.7)
                screen.rect(foot - half, y - tall + row + 1, half * 2 + 1, 1, if (row % 8 == 7) 0x4c4070 else 0x685a90, 0.9f)
                screen.rect(foot + half - 1, y - tall + row + 1, 2, 1, 0x9080b8, 0.9f)
            }
        }
    }

    private fun mineCart(screen: PixelScreen, x: Double, y: Double) {
        for (row in 0 until 13) screen.rect(x - 14 + row * 0.35, y - 18 + row, 28 - snap(row * 0.7), 1, if (row < 2) 0xb0a0a8 else 0x786c80, 0.9f)
        for (side in intArrayOf(-7, 7)) {
            screen.disc(x + side, y - 3, 3.0, 0x3c3448, 0.9f)
            screen.px(x + side, y - 3, 0xb0a0a8, 0.9f)
        }
        for (k in 0 until 5) screen.disc(x - 9 + k * 4.5, y - 20 - k % 2 * 2, 3.0, if (k % 2 == 0) 0x58a8b0 else 0x9468b0, 0.9f)
    }

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val violet = hash(seed, 13) > 0.5
        val rim = if (violet) 0xc868f0 else 0x40c8d8
        val core = if (violet) 0xffc8ff else 0xd0fff8
        val radius = 19 + hash(seed, 12) * 6
        val middle = y - radius + 4
        val reach = ceil(radius).toInt()
        for (dy in -reach..reach) {
            for (dx in -reach..reach) {
                val angle = atan2(dy.toDouble(), dx.toDouble())
                val distance = hypot(dx.toDouble(), dy.toDouble() * 1.05) + sin(angle * 5 + seed) * 1.2
                // Triangle wave around the opening, so the inside looks like crystal teeth.
                val tooth = abs(wrap(angle * 14 / PI, 2.0) - 1) * 4
                val color = when {
                    distance > radius -> continue
                    distance > radius - 4 -> if (dx + dy < 0) 0x8c7ca8 else 0x5c4c78
                    distance > radius - 7 - tooth -> rim
                    distance > radius - 11 - tooth -> mix(rim, core, 0.55)
                    distance > 4 -> mix(rim, 0x180c30, 0.72)
                    else -> core
                }
                screen.px(x + dx, middle + dy, color, if (distance > radius - 4) 0.9f else GLOW)
            }
        }
        if (sin(time * 2 + seed) > 0) {
            screen.rect(x - 6, middle, 13, 1, core, GLOW)
            screen.rect(x, middle - 6, 1, 13, core, GLOW)
        }
        screen.light(x, middle, 56 + 4 * sin(time * 1.5 + seed), rim, 0.8)
    }
}
