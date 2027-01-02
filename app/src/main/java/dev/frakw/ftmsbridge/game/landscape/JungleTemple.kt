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
import dev.frakw.ftmsbridge.game.moonX
import dev.frakw.ftmsbridge.game.ridge
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.sprite
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.taper
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

internal object JungleTemple : Landscape {
    override val nameRes = R.string.courier_jungle_temple
    override val ambient = Ambient(0.42, 0.54, 0.46)
    override val ground = GroundPalette(grass = 0x68b058, path = 0x8c7c58, pebble = 0xb8b080, soil = 0x283828)
    override val house = HousePalette(wall = 0xb89868, roof = 0x6c8c48, trim = 0x4c3c30, door = 0xd07040)
    override val foreground = 0x040e08

    private val sky = intArrayOf(0x04181c, 0x083028, 0x145038, 0x387c48, 0x98b860)
    private val farCanopy = Ridge(0.07, 106, 26, 0.045, 3, 0x1c5c40)
    private val nearCanopy = Ridge(0.24, 112, 20, 0.07, 8, 0x0c3028)
    private val parrotUp = arrayOf("##.....", ".##....", "..###.#", "#######", "..####.")
    private val parrotDown = arrayOf("......#", "#######", "..####.", ".###...", "##.....")

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 106)
        screen.stars(view.time, 40, 46, 0xf0ffe0, 0x508868)
        screen.moon(0xf8f4c0, 0xd8dc98, 0x488858)
        canopy(screen, view, farCanopy, 0x2c7448)
        screen.eachCell(view.camera, 0.12, 330, 90) { _, x -> temple(screen, x + 90, view.time) }
        canopy(screen, view, nearCanopy, 0x18483a)
        vines(screen, view)
        for (i in 0 until 4) {
            val x = screen.width + 20 - wrap(view.time * (22 + i * 4) + view.camera * 0.3 + i * 97, screen.width + 120.0)
            val y = 50 + i * 9 + sin(view.time * 1.5 + i * 2) * 5
            screen.sprite(if (sin(view.time * 12 + i * 2) > 0) parrotUp else parrotDown, x, y, if (i % 2 == 0) 0xe85848 else 0x48a8d8)
            screen.rect(x + 1, y + 3, 2, 1, 0xf8d058)
        }
    }

    private fun canopy(screen: PixelScreen, view: View, layer: Ridge, light: Int) {
        screen.ridge(view.camera, layer)
        screen.eachCell(view.camera, layer.parallax, 15, 20) { i, x ->
            val y = layer.base - 8 - hash(i, layer.seed) * layer.height * 0.7
            screen.disc(x, y, 7 + hash(i, 2) * 4, layer.color)
            for (k in 0 until 5) screen.rect(x - 4 + hash(i, k + 10) * 10, y - 6 + hash(i, k + 20) * 6, 3, 1, light)
        }
    }

    private fun temple(screen: PixelScreen, x: Double, time: Double) {
        val dark = 0x3c5444
        val light = 0x647c5c
        for (step in 0 until 6) {
            val top = 56.0 + step * 9
            val half = 14.0 + step * 9
            screen.rect(x - half, top, snap(half * 2), 9, dark)
            screen.rect(x + half * 0.35, top, snap(half * 0.65), 9, light)
            screen.rect(x - half, top, snap(half * 2), 1, 0x84986c)
            for (k in 0 until 5) screen.rect(x - half + hash(step, k) * half * 2, top + 1, 2, 2 + snap(hash(step, k + 9) * 5), 0x2c6c40)
        }
        screen.rect(x - 11, 42.0, 22, 14, dark)
        screen.rect(x + 4, 42.0, 7, 14, light)
        screen.rect(x - 14, 39.0, 28, 3, 0x84986c)
        screen.rect(x - 4, 46.0, 8, 10, 0xffb850)
        for (row in 0 until 54) {
            screen.rect(x - 6, 56.0 + row, 12, 1, if (row % 3 == 0) 0x92a478 else 0x50684c)
        }
        for (side in intArrayOf(-1, 1)) {
            for (row in 0 until 50) {
                val foam = sin(row * 0.8 - time * 7 + side) > 0.2
                screen.rect(x + side * 22 - 2, 64.0 + row, 4, 1, if (foam) 0xc8f0e0 else 0x68b0a8)
            }
        }
    }

    private fun vines(screen: PixelScreen, view: View) = screen.eachCell(view.camera, 0.45, 58, 20) { i, cell ->
        val x = cell + hash(i, 1) * 40
        // Keep the moon clear.
        if (abs(x - screen.moonX) > 24) {
            val length = 34 + hash(i, 2) * 30
            for (y in 0 until length.toInt()) {
                val bend = sin(y * 0.08 + view.time * 0.7 + i) * y / 22
                screen.px(x + bend, y.toDouble(), 0x082c20)
                if (y % 5 == 0) screen.rect(x + bend + (if (y % 10 == 0) 1 else -3), y.toDouble(), 3, 2, 0x2c7044)
            }
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.55 -> rootTree(screen, x, y, seed)
            kind > 0.2 -> banana(screen, x, y, seed, time)
            else -> orchids(screen, x, y, seed)
        }
    }

    private fun rootTree(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        val tall = 50 + snap(hash(seed, 10) * 10)
        for (row in 0 until tall) {
            val half = 4 + 11 * (1 - min(1.0, row / 18.0)).pow(2)
            for (k in -snap(half)..snap(half)) {
                val groove = abs(k) > 4 && hash(k, 4) > 0.6
                screen.px(
                    x + k,
                    y - row,
                    if (groove) {
                        0x4c4430
                    } else if (k > half * 0.3) {
                        0xa08c60
                    } else {
                        0x786848
                    },
                    0.9f,
                )
            }
        }
        for (k in 0 until 9) {
            val cx = x + (k % 5 - 2) * 9
            val cy = y - tall - 3 - k / 5 * 8 + hash(seed, k) * 4
            screen.disc(cx, cy, 8.0, 0x387848, 0.85f)
            for (q in 0 until 9) screen.rect(cx - 4 + hash(seed + k, q) * 10, cy - 6 + hash(seed + k, q + 20) * 7, 3, 1, 0x80b858, 0.85f)
        }
        for (k in 0 until 4) {
            val hang = 12 + hash(seed, k + 40) * 22
            screen.line(x - 17 + k * 11, y - tall + 4, x - 17 + k * 11, y - tall + 4 + hang, 0x589048, 0.9f)
        }
    }

    private fun banana(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        screen.taper(x, y - 24, 25, 2.0, 4.0, 0x6c8048, 0xa0b060, 0.9f)
        for (leaf in 0 until 7) {
            val side = (leaf - 3) / 3.0
            val sway = sin(time * 1.1 + leaf + seed) * 1.5
            for (k in 0 until 25) {
                val leafX = x + side * k * 0.9
                val leafY = y - 24 - (1.9 - abs(side)) * k * 1.05 + k * k * (0.012 + abs(side) * 0.022) + sway * k / 25
                val wide = snap(6 * sin((k + 2) / 27.0 * PI))
                screen.rect(leafX, leafY - wide / 2, 2, wide + 1, if (k % 4 == 0) 0x3c8440 else 0x58a850, 0.9f)
                screen.rect(leafX, leafY, 2, 1, 0xa8d870, 0.9f)
            }
        }
    }

    private fun orchids(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        for (k in 0 until 7) {
            val tip = x - 18 + k * 6
            val tall = 10 + hash(seed, k) * 16
            screen.line(x + (k - 3) * 2, y, tip, y - tall, 0x58a050, 0.9f)
            val color = if (k % 2 == 0) 0xf070a8 else 0xf8c050
            for (petal in 0 until 4) screen.disc(tip + cos(petal * PI / 2) * 2.5, y - tall + sin(petal * PI / 2) * 2.5, 1.5, color, 0.9f)
            screen.px(tip, y - tall, 0xfff8d0, 0.9f)
        }
    }

    /** A stone mask with shining eyes. */
    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val color = if (hash(seed, 13) > 0.5) 0x60ff98 else 0xffc848
        for (row in 0 until 52) {
            val half = 15 - (if (row > 40) (row - 40) * 0.5 else 0.0) + (if (row % 13 == 0) 2 else 0)
            for (k in -snap(half)..snap(half)) {
                val moss = row < 6 && hash(seed + k, row) > 0.4
                screen.px(
                    x + k,
                    y - 51 + row,
                    if (moss) {
                        0x589850
                    } else if (k > half * 0.45) {
                        0xa8a888
                    } else {
                        0x788470
                    },
                    0.9f,
                )
            }
        }
        for (k in -3..3) screen.taper(x + k * 6, y - 61 + abs(k) * 2, 11 - abs(k) * 2, 1.0, 3.0, 0xc06848, 0xf0a060, 0.9f)
        val open = if (wrap(time + seed, 4.0) < 0.2) 1 else 5
        for (side in intArrayOf(-1, 1)) {
            screen.rect(x + side * 7 - 4, y - 41, 9, 7, 0x2c382c, 0.9f)
            screen.rect(x + side * 7 - 3, y - 38 - open / 2, 7, open, color, GLOW)
            screen.rect(x + side * 7, y - 38, 2, 1, 0xffffff, GLOW)
        }
        screen.taper(x, y - 33, 9, 2.0, 4.0, 0x606c58, 0xb8b898, 0.9f)
        screen.rect(x - 10, y - 19, 21, 9, 0x2c382c, 0.9f)
        for (k in 0 until 5) screen.rect(x - 9 + k * 4, y - 18.0 + k % 2 * 3, 3, 4, color, GLOW)
        screen.light(x, y - 32, 58 + 4 * sin(time * 1.8 + seed), color, 0.75)
    }
}
