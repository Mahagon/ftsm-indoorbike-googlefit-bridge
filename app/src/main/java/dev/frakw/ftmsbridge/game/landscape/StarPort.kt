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
import dev.frakw.ftmsbridge.game.dome
import dev.frakw.ftmsbridge.game.eachCell
import dev.frakw.ftmsbridge.game.hash
import dev.frakw.ftmsbridge.game.mix
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.ridge
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.taper
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

internal object StarPort : Landscape {
    override val nameRes = R.string.courier_star_port
    override val ambient = Ambient(0.5, 0.52, 0.68)
    override val ground = GroundPalette(grass = 0xa8a8bc, path = 0x84849c, pebble = 0xd0d0e0, soil = 0x30304c)
    override val house = HousePalette(wall = 0xd0d4e0, roof = 0x5068a8, trim = 0x484c70, door = 0xf08848)
    override val foreground = 0x06060e

    private val sky = intArrayOf(0x04040e, 0x080a1c, 0x101430, 0x1c2450, 0x344078)
    private val craters = Ridge(0.12, 108, 15, 0.022, 6, 0x343a60)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 110)
        milkyWay(screen)
        screen.stars(view.time, 170, 96, 0xffffff, 0x7c88c0)
        planet(screen)
        screen.moon(0xe8ecf4, 0xb8c0d4, 0x3c4880)
        screen.ridge(view.camera, craters)
        launch(screen, view)
        screen.eachCell(view.camera, 0.24, 148, 60) { i, x -> habitat(screen, x + hash(i, 1) * 50, i, view.time) }
        screen.rect(0, 112, screen.width, 24, 0x20243c)
    }

    private fun milkyWay(screen: PixelScreen) {
        for (x in 0 until screen.width) {
            val middle = 84 - x * 0.17 + 4 * sin(x * 0.05)
            for (k in -12..12) screen.dither(x, snap(middle) + k, if (hash(x, k) > 0.6) 0x6c5ca0 else 0x30346c, 0.42 * (1 - abs(k) / 12.0) + hash(x / 3, k / 2) * 0.16)
        }
    }

    /** Fixed like the moon, so a transition does not show it twice. */
    private fun planet(screen: PixelScreen) {
        val x = screen.width * 0.16
        val y = 54.0
        ring(screen, x, y, front = false)
        for (dy in -14..14) {
            for (dx in -14..14) {
                if (dx * dx + dy * dy > 14.3 * 14.3) continue
                val band = sin(dy * 0.55 + dx * 0.06)
                val color = if (band > 0.5) {
                    0xf0c088
                } else if (band > -0.3) {
                    0xd08868
                } else {
                    0xa85c68
                }
                screen.px(x + dx, y + dy, if (dx - dy * 0.3 < -5) mix(color, 0x181838, 0.5) else color)
            }
        }
        ring(screen, x, y, front = true)
    }

    private fun ring(screen: PixelScreen, x: Double, y: Double, front: Boolean) {
        for (k in 0 until 180) {
            val angle = k * PI / 90
            if (sin(angle) > 0 != front) continue
            for (width in intArrayOf(21, 22, 24, 25)) {
                screen.px(x + cos(angle) * width, y + sin(angle) * width * 0.22 - cos(angle) * 4, if (width < 23) 0xe8d8b0 else 0x9888a8)
            }
        }
    }

    private fun launch(screen: PixelScreen, view: View) {
        screen.eachCell(view.camera, 0.14, 300, 50) { i, x ->
            val pad = x + 150
            val age = wrap(view.time + i * 5, 16.0)
            val climb = if (age < 6) 0.0 else (age - 6).pow(2) * 3.2
            screen.rect(pad + 11, 66.0, 4, 46, 0x484c74)
            for (k in 0 until 7) screen.line(pad + 11, 68.0 + k * 6, pad + 14, 73.0 + k * 6, 0x7478a0)
            if (age < 6) screen.rect(pad + 4, 78.0, 8, 2, 0x7478a0)
            screen.rect(pad - 11, 107.0, 22, 6, 0x484c74)
            if (age > 5) {
                for (k in 0 until 12) {
                    val puff = wrap((age - 5) * 0.8 + k / 12.0, 1.0)
                    if (age < 10) screen.disc(pad + (k - 5.5) * (1 + puff * 5), 108 - puff * 5, 2 + puff * 4, mix(0xa0a0c0, 0x34385c, puff))
                }
                for (row in 0 until 16) {
                    screen.rect(
                        pad - 2 + row / 8 + sin(age * 30 + row) * 0.8,
                        105 - climb + row,
                        5 - row / 4,
                        1,
                        if (row < 6) {
                            0xffffff
                        } else if (row < 11) {
                            0xffd060
                        } else {
                            0xff7838
                        },
                        GLOW,
                    )
                }
            }
            rocket(screen, pad, 105 - climb)
        }
    }

    private fun rocket(screen: PixelScreen, x: Double, base: Double) {
        for (side in intArrayOf(-1, 1)) for (row in 0 until 10) screen.rect(x + side * (4 + row * 0.35) - 1, base - 10 + row, 3, 1, 0xd05050)
        screen.taper(x, base - 30, 30, 5.0, 4.0, 0xa8b0c8, 0xe8ecf4)
        screen.taper(x, base - 41, 11, 0.0, 5.0, 0xb84448, 0xf07868)
        screen.disc(x, base - 23, 2.0, 0x60d0f0)
        screen.rect(x - 4, base - 15, 9, 2, 0xd05050)
    }

    private fun habitat(screen: PixelScreen, x: Double, seed: Int, time: Double) {
        screen.dome(x, 90.0, 23.0, 23, 0x3c5484, 0x5878a8)
        for (k in -2..2) screen.line(x + k * 4.0, 90.0 + abs(k), x + k * 10.0, 112.0, 0x283860)
        screen.rect(x - 21, 102.0, 43, 1, 0x283860)
        for (k in 0 until 4) screen.rect(x - 13 + k * 8, 105.0, 4, 3, 0xffd880)
        screen.dome(x + 34, 99.0, 12.0, 14, 0x34487c, 0x4c68a0)
        screen.rect(x + 20, 107.0, 8, 5, 0x34487c)
        screen.rect(x, 80.0, 1, 10, 0x7478a0)
        if (sin(time * 3 + seed) > 0) screen.rect(x - 1, 79.0, 3, 2, 0xff5858, GLOW)
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.6 -> antenna(screen, x, y, time + seed)
            kind > 0.3 -> rover(screen, x, y)
            else -> rocks(screen, x, y, seed)
        }
    }

    private fun antenna(screen: PixelScreen, x: Double, y: Double, time: Double) {
        for (side in intArrayOf(-1, 1)) screen.line(x, y - 26, x + side * 11, y, 0x8088a8, 0.9f, 2)
        screen.rect(x - 1, y - 34, 3, 34, 0xa8b0c8, 0.9f)
        for (k in -16..16) {
            val depth = 7 - k * k * 0.028
            // Tilted towards the sky on the right.
            for (row in 0..snap(depth)) {
                screen.rect(
                    x + k * 0.86 - row * 0.5,
                    y - 40 + k * 0.5 + row,
                    2,
                    1,
                    if (row == 0) {
                        0xf0f4ff
                    } else if (k > 4) {
                        0xc8d0e0
                    } else {
                        0x98a0b8
                    },
                    0.9f,
                )
            }
        }
        screen.line(x, y - 40, x + 9, y - 54, 0xa8b0c8, 0.9f)
        screen.disc(x + 9, y - 54, 1.5, if (sin(time * 4) > 0) 0xff6060 else 0x984858, if (sin(time * 4) > 0) GLOW else 0.9f)
    }

    private fun rover(screen: PixelScreen, x: Double, y: Double) {
        screen.rect(x - 17, y - 13, 35, 6, 0xd8dce8, 0.9f)
        screen.rect(x - 17, y - 8, 35, 2, 0xf08848, 0.9f)
        screen.dome(x + 5, y - 24, 9.0, 11, 0x68a8c8, 0xc0e8f8, 0.95f)
        screen.rect(x - 15, y - 20, 9, 7, 0xa0a8bc, 0.9f)
        screen.line(x - 11, y - 20, x - 15, y - 35, 0xa0a8bc, 0.9f)
        screen.rect(x - 17, y - 37, 4, 3, 0xf0d070, 0.9f)
        for (k in -1..1) {
            screen.disc(x + k * 12, y - 3, 4.5, 0x484c60, 0.9f)
            screen.disc(x + k * 12, y - 3, 1.5, 0xb0b8c8, 0.9f)
        }
    }

    private fun rocks(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        for (k in 0 until 4) {
            val half = 7 + hash(seed, k) * 6
            val rows = snap(half * 1.3)
            screen.dome(x - 18 + k * 12, y - rows + 1, half, rows, 0x6c6c88, 0xa8a8c0, 0.9f)
            screen.disc(x - 19 + k * 12, y - rows * 0.5, 2.0, 0x54546c, 0.9f)
        }
    }

    /** A friendly saucer that lights up the road. */
    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val hover = y - 50 + sin(time * 1.4 + seed) * 3
        for (row in 0 until snap(y - hover)) {
            val half = 7 + row * 0.3
            for (k in -snap(half)..snap(half)) screen.dither(snap(x) + k, snap(hover + 5) + row, 0x90ffc8, 0.5 - row / 120.0 + 0.1 * sin(row * 0.6 - time * 8), GLOW)
        }
        screen.dome(x, hover - 14, 9.0, 10, 0x80d8e8, 0xe0ffff, GLOW)
        screen.disc(x - 1, hover - 7, 3.0, 0x58c068, GLOW)
        for (side in intArrayOf(-3, 1)) screen.rect(x + side, hover - 8, 1, 2, 0x102018, GLOW)
        screen.dome(x, hover - 5, 22.0, 7, 0xa0a8c8, 0xe8f0ff, 1f)
        screen.taper(x, hover + 2, 5, 22.0, 10.0, 0x6c7498, 0xa0a8c8, 1f)
        for (k in 0 until 7) {
            val on = (k + snap(time * 5)) % 3 == 0
            screen.rect(
                x - 19 + k * 6,
                hover,
                3,
                2,
                if (on) {
                    0xffffff
                } else if (k % 2 == 0) {
                    0xff70c0
                } else {
                    0x60f0ff
                },
                GLOW,
            )
        }
        screen.light(x, y - 20, 56 + 3 * sin(time * 2 + seed), 0x80ffc0, 0.85)
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until 3) {
            val age = wrap(view.time + i * 2.3, 6.0)
            if (age > 0.9 * strength) continue
            val round = floor((view.time + i * 2.3) / 6).toInt() * 3 + i
            val x = hash(round, 5) * screen.width * 0.7 + age * 110
            val y = 30 + hash(round, 6) * 20 + age * 34
            for (k in 0 until 18) screen.px(x - k, y - k * 0.31, if (k < 5) 0xffffff else 0x8898d8, UNLIT)
        }
    }
}
