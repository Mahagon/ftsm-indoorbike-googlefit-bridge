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
import dev.frakw.ftmsbridge.game.mix
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.ridge
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.sprite
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.taper
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal object DragonCastle : Landscape {
    override val nameRes = R.string.courier_dragon_castle
    override val ambient = Ambient(0.48, 0.48, 0.64)
    override val ground = GroundPalette(grass = 0x708868, path = 0x80808c, pebble = 0xb0b0b8, soil = 0x2c2c3c)
    override val house = HousePalette(wall = 0xa0a0a8, roof = 0x84384c, trim = 0x443c4c, door = 0x8c5c3c)
    override val foreground = 0x080812

    private val sky = intArrayOf(0x0c1020, 0x1c2440, 0x3c3c60, 0x745878, 0xb88488)
    private val peaks = Ridge(0.05, 104, 44, 0.03, 4, 0x383c5c, snow = 0x8890b0)
    private val crags = Ridge(0.2, 112, 20, 0.05, 7, 0x1c1c34)
    private val wingUp = arrayOf(
        "..........##........",
        ".........####.......",
        "........#####.......",
        ".......######.......",
        "......#######.......",
        ".....########.......",
        ".....##.#####.......",
    )
    private val wingDown = arrayOf(
        ".....#######........",
        "....########........",
        "...####.###.........",
        "..###...##..........",
        ".##.................",
    )
    private val dragon = arrayOf(
        "..................##....",
        ".................#####..",
        "................########",
        "..............#####.....",
        "........##########......",
        "....#############.......",
        "..####.#########........",
        ".##......##..##.........",
        "#........#...#..........",
    )

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 106)
        screen.stars(view.time, 50, 54, 0xf0f0ff, 0x6c70a0)
        screen.moon(0xf0ecd8, 0xc8c4c0, 0x5c5c88)
        screen.ridge(view.camera, peaks)
        screen.eachCell(view.camera, 0.1, 340, 90) { _, x -> castle(screen, x + 80, view.time) }
        flight(screen, view)
        screen.ridge(view.camera, crags)
    }

    private fun castle(screen: PixelScreen, x: Double, time: Double) {
        val stone = 0x4c4864
        val light = 0x6c6480
        for (row in 0 until 24) {
            val half = 44 + row * 1.2 + hash(row / 3, 4) * 6
            screen.rect(x - half, 92.0 + row, snap(half * 2), 1, if (row % 5 == 0) 0x34324c else 0x2c2a44)
        }
        screen.rect(x - 38, 76.0, 76, 18, stone)
        for (k in 0 until 13) screen.rect(x - 38 + k * 6, 73.0, 3, 3, stone)
        tower(screen, x - 38, 60.0, 34, 7.0, stone, light)
        tower(screen, x + 38, 64.0, 30, 7.0, stone, light)
        tower(screen, x - 13, 50.0, 44, 8.0, stone, light)
        tower(screen, x + 12, 40.0, 54, 9.0, stone, light)
        for ((left, top) in listOf(-39 to 66, 37 to 70, -14 to 58, -14 to 70, 11 to 48, 11 to 60, 11 to 72, -28 to 82, 27 to 82)) {
            screen.rect(x + left, top.toDouble(), 2, 4, 0xffb858)
        }
        screen.disc(x - 1, 86.0, 5.0, 0x201c34)
        screen.rect(x - 6, 86.0, 11, 8, 0x201c34)
        for ((left, top) in listOf(-38 to 37, 12 to 13, 38 to 41)) {
            for (k in 0 until 9) screen.rect(x + left + k, top + 1 + sin(time * 4 - k * 0.7) * k * 0.14, 1, 4 - k / 3, 0xc84c58)
        }
    }

    private fun tower(screen: PixelScreen, x: Double, top: Double, rows: Int, half: Double, stone: Int, light: Int) {
        screen.taper(x, top, rows, half, half, stone, light)
        screen.rect(x - half - 1, top, snap(half * 2) + 3, 3, light)
        screen.taper(x, top - 16, 16, 0.0, half + 2, 0x642c44, 0x8c4054)
        screen.rect(x, top - 23, 1, 8, 0x34324c)
    }

    private fun flight(screen: PixelScreen, view: View) {
        val x = wrap(view.time * 20 - view.camera * 0.12, screen.width + 190.0) - 60
        val y = 48 + sin(view.time * 0.9) * 6
        val color = 0x8c2c40
        val up = sin(view.time * 5) > 0
        screen.sprite(dragon, x, y, color, scale = 2)
        if (up) screen.sprite(wingUp, x, y - 8, 0xb84450, scale = 2) else screen.sprite(wingDown, x + 6, y + 10, 0xb84450, scale = 2)
        screen.rect(x + 38, y + 2, 2, 2, 0xffe070)
        if (wrap(view.time, 5.0) > 1.3) return
        for (k in 0 until 30) {
            val spread = (hash(k, snap(view.time * 14)) - 0.5) * k * 0.5
            screen.rect(
                x + 48 + k * 1.1,
                y + 5 + spread + k * 0.2,
                3,
                2,
                if (k < 9) {
                    0xfff0a0
                } else if (k < 19) {
                    0xffb040
                } else {
                    0xe86038
                },
            )
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.6 -> banner(screen, x, y, seed, time)
            kind > 0.3 -> wall(screen, x, y, seed)
            else -> armour(screen, x, y)
        }
    }

    private fun banner(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val cloth = if (hash(seed, 12) > 0.5) 0xb83c50 else 0x3c68a0
        screen.rect(x - 9, y - 58, 3, 59, 0x7c5c48, 0.9f)
        screen.rect(x - 11, y - 55, 27, 2, 0x7c5c48, 0.9f)
        screen.disc(x - 8, y - 60, 2.5, 0xe8c058, 0.9f)
        for (k in 0 until 19) {
            val wave = sin(time * 2 + k * 0.35) * 1.3
            val long = 31 - abs(k - 9) + (if (abs(k - 9) < 3) -6 else 0)
            screen.rect(x - 4 + k, y - 53 + wave, 1, long, if (k < 2 || k > 16) 0xe8c058 else cloth, 0.9f)
        }
        val wave = sin(time * 2 + 3) * 1.3
        screen.sprite(arrayOf("#.#.#", "#####", ".###.", ".###.", "#####"), x, y - 44 + wave, 0xf0d070, 0.9f, scale = 2)
    }

    private fun wall(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        for (row in 0 until 36) {
            val from = -20.0
            val to = 20 - max(0.0, row - 12 + hash(seed, row / 5) * 7) * 1.1
            for (k in snap(from)..snap(to)) {
                val brick = (k + 40 + row / 6 % 2 * 5) % 10
                val merlon = row > 30 && (k + 40) % 10 < 4
                if (merlon) continue
                val color = if (row % 6 == 5 || brick == 0) {
                    0x54545c
                } else if (hash((k + 40 + row / 6 % 2 * 5) / 10 + seed, row / 6) > 0.7) {
                    0x9c9ca4
                } else {
                    0x80808c
                }
                screen.px(x + k, y - row, color, 0.9f)
            }
        }
        for (k in 0 until 12) screen.rect(x - 20 + k * 2.2, y - 12 + hash(seed, k) * 9, 3, 2, 0x587c58, 0.9f)
        screen.rect(x - 11, y - 25, 4, 10, 0x2c2c3c, 0.9f)
    }

    private fun armour(screen: PixelScreen, x: Double, y: Double) {
        for (side in intArrayOf(-1, 1)) {
            screen.line(x - side * 15, y, x + side * 12, y - 39, 0x8c6c50, 0.9f, 2)
            screen.taper(x + side * 13, y - 49, 11, 0.0, 3.0, 0xa8b0c0, 0xe8f0f8, 0.9f)
        }
        for (row in 0 until 27) {
            val half = if (row < 13) 12.0 else 12 * sqrt(1 - ((row - 13) / 14.0).pow(2))
            for (k in -snap(half)..snap(half)) {
                val edge = abs(k) > half - 2 || row < 2
                screen.px(
                    x + k,
                    y - 32 + row,
                    if (edge) {
                        0xd8b058
                    } else if ((k > 0) == (row < 12)) {
                        0xb83c50
                    } else {
                        0xe8e0d0
                    },
                    0.9f,
                )
            }
        }
    }

    /** A dragon egg warming in its nest. */
    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val shell = if (hash(seed, 13) > 0.5) 0xff7048 else 0xb070ff
        val pulse = 0.5 + 0.5 * sin(time * 2.4 + seed)
        for (row in 0 until 36) {
            val share = (row + 1) / 37.0
            val half = 14 * sin(share.pow(1.35) * PI).pow(0.62)
            for (k in -snap(half)..snap(half)) {
                val scale = (abs(k) + row * 2) % 8 < 2 || (abs(k) + 40 - row) % 8 == 0
                val color = if (scale) {
                    mix(shell, 0xfff0b0, 0.35 + 0.5 * pulse)
                } else if (k > half * 0.3) {
                    mix(shell, 0xffffff, 0.2)
                } else {
                    mix(shell, 0x301030, 0.3)
                }
                screen.px(x + k, y - 42 + row, color, GLOW)
            }
        }
        for (k in 0 until 28) {
            val left = x - 25 + hash(seed, k) * 34
            screen.line(left, y - 1 - hash(seed, k + 30) * 9, left + 15, y - 1 - hash(seed, k + 60) * 9, if (k % 3 == 0) 0xb89060 else 0x7c5c44, 0.9f, 2)
        }
        for (k in 0 until 6) screen.px(x + sin(time + k * 2.1) * 17, y - 12 - wrap(time * 8 + k * 9, 48.0), 0xffe090, GLOW)
        screen.light(x, y - 24, 54 + 10 * pulse, shell, 0.9)
    }
}
