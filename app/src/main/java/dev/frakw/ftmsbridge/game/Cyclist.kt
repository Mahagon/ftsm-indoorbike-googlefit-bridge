package dev.frakw.ftmsbridge.game

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

internal class Pose(val slope: Double, val pedalAngle: Double, val wheelAngle: Double, val time: Double, val speed: Double)

internal class Spot(val x: Double, val y: Double)

/** Draws the [rider] on a bike standing on ([x], [y]). As a ghost everything takes one pale colour. Returns the lantern position. */
internal fun PixelScreen.cyclist(rider: Rider, x: Double, y: Double, pose: Pose, ghost: Boolean): Pair<Double, Double> {
    val material = if (ghost) GLOW else 1f
    val outfit = rider.outfit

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

    val lift = (pose.speed / 90).coerceIn(0.0, 1.0)
    val figure = Figure(this, hip, shoulder, head, pose, lift, ghost)
    rider.tail(figure)
    leg(pose.pedalAngle + PI, outfit.trousersDark)
    for (hub in arrayOf(rear, front)) {
        ring(hub.x, hub.y, 6, tint(Paint.TYRE), material)
        if (!ghost) {
            for (k in 0 until 3) {
                val dx = cos(pose.wheelAngle + k * PI / 3) * 4.4
                val dy = sin(pose.wheelAngle + k * PI / 3) * 4.4
                line(hub.x - dx, hub.y - dy, hub.x + dx, hub.y + dy, Paint.SPOKE, material)
            }
        }
        px(hub.x, hub.y, tint(outfit.frame), material)
    }
    val seat = at(-5.0, -16.0)
    val stem = at(7.0, -17.0)
    val bars = at(7.0, -20.0)
    bar(rear, crank, outfit.frame)
    bar(rear, seat, outfit.frame)
    bar(crank, seat, outfit.frame)
    bar(crank, stem, outfit.frame)
    bar(seat, stem, outfit.frame)
    bar(stem, front, outfit.frame)
    bar(stem, bars, Paint.OUTLINE)
    bar(bars, hand, Paint.OUTLINE)
    block(seat, -3, -1, 6, 1, Paint.OUTLINE)
    block(rear, -4, -8, 8, 1, Paint.OUTLINE)
    if (!ghost) {
        block(rear, -5, -14, 9, 6, Paint.BAG)
        block(rear, -5, -14, 9, 2, Paint.BAG_LIGHT)
        block(rear, -3, -16, 4, 2, Paint.LETTER)
    }

    outfit.scarf?.let { figure.ribbon(shoulder, -1, 11, it, outfit.scarfDark) }
    rider.behind(figure)
    for (i in 0..10) {
        val spine = Spot(hip.x + (shoulder.x - hip.x) * i / 10, hip.y + (shoulder.y - hip.y) * i / 10)
        block(spine, -2, -1, 5, 3, outfit.coat)
        block(spine, 1, -1, 2, 3, outfit.coatLight)
    }
    leg(pose.pedalAngle, outfit.trousers)
    val elbow = Spot((shoulder.x + hand.x) / 2 - 1, (shoulder.y + hand.y) / 2 + 2)
    bar(shoulder, elbow, outfit.coatLight, 2)
    bar(elbow, hand, outfit.coatLight, 2)
    block(hand, 0, 0, 2, 2, outfit.hands)
    if (!rider.head.tucked) block(shoulder, -1, -1, 4, 2, outfit.collar)
    figure.head(rider.head)
    if (rider.head.tucked) block(shoulder, -1, -1, 4, 2, outfit.collar)

    val lantern = at(13.0, -17.0)
    if (!ghost) {
        line(stem.x, stem.y, lantern.x, lantern.y - 3, Paint.OUTLINE, material)
        rect(lantern.x - 1, lantern.y - 2, 4, 5, Paint.FLAME, GLOW)
        rect(lantern.x - 1, lantern.y - 3, 4, 1, Paint.OUTLINE, material)
        rect(lantern.x - 1, lantern.y + 3, 4, 1, Paint.OUTLINE, material)
        rect(lantern.x, lantern.y, 2, 1, 0xffffff, GLOW)
    }
    return lantern.x to lantern.y
}

/** The joints of a rider, for the parts that differ between riders. */
internal class Figure(
    private val screen: PixelScreen,
    val hip: Spot,
    val shoulder: Spot,
    val head: Spot,
    val pose: Pose,
    private val lift: Double,
    private val ghost: Boolean,
) {
    private val material = if (ghost) GLOW else 1f

    private fun tint(color: Int) = if (ghost) Paint.GHOST else color

    fun block(spot: Spot, dx: Double, dy: Double, w: Int, h: Int, color: Int) = screen.rect(spot.x + dx, spot.y + dy, w, h, tint(color), material)

    fun bar(spot: Spot, fromX: Int, fromY: Int, toX: Int, toY: Int, color: Int, thickness: Int = 1) = screen.line(spot.x + fromX, spot.y + fromY, spot.x + toX, spot.y + toY, tint(color), material, thickness)

    /** A strip of cloth or hair that hangs down while standing and flies behind the rider at speed. */
    fun ribbon(from: Spot, dx: Int, length: Int, color: Int, dark: Int, dy: Int = 0) {
        for (i in 0 until length) {
            val flutter = sin(pose.time * (6 + lift * 7) - i * 0.75) * (0.5 + i * 0.2)
            val shade = tint(if (i % 4 == 3) dark else color)
            screen.rect(from.x + dx - i, from.y + dy + i * (1 - lift) * 0.8 + flutter, 1, if (i > 8) 1 else 2, shade, material)
        }
    }

    fun sprite(rows: Array<String>, spot: Spot, left: Int, top: Int, colors: Map<Char, Int>, glowing: String = "") {
        rows.forEachIndexed { row, line ->
            line.forEachIndexed { column, cell ->
                val color = colors[cell] ?: return@forEachIndexed
                screen.px(spot.x + left + column, spot.y + top + row, tint(color), if (cell in glowing) GLOW else material)
            }
        }
    }

    fun head(look: Head) = sprite(look.rows, head, look.left, look.top, look.colors, look.glowing)
}

internal const val SPRINT_SPEED = 90.0
