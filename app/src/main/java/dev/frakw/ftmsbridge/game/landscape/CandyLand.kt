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
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal object CandyLand : Landscape {
    override val nameRes = R.string.courier_candy_land
    override val ambient = Ambient(0.66, 0.54, 0.74)
    override val ground = GroundPalette(grass = 0xffb8d0, path = 0xb87858, pebble = 0xfff0d8, soil = 0x6c3c48)
    override val house = HousePalette(wall = 0xc88858, roof = 0xf4e8f0, trim = 0xe06890, door = 0x70c8b8)
    override val foreground = 0x280c2c

    private val sky = intArrayOf(0x30205c, 0x583484, 0x9054a8, 0xd480b8, 0xffc0cc)
    private val drops = intArrayOf(0xf07898, 0x70c0c8, 0xf0c068, 0x98c878, 0xb888e0)
    private val hills = intArrayOf(0x9858a0, 0x7c6cb0, 0xa85c90)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 106)
        screen.stars(view.time, 54, 60, 0xffffff, 0xc090d8)
        screen.moon(0xfff8e8, 0xf0d0d8, 0xb070b8)
        cottonClouds(screen, view)
        screen.eachCell(view.camera, 0.05, 250, 60) { _, x -> sundae(screen, x + 60) }
        screen.eachCell(view.camera, 0.12, 52, 50) { i, x -> gumdrop(screen, x + hash(i, 1) * 20, 74 + hash(i, 2) * 14, 25 + hash(i, 3) * 10, hills[Math.floorMod(i, 3)], i) }
        screen.eachCell(view.camera, 0.24, 84, 30) { i, x -> cane(screen, x + hash(i, 4) * 44, 114.0, 36 + hash(i, 5) * 14, 5.0, 3, 0x88407c, 0xd088b0, UNLIT) }
        screen.eachCell(view.camera, 0.3, 40, 40) { i, x -> screen.dome(x, 104 - hash(i, 6) * 6, 24.0, 40, 0x6c3870, 0x84488a) }
    }

    private fun cottonClouds(screen: PixelScreen, view: View) = screen.eachCell(view.camera + view.time * 24, 0.06, 92, 50) { i, cell ->
        val x = cell + hash(i, 7) * 40
        val y = 48 + hash(i, 8) * 16
        for (k in -2..2) screen.disc(x + k * 8, y - (2 - abs(k)) * 3, 8.0 - abs(k) * 1.5, if (i % 2 == 0) 0xc878c0 else 0x9878d0)
        for (k in -1..1) screen.disc(x + k * 8 + 1, y - 5 - (1 - abs(k)) * 3, 4.0, if (i % 2 == 0) 0xe0a0d8 else 0xb8a0e8)
    }

    /** A mountain of ice cream with sauce and a cherry. */
    private fun sundae(screen: PixelScreen, x: Double) {
        for (row in 0 until 64) {
            val half = 9 + row * 0.75 + 3 * sin(row * 0.5)
            for (k in -snap(half)..snap(half)) {
                val sauce = row < 16 + 7 * sin(k * 0.45) + 3 * sin(k * 0.9 + 1)
                val lit = k > half * 0.2
                screen.px(x + k, 48.0 + row, if (sauce) (if (lit) 0xa05068 else 0x7c3858) else (if (lit) 0xf8c8d8 else 0xd098c4))
            }
        }
        screen.disc(x, 44.0, 5.0, 0xe04068)
        screen.disc(x + 2, 42.0, 1.5, 0xffb0c0)
        screen.line(x, 40.0, x + 5, 33.0, 0x8c4868)
    }

    private fun gumdrop(screen: PixelScreen, x: Double, top: Double, half: Double, color: Int, seed: Int) {
        screen.dome(x, top, half, 60, color, mix(color, 0xffffff, 0.14))
        for (k in 0 until 26) {
            val dx = (hash(seed, k + 20) - 0.5) * 2
            val dy = 3 + hash(seed, k + 50) * 34
            if (abs(dx) < dy / 30) screen.px(x + dx * half, top + dy, 0xf0c8f0)
        }
    }

    private fun cane(
        screen: PixelScreen,
        x: Double,
        y: Double,
        tall: Double,
        hook: Double,
        wide: Int,
        color: Int,
        stripe: Int,
        material: Float,
    ) {
        val straight = (tall - hook).toInt()
        for (row in 0 until straight) {
            for (k in 0 until wide) screen.px(x + k, y - row, if (Math.floorMod(row + k, 8) < 4) color else stripe, material)
        }
        for (k in 0..18) {
            val angle = PI - k * PI * 1.1 / 18
            screen.rect(x + hook + cos(angle) * hook, y - straight - sin(angle) * hook, wide, wide, if (k % 6 < 3) color else stripe, material)
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.5 -> {
                lollipop(screen, x - 7, y, 44 + hash(seed, 10) * 12, 12, drops[Math.floorMod(seed, drops.size)], 0xfff4f0, 0.9f, 0.0)
                lollipop(screen, x + 14, y, 25 + hash(seed, 11) * 8, 8, drops[Math.floorMod(seed + 2, drops.size)], 0xfff4f0, 0.9f, 0.0)
            }

            kind > 0.22 -> {
                cane(screen, x - 10, y, 48.0, 8.0, 5, 0xe84860, 0xfff8f0, 0.9f)
                cane(screen, x + 9, y, 30.0, 6.0, 4, 0x58b890, 0xfff8f0, 0.9f)
            }

            else -> for (k in intArrayOf(0, 2, 1)) {
                val color = drops[Math.floorMod(seed + k, drops.size)]
                screen.dome(x - 15 + k * 15, y - 15 - k % 2 * 5, 9.0, 16 + k % 2 * 5, color, mix(color, 0xffffff, 0.35), 0.9f)
            }
        }
    }

    private fun lollipop(
        screen: PixelScreen,
        x: Double,
        y: Double,
        tall: Double,
        radius: Int,
        color: Int,
        swirl: Int,
        material: Float,
        turn: Double,
    ) {
        screen.rect(x - 1, y - tall, 2, snap(tall) + 1, 0xfff0e8, 0.9f)
        for (dy in -radius..radius) {
            for (dx in -radius..radius) {
                val distance = hypot(dx.toDouble(), dy.toDouble())
                if (distance > radius + 0.3) continue
                val arm = wrap(atan2(dy.toDouble(), dx.toDouble()) / (PI * 2) * 3 + distance * 0.11 - turn, 1.0)
                screen.px(x + dx, y - tall + dy, if (arm < 0.5) color else swirl, material)
            }
        }
    }

    /** A cupcake with a candle between two turning lollipops. */
    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        lollipop(screen, x - 19, y, 42.0, 9, 0xff70a8, 0xfff8ff, GLOW, time * 0.5)
        lollipop(screen, x + 19, y, 34.0, 9, 0x60e0e0, 0xfff8ff, GLOW, -time * 0.5)
        for (row in 0 until 15) {
            val half = 15 - row * 0.3
            for (k in -snap(half)..snap(half)) screen.px(x + k, y - 14 + row, if (Math.floorMod(k, 5) < 2) 0xe8a868 else 0xb87848, 0.9f)
        }
        for (tier in 0 until 3) {
            val half = 17.0 - tier * 5
            screen.dome(x, y - 23 - tier * 8, half, 10, 0xff98c0, 0xffd8e8, GLOW)
            for (k in 0 until 5) screen.rect(x - half * 0.7 + k * half * 0.34, y - 17 - tier * 8 + k % 2 * 2, 2, 1, drops[(k + tier) % drops.size], GLOW)
        }
        screen.rect(x - 1, y - 49, 3, 11, 0x80e0f0, GLOW)
        screen.disc(x + sin(time * 9) * 0.6, y - 53, 2.5, 0xffc848, GLOW)
        screen.rect(x, y - 54, 1, 3, 0xffffff, GLOW)
        screen.light(x, y - 36, 62 + 3 * sin(time * 6 + seed), 0xffa8c8, 0.85)
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until (38 * strength).toInt()) {
            val y = wrap(hash(i, 71) * 150 + view.time * (14 + hash(i, 73) * 8), 144.0) - 4
            val x = wrap(hash(i, 72) * screen.width - view.camera * 0.8 + sin(view.time + i) * 4, screen.width + 12.0) - 6
            val upright = sin(view.time * 3 + i) > 0
            screen.rect(x, y, if (upright) 1 else 3, if (upright) 3 else 1, drops[i % drops.size], GLOW)
        }
    }
}
