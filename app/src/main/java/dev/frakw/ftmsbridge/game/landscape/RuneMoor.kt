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
import dev.frakw.ftmsbridge.game.mix
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.ridge
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal object RuneMoor : Landscape {
    override val nameRes = R.string.courier_rune_moor
    override val ambient = Ambient(0.42, 0.52, 0.62)
    override val ground = GroundPalette(grass = 0x74986c, path = 0x6c6860, pebble = 0x9c9c94, soil = 0x2c3438)
    override val house = HousePalette(wall = 0x8c9088, roof = 0x5c6448, trim = 0x3c4040, door = 0x884848)
    override val foreground = 0x060e10

    private val sky = intArrayOf(0x101c28, 0x1c2c3c, 0x2c4450, 0x446468, 0x789484)
    private val farHills = Ridge(0.05, 104, 26, 0.011, 2, 0x34505c)
    private val nearHills = Ridge(0.18, 110, 20, 0.016, 6, 0x24403f)
    private val runes = arrayOf(
        arrayOf("#..", "##.", "#.#", "##.", "#..", "#.."),
        arrayOf("#.#", "#.#", "###", "#.#", "#.#", "#.#"),
        arrayOf(".#.", "###", "#.#", ".#.", ".#.", ".#."),
        arrayOf("#.#", ".#.", "#.#", "#.#", ".#.", "#.#"),
    )

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 104)
        screen.moon(0xdce8d8, 0xb4c8bc, 0x54787c)
        clouds(screen, view)
        screen.ridge(view.camera, farHills)
        screen.eachCell(view.camera, 0.12, 280, 70) { i, x -> ruin(screen, x + hash(i, 1) * 110) }
        screen.ridge(view.camera, nearHills)
        for (x in 0 until screen.width) {
            val u = x + view.camera * 0.3
            for (y in 90 until 114) screen.dither(x, y, 0x5c7c7c, 0.3 + 0.16 * sin(u * 0.03 + view.time * 0.2) - abs(y - 103) / 30.0)
        }
    }

    private fun clouds(screen: PixelScreen, view: View) {
        for (row in 0 until 3) {
            screen.eachCell(view.camera + view.time * 30, 0.05 + row * 0.03, 74, 60) { i, cell ->
                val x = cell + hash(i, row + 5) * 40
                val y = 30.0 + row * 11
                for (k in -2..2) screen.disc(x + k * 10, y - hash(i, k + 9) * 4, 7.0 - abs(k), if (row == 1) 0x344c58 else 0x2a404c)
                screen.rect(x - 25, y + 2, 52, 3, if (row == 1) 0x3e5862 else 0x344c58)
            }
        }
    }

    private fun ruin(screen: PixelScreen, x: Double) {
        val stone = 0x1c3438
        for (k in 0 until 14) {
            val top = 60 + snap(hash(k, 3) * 7)
            screen.rect(x - 27 + k, top.toDouble(), 1, 112 - top, stone)
        }
        for (k in 0 until 52) screen.rect(x - 14 + k, 82 + (hash(k / 5, 4) * 9), 1, 30, stone)
        for (k in 0 until 3) {
            screen.rect(x - 7 + k * 15, 94.0, 7, 14, 0x466a6a)
            screen.rect(x - 6 + k * 15, 92.0, 5, 2, 0x466a6a)
        }
        screen.rect(x - 22, 72.0, 3, 6, 0x9cc4a8)
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.6 -> stone(screen, x, y, 34 + hash(seed, 10) * 18, seed)
            kind > 0.35 -> dolmen(screen, x, y, seed)
            else -> heather(screen, x, y, seed)
        }
    }

    private fun stone(screen: PixelScreen, x: Double, y: Double, tall: Double, seed: Int) {
        val rows = tall.toInt()
        for (row in 0 until rows) {
            val half = snap(min(9.0, 4 + row * 0.5) + hash(seed, row / 5) * 2)
            val lean = (rows - row) * (hash(seed, 12) - 0.5) * 0.16
            for (k in -half..half) {
                val color = when {
                    row > rows - 9 && hash(seed + k, row) > 0.45 -> 0x5c8058
                    k > half - 3 || row < 2 -> 0xa4aca4
                    hash(k + seed, row / 2) > 0.88 -> 0x586464
                    else -> 0x78847f
                }
                screen.px(x + k + lean, y - rows + row + 1, color, 0.9f)
            }
        }
    }

    private fun dolmen(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        stone(screen, x - 15, y, 28.0, seed)
        stone(screen, x + 15, y, 28.0, seed + 1)
        for (row in 0 until 9) screen.rect(x - 27 + hash(seed, row) * 3, y - 36 + row, 53, 1, if (row < 2) 0xa4aca4 else 0x78847f, 0.9f)
        for (k in 0 until 20) screen.rect(x - 22 + k * 2.3, y - 28, 1, snap(hash(seed, k + 80) * 5), 0x5c8058, 0.9f)
    }

    private fun heather(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        for (k in 0 until 34) {
            val foot = x + k * 1.4 - 24
            val tall = 7 + sin(k / 33.0 * PI) * 9 + hash(seed, k) * 6
            screen.line(foot, y + 1, foot + (hash(k, seed) - 0.5) * 5, y - tall, 0x4c6c54, 0.9f)
            screen.rect(foot + (hash(k, seed) - 0.5) * 5, y - tall - 2, 2, 5, if (k % 3 == 0) 0xc890d0 else 0x8c5c9c, 0.9f)
        }
    }

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val tall = 54 + hash(seed, 10) * 12
        stone(screen, x, y, tall, seed)
        val color = if (hash(seed, 13) > 0.5) 0x70ffc0 else 0x80c8ff
        for (k in 0 until 3) rune(screen, x - 3, y - tall + 10 + k * 15, seed + k, mix(color, 0xffffff, 0.2 + 0.2 * sin(time * 2 + k)))
        for (k in 0 until 3) {
            val angle = time * 0.7 + k * PI * 2 / 3
            screen.disc(x + cos(angle) * 21, y - tall * 0.6 + sin(angle * 2) * 7, 1.5, color, GLOW)
        }
        screen.light(x, y - tall * 0.6, 52 + 5 * sin(time * 1.6 + seed), color, 0.75)
    }

    private fun rune(screen: PixelScreen, x: Double, y: Double, seed: Int, color: Int) = runes[Math.floorMod(seed, runes.size)].forEachIndexed { row, line ->
        line.forEachIndexed { column, cell -> if (cell == '#') screen.rect(x + column * 2, y + row * 2, 2, 2, color, GLOW) }
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until (80 * strength).toInt()) {
            val near = i % 4 == 0
            val y = wrap(hash(i, 71) * 150 + view.time * (if (near) 190 else 130), 150.0) - 8
            val x = wrap(hash(i, 72) * screen.width - view.camera * (if (near) 1.1 else 0.5) - y * 0.25, screen.width + 12.0) - 6
            screen.line(x, y, x - 1, y + (if (near) 6 else 4), if (near) 0x9cc0c8 else 0x54747c, if (near) GLOW else UNLIT)
        }
    }
}
