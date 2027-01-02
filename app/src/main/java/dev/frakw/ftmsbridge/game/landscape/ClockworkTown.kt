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
import dev.frakw.ftmsbridge.game.taper
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal object ClockworkTown : Landscape {
    override val nameRes = R.string.courier_clockwork_town
    override val ambient = Ambient(0.58, 0.48, 0.5)
    override val ground = GroundPalette(grass = 0xb08850, path = 0x80706c, pebble = 0xe0b060, soil = 0x34282c)
    override val house = HousePalette(wall = 0x986050, roof = 0x487c74, trim = 0x443034, door = 0xd0a048)
    override val foreground = 0x100a0c

    private class Gear(val radius: Double, val teeth: Int, val color: Int, val rim: Int)

    private val sky = intArrayOf(0x181420, 0x30242c, 0x58403c, 0x946848, 0xd0a060)
    private val farGears = listOf(Gear(25.0, 14, 0x6c5040, 0x8c6c4c), Gear(15.0, 9, 0x644838, 0x846044))

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 106)
        screen.stars(view.time, 30, 44, 0xfff0d0, 0x80685c)
        screen.moon(0xf8e8b8, 0xdcc490, 0x7c5c48)
        screen.eachCell(view.camera, 0.06, 104, 50) { i, x ->
            val turn = (if (i % 2 == 0) 1 else -1) * view.time * 0.3
            gear(screen, x + 30, 84 + hash(i, 1) * 8, farGears[0], turn, UNLIT)
            gear(screen, x + 69, 76 + hash(i, 2) * 8, farGears[1], -turn * 14 / 9 + 0.2, UNLIT)
        }
        airship(screen, view)
        screen.eachCell(view.camera, 0.18, 62, 50) { i, x -> factory(screen, x, i, view.time) }
    }

    /** Filled by angle and distance, because drawn lines would leave gaps while it turns. */
    private fun gear(screen: PixelScreen, x: Double, y: Double, look: Gear, turn: Double, material: Float) {
        val reach = look.radius.toInt() + 4
        for (dy in -reach..reach) {
            for (dx in -reach..reach) {
                val distance = sqrt((dx * dx + dy * dy).toDouble())
                val share = distance / look.radius
                // The angle is slow to work out, so solid parts do without it.
                val color = when {
                    distance > reach -> continue
                    share > 1 -> if (part(dx, dy, turn, look.teeth) < 0.5) look.rim else continue
                    share > 0.76 -> if (distance > look.radius - 1.5) look.rim else look.color
                    share < 0.12 -> look.rim
                    share < 0.28 || part(dx, dy, turn, 5) < 0.26 -> look.color
                    else -> continue
                }
                screen.px(x + dx, y + dy, color, material)
            }
        }
    }

    /** Position within one of [count] equal parts of the circle, from 0 to 1. */
    private fun part(dx: Int, dy: Int, turn: Double, count: Int) = wrap((atan2(dy.toDouble(), dx.toDouble()) - turn) * count / (PI * 2), 1.0)

    private fun airship(screen: PixelScreen, view: View) {
        val x = screen.width + 50 - wrap(view.time * 9 + view.camera * 0.1, screen.width + 190.0)
        val y = 50 + sin(view.time * 0.7) * 3
        for (k in -30..30) {
            val half = 10 * sqrt(1 - (k / 31.0).pow(2))
            for (row in -snap(half)..snap(half)) {
                val color = if (Math.floorMod(k, 12) == 0) {
                    0x6c3830
                } else if (row < -half * 0.3) {
                    0xd08858
                } else if (row > half * 0.4) {
                    0x7c4438
                } else {
                    0xa86044
                }
                screen.px(x + k, y + row, color)
            }
        }
        for (k in 0 until 9) screen.rect(x + 26 + k, y - 1 - k * 0.8, 1, 3 + snap(k * 1.6), 0x6c3830)
        for (side in intArrayOf(-8, 8)) screen.line(x + side, y + 9, x + side * 0.8, y + 14, 0x483034)
        screen.rect(x - 11, y + 13, 23, 5, 0x5c4038)
        for (k in 0 until 5) screen.rect(x - 9 + k * 4, y + 14, 2, 2, 0xffd070)
        val blade = sin(view.time * 20) * 5
        screen.line(x + 14, y + 15 - blade, x + 14, y + 15 + blade, 0xe0c090)
    }

    private fun factory(screen: PixelScreen, x: Double, seed: Int, time: Double) {
        val wall = 0x2c2028
        val top = 82 + snap(hash(seed, 1) * 12)
        screen.rect(x, top.toDouble(), 46, 136 - top, wall)
        for (tooth in 0 until 3) for (row in 0 until 8) screen.rect(x + tooth * 15, top - 8.0 + row, 2 + row * 2, 1, wall)
        val stack = x + 30 + hash(seed, 2) * 8
        for (k in 0 until 7) {
            val age = wrap(time * 0.22 + k / 7.0 + hash(seed, 3), 1.0)
            screen.disc(stack + 3 + age * 15, top - 22 - age * 24, 2 + age * 5, mix(0x5c4848, 0x94705c, age))
        }
        screen.rect(stack, top - 22.0, 6, 24, wall)
        screen.rect(stack - 1, top - 23.0, 8, 2, 0x4c3838)
        for (row in 0 until 3) {
            for (column in 0 until 5) {
                if (hash(seed * 31 + column, row) > 0.45) screen.rect(x + 4 + column * 8, top + 5.0 + row * 8, 4, 4, 0xe8a048)
            }
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.6 -> boiler(screen, x, y, time + seed)

            kind > 0.3 -> {
                gear(screen, x - 9, y - 15, Gear(15.0, 10, 0xb88048, 0xe8b868), 0.3, 0.9f)
                gear(screen, x + 15, y - 9, Gear(8.0, 8, 0x78888c, 0xb0c0c0), 0.1, 0.9f)
            }

            else -> gasLamp(screen, x, y)
        }
    }

    private fun boiler(screen: PixelScreen, x: Double, y: Double, time: Double) {
        for (k in 0 until 5) {
            val age = wrap(time * 0.7 + k / 5.0, 1.0)
            screen.disc(x + 17 + age * 7, y - 46 - age * 16, 2 + age * 4, 0xb0a4a0, 0.7f)
        }
        screen.rect(x + 15, y - 44, 5, 34, 0xa87848, 0.9f)
        screen.rect(x + 13, y - 45, 9, 3, 0xe0b468, 0.9f)
        screen.rect(x + 9, y - 13, 9, 5, 0xa87848, 0.9f)
        screen.dome(x - 2, y - 38, 13.0, 8, 0xb07844, 0xe8b868, 0.9f)
        for (k in -13..13) {
            screen.rect(
                x - 2 + k,
                y - 30,
                1,
                28,
                if (k > 5) {
                    0xd89c58
                } else if (k < -9) {
                    0x7c5038
                } else {
                    0xb07844
                },
                0.9f,
            )
        }
        for (row in intArrayOf(29, 6)) {
            screen.rect(x - 16, y - row, 29, 2, 0x6c4838, 0.9f)
            for (k in 0 until 7) screen.px(x - 14 + k * 4, y - row, 0xf0d090, 0.9f)
        }
        screen.disc(x - 2, y - 18, 6.0, 0xf4e8c8, 0.95f)
        screen.ring(x - 2, y - 18, 6, 0x6c4838, 0.9f)
        val needle = -PI / 2 + sin(time * 1.7)
        screen.line(x - 2, y - 18, x - 2 + cos(needle) * 4, y - 18 + sin(needle) * 4, 0xc83c38, 0.95f)
        for (side in intArrayOf(-12, 6)) screen.rect(x + side, y - 3, 4, 4, 0x6c4838, 0.9f)
    }

    private fun gasLamp(screen: PixelScreen, x: Double, y: Double) {
        screen.taper(x, y - 6, 7, 2.0, 5.0, 0x4c4848, 0x787470, 0.9f)
        screen.rect(x - 1, y - 40, 3, 36, 0x5c5854, 0.9f)
        screen.rect(x - 6, y - 36, 13, 1, 0x5c5854, 0.9f)
        screen.taper(x, y - 52, 11, 5.0, 2.0, 0xffe0a0, 0xfff4d0, GLOW)
        screen.taper(x, y - 57, 5, 1.0, 6.0, 0x4c4848, 0x787470, 0.9f)
        screen.light(x, y - 47, 38.0, 0xffc868, 0.6)
    }

    /** A clock tower whose face lights the street. */
    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        screen.taper(x, y - 34, 35, 8.0, 12.0, 0x8c5844, 0xb87c58, 0.9f)
        for (row in 0 until 4) screen.rect(x - 11, y - 8 - row * 8, 23, 1, 0x583c38, 0.9f)
        gear(screen, x, y - 15, Gear(7.0, 8, 0xe0a848, 0xffd880), time * 0.8 + seed, GLOW)
        gear(screen, x, y - 45, Gear(17.0, 16, 0xb88048, 0xe8b868), time * 0.15, 0.9f)
        screen.disc(x, y - 45, 13.5, 0xfff0b8, GLOW)
        for (k in 0 until 12) screen.rect(x - 0.5 + cos(k * PI / 6) * 11, y - 45.5 + sin(k * PI / 6) * 11, if (k % 3 == 0) 2 else 1, if (k % 3 == 0) 2 else 1, 0x583030, GLOW)
        val minute = time * 0.5 + seed
        screen.line(x, y - 45, x + cos(minute) * 10, y - 45 + sin(minute) * 10, 0x583030, GLOW)
        screen.line(x, y - 45, x + cos(minute / 12) * 6, y - 45 + sin(minute / 12) * 6, 0x583030, GLOW, 2)
        screen.light(x, y - 44, 62 + 2 * sin(time * 2 + seed), 0xffd070, 0.9)
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until (24 * strength).toInt()) {
            val age = wrap(view.time * 0.5 + hash(i, 73), 1.0)
            val x = wrap(hash(i, 72) * screen.width - view.camera * 0.8 + sin(i + age * 5) * 6, screen.width + 12.0) - 6
            if (age < 0.7) screen.px(x, 112 - age * (40 + hash(i, 71) * 40), if (age < 0.35) 0xffe0a0 else 0xe08840, GLOW)
        }
    }
}
