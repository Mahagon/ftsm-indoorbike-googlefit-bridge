package dev.frakw.ftmsbridge.game.landscape

import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.game.Ambient
import dev.frakw.ftmsbridge.game.GLOW
import dev.frakw.ftmsbridge.game.GroundPalette
import dev.frakw.ftmsbridge.game.HousePalette
import dev.frakw.ftmsbridge.game.Landscape
import dev.frakw.ftmsbridge.game.PineLook
import dev.frakw.ftmsbridge.game.PixelScreen
import dev.frakw.ftmsbridge.game.Ridge
import dev.frakw.ftmsbridge.game.UNLIT
import dev.frakw.ftmsbridge.game.View
import dev.frakw.ftmsbridge.game.eachCell
import dev.frakw.ftmsbridge.game.hash
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.pine
import dev.frakw.ftmsbridge.game.ridge
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.stars
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal object MoonlitForest : Landscape {
    override val nameRes = R.string.courier_moonlit_forest
    override val ambient = Ambient(0.36, 0.46, 0.68)
    override val ground = GroundPalette(grass = 0x4c8c5c, path = 0x8c7458, pebble = 0xb09a74, soil = 0x3c3844)
    override val house = HousePalette(wall = 0xb09478, roof = 0x8c3c44, trim = 0x5c4034, door = 0x3c7068)
    override val foreground = 0x060c18

    private val sky = intArrayOf(0x0a1230, 0x101e44, 0x18305c, 0x245074, 0x3c7888)
    private val farRidge = Ridge(0.04, 98, 40, 0.017, 1, 0x1c3e60)
    private val nearRidge = Ridge(0.09, 104, 28, 0.026, 4, 0x18334f)
    private val farPine = PineLook(0x12283e, 0x1a3850, UNLIT)
    private val middlePine = PineLook(0x20485a, 0x34707a, 0.45f)
    private val nearPine = PineLook(0x2c6a58, 0x4c9a70, 0.8f)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 100)
        screen.stars(view.time, 70, 70, 0xe8f0ff, 0x6884b0)
        screen.moon(0xf4ecc8, 0xd8c8a0, 0x4c7ca0)
        screen.ridge(view.camera, farRidge)
        screen.ridge(view.camera, nearRidge)
        screen.eachCell(view.camera, 0.2, 11, 20) { i, x ->
            screen.pine(x + hash(i, 1) * 8, 108.0, 24 + hash(i, 2) * 18, 13, farPine, i)
        }
        fog(screen, view)
        screen.eachCell(view.camera, 0.5, 46, 30) { i, x ->
            screen.pine(x + hash(i, 3) * 26, 114.0, 52 + hash(i, 4) * 32, 30, middlePine, i + 99)
        }
    }

    private fun fog(screen: PixelScreen, view: View) {
        for (x in 0 until screen.width) {
            val u = x + view.camera * 0.25
            val density = sin(u * 0.03 + view.time * 0.2) + sin(u * 0.011 - view.time * 0.13)
            for (y in 84 until 112) screen.dither(x, y, 0x34607a, 0.34 + density * 0.16 - abs(y - 98) / 34.0)
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) = screen.pine(x, y, 60 + hash(seed, 10) * 34, 34, nearPine, seed + 7)

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val tall = snap(20 + hash(seed, 11) * 32)
        val radius = 11 + hash(seed, 12) * 8
        val teal = hash(seed, 13) > 0.5
        val cap = if (teal) 0x48d8c8 else 0xd070e0
        val spot = if (teal) 0xb8fff0 else 0xffc0ff
        screen.rect(x - 2, y - tall, 4, tall + 2, if (teal) 0x7cb8b0 else 0xb090c0, 0.9f)
        val dome = radius * 0.8
        for (row in 0 until ceil(dome).toInt()) {
            val half = snap(sqrt(1 - (1 - row / dome).pow(2)) * radius)
            for (k in -half..half) {
                screen.px(x + k, y - tall - dome + row + 2, if (hash(k + seed * 50, row / 2) > 0.88) spot else cap, GLOW)
            }
        }
        screen.light(x, y - tall + 4, 38 + 5 * sin(time * 2 + seed), cap, 0.75)
    }
}
