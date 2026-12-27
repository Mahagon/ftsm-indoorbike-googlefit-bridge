package dev.frakw.ftmsbridge.game

import kotlin.math.min
import kotlin.math.sqrt

/** Applies the ambient tint and all lights. Light fades in four hard, dithered steps so it looks drawn. */
internal fun PixelScreen.applyLights(ambient: Ambient) {
    val near = arrayOfNulls<Light>(lights.size)
    for (y in 0 until height) {
        var count = 0
        for (light in lights) {
            val dy = (y - light.y) * FLATTEN
            if (dy * dy < light.radius * light.radius) near[count++] = light
        }
        for (x in 0 until width) {
            val index = y * width + x
            val material = materials[index]
            if (material == UNLIT || material == GLOW) continue
            val noise = (bayer(x, y) - 0.5) * 0.7
            var red = 0.0
            var green = 0.0
            var blue = 0.0
            for (i in 0 until count) {
                val light = near[i]!!
                val dx = x - light.x
                val dy = (y - light.y) * FLATTEN
                val squared = dx * dx + dy * dy
                if (squared > light.radius * light.radius) continue
                val step = snap((1 - sqrt(squared) / light.radius) * 4.4 + noise) / 4.0
                val strength = step.coerceIn(0.0, 1.0) * light.strength * material / 255
                red += (light.color shr 16) * strength
                green += ((light.color shr 8) and 255) * strength
                blue += (light.color and 255) * strength
            }
            val color = colors[index]
            colors[index] = (shade(color shr 16, ambient.red + red) shl 16) or
                (shade((color shr 8) and 255, ambient.green + green) shl 8) or
                shade(color and 255, ambient.blue + blue)
        }
    }
}

private fun shade(channel: Int, light: Double): Int = min(255, (channel * min(light, BRIGHTEST)).toInt())

private const val FLATTEN = 1.25

/** Keeps faces and snow from burning out where several lights overlap. */
private const val BRIGHTEST = 1.15
