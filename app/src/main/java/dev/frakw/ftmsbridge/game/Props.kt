package dev.frakw.ftmsbridge.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Colours of the courier and the things that look the same in every landscape. */
internal object Paint {
    const val OUTLINE = 0x20182e
    const val TYRE = 0x3a3450
    const val SPOKE = 0x8a88a8
    const val FRAME = 0xd0483e
    const val TROUSERS = 0x4a5a8c
    const val TROUSERS_DARK = 0x303a62
    const val COAT = 0x2f7f78
    const val COAT_LIGHT = 0x55b09a
    const val SKIN = 0xf0b88c
    const val HAIR = 0x5a3426
    const val CAP = 0x9c3440
    const val CAP_LIGHT = 0xd05a50
    const val SCARF = 0xf0a030
    const val SCARF_DARK = 0xc06a24
    const val BAG = 0x8a5a34
    const val BAG_LIGHT = 0xb8804a
    const val LETTER = 0xfff4dc
    const val FLAME = 0xffd870
    const val GHOST = 0x9fd8e8
    const val WOOD = 0x6a4a34
    const val WOOD_LIGHT = 0xa87c50
    const val MAILBOX = 0xc8443c
    const val LAMP = 0xffb858
    const val WINDOW_GLOW = 0xffb050
    const val SMOKE = 0x4a5878
}

internal class Pose(val slope: Double, val pedalAngle: Double, val wheelAngle: Double, val time: Double, val speed: Double)

private class Spot(val x: Double, val y: Double)

