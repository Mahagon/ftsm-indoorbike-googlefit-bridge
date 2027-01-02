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
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

internal object PyramidDesert : Landscape {
    override val nameRes = R.string.courier_pyramid_desert
    override val ambient = Ambient(0.56, 0.52, 0.66)
    override val ground = GroundPalette(grass = 0xe8c880, path = 0xd0a868, pebble = 0xf8e4b0, soil = 0x705448)
    override val house = HousePalette(wall = 0xe8d0a0, roof = 0x3890a0, trim = 0x7c5840, door = 0x3470a0)
    override val foreground = 0x140e18

    private class Dune(val parallax: Double, val base: Int, val height: Double, val frequency: Double, val color: Int, val edge: Int)

    private val sky = intArrayOf(0x0c1838, 0x1c2c58, 0x404a70, 0x887068, 0xd8b068)
    private val dunes = listOf(
        Dune(0.12, 104, 7.0, 0.026, 0x8c6850, 0xb88c60),
        Dune(0.26, 110, 6.0, 0.037, 0x604848, 0x8c6c58),
    )
    private val camel = arrayOf(
        "............##.",
        "............###",
        "....##.##...#..",
        "...#######..#..",
        "..#########.#..",
        ".############..",
        ".##########....",
        ".#.#.....#.#...",
        ".#.#.....#.#...",
        ".#.#.....#.#...",
        ".#.#.....#.#...",
    )

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 100)
        screen.stars(view.time, 110, 76, 0xfff8e0, 0x7888b0)
        screen.moon(0xfff4d0, 0xe0d0a8, 0x586c98)
        screen.eachCell(view.camera, 0.05, 250, 130) { i, x ->
            pyramid(screen, x + 120, 60, 44, 0x705858, 0xb89068)
            pyramid(screen, x + 62 + hash(i, 1) * 10, 74, 30, 0x64505c, 0xa88464)
            pyramid(screen, x + 10, 84, 20, 0x5c4c5c, 0x987860)
        }
        dune(screen, view, dunes[0])
        screen.eachCell(view.camera - view.time * 8, 0.18, 210, 110) { i, x ->
            for (k in 0 until 4) {
                val left = x + k * 21
                val step = if (sin(view.time * 4 + k + i) > 0) 1 else 0
                screen.sprite(camel, left, 93.0 - step, 0x402c3c)
                screen.rect(left + 5, 94.0 - step, 4, 3, if (k % 2 == 0) 0xa04848 else 0x387888)
            }
        }
        dune(screen, view, dunes[1])
    }

    private fun pyramid(screen: PixelScreen, x: Double, top: Int, rows: Int, dark: Int, light: Int) {
        for (row in 0 until rows) {
            val half = row * 1.25
            // The corner leans to the moon, so the lit side is the narrow one.
            val corner = row * 0.35
            for (k in -snap(half)..snap(half)) {
                val seam = row % 4 == 3 || hash(snap(k + row * 3.0) / 4, row / 4) > 0.9
                val color = if (k > corner) light else dark
                screen.px(x + k, top + row.toDouble(), if (seam) mix(color, 0x403048, 0.22) else color)
            }
        }
        screen.taper(x, top.toDouble(), 5, 0.0, 6.0, 0xd8b070, 0xfff0b0)
    }

    private fun dune(screen: PixelScreen, view: View, layer: Dune) {
        val offset = floor(view.camera * layer.parallax).toInt()
        for (x in 0 until screen.width) {
            val u = (x + offset) * layer.frequency
            // A sine bent to one side gives the steep lee side of a real dune.
            val top = snap(layer.base - layer.height * sin(u + 0.6 * sin(u)) - 2 * sin(u * 2.7))
            screen.rect(x, top, 1, screen.height - top, layer.color)
            screen.rect(x, top, 1, 2, layer.edge)
            for (y in top + 3 until top + 20 step 4) if (sin(u * 9 + y * 0.9) > 0.3) screen.px(x, y, mix(layer.color, layer.edge, 0.4))
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.65 -> column(screen, x, y, seed)
            kind > 0.35 -> datePalm(screen, x, y, seed, time)
            else -> jars(screen, x, y)
        }
    }

    private fun column(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        for ((place, tall) in listOf(-12.0 to 24 + snap(hash(seed, 1) * 10), 11.0 to 44)) {
            screen.rect(x + place - 7, y - 3, 15, 4, 0xa88c68, 0.9f)
            for (row in 0 until tall) {
                val band = row % 11 == 10
                for (k in -5..5) {
                    screen.px(
                        x + place + k,
                        y - 4 - row,
                        if (band) {
                            0x8c7058
                        } else if (k % 3 == 0) {
                            0xa88860
                        } else if (k > 1) {
                            0xf0d8a0
                        } else {
                            0xd0b080
                        },
                        0.9f,
                    )
                }
            }
        }
        for (row in 0 until 7) screen.rect(x + 11 - 5 - row * 0.7, y - 48 - row, 11 + snap(row * 1.4), 1, if (row % 3 == 2) 0x4898a0 else 0xe0c088, 0.9f)
        screen.rect(x, y - 57, 23, 3, 0xd0b080, 0.9f)
    }

    private fun datePalm(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val tall = 36 + hash(seed, 10) * 14
        for (row in 0..tall.toInt()) screen.rect(x - 2 + sin(row * 0.05) * 3, y - row, if (row % 4 < 2) 5 else 4, 1, if (row % 4 == 0) 0x6c4c40 else 0xa87c54, 0.9f)
        val crownX = x + sin(tall * 0.05) * 3
        for (frond in 0 until 9) {
            val side = (frond - 4) / 4.0
            for (k in 0 until 20) {
                val leafY = y - tall - (1 - abs(side)) * k * 0.9 + k * k * 0.045 * (0.4 + abs(side)) + sin(time + frond) * k * 0.05
                screen.rect(crownX + side * k, leafY, 1, 3, if (k % 3 == 0) 0x90b060 else 0x507c50, 0.9f)
            }
        }
        for (k in 0 until 5) screen.disc(crownX - 4 + k * 2, y - tall + 3 + k % 2 * 2, 1.5, 0xb85c38, 0.9f)
    }

    private fun jars(screen: PixelScreen, x: Double, y: Double) {
        for ((k, half) in listOf(7.0, 5.0, 8.0).withIndex()) {
            val cx = x - 16 + k * 16
            val rows = snap(half * 2.4)
            for (row in 0 until rows) {
                val reach = if (row < 3) half * 0.5 else half * sin((row + 1.0) / (rows + 3) * PI)
                val color = if (row in rows / 2 - 2..rows / 2) 0x3c8898 else 0xc07c50
                screen.rect(cx - reach, y - rows + row + 1, snap(reach * 2) + 1, 1, color, 0.9f)
                screen.rect(cx + reach * 0.3, y - rows + row + 1, 2, 1, mix(color, 0xffffff, 0.3), 0.9f)
            }
        }
    }

    private val glyphs = arrayOf(
        // Eye
        arrayOf(".###.", "#.#.#", ".###.", "..#..", ".##.."),
        // Ankh
        arrayOf(".###.", ".#.#.", "#####", "..#..", "..#.."),
        // Water
        arrayOf("#.#.#", ".#.#.", ".....", "#.#.#", ".#.#."),
        // Bird
        arrayOf(".##..", "####.", ".####", ".###.", ".#.#."),
    )

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        screen.rect(x - 14, y - 4, 29, 5, 0xb89060, 0.9f)
        screen.taper(x, y - 58, 55, 7.0, 11.0, 0x94683c, 0xd8a860, 0.9f)
        screen.taper(x, y - 67, 9, 0.0, 7.0, 0xfff0a0, 0xffffff, GLOW)
        for (k in 0 until 3) {
            val pulse = 0.3 + 0.3 * sin(time * 2 - k * 0.9)
            screen.sprite(glyphs[Math.floorMod(seed + k, glyphs.size)], x - 5, y - 54 + k * 16, mix(0x40e0e0, 0xffffff, pulse), GLOW, scale = 2)
        }
        for (k in 0 until 7) screen.px(x + sin(time * 0.9 + k * 1.8) * 17, y - 12 - wrap(time * 7 + k * 8, 54.0), 0xffe890, GLOW)
        screen.light(x, y - 36, 60 + 3 * sin(time * 2 + seed), 0x70e8e0, 0.75)
        screen.light(x, y - 62, 34.0, 0xffe090, 0.6)
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until (54 * strength).toInt()) {
            val x = wrap(hash(i, 72) * screen.width - view.camera * 0.9 - view.time * (40 + hash(i, 73) * 40), screen.width + 20.0) - 10
            val y = 74 + hash(i, 71) * 50 + sin(view.time + i) * 3
            screen.rect(x, y, 2 + i % 4, 1, if (i % 3 == 0) 0xf0d8a0 else 0xa88868, if (i % 3 == 0) GLOW else UNLIT)
        }
    }
}
