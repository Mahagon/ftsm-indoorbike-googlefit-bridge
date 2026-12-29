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
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

internal object LanternCity : Landscape {
    override val nameRes = R.string.courier_lantern_city
    override val ambient = Ambient(0.42, 0.44, 0.7)
    override val ground = GroundPalette(grass = 0x8c88a0, path = 0x5c5874, pebble = 0x8c88a4, soil = 0x2c2840)
    override val house = HousePalette(wall = 0xa85c50, roof = 0x40405c, trim = 0x3c2c3c, door = 0x3c8078)
    override val foreground = 0x0a0818

    private const val GARLAND = 144

    private class Skyline(val parallax: Double, val gap: Int, val base: Int, val height: Int, val wall: Int, val window: Int, val seed: Int)

    private val sky = intArrayOf(0x0c0c28, 0x181844, 0x2c2860, 0x503c7c, 0x885c8c)
    private val far = Skyline(0.06, 24, 112, 44, 0x342c64, 0x74609c, 3)
    private val middle = Skyline(0.16, 36, 112, 42, 0x241f4c, 0xd89858, 9)
    private val near = Skyline(0.34, 56, 114, 26, 0x16142f, 0xffd078, 17)
    private val signs = arrayOf(
        // Cat
        arrayOf("#.....#...", "##...##...", "#######..#", "#.#.#.#..#", "#######..#", ".#####..#.", ".######.#.", ".#######..", ".##.##...."),
        // Noodle bowl
        arrayOf("..#..#..#.", ".#..#..#..", "..#..#..#.", "..........", "##########", "#........#", ".#......#.", "..######..", "...####..."),
        // Note
        arrayOf("...#######", "...#######", "...#.....#", "...#.....#", "...#.....#", ".###...###", "####..####", "###...###.", ".........."),
    )
    private val neon = intArrayOf(0xff68b0, 0x58e8e0, 0xffc050)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 104)
        screen.stars(view.time, 40, 50, 0xf0f0ff, 0x7870a8)
        screen.moon(0xf8ecd0, 0xd8c8b8, 0x685c98)
        skyline(screen, view, far)
        skyline(screen, view, middle)
        tram(screen, view)
        skyline(screen, view, near)
        garland(screen, view)
    }

    private fun garland(screen: PixelScreen, view: View) {
        val offset = floor(view.camera * 0.5).toInt()
        for (x in -6 until screen.width + 6) {
            val u = x + offset
            val along = Math.floorMod(u, GARLAND) / GARLAND.toDouble()
            val y = 70 + 14 * sin(along * PI)
            screen.px(x.toDouble(), y, 0x100e26)
            if (Math.floorMod(u, 16) != 8) continue
            val color = if (Math.floorMod(Math.floorDiv(u, 16), 3) == 0) 0xffb048 else 0xe85048
            val sway = sin(view.time * 1.4 + Math.floorDiv(u, 16)) * 0.8
            screen.disc(x + sway, y + 4, 2.5, color, GLOW)
            screen.rect(x + sway - 1, y + 3, 2, 3, 0xffe8a0, GLOW)
            screen.rect(x + sway, y + 7, 1, 2, color, GLOW)
        }
    }

    private fun skyline(screen: PixelScreen, view: View, layer: Skyline) = screen.eachCell(view.camera, layer.parallax, layer.gap, layer.gap) { i, x ->
        val wide = snap(layer.gap * (0.72 + hash(i, layer.seed) * 0.3))
        val tall = snap(layer.height * (0.5 + hash(i, layer.seed + 1) * 0.9))
        val top = layer.base - tall
        screen.rect(x, top.toDouble(), wide, screen.height - top, layer.wall)
        when ((hash(i, layer.seed + 2) * 4).toInt()) {
            0 -> screen.rect(x + wide / 2, top - 11.0, 1, 11, layer.wall)

            1 -> {
                // Water tank
                screen.rect(x + 4, top - 9.0, 8, 6, layer.wall)
                screen.rect(x + 5, top - 10.0, 6, 1, layer.wall)
                screen.rect(x + 5, top - 3.0, 1, 3, layer.wall)
                screen.rect(x + 10, top - 3.0, 1, 3, layer.wall)
            }

            2 -> for (row in 0 until 6) screen.rect(x + wide / 2 - row * 2, top - 6.0 + row, row * 4 + 1, 1, layer.wall)
        }
        for (row in 0 until (tall - 4) / 6) {
            for (column in 0 until (wide - 4) / 5) {
                if (hash(i * 31 + column, row + layer.seed) > 0.62) screen.rect(x + 3 + column * 5, top + 4.0 + row * 6, 2, 3, layer.window)
            }
        }
    }

    private fun tram(screen: PixelScreen, view: View) {
        screen.rect(0, 92, screen.width, 2, 0x100e26)
        val offset = floor(view.camera * 0.25).toInt()
        for (x in 0 until screen.width) if (Math.floorMod(x + offset, 40) < 3) screen.rect(x, 94, 1, 30, 0x100e26)
        val left = wrap(view.time * 22 - view.camera * 0.25, screen.width + 260.0) - 130
        for (car in 0 until 2) {
            val x = left + car * 42
            screen.rect(x, 80.0, 40, 11, 0x74384c)
            screen.rect(x + 1, 79.0, 38, 1, 0xa85860)
            for (k in 0 until 5) screen.rect(x + 3 + k * 7, 82.0, 5, 4, 0xffe098, GLOW)
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.55 -> streetLamp(screen, x, y)
            kind > 0.25 -> stall(screen, x, y, seed)
            else -> planter(screen, x, y, seed)
        }
    }

    private fun streetLamp(screen: PixelScreen, x: Double, y: Double) {
        screen.rect(x - 3, y - 3, 7, 4, 0x3c3c54, 0.9f)
        screen.rect(x - 1, y - 46, 3, 44, 0x4c4c68, 0.9f)
        screen.rect(x, y - 48, 12, 2, 0x4c4c68, 0.9f)
        screen.rect(x + 8, y - 46, 7, 2, 0x4c4c68, 0.9f)
        screen.rect(x + 9, y - 44, 5, 6, 0xffe0a0, GLOW)
        screen.light(x + 11, y - 40, 34.0, 0xffc070, 0.55)
    }

    private fun stall(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        val cloth = if (hash(seed, 12) > 0.5) 0xc85050 else 0x4c80b0
        for (side in intArrayOf(-17, 15)) screen.rect(x + side, y - 28, 2, 29, 0x6c4c3c, 0.9f)
        screen.rect(x - 15, y - 13, 30, 14, 0x8c6048, 0.9f)
        screen.rect(x - 17, y - 14, 34, 2, 0xb8805c, 0.9f)
        for (k in 0 until 8) {
            val color = if (k % 2 == 0) cloth else 0xf0e4d0
            screen.rect(x - 20 + k * 5, y - 33, 5, 7, color, 0.9f)
            screen.rect(x - 19 + k * 5, y - 26, 3, 1, color, 0.9f)
        }
        for (k in 0 until 6) screen.disc(x - 12 + k * 5, y - 16, 2.0, if (k % 2 == 0) 0xe89048 else 0x98b850, 0.9f)
    }

    private fun planter(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        screen.rect(x - 1, y - 24, 3, 18, 0x6c4c3c, 0.9f)
        screen.disc(x, y - 32, 11.0, 0x34685c, 0.85f)
        for (q in 0 until 34) screen.px(x + (hash(seed, q) - 0.35) * 16, y - 30 - hash(seed, q + 40) * 11, 0x60a078, 0.85f)
        screen.rect(x - 8, y - 7, 17, 8, 0x7c7890, 0.9f)
        screen.rect(x - 9, y - 8, 19, 2, 0x9c98b0, 0.9f)
    }

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = (hash(seed, 33) * signs.size).toInt()
        val color = neon[kind]
        screen.rect(x - 1, y - 32, 3, 33, 0x4c4c68, 0.9f)
        screen.rect(x - 17, y - 64, 35, 33, 0x1c1834, 0.9f)
        for (k in -1..1 step 2) {
            screen.rect(x - 16, y - 48 + k * 15, 33, 1, color, GLOW)
            screen.rect(x + k * 16, y - 63, 1, 31, color, GLOW)
        }
        signs[kind].forEachIndexed { row, line ->
            line.forEachIndexed { column, cell ->
                if (cell == '#') screen.rect(x - 10 + column * 2, y - 57 + row * 2, 2, 2, if (row % 4 == 0) mix(color, 0xffffff, 0.5) else color, GLOW)
            }
        }
        screen.light(x, y - 44, 54 + 2 * sin(time * 9 + seed), color, 0.8)
    }
}
