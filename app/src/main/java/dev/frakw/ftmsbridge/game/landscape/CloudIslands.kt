package dev.frakw.ftmsbridge.game.landscape

import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.game.Ambient
import dev.frakw.ftmsbridge.game.GLOW
import dev.frakw.ftmsbridge.game.GroundPalette
import dev.frakw.ftmsbridge.game.HousePalette
import dev.frakw.ftmsbridge.game.Landscape
import dev.frakw.ftmsbridge.game.PixelScreen
import dev.frakw.ftmsbridge.game.View
import dev.frakw.ftmsbridge.game.bayer
import dev.frakw.ftmsbridge.game.eachCell
import dev.frakw.ftmsbridge.game.hash
import dev.frakw.ftmsbridge.game.mix
import dev.frakw.ftmsbridge.game.moon
import dev.frakw.ftmsbridge.game.sky
import dev.frakw.ftmsbridge.game.snap
import dev.frakw.ftmsbridge.game.stars
import dev.frakw.ftmsbridge.game.wrap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal object CloudIslands : Landscape {
    override val nameRes = R.string.courier_cloud_islands
    override val ambient = Ambient(0.5, 0.54, 0.76)
    override val ground = GroundPalette(grass = 0x80c08c, path = 0xc8b89c, pebble = 0xf4e8d0, soil = 0x8c8cb8)
    override val house = HousePalette(wall = 0xf0e8dc, roof = 0x4c78b0, trim = 0x6c6088, door = 0xe0a048)
    override val foreground = 0x101634

    private val sky = intArrayOf(0x0e1440, 0x1c2c68, 0x34508c, 0x6484b0, 0xb0b8d4)

    override fun backdrop(screen: PixelScreen, view: View) {
        screen.sky(sky, 108)
        screen.stars(view.time, 90, 78, 0xffffff, 0x88a0d0)
        shootingStar(screen, view.time)
        screen.moon(0xfff8e4, 0xdcd8d0, 0x5c7cb4)
        clouds(screen, view, 0.05, 98, 0x7890c0)
        screen.eachCell(view.camera, 0.12, 150, 70) { i, x ->
            island(screen, x + hash(i, 1) * 60, 60 + hash(i, 2) * 20 + sin(view.time * 0.6 + i) * 2, 17 + hash(i, 3) * 14, i, view.time)
        }
        clouds(screen, view, 0.2, 106, 0x98acd4)
        clouds(screen, view, 0.4, 116, 0xc0cce8)
    }

    private fun shootingStar(screen: PixelScreen, time: Double) {
        val age = wrap(time, 7.0)
        if (age > 0.8) return
        val round = floor(time / 7).toInt()
        val x = hash(round, 5) * screen.width * 0.6 + 40 + age * 90
        val y = 30 + hash(round, 6) * 14 + age * 26
        for (k in 0 until 16) screen.px(x - k, y - k * 0.29, if (k < 5) 0xffffff else 0x90a8d8)
    }

    private fun clouds(screen: PixelScreen, view: View, parallax: Double, top: Int, color: Int) {
        val light = mix(color, 0xffffff, 0.35)
        screen.rect(0, top + 5, screen.width, screen.height - top, color)
        screen.eachCell(view.camera + view.time * 4, parallax, 19, 24) { i, x ->
            val radius = 7 + hash(i, top) * 7
            screen.disc(x, top + 5.0, radius, light)
            screen.disc(x + 1, top + 7.0, radius, color)
        }
    }

    private fun island(screen: PixelScreen, x: Double, y: Double, half: Double, seed: Int, time: Double) {
        val depth = snap(half * 1.1)
        for (row in 0 until depth) {
            val reach = snap(half * (1 - (row.toDouble() / depth).pow(1.4)) + hash(seed, row / 2) * 3)
            screen.rect(x - reach, y + row, reach * 2, 1, if (row % 5 < 2) 0x545088 else 0x48447c)
            screen.rect(x + reach - 3, y + row, 3, 1, 0x7068a0)
        }
        screen.rect(x - half - 1, y - 2, snap(half * 2) + 2, 3, 0x4c8490)
        screen.rect(x - half, y - 2, snap(half * 2), 1, 0x80b8a8)
        for (k in 0 until 3) {
            val foot = x + (k - 1) * half * 0.55
            screen.rect(foot, y - 8, 1, 6, 0x40386c)
            screen.disc(foot, y - 11, 3 + hash(seed, k) * 2, 0x3c6c84)
        }
        for (row in 0 until 40) {
            val spray = sin(row * 0.9 - time * 6) > 0
            screen.dither(snap(x - half * 0.7), snap(y + row), if (spray) 0xe0f0ff else 0x90b8e0, 1.2 - row / 40.0)
            screen.dither(snap(x - half * 0.7) + 1, snap(y + row), 0xb0d0f0, 1.2 - row / 40.0)
        }
    }

    override fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        val kind = hash(seed, 31)
        when {
            kind > 0.45 -> roundTree(screen, x, y, seed)
            kind > 0.2 -> pinwheel(screen, x, y, time * 2 + seed)
            else -> puff(screen, x, y, seed)
        }
    }

    private fun roundTree(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        val tall = 30 + hash(seed, 10) * 14
        screen.rect(x - 2, y - tall, 4, snap(tall) + 1, 0x8c6c64, 0.9f)
        screen.rect(x + 1, y - tall, 1, snap(tall) + 1, 0xb49080, 0.9f)
        for (tier in 0 until 3) {
            val radius = 14.0 - tier * 3
            val cy = y - tall - tier * 12
            for (dy in -snap(radius)..snap(radius)) {
                val half = snap(sqrt(radius * radius - dy * dy))
                for (k in -half..half) {
                    val shine = k - dy > radius * 0.5 + bayer(k and 3, dy and 3) * 4
                    screen.px(x + k, cy + dy * 0.7, if (shine) 0x9ce0a8 else 0x509c88, 0.85f)
                }
            }
        }
    }

    private fun pinwheel(screen: PixelScreen, x: Double, y: Double, angle: Double) {
        screen.rect(x - 1, y - 40, 2, 41, 0xd8ccc0, 0.9f)
        for (dy in -14..14) {
            for (dx in -14..14) {
                val turn = wrap(atan2(dy.toDouble(), dx.toDouble()) - angle, PI * 2) / (PI / 2)
                val share = turn - floor(turn)
                if (share < 0.72 && hypot(dx.toDouble(), dy.toDouble()) < 14 * (1 - share * 0.55)) {
                    screen.px(x + dx, y - 40 + dy, if (turn.toInt() % 2 == 0) 0xf08078 else 0xf8e8c8, 0.9f)
                }
            }
        }
        screen.disc(x, y - 40, 2.0, 0xe0a048, 0.9f)
    }

    private fun puff(screen: PixelScreen, x: Double, y: Double, seed: Int) {
        for (pass in 0..1) {
            for (k in -2..2) {
                val radius = 10.0 - abs(k) * 2 + hash(seed, k + 5) * 2
                screen.disc(x + k * 9, y - 7 + pass * 2.0 - (2 - abs(k)) * 3, radius, if (pass == 0) 0xf4f8ff else 0xc0cce8, 0.9f)
            }
        }
    }

    override fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double) {
        for (k in -1..1) {
            val tall = 38 + hash(seed, k + 20) * 26 - abs(k) * 8
            val cx = x + k * 15 + sin(time * 0.9 + k + seed) * 2
            val cy = y - tall + sin(time * 1.2 + k * 2 + seed) * 2
            screen.line(x + k * 6, y, cx, cy, 0xb0a8c8, 0.9f)
            star(screen, cx, cy, if (k == 0) 10.0 else 7.0, if (k == 0) 0xffe070 else 0x90d8ff)
        }
        screen.light(x, y - 44, 58 + 3 * sin(time * 2 + seed), 0xffe090, 0.75)
    }

    private fun star(screen: PixelScreen, x: Double, y: Double, radius: Double, color: Int) {
        val reach = ceil(radius).toInt()
        for (dy in -reach..reach) {
            for (dx in -reach..reach) {
                val distance = hypot(dx.toDouble(), dy.toDouble())
                val angle = wrap(atan2(dx.toDouble(), -dy.toDouble()), PI * 2 / 5)
                val point = abs(angle - PI / 5) / (PI / 5)
                val edge = radius * (0.48 + 0.52 * point.pow(1.6))
                if (distance <= edge) screen.px(x + dx, y + dy, if (distance < edge * 0.5) 0xffffff else color, GLOW)
            }
        }
    }
}