/** Draws a cyclist standing on ([x], [y]). As a ghost everything takes one pale colour. Returns the lantern position. */
internal fun PixelScreen.cyclist(x: Double, y: Double, pose: Pose, ghost: Boolean): Pair<Double, Double> {
    val material = if (ghost) GLOW else 1f

    fun tint(color: Int) = if (ghost) Paint.GHOST else color

    fun at(a: Double, b: Double) = Spot(x + a, y + b + pose.slope * a)

    fun bar(from: Spot, to: Spot, color: Int, thickness: Int = 1) = line(from.x, from.y, to.x, to.y, tint(color), material, thickness)

    fun block(spot: Spot, dx: Int, dy: Int, w: Int, h: Int, color: Int) = rect(spot.x + dx, spot.y + dy, w, h, tint(color), material)

    val bob = if (sin(pose.pedalAngle * 2) > 0.3) 1.0 else 0.0
    val lean = if (pose.speed > SPRINT_SPEED) 2.0 else 0.0
    val rear = at(-10.0, -7.0)
    val front = at(10.0, -7.0)
    val crank = at(-1.0, -7.0)
    val hip = at(-5.0, -18 + bob)
    val shoulder = at(2 + lean, -27 + bob + lean / 2)
    val head = at(5 + lean, -32 + bob + lean / 2)
    val hand = at(9.0, -20.0)

    fun leg(angle: Double, color: Int) {
        val foot = Spot(crank.x + cos(angle) * 3.4, crank.y + sin(angle) * 3.4)
        val dx = foot.x - hip.x
        val dy = foot.y - hip.y
        val reach = hypot(dx, dy)
        val bend = sqrt(max(0.0, 7.9 * 7.9 - min(reach, 15.6).let { it * it } / 4))
        val knee = Spot(hip.x + dx / 2 + dy / reach * bend, hip.y + dy / 2 - dx / reach * bend)
        bar(hip, knee, color, 2)
        bar(knee, foot, color, 2)
        block(foot, -1, 1, 4, 2, Paint.OUTLINE)
    }

    leg(pose.pedalAngle + PI, Paint.TROUSERS_DARK)
    for (hub in arrayOf(rear, front)) {
        ring(hub.x, hub.y, 6, tint(Paint.TYRE), material)
        if (!ghost) {
            for (k in 0 until 3) {
                val dx = cos(pose.wheelAngle + k * PI / 3) * 4.4
                val dy = sin(pose.wheelAngle + k * PI / 3) * 4.4
                line(hub.x - dx, hub.y - dy, hub.x + dx, hub.y + dy, Paint.SPOKE, material)
            }
        }
        px(hub.x, hub.y, tint(Paint.FRAME), material)
    }
    val seat = at(-5.0, -16.0)
    val stem = at(7.0, -17.0)
    val bars = at(7.0, -20.0)
    bar(rear, crank, Paint.FRAME)
    bar(rear, seat, Paint.FRAME)
    bar(crank, seat, Paint.FRAME)
    bar(crank, stem, Paint.FRAME)
    bar(seat, stem, Paint.FRAME)
    bar(stem, front, Paint.FRAME)
    bar(stem, bars, Paint.OUTLINE)
    bar(bars, hand, Paint.OUTLINE)
    block(seat, -3, -1, 6, 1, Paint.OUTLINE)
    block(rear, -4, -8, 8, 1, Paint.OUTLINE)
    if (!ghost) {
        block(rear, -5, -14, 9, 6, Paint.BAG)
        block(rear, -5, -14, 9, 2, Paint.BAG_LIGHT)
        block(rear, -3, -16, 4, 2, Paint.LETTER)
    }

    val lift = (pose.speed / 90).coerceIn(0.0, 1.0)
    for (i in 0 until 11) {
        val flutter = sin(pose.time * (6 + lift * 7) - i * 0.75) * (0.5 + i * 0.2)
        val color = tint(if (i % 4 == 3) Paint.SCARF_DARK else Paint.SCARF)
        rect(shoulder.x - 1 - i, shoulder.y + i * (1 - lift) * 0.8 + flutter, 1, if (i > 8) 1 else 2, color, material)
    }
    for (i in 0..10) {
        val spine = Spot(hip.x + (shoulder.x - hip.x) * i / 10, hip.y + (shoulder.y - hip.y) * i / 10)
        block(spine, -2, -1, 5, 3, Paint.COAT)
        block(spine, 1, -1, 2, 3, Paint.COAT_LIGHT)
    }
    leg(pose.pedalAngle, Paint.TROUSERS)
    val elbow = Spot((shoulder.x + hand.x) / 2 - 1, (shoulder.y + hand.y) / 2 + 2)
    bar(shoulder, elbow, Paint.COAT_LIGHT, 2)
    bar(elbow, hand, Paint.COAT_LIGHT, 2)
    block(hand, 0, 0, 2, 2, Paint.SKIN)
    block(head, -2, -1, 5, 5, Paint.SKIN)
    block(head, -3, -1, 2, 4, Paint.HAIR)
    block(head, -3, -4, 6, 3, Paint.CAP)
    block(head, 2, -2, 4, 1, Paint.CAP_LIGHT)
    block(shoulder, -1, -1, 4, 2, Paint.SCARF)

    val lantern = at(13.0, -17.0)
    if (!ghost) {
        px(head.x + 1, head.y + 1, Paint.OUTLINE, material)
        line(stem.x, stem.y, lantern.x, lantern.y - 3, Paint.OUTLINE, material)
        rect(lantern.x - 1, lantern.y - 2, 4, 5, Paint.FLAME, GLOW)
        rect(lantern.x - 1, lantern.y - 3, 4, 1, Paint.OUTLINE, material)
        rect(lantern.x - 1, lantern.y + 3, 4, 1, Paint.OUTLINE, material)
        rect(lantern.x, lantern.y, 2, 1, 0xffffff, GLOW)
    }
    return lantern.x to lantern.y
}

internal fun PixelScreen.letter(x: Double, y: Double, color: Int, fold: Int) {
    rect(x, y, 7, 5, color, GLOW)
    line(x, y, x + 3, y + 2, fold, GLOW)
    line(x + 6, y, x + 3, y + 2, fold, GLOW)
}

private val HEART = arrayOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#...")
private val LARGE_HEART = arrayOf(".###.###.", "#########", "#########", "#########", ".#######.", "..#####..", "...###...", "....#....")

/** Both sizes share their centre, so switching between them looks like a beat. */
internal fun PixelScreen.heart(x: Int, y: Int, large: Boolean) {
    val rows = if (large) LARGE_HEART else HEART
    val left = x + (LARGE_HEART[0].length - rows[0].length) / 2
    val top = y + 1 + (LARGE_HEART.size - rows.size) / 2
    for ((offset, color) in arrayOf(1 to 0x0a1424, 0 to 0xff5c6c)) {
        rows.forEachIndexed { row, line ->
            line.forEachIndexed { column, cell -> if (cell == '#') px(left + column + offset, top + row + offset, color, GLOW) }
        }
    }
    px(left + 1, top + 1, 0xffc0c8, GLOW)
}

