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
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.ridge
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

internal object CherryGarden : Landscape {
    override val nameRes = R.string.courier_cherry_garden
    override val ambient = Ambient(0.5, 0.46, 0.68)
    override val ground = GroundPalette(grass = 0x6ca070, path = 0xa89890, pebble = 0xf0b8c8, soil = 0x483850)
    override val house = HousePalette(wall = 0xe0d4c0, roof = 0x3c4468, trim = 0x583038, door = 0xb84040)
    override val foreground = 0x180c20

    private val sky = intArrayOf(0x141438, 0x2c2054, 0x543470, 0x905488, 0xd88c9c)
    private val hills = Ridge(0.1, 106, 16, 0.015, 3, 0x4c3c70)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 104)
        screen.stars(view.time, 60, 60, 0xfff0f8, 0x9478b0)
        screen.moon(0xfff0dc, 0xecccc0, 0x9c6498)
        screen.eachCell(view.camera, 0.03, 420, 120) { _, x -> mountain(screen, x + 90) }
        screen.ridge(view.camera, hills)
        screen.eachCell(view.camera, 0.16, 230, 60) { i, x -> pagoda(screen, x + hash(i, 1) * 90) }
        screen.eachCell(view.camera, 0.4, 38, 40) { i, x ->
            crown(screen, x + hash(i, 3) * 20, 98 - hash(i, 4) * 12, 7.0, i, Blossom(0x74487c, 0x9c6094, UNLIT))
        }
    }

    private fun mountain(screen: PixelScreen, x: Double) {
        for (row in 0 until MOUNTAIN) {
            val share = row.toDouble() / MOUNTAIN
            val half = snap(6 + row * 0.75 + share.pow(2) * 42)
            for (k in -half..half) {
                val color = when {
                    row < 15 + 5 * sin(k * 0.8) -> if (k > half * 0.2) 0xf4d8e4 else 0xb8a0cc
                    k > half * 0.2 -> 0x7c5890
                    else -> 0x5c447c
                }
                screen.px(x + k, 50.0 + row, color)
            }
        }
    }

    private fun pagoda(screen: PixelScreen, x: Double) {
        screen.rect(x, 46.0, 1, 12, 0x2c1c44)
        for (tier in 0 until 4) {
            val top = 57.0 + tier * 13
            val half = 9 + tier * 3
            for (row in 0 until 5) screen.rect(x - half + 5 - row * 1.6, top + row, half * 2 - 10 + snap(row * 3.2), 1, 0x2c1c44)
            screen.rect(x - half - 4, top + 3, 2, 1, 0x2c1c44)
            screen.rect(x + half + 1, top + 3, 2, 1, 0x2c1c44)
            screen.rect(x - half + 4, top + 5, half * 2 - 8, 8, 0x40284c)
            for (k in -1..1) screen.rect(x - 1 + k * 5, top + 7, 2, 4, 0xffc070, GLOW)
        }
    }

    private class Blossom(val dark: Int, val light: Int, val material: Float)

    private fun crown(screen: PixelScreen, x: Double, y: Double, radius: Double, seed: Int, look: Blossom) {
        for (k in 0 until 7) {
            val cx = x + (k - 3) * radius * 0.75
            val cy = y - sin(k * PI / 6) * radius * 1.1 + hash(seed, k + 40) * 4
            screen.disc(cx, cy, radius, look.dark, look.material)
        }
        for (k in 0 until 7) {
            val cx = x + (k - 3) * radius * 0.75
            val cy = y - sin(k * PI / 6) * radius * 1.1 + hash(seed, k + 40) * 4
            for (q in 0 until 22) {
                val dx = (hash(seed * 9 + k, q) - 0.4) * radius * 1.5
                screen.px(cx + dx, cy - hash(seed * 9 + k, q + 30) * radius * 0.9, look.light, look.material)
            }
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        if (hash(seed, 31) > 0.25) tree(screen, x, y, seed) else stoneLantern(screen, x, y)
    }

    /** Returns the height, so that lanterns can hang from the crown. */
    private fun tree(screen: PixelScreen, x: Double, y: Double, seed: Int): Double {
        val tall = 40 + hash(seed, 10) * 16
        for (k in 0..tall.toInt()) {
            val bend = sin(k / tall * PI) * 5
            screen.rect(x + bend - 2, y - k, if (k < 6) 6 else 4, 1, if (k % 7 == 0) 0x3c2430 else 0x64404c, 0.9f)
        }
        screen.line(x + 3, y - tall * 0.6, x - 16, y - tall, 0x64404c, 0.9f, 2)
        screen.line(x + 3, y - tall * 0.7, x + 18, y - tall, 0x64404c, 0.9f, 2)
        crown(screen, x, y - tall, 9.0, seed, Blossom(0xd87898, 0xffc4d4, 0.85f))
        return tall
    }

    private fun stoneLantern(screen: PixelScreen, x: Double, y: Double) {
        screen.rect(x - 6, y - 3, 13, 4, 0x8c8898, 0.9f)
        screen.rect(x - 2, y - 15, 5, 12, 0x74707c, 0.9f)
        screen.rect(x - 6, y - 17, 13, 2, 0x8c8898, 0.9f)
        screen.rect(x - 4, y - 24, 9, 7, 0x74707c, 0.9f)
        screen.rect(x - 2, y - 23, 5, 5, 0x342c40, 0.9f)
        for (row in 0 until 4) screen.rect(x - 2 - row * 2, y - 28 + row, 5 + row * 4, 1, 0x9c98a8, 0.9f)
    }

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val tall = tree(screen, x, y, seed)
        for (k in 0 until 5) {
            val cx = x - 22 + k * 11 + sin(time * 1.3 + k + seed)
            val cy = y - tall + 13 + hash(seed, k + 70) * 12
            val color = if (k % 2 == 0) 0xffa048 else 0xff6880
            screen.line(cx, y - tall, cx, cy - 4, 0x3c2430, 0.9f)
            screen.disc(cx, cy, 3.0, color, GLOW)
            screen.rect(cx - 1, cy - 2, 2, 4, 0xfff0b0, GLOW)
            screen.rect(cx - 1, cy + 4, 2, 2, 0xffd070, GLOW)
        }
        screen.light(x, y - tall + 16, 54 + 3 * sin(time * 2 + seed), 0xff9068, 0.8)
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until (46 * strength).toInt()) {
            val near = i % 3 == 0
            val y = wrap(hash(i, 71) * 150 + view.time * (if (near) 15 else 8), 144.0) - 4
            val x = wrap(hash(i, 72) * screen.width - view.camera * (if (near) 1.1 else 0.5) - view.time * 9 + sin(view.time * 1.6 + i) * 7, screen.width + 12.0) - 6
            screen.px(x, y, if (near) 0xffd0dc else 0xc880a4, if (near) GLOW else UNLIT)
            if (near && sin(view.time * 4 + i) > 0) screen.px(x + 1, y, 0xffa0bc, GLOW)
        }
    }

    private const val MOUNTAIN = 60
}
