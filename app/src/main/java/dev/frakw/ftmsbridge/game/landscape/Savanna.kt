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
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.ridge
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.sprite
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.taper
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.abs
import kotlin.math.sin

internal object Savanna : Landscape {
    override val nameRes = R.string.courier_savanna
    override val ambient = Ambient(0.66, 0.5, 0.48)
    override val ground = GroundPalette(grass = 0xd0a858, path = 0xb07c50, pebble = 0xe8c890, soil = 0x54303c)
    override val house = HousePalette(wall = 0xd0a070, roof = 0xa88850, trim = 0x64403c, door = 0x3c8078)
    override val foreground = 0x180a10

    private const val MOUNTAIN = 52
    private val sky = intArrayOf(0x1c1030, 0x44183c, 0x84303c, 0xc8603c, 0xf0a850)
    private val plain = Ridge(0.1, 108, 9, 0.014, 3, 0x6c2c3c)
    private val rise = Ridge(0.24, 112, 9, 0.02, 7, 0x401c30)
    private val elephant = arrayOf(
        "....########....",
        "..############..",
        ".###############",
        "################",
        "##############.#",
        "#.###########..#",
        "..###.....###..#",
        "..###.....###.##",
        "..###.....###...",
        "..##.......##...",
    )
    private val giraffe = arrayOf(
        ".........#.",
        ".........###",
        ".........##",
        ".........#.",
        "........##.",
        "........##.",
        ".......##..",
        ".......##..",
        ".########..",
        "#########..",
        "#.#######..",
        "..#.#..##..",
        "..#.#..#.#.",
        "..#.#..#.#.",
        "..#.#..#.#.",
        "..#.#..#.#.",
    )

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 104)
        screen.stars(view.time, 40, 46, 0xffecd0, 0x986074)
        screen.moon(0xffe8b0, 0xe8b880, 0xb05840)
        screen.eachCell(view.camera, 0.03, 430, 170) { _, x -> mountain(screen, x + 130) }
        screen.ridge(view.camera, plain)
        screen.eachCell(view.camera, 0.13, 118, 50) { i, x -> acacia(screen, x + hash(i, 1) * 60, 106.0, 22 + hash(i, 2) * 8, 17.0, 0x54243c, 0x682c40, UNLIT) }
        // The herd walks against the ride, so it does not look glued to the hills.
        screen.eachCell(view.camera + view.time * 14, 0.2, 108, 40) { i, cell ->
            val x = cell + hash(i, 6) * 50
            val step = abs(sin(view.time * 2 + i))
            if (hash(i, 5) > 0.45) screen.sprite(elephant, x, 89 - step, 0x381830, scale = 2) else screen.sprite(giraffe, x, 76 - step, 0x401c34, scale = 2)
        }
        screen.ridge(view.camera, rise)
    }

    private fun mountain(screen: PixelScreen, x: Double) {
        for (row in 0 until MOUNTAIN) {
            val half = snap(26 + row * 1.1 + (row * row) * 0.014)
            for (k in -half..half) {
                val snow = row < 9 + 4 * sin(k * 0.45) + 2 * sin(k * 1.3)
                val lit = k > half * 0.15
                screen.px(x + k, 56.0 + row, if (snow) (if (lit) 0xffd8b0 else 0xd89890) else (if (lit) 0xa04844 else 0x84383f))
            }
        }
    }

    private fun acacia(screen: PixelScreen, x: Double, y: Double, tall: Double, reach: Double, dark: Int, light: Int, material: Float) {
        val crown = y - tall
        screen.line(x, y, x, y - tall * 0.5, dark, material, 2)
        for (side in intArrayOf(-1, 1)) {
            screen.line(x, y - tall * 0.45, x + side * reach * 0.6, crown, dark, material)
            screen.line(x + 1, y - tall * 0.6, x + side * reach * 0.25, crown, dark, material)
        }
        for (k in -3..3) screen.dome(x + k * reach / 3.4, crown - 5 + abs(k), reach * 0.34, 6, dark, light, material)
        screen.rect(x - reach, crown - 1, snap(reach * 2), 3, dark, material)
        for (k in 0 until snap(reach)) screen.px(x - reach + k * 2, crown - 2 - hash(k, 3) * 3, light, material)
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.45 -> acacia(screen, x, y + 1, 44 + hash(seed, 10) * 12, 27.0, 0x5c6c40, 0x90a058, 0.9f)
            kind > 0.22 -> termites(screen, x, y, seed)
            else -> reeds(screen, x, y, seed, time)
        }
    }

    private fun termites(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        for (k in intArrayOf(0, 2, 1)) {
            val tall = 14 + snap(hash(seed, k + 20) * 20)
            screen.taper(x - 9 + k * 9, y - tall, tall + 1, 1.5, 7.0, 0x945840, 0xc88458, 0.9f)
        }
        for (k in 0 until 7) screen.rect(x - 10 + hash(seed, k) * 20, y - hash(seed, k + 9) * 13, 2, 1, 0x583430, 0.9f)
    }

    private fun reeds(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        for (k in 0 until 26) {
            val foot = x - 20 + k * 1.6
            val tip = foot + (hash(seed, k) - 0.4) * 9 + sin(time * 1.5 + k * 0.3) * 1.5
            screen.line(foot, y + 1, tip, y - 9 - hash(seed, k + 40) * 16, if (k % 3 == 0) 0xf0d080 else 0xb88c48, 0.9f)
        }
    }

    /** A baobab full of glowing fruit. */
    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        screen.taper(x, y - 36, 37, 6.0, 10.0, 0x6c4450, 0x946058, 0.8f)
        for (k in 0 until 8) {
            val side = k - 3.5
            val tipX = x + side * 7.5
            val tipY = y - 58 + abs(side) * 2.4
            screen.line(x + side * 1.6, y - 36, tipX, tipY, 0x6c4450, 0.8f, 2)
            screen.disc(tipX, tipY, 4.0, 0x788848, 0.9f)
            screen.disc(tipX + 1, tipY - 2, 2.0, 0xa8b060, 0.9f)
        }
        for (k in 0 until 7) {
            val cx = x + (k - 3) * 8
            val cy = y - 42 + hash(seed, k) * 8 + sin(time * 1.5 + k)
            screen.line(cx, y - 52, cx, cy, 0x64483c, 0.9f)
            screen.disc(cx, cy + 2, 2.0, 0xffb840, GLOW)
            screen.px(cx, cy + 1, 0xfff4b8, GLOW)
        }
        screen.light(x, y - 42, 58 + 3 * sin(time * 2 + seed), 0xffa840, 0.85)
    }

    override fun weather(screen: PixelScreen, view: View, strength: Double) {
        for (i in 0 until (22 * strength).toInt()) {
            val x = wrap(hash(i, 72) * screen.width - view.camera * 0.8 - view.time * 16, screen.width + 12.0) - 6
            screen.rect(x, 58 + hash(i, 71) * 56 + sin(view.time * 2 + i) * 4, 2, 1, 0xf0c880, GLOW)
        }
    }
}
