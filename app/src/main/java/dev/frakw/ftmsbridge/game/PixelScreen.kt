package dev.frakw.ftmsbridge.game

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max

/** Pixels that never receive light, such as the sky. */
internal const val UNLIT = 0f

/** Pixels that glow and keep their colour whatever the light. Values in between scale the light received. */
internal const val GLOW = 2f

internal class Light(val x: Double, val y: Double, val radius: Double, val color: Int, val strength: Double)

/** A small RGB framebuffer with a light response per pixel. Colours are 0xRRGGBB. */
internal class PixelScreen(val width: Int, val height: Int) {
    val colors = IntArray(width * height)
    val materials = FloatArray(width * height)
    val lights = mutableListOf<Light>()

    fun clear() {
        lights.clear()
        materials.fill(UNLIT)
    }

    fun px(x: Int, y: Int, color: Int, material: Float = UNLIT) {
        if (x < 0 || y < 0 || x >= width || y >= height) return
        val index = y * width + x
        colors[index] = color
        materials[index] = material
    }

    fun px(x: Double, y: Double, color: Int, material: Float = UNLIT) = px(snap(x), snap(y), color, material)

    fun rect(x: Int, y: Int, w: Int, h: Int, color: Int, material: Float = UNLIT) {
        for (row in max(0, y) until minOf(height, y + h)) {
            for (column in max(0, x) until minOf(width, x + w)) {
                colors[row * width + column] = color
                materials[row * width + column] = material
            }
        }
    }

    fun rect(x: Double, y: Double, w: Int, h: Int, color: Int, material: Float = UNLIT) = rect(snap(x), snap(y), w, h, color, material)

    fun disc(cx: Double, cy: Double, radius: Double, color: Int, material: Float = UNLIT) {
        val reach = ceil(radius).toInt()
        for (y in -reach..reach) {
            for (x in -reach..reach) {
                if (x * x + y * y <= radius * radius + 0.5) px(cx + x, cy + y, color, material)
            }
        }
    }

    fun ring(cx: Double, cy: Double, radius: Int, color: Int, material: Float = UNLIT) {
        for (y in -radius - 1..radius + 1) {
            for (x in -radius - 1..radius + 1) {
                if (abs(hypot(x.toDouble(), y.toDouble()) - radius) < 0.5) px(cx + x, cy + y, color, material)
            }
        }
    }

    fun line(
        x0: Double,
        y0: Double,
        x1: Double,
        y1: Double,
        color: Int,
        material: Float = UNLIT,
        thickness: Int = 1,
    ) {
        val startX = snap(x0)
        val startY = snap(y0)
        val dx = snap(x1) - startX
        val dy = snap(y1) - startY
        val steps = max(max(abs(dx), abs(dy)), 1)
        for (step in 0..steps) {
            val x = snap(startX + dx.toDouble() * step / steps)
            val y = snap(startY + dy.toDouble() * step / steps)
            rect(x, y, thickness, thickness, color, material)
        }
    }

    /** Paints the pixel only where [amount] beats the dither pattern, which gives stepped transparency. */
    fun dither(x: Int, y: Int, color: Int, amount: Double, material: Float = UNLIT) {
        if (amount > bayer(x, y)) px(x, y, color, material)
    }

    fun light(x: Double, y: Double, radius: Double, color: Int, strength: Double = 1.0) {
        if (x > -radius && x < width + radius) lights += Light(x, y, radius, color, strength)
    }
}

private val BAYER = doubleArrayOf(0.0, 8.0, 2.0, 10.0, 12.0, 4.0, 14.0, 6.0, 3.0, 11.0, 1.0, 9.0, 15.0, 7.0, 13.0, 5.0)
    .map { (it + 0.5) / 16 }
    .toDoubleArray()

internal fun bayer(x: Int, y: Int): Double = BAYER[((y and 3) shl 2) or (x and 3)]

internal fun snap(value: Double): Int = floor(value + 0.5).toInt()

internal fun wrap(value: Double, size: Double): Double = ((value % size) + size) % size

/** A repeatable random number in 0..1, so the endless world looks the same on every visit. */
internal fun hash(a: Int, b: Int = 0): Double {
    var h = a * 374_761_393 + b * 668_265_263
    h = (h xor (h ushr 13)) * 1_274_126_177
    return ((h xor (h ushr 16)).toLong() and 0xffffffffL) / 4_294_967_296.0
}

internal fun mix(from: Int, to: Int, amount: Double): Int {
    fun channel(shift: Int): Int {
        val value = ((from shr shift) and 255) * (1 - amount) + ((to shr shift) and 255) * amount
        return snap(value) shl shift
    }
    return channel(16) or channel(8) or channel(0)
}
