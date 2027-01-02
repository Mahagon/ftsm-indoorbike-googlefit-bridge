package dev.frakw.ftmsbridge.game

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Drawing shared by the landscapes. Layers scroll by a whole number of pixels so nothing jitters. */
internal fun PixelScreen.sky(stops: IntArray, bottom: Int) {
    val bands = stops.size - 1
    for (y in 0 until height) {
        val position = (y.toDouble() / bottom).coerceIn(0.0, 0.9999) * bands
        val band = position.toInt()
        val blend = ((position - band - 0.5) * 1.8 + 0.5).coerceIn(0.0, 1.0)
        for (x in 0 until width) px(x, y, if (blend > bayer(x, y)) stops[band + 1] else stops[band])
    }
}

internal fun PixelScreen.stars(time: Double, count: Int, bottom: Int, bright: Int, dim: Int) {
    for (i in 0 until count) {
        val x = snap(hash(i, 1) * width)
        val y = snap(hash(i, 2).pow(1.4) * bottom)
        val twinkle = sin(time * (1 + hash(i, 3) * 2) + i)
        px(x, y, if (twinkle > 0.2) bright else dim)
        if (i % 13 == 0 && twinkle > 0.75) {
            px(x + 1, y, dim)
            px(x - 1, y, dim)
            px(x, y + 1, dim)
            px(x, y - 1, dim)
        }
    }
}

/** Column of the moon, which every landscape shares so it stays put during a transition. */
internal val PixelScreen.moonX: Int get() = snap(width * 0.74)

internal fun PixelScreen.moon(color: Int, shade: Int, halo: Int) {
    val cx = moonX
    val cy = 42
    val radius = 15
    for (y in -36..36) {
        for (x in -36..36) {
            val distance = hypot(x.toDouble(), y.toDouble())
            if (distance > radius) dither(cx + x, cy + y, halo, 0.55 * (1 - (distance - radius) / 21))
        }
    }
    disc(cx.toDouble(), cy.toDouble(), radius.toDouble(), color)
    disc(cx - 5.2, cy - 4.5, 3.6, shade)
    disc(cx + 4.5, cy + 2.2, 4.5, shade)
    disc(cx - 3.0, cy + 7.5, 2.5, shade)
    disc(cx + 6.3, cy - 6.8, 2.0, shade)
}

internal class Ridge(
    val parallax: Double,
    val base: Int,
    val height: Int,
    val frequency: Double,
    val seed: Int,
    val color: Int,
    val snow: Int? = null,
)

internal fun PixelScreen.ridge(camera: Double, ridge: Ridge) {
    val offset = floor(camera * ridge.parallax).toInt()
    for (x in 0 until width) {
        val u = (x + offset) * ridge.frequency
        val peak = abs(sin(u + ridge.seed)) * 0.6 + abs(sin(u * 2.3 + ridge.seed * 2)) * 0.28 + abs(sin(u * 5.1 + ridge.seed)) * 0.12
        val top = snap(ridge.base - peak * ridge.height)
        rect(x, top, 1, height - top, ridge.color)
        if (ridge.snow != null && peak > 0.35) {
            val depth = 3 + peak * peak * ridge.height * 0.42 + 2 * sin((x + offset) * 0.9)
            var y = top
            while (y < top + depth) {
                dither(x, y, ridge.snow, 1.15 - (y - top) / depth)
                y++
            }
        }
    }
}

/** Visits every cell of a scrolling layer that can be seen, including [margin] pixels on both sides. */
internal inline fun PixelScreen.eachCell(camera: Double, parallax: Double, gap: Int, margin: Int, draw: (index: Int, x: Double) -> Unit) {
    val offset = floor(camera * parallax).toInt()
    var index = Math.floorDiv(offset - margin, gap)
    while (index * gap - offset < width + margin) {
        draw(index, (index * gap - offset).toDouble())
        index++
    }
}

internal class PineLook(val dark: Int, val light: Int, val material: Float, val snow: Int? = null)

internal fun PixelScreen.pine(x: Double, base: Double, tall: Double, wide: Int, look: PineLook, seed: Int) {
    val left = snap(x)
    val ground = snap(base)
    val rows = tall.toInt()
    val tier = max(4, snap(tall / 5))
    for (row in 0 until rows) {
        val flare = (row % tier).toDouble() / tier
        val half = snap(row / tall * wide * 0.32 + flare * wide * 0.2 + if (hash(seed, row) > 0.7) 1 else 0)
        for (i in -half..half) {
            val pattern = bayer(left + i, row)
            val color = when {
                look.snow != null && flare < 0.34 && row > 1 && pattern < 0.85 -> look.snow
                i > half * 0.25 && pattern < 0.6 -> look.light
                else -> look.dark
            }
            px(left + i, ground - rows + row, color, look.material)
        }
    }
    rect(left - 1, ground, 2, 4, look.dark, look.material)
}

internal fun PixelScreen.water(camera: Double, time: Double, top: Int, deep: Int, crest: Int, glint: Int) {
    val moon = moonX
    for (y in top until height) {
        val depth = y - top
        val half = 5 + depth * 0.5
        for (x in 0 until width) {
            val wave = sin((x + camera * 0.3) * (0.32 - depth * 0.006) + y * 2.1 + time * 1.3)
            px(x, y, if (depth == 0 || wave > 0.93) crest else deep)
            val away = abs(x - moon)
            if (away < half && sin(y * 2.4 + time * 2 + sin(x * 0.5 + time)) > 0.1 + away / half * 0.7) px(x, y, glint)
        }
    }
}

/** Half an ellipse standing on its flat side, lit from the right like everything below the moon. */
internal fun PixelScreen.dome(x: Double, top: Double, half: Double, rows: Int, color: Int, light: Int, material: Float = UNLIT) {
    for (row in 0 until rows) {
        val reach = half * sqrt(1 - (1 - (row + 1.0) / rows).pow(2))
        rect(x - reach, top + row, snap(reach * 2) + 1, 1, color, material)
        rect(x + reach * 0.3, top + row, snap(reach * 0.5), 1, light, material)
    }
}

/** A shape that widens evenly from [from] to [to] pixels on each side, such as a tower, a tent or a pyramid. */
internal fun PixelScreen.taper(x: Double, top: Double, rows: Int, from: Double, to: Double, color: Int, light: Int, material: Float = UNLIT) {
    for (row in 0 until rows) {
        val half = from + (to - from) * row / rows
        rect(x - half, top + row, snap(half * 2) + 1, 1, color, material)
        rect(x + half * 0.25, top + row, snap(half * 0.75) + 1, 1, light, material)
    }
}

/** Draws every # of [rows]. */
internal fun PixelScreen.sprite(rows: Array<String>, x: Double, y: Double, color: Int, material: Float = UNLIT, scale: Int = 1) {
    rows.forEachIndexed { row, line ->
        line.forEachIndexed { column, cell -> if (cell == '#') rect(x + column * scale, y + row * scale, scale, scale, color, material) }
    }
}