internal fun PixelScreen.mailbox(x: Double, y: Double, full: Boolean) {
    rect(x - 1, y - 9, 2, 10, Paint.WOOD, 1f)
    rect(x - 5, y - 16, 10, 7, Paint.MAILBOX, 1f)
    rect(x - 4, y - 17, 8, 1, Paint.MAILBOX, 1f)
    rect(x - 5, y - 13, 2, 3, Paint.OUTLINE, 1f)
    if (full) {
        rect(x + 3, y - 21, 1, 6, Paint.LETTER, GLOW)
        rect(x + 3, y - 21, 4, 3, Paint.SCARF, GLOW)
    } else {
        rect(x + 3, y - 14, 1, 6, Paint.LETTER, 1f)
    }
}

internal fun PixelScreen.signpost(x: Double, y: Double) {
    rect(x, y - 22, 2, 23, Paint.WOOD, 1f)
    rect(x - 6, y - 23, 15, 7, Paint.WOOD_LIGHT, 1f)
    rect(x + 9, y - 22, 2, 5, Paint.WOOD_LIGHT, 1f)
    px(x + 11, y - 20, Paint.WOOD_LIGHT, 1f)
    rect(x - 4, y - 21, 3, 1, Paint.WOOD, 1f)
    rect(x, y - 21, 6, 1, Paint.WOOD, 1f)
    rect(x - 4, y - 19, 8, 1, Paint.WOOD, 1f)
}

/** The arch between two landscapes. */
internal fun PixelScreen.gate(x: Double, y: Double, label: String, snow: Int?, time: Double) {
    for (side in intArrayOf(-30, 26)) {
        rect(x + side, y - 62, 5, 64, Paint.WOOD, 1f)
        rect(x + side + 3, y - 62, 1, 64, Paint.WOOD_LIGHT, 1f)
        rect(x + side - 2, y - 3, 9, 5, 0x74707c, 1f)
    }
    rect(x - 36, y - 65, 73, 4, Paint.WOOD_LIGHT, 1f)
    rect(x - 33, y - 69, 67, 4, Paint.WOOD, 1f)
    if (snow != null) rect(x - 33, y - 70, 67, 2, snow, 1f)
    val textWidth = PixelFont.width(label, 2)
    val left = snap(x - textWidth / 2.0)
    val top = snap(y)
    rect(left - 5, top - 59, textWidth + 10, 17, 0x2c2030, GLOW)
    rect(left - 4, top - 58, textWidth + 8, 15, Paint.WOOD, GLOW)
    PixelFont.draw(this, label, left, top - 55, 0xfff0c0, 2, 0x2c2030)
    for (side in intArrayOf(-34, 34)) {
        val sway = snap(sin(time * 2 + side))
        rect(x + side, y - 61, 1, 5, Paint.WOOD, 1f)
        rect(x + side - 2 + sway, y - 56, 5, 7, Paint.FLAME, GLOW)
        light(x + side, y - 50, 46.0, Paint.WINDOW_GLOW, 0.7)
    }
}

/** [litSince] counts the seconds since the letter arrived, or is null while the house is still dark. */
internal fun PixelScreen.house(x: Double, y: Double, landscape: Landscape, litSince: Double?, time: Double) {
    val left = snap(x)
    val base = snap(y)
    val top = base - HOUSE_HEIGHT
    val colors = landscape.house
    if (litSince != null) smoke(left + 71.0, base - 84.0, time)
    rect(left + 66, base - 82, 10, 24, mix(colors.wall, 0, 0.22), WALL)
    rect(left + 64, base - 84, 14, 3, colors.trim, WALL)
    walls(left, top, colors)
    roof(left, top, colors, landscape.snow)

    for (row in 0 until 9) {
        rect(left + 42 - row, top - 29 + row, row * 2 + 4, 1, if (row > 6) colors.trim else mix(colors.roof, 0xffffff, 0.18), WALL)
    }
    rect(left + 37, top - 20, 15, 14, colors.wall, WALL)
    window(left + 40, top - 18, 9, 10, colors.trim, litSince != null)
    for (offset in intArrayOf(8, 64)) {
        window(left + offset, base - 33, 15, 16, colors.trim, litSince != null)
        rect(left + offset - 5, base - 34, 4, 18, colors.door, WALL)
        rect(left + offset + 16, base - 34, 4, 18, colors.door, WALL)
        rect(left + offset - 2, base - 15, 19, 3, colors.trim, WALL)
        for (k in 0 until 9) {
            rect(left + offset - 1 + k * 2, base - 17, 2, 2, landscape.snow ?: FLOWERS[k % FLOWERS.size], WALL)
        }
        if (litSince != null) light(left + offset + 7.0, base - 24.0, 52.0, Paint.WINDOW_GLOW, 0.75)
    }
    rect(left + 34, base - 37, 20, 38, colors.trim, WALL)
    if (litSince != null) {
        rect(left + 36, base - 35, 16, 36, 0xffc860, GLOW)
        rect(left + 36, base - 35, 4, 36, colors.door, WALL)
        resident(left + 46.0, base.toDouble(), waving = litSince < WAVE_SECONDS, time)
    } else {
        rect(left + 36, base - 35, 16, 36, colors.door, WALL)
        rect(left + 38, base - 32, 12, 12, mix(colors.door, 0, 0.25), WALL)
        rect(left + 48, base - 16, 2, 2, 0xf0d070, WALL)
    }
    rect(left + 31, base, 26, 3, 0x8c8890, WALL)
}

