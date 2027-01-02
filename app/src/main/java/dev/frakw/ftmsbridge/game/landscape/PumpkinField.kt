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
import dev.frakw.ftmsbridge.game.ridge
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.sprite
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.taper
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal object PumpkinField : Landscape {
    override val nameRes = R.string.courier_pumpkin_field
    override val ambient = Ambient(0.52, 0.42, 0.6)
    override val ground = GroundPalette(grass = 0x8c8848, path = 0x6c5464, pebble = 0xe89048, soil = 0x281c30)
    override val house = HousePalette(wall = 0x746478, roof = 0x4c3460, trim = 0x2c2034, door = 0xe08038)
    override val foreground = 0x0c0614

    private val sky = intArrayOf(0x100c24, 0x281440, 0x502050, 0x8c3848, 0xe07838)
    private val hills = Ridge(0.1, 110, 20, 0.018, 5, 0x40183c)
    private val field = Ridge(0.3, 114, 10, 0.024, 2, 0x200e28)
    private val wingsUp = arrayOf("#.......#", "##.....##", "###.#.###", ".#######.", "...###...", "....#....")
    private val wingsDown = arrayOf("....#....", "..#####..", ".#######.", "####.####", "##.....##", "#.......#")

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 106)
        screen.stars(view.time, 46, 54, 0xffe8d0, 0x805078)
        screen.moon(0xffd890, 0xe8a868, 0x984048)
        screen.ridge(view.camera, hills)
        screen.eachCell(view.camera, 0.13, 270, 70) { i, x -> mansion(screen, x + hash(i, 1) * 100, i, view.time) }
        screen.ridge(view.camera, field)
        for (i in 0 until 9) {
            val x = wrap(hash(i, 2) * screen.width - view.camera * 0.1 - view.time * (9 + hash(i, 3) * 9), screen.width + 30.0) - 15
            val y = 44 + hash(i, 4) * 32 + sin(view.time * 1.3 + i * 2) * 6
            screen.sprite(if (sin(view.time * 11 + i * 3) > 0) wingsUp else wingsDown, x, y, 0x180a20)
        }
    }

    /** Slightly crooked on purpose. */
    private fun mansion(screen: PixelScreen, x: Double, seed: Int, time: Double) {
        val wall = 0x281032
        screen.rect(x - 22, 84.0, 44, 30, wall)
        screen.taper(x - 1, 72.0, 13, 12.0, 27.0, 0x1c0a26, 0x34163c)
        screen.rect(x - 30, 66.0, 13, 48, wall)
        screen.taper(x - 25, 46.0, 21, 0.0, 9.0, 0x1c0a26, 0x34163c)
        screen.rect(x + 14, 75.0, 11, 39, wall)
        screen.taper(x + 20, 58.0, 18, 0.0, 8.0, 0x1c0a26, 0x34163c)
        screen.rect(x - 25, 41.0, 1, 6, 0x1c0a26)
        for (k in 0 until 6) {
            val lit = sin(time * 0.7 + k * 2.4 + seed) > -0.5
            val left = doubleArrayOf(-26.0, -26.0, -13.0, -2.0, 9.0, 18.0)[k]
            val top = doubleArrayOf(72.0, 88.0, 90.0, 90.0, 90.0, 81.0)[k]
            screen.rect(left + x, top, 4, 6, if (lit) 0xffb048 else 0x48204c)
            screen.rect(left + x + 1, top - 1, 2, 1, if (lit) 0xffb048 else 0x48204c)
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.6 -> deadTree(screen, x, y, seed)
            kind > 0.25 -> for (k in intArrayOf(1, 0, 2)) pumpkin(screen, x - 15 + k * 15, y + 1, 8 + hash(seed, k) * 4, lit = false)
            else -> scarecrow(screen, x, y, time)
        }
    }

    private fun deadTree(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        val tall = 48 + hash(seed, 10) * 12
        for (k in 0..tall.toInt()) screen.rect(x + sin(k * 0.09 + seed) * 3 - 3, y - k, 7 - k / 11, 1, if (k % 6 == 0) 0x443040 else 0x6c5060, 0.9f)
        for (k in 0 until 7) {
            val side = if (k % 2 == 0) -1 else 1
            val foot = tall * (0.42 + k * 0.08)
            val start = x + sin(foot * 0.09 + seed) * 3
            val reach = 22 - k * 2.0
            screen.line(start, y - foot, start + side * reach * 0.6, y - foot - 3, 0x6c5060, 0.9f, 2)
            screen.line(start + side * reach * 0.6, y - foot - 3, start + side * reach, y - foot - 14, 0x6c5060, 0.9f)
            screen.line(start + side * reach * 0.6, y - foot - 3, start + side * (reach + 4), y - foot, 0x6c5060, 0.9f)
        }
    }

    private fun pumpkin(screen: PixelScreen, x: Double, y: Double, half: Double, lit: Boolean) {
        val rows = snap(half * 1.5)
        for (row in 0 until rows) {
            val share = (row + 0.5) / rows * 2 - 1
            val reach = half * sqrt(1 - share.pow(2) * 0.85)
            for (k in -snap(reach)..snap(reach)) {
                val rib = abs(sin(k / half * PI * 1.5))
                val color = if (rib < 0.3) {
                    0xa84c24
                } else if (k > half * 0.2) {
                    0xffa048
                } else {
                    0xe07830
                }
                screen.px(x + k, y - rows + row, color, if (lit) 1f else 0.9f)
            }
        }
        screen.rect(x - 1, y - rows - 3, 3, 4, 0x68803c, 0.9f)
        screen.rect(x + 1, y - rows - 4, 3, 2, 0x68803c, 0.9f)
    }

    private fun scarecrow(screen: PixelScreen, x: Double, y: Double, time: Double) {
        screen.rect(x - 1, y - 38, 2, 39, 0x7c5c44, 0.9f)
        screen.rect(x - 15, y - 29, 31, 2, 0x7c5c44, 0.9f)
        screen.taper(x, y - 30, 17, 5.0, 8.0, 0x7c4460, 0xa86078, 0.9f)
        for (side in intArrayOf(-1, 1)) {
            screen.rect(x + side * 9 - 4, y - 31, 8, 5, 0x7c4460, 0.9f)
            for (k in 0 until 3) screen.line(x + side * 14, y - 29, x + side * 18, y - 32 + k * 4 + sin(time * 3 + k), 0xe8c868, 0.9f)
        }
        screen.disc(x, y - 36, 5.0, 0xd8b078, 0.9f)
        screen.rect(x - 3, y - 37, 2, 2, 0x38243c, 0.9f)
        screen.rect(x + 1, y - 37, 2, 2, 0x38243c, 0.9f)
        screen.rect(x - 8, y - 42, 17, 2, 0x503848, 0.9f)
        screen.taper(x, y - 52, 11, 1.0, 5.0, 0x503848, 0x705060, 0.9f)
    }

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val flicker = if (sin(time * 9 + seed) > 0.3) 0xfff0a0 else 0xffd868
        pumpkin(screen, x - 17, y + 1, 10.0, lit = true)
        face(screen, x - 17, y - 8, 1, flicker)
        pumpkin(screen, x + 8, y + 1, 19.0, lit = true)
        face(screen, x + 8, y - 17, 2, flicker)
        screen.light(x + 4, y - 15, 60 + 4 * sin(time * 8 + seed), 0xff9038, 0.9)
    }

    private fun face(screen: PixelScreen, x: Double, y: Double, scale: Int, color: Int) {
        for (row in 0 until 3) {
            for (side in intArrayOf(-4, 3)) screen.rect(x + (side - row * 0.5) * scale, y + (row - 3) * scale, (1 + row) * scale, scale, color, GLOW)
        }
        for (k in -5..5) {
            val tooth = if (k == -2 || k == 2) 1 else 2
            screen.rect(x + k * scale, y + (2.5 - abs(k) * 0.4) * scale, scale, tooth * scale, color, GLOW)
        }
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until (26 * strength).toInt()) {
            val y = wrap(hash(i, 71) * 150 + view.time * (12 + hash(i, 73) * 8), 144.0) - 4
            val x = wrap(hash(i, 72) * screen.width - view.camera * 0.9 - view.time * 14 + sin(view.time * 2 + i) * 9, screen.width + 12.0) - 6
            screen.rect(x, y, if (sin(view.time * 5 + i) > 0) 3 else 1, 2, if (i % 3 == 0) 0xf0a040 else 0xb85030, 1f)
        }
    }
}