private fun PixelScreen.smoke(x: Double, y: Double, time: Double) {
    for (i in 0 until 8) {
        val age = wrap(time * 0.4 + i / 8.0, 1.0)
        disc(x - age * 18 + sin(age * 6 + i) * 2, y - age * 22, 2 + age * 2, Paint.SMOKE)
    }
}

private fun PixelScreen.walls(left: Int, top: Int, colors: HousePalette) {
    val shade = mix(colors.wall, 0, 0.22)
    for (row in 0 until HOUSE_HEIGHT) {
        for (column in 0 until HOUSE_WIDTH) {
            val color = when {
                column < 3 || column >= HOUSE_WIDTH - 3 -> colors.trim
                row > HOUSE_HEIGHT - 6 -> if ((column + (if (row > HOUSE_HEIGHT - 4) 4 else 0)) % 8 == 0) colors.trim else 0x74707c
                row % 6 == 5 -> shade
                else -> colors.wall
            }
            px(left + column, top + row, color, WALL)
        }
    }
}

private fun PixelScreen.roof(left: Int, top: Int, colors: HousePalette, snow: Int?) {
    val light = mix(colors.roof, 0xffffff, 0.18)
    val dark = mix(colors.roof, 0, 0.3)
    for (row in 0 until ROOF_HEIGHT) {
        val inset = snap((ROOF_HEIGHT - 1 - row) * 0.62)
        for (column in 0 until HOUSE_WIDTH + 14 - inset * 2) {
            val covered = snow != null && (row < 13 + 3 * sin(column * 0.4) || row > ROOF_HEIGHT - 4)
            val color = when {
                covered -> snow!!
                row % 5 == 4 || (column + inset + row / 5 % 2 * 4) % 8 == 0 -> dark
                row % 5 == 0 -> light
                else -> colors.roof
            }
            px(left - 7 + inset + column, top - ROOF_HEIGHT + row, color, WALL)
        }
    }
    rect(left - 7, top, HOUSE_WIDTH + 14, 2, colors.trim, WALL)
}

private fun PixelScreen.window(x: Int, y: Int, w: Int, h: Int, trim: Int, lit: Boolean) {
    rect(x - 1, y - 1, w + 2, h + 2, trim, WALL)
    rect(x, y, w, h, if (lit) Paint.FLAME else 0x20283c, if (lit) GLOW else WALL)
    if (lit) rect(x + 1, y + 1, w - 2, 3, 0xfff0b0, GLOW)
    rect(x + w / 2, y, 1, h, trim, WALL)
    rect(x, y + h / 2, w, 1, trim, WALL)
}

private fun PixelScreen.resident(x: Double, y: Double, waving: Boolean, time: Double) {
    val color = 0x503048
    rect(x - 3, y - 8, 3, 9, color, GLOW)
    rect(x + 1, y - 8, 3, 9, color, GLOW)
    rect(x - 4, y - 21, 8, 14, color, GLOW)
    disc(x, y - 25, 3.0, color, GLOW)
    val reach = if (waving) sin(time * 9) * 1.5 else 0.0
    line(x + 3, y - 20, x + 6 + reach, y - if (waving) 28 else 12, color, GLOW, 2)
}

internal const val SPRINT_SPEED = 90.0
private const val HOUSE_WIDTH = 88
private const val HOUSE_HEIGHT = 44
private const val ROOF_HEIGHT = 34
private const val WALL = 0.9f
private const val WAVE_SECONDS = 6.0
private val FLOWERS = intArrayOf(0xe8607c, 0xf0c858, 0x589c60)
