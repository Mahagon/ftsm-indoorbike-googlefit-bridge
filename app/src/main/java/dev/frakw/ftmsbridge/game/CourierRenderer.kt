package dev.frakw.ftmsbridge.game

import dev.frakw.ftmsbridge.units.UnitSystem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** Words and numbers shown in the game, already translated and in capitals. */
internal class CourierText(
    val landscapes: List<String>,
    val ghostBeaten: String,
    val delivered: String,
    val goal: String,
    val units: UnitSystem = UnitSystem.METRIC,
) {
    /** Landscapes are a kilometre long, so in miles the gate shows the number of the landscape behind it. */
    fun gate(kilometre: Int): String = when (units) {
        UnitSystem.METRIC -> "$kilometre KM"
        UnitSystem.IMPERIAL -> "NO ${Math.floorMod(kilometre, LANDSCAPES.size) + 1}"
    }
}

internal class CourierHud(val clock: String, val distance: String, val stats: String, val gap: String, val heartRate: String = "")

/** Draws one frame of the game. [cropTop] is the number of rows hidden above the display edge. */
internal class CourierRenderer(
    val screen: PixelScreen,
    private val text: CourierText,
    private val margin: Int,
    private val cropTop: Int,
    private val rider: Rider = Rider.COURIER,
) {
    private val width = screen.width
    private val riderX = snap(width * 0.31)
    private val savedColors = IntArray(screen.colors.size)
    private val savedMaterials = FloatArray(screen.materials.size)

    private var still: IntArray? = null
    private var stillTakenAt = 0.0
    private var stillLandscape = 0

    fun render(game: CourierGame, hud: CourierHud) {
        val scene = Scene(game)
        world(scene, moving = true)
        hud(scene, hud, moving = true)
    }

    /** Shows a still picture that is replaced now and then, while the numbers stay current. */
    fun renderStill(game: CourierGame, hud: CourierHud) {
        val scene = Scene(game)
        val picture = still
        if (picture == null || game.time - stillTakenAt >= STILL_SECONDS || game.landscape != stillLandscape) {
            world(scene, moving = false)
            still = screen.colors.copyOf()
            stillTakenAt = game.time
            stillLandscape = game.landscape
        } else {
            picture.copyInto(screen.colors)
        }
        hud(scene, hud, moving = false)
    }

    private fun world(scene: Scene, moving: Boolean) {
        screen.clear()
        backdrop(scene)
        plants(scene)
        buildings(scene)
        path(scene)
        roadside(scene)
        ghost(scene)
        courier(scene, moving)
        if (moving) delivery(scene)
        weather(scene)
        grass(scene)
        screen.applyLights(scene.ambient)
    }

    private inner class Scene(val game: CourierGame) {
        val time = game.time
        val riderWorld = game.journeyMeters * PIXELS_PER_METER
        val camera = riderWorld - riderX
        val offset = floor(camera).toInt()
        val finish = (game.ride.journeyStartMeters + game.ride.ghost.distanceMeters) * PIXELS_PER_METER
        val view = View(camera, time, game.passedGhostAt != null)
        val current: Landscape
        val next: Landscape
        val blend: Double

        init {
            val middle = camera + width / 2.0
            val border = snap(middle / LANDSCAPE_PIXELS)
            val beyond = middle - border * LANDSCAPE_PIXELS
            if (border > 0 && abs(beyond) < FADE_PIXELS) {
                current = landscapeAt(border - 1)
                next = landscapeAt(border)
                blend = snap((0.5 + beyond / (2 * FADE_PIXELS)) * 12) / 12.0
            } else {
                current = landscapeAt(max(0, floor(middle / LANDSCAPE_PIXELS).toInt()))
                next = current
                blend = 0.0
            }
        }

        val ambient = current.ambient.towards(next.ambient, blend)
        val foremost = if (blend >= 0.5) next else current

        fun screenX(world: Double): Double = floor(world + 0.5) - offset

        fun visible(world: Double, reach: Int) = screenX(world) > -reach && screenX(world) < width + reach
    }

    private fun backdrop(scene: Scene) {
        scene.current.backdrop(screen, scene.view)
        if (scene.next === scene.current) return
        screen.colors.copyInto(savedColors)
        scene.next.backdrop(screen, scene.view)
        for (i in savedColors.indices) {
            if (savedColors[i] != screen.colors[i]) screen.colors[i] = mix(savedColors[i], screen.colors[i], scene.blend)
        }
    }

    private fun plants(scene: Scene) = screen.eachCell(scene.camera, 1.0, PLANT_GAP, 60) { i, _ ->
        val world = i * PLANT_GAP + hash(i, 8) * 40
        if (hasRoom(scene, world)) {
            val landscape = landscapeAt(floor(world / LANDSCAPE_PIXELS).toInt())
            val x = scene.screenX(world)
            if (world > scene.finish + 30 && hash(i, 9) < 0.42) {
                landscape.wonder(screen, x, groundY(world), i, scene.time)
            } else {
                landscape.plant(screen, x, groundY(world), i, scene.time)
            }
        }
    }

    private fun hasRoom(scene: Scene, world: Double): Boolean {
        val house = housePixels(floor(world / (Route.METERS_PER_HOUSE * PIXELS_PER_METER)).toInt())
        val border = floor(world / LANDSCAPE_PIXELS + 0.5) * LANDSCAPE_PIXELS
        return world >= -80 &&
            world - house !in -22.0..128.0 &&
            (border <= 0 || abs(world - border) > 44) &&
            abs(world - scene.finish - SIGN_OFFSET) > 24
    }

    private fun buildings(scene: Scene) {
        val game = scene.game
        val nearest = floor(game.journeyMeters / Route.METERS_PER_HOUSE).toInt()
        for (index in max(0, nearest - 1)..nearest + 1) {
            val world = housePixels(index) + 20
            if (scene.visible(world, 130)) {
                val litSince = when {
                    index < game.housesPassed - 1 -> 99.0
                    index == game.housesPassed - 1 -> (scene.time - game.deliveredAt - LIGHTS_ON).takeIf { it > 0 }
                    else -> null
                }
                val landscape = landscapeAt(Route.landscape(Route.house(index)))
                screen.house(scene.screenX(world), groundY(world + 44) + 1, landscape, litSince, scene.time)
            }
        }
        val border = floor(scene.riderWorld / LANDSCAPE_PIXELS + 0.5).toInt()
        val world = border * LANDSCAPE_PIXELS
        if (border > 0 && scene.visible(world, 50)) {
            screen.gate(scene.screenX(world), groundY(world), text.gate(border), landscapeAt(border).snow, scene.time)
        }
    }

    private fun path(scene: Scene) {
        for (x in 0 until width) {
            val column = x + scene.offset
            val top = snap(groundY(column.toDouble()))
            val border = floor(column / LANDSCAPE_PIXELS + 0.5).toInt()
            val beyond = column - border * LANDSCAPE_PIXELS
            for (y in top until screen.height) {
                val kilometre = when {
                    border <= 0 || abs(beyond) >= PATH_FADE -> floor(column / LANDSCAPE_PIXELS).toInt()
                    bayer(column, y) < 0.5 + beyond / (2 * PATH_FADE) -> border
                    else -> border - 1
                }
                val palette = landscapeAt(kilometre).ground
                val depth = y - top
                val color = when {
                    depth < 2 -> palette.grass
                    depth < 9 -> if (hash(column, depth) > 0.93) palette.pebble else palette.path
                    hash(column shr 2, y shr 1) > 0.9 -> palette.path
                    else -> palette.soil
                }
                screen.px(x, y, color, if (depth < 9) 1f else 0.55f)
            }
            val tuft = hash(column, 7)
            if (tuft > 0.72) {
                val blades = ((tuft - 0.7) * 12).toInt() + 1
                val grass = landscapeAt(floor(column / LANDSCAPE_PIXELS).toInt()).ground.grass
                screen.rect(x, top - blades, 1, blades, grass, 1f)
            }
        }
    }

    private fun roadside(scene: Scene) {
        val game = scene.game
        val sign = scene.finish + SIGN_OFFSET
        if (scene.visible(sign, 20)) screen.signpost(scene.screenX(sign), groundY(sign))
        val nearest = floor(game.journeyMeters / Route.METERS_PER_HOUSE).toInt()
        for (index in max(0, nearest - 1)..nearest + 1) {
            val world = housePixels(index)
            val arrived = index < game.housesPassed - 1 || (index == game.housesPassed - 1 && scene.time - game.deliveredAt > FLIGHT)
            if (scene.visible(world, 20)) screen.mailbox(scene.screenX(world), groundY(world), arrived)
        }
    }

    private fun slopeAt(world: Double) = (groundY(world + 10) - groundY(world - 10)) / 20

    private fun ghost(scene: Scene) {
        val game = scene.game
        val world = (game.ride.journeyStartMeters + game.ghostMeters) * PIXELS_PER_METER
        if (!scene.visible(world, 30)) return
        saveScreen()
        val x = scene.screenX(world)
        val y = groundY(world) - 1
        val angle = if (game.ghostWaiting) 1.0 else world / 9.5
        val speed = if (game.ghostWaiting) 0.0 else game.ride.ghost.speedMps * PIXELS_PER_METER
        screen.cyclist(rider, x, y, Pose(slopeAt(world), angle, 0.0, scene.time, speed), ghost = true)
        if (game.ghostWaiting) {
            screen.line(x + 3, y - 27, x + 9 + sin(scene.time * 7) * 3, y - 37, Paint.GHOST, GLOW, 2)
        }
        // Missing rows let the scenery show through.
        val phase = floor(scene.time * 8).toInt()
        for (row in 0 until screen.height) {
            if ((row + phase) % 4 != 0) continue
            val from = row * width
            savedColors.copyInto(screen.colors, from, from, from + width)
            savedMaterials.copyInto(screen.materials, from, from, from + width)
        }
        screen.light(x, y - 16, 20.0, Paint.GHOST, 0.3)
    }

    private fun courier(scene: Scene, moving: Boolean) {
        val game = scene.game
        val speed = game.speedMps * PIXELS_PER_METER
        val ground = groundY(scene.riderWorld) - 1
        saveScreen()
        screen.materials.fill(UNTOUCHED)
        val pose = Pose(slopeAt(scene.riderWorld), game.pedalAngle, scene.riderWorld / 6 % (2 * PI), scene.time, speed)
        val lantern = screen.cyclist(rider, riderX.toDouble(), ground, pose, ghost = false)
        outline(snap(ground))
        val flicker = 1 + 0.03 * sin(scene.time * 17)
        screen.light(lantern.first + 5, lantern.second, (26 + 74 * game.lamp) * flicker, Paint.LAMP, 1.15)
        if (moving && speed > SPRINT_SPEED) sprint(scene.time, ground)
    }

    /** A dark edge keeps the courier readable in front of busy scenery. */
    private fun outline(ground: Int) {
        val colors = screen.colors
        val materials = screen.materials
        for (y in 0 until screen.height) {
            for (x in 0 until width) {
                val i = y * width + x
                if (materials[i] != UNTOUCHED && materials[i] != EDGE) continue
                val touches = y < ground - 1 && x in 1 until width - 1 && y in 1 until screen.height - 1 &&
                    (drawn(i - 1) || drawn(i + 1) || drawn(i - width) || drawn(i + width))
                colors[i] = if (touches) 0x0c0a1c else savedColors[i]
                if (touches) materials[i] = EDGE
            }
        }
        for (i in materials.indices) {
            if (materials[i] == UNTOUCHED) {
                materials[i] = savedMaterials[i]
            } else if (materials[i] == EDGE) {
                materials[i] = UNLIT
            }
        }
    }

    private fun drawn(index: Int) = screen.materials[index] > 0f

    private fun sprint(time: Double, ground: Double) {
        for (i in 0 until 9) {
            val age = wrap(time * 2.2 + i / 9.0, 1.0)
            screen.px(riderX - 12 - age * 34, ground - 1 - sin(age * 3) * (3 + hash(i, 2) * 10), Paint.FLAME, GLOW)
        }
        for (i in 0 until 5) {
            val y = ground - 6 - hash(i, 3) * 34
            val x = riderX - 20 - wrap(time * 160 + i * 31, 80.0)
            screen.line(x, y, x - 9, y, HUD_TEXT, GLOW)
        }
    }

    private fun delivery(scene: Scene) {
        val since = scene.time - scene.game.deliveredAt
        if (since > 2) return
        val world = housePixels(scene.game.housesPassed - 1)
        val x = scene.screenX(world)
        val y = groundY(world) - 14
        if (since < FLIGHT) {
            val share = since / FLIGHT
            val fromX = riderX - 8.0
            val fromY = groundY(scene.riderWorld) - 23
            screen.letter(fromX + (x - fromX) * share - 3, fromY + (y - fromY) * share - sin(share * PI) * 24, Paint.LETTER, Paint.SCARF_DARK)
            return
        }
        val age = (since - FLIGHT) / 1.4
        for (i in 0 until 16) {
            if (age >= 0.6 + hash(i, 5) * 0.4) continue
            val reach = (6 + hash(i, 4) * 20) * sqrt(age)
            val color = if (i % 2 != 0) Paint.FLAME else Paint.LETTER
            screen.px(x + cos(i / 8.0 * PI) * reach, y - 4 + sin(i / 8.0 * PI) * reach + age * age * 14, color, GLOW)
        }
    }

    private fun weather(scene: Scene) {
        if (scene.next === scene.current) {
            scene.current.weather(screen, scene.view, 1.0)
        } else {
            scene.current.weather(screen, scene.view, 1 - scene.blend)
            scene.next.weather(screen, scene.view, scene.blend)
        }
        if (scene.foremost.snow != null) return
        for (i in 0 until 16) {
            if (sin(scene.time * 2.4 + i * 1.7) <= -0.2) continue
            val drift = hash(i, 21) * width - scene.camera * (0.6 + hash(i, 22) * 0.6) + sin(scene.time * 0.9 + i) * 9
            screen.px(wrap(drift, width + 24.0) - 12, 60 + hash(i, 23) * 48 + sin(scene.time * 1.4 + i * 2) * 5, 0xe8ff90, GLOW)
        }
    }

    private fun grass(scene: Scene) = screen.eachCell(scene.camera, 1.7, 97, 60) { i, cell ->
        val x = cell + hash(i, 4) * 60
        for (k in 0 until 6 + (hash(i, 5) * 8).toInt()) {
            val foot = x + k * 2.5
            val bottom = screen.height.toDouble()
            screen.line(foot, bottom, foot + (hash(i * 7, k) - 0.5) * 9, bottom - 7 - hash(i * 31 + k, 6) * 11, scene.foremost.foreground, 0.12f)
        }
    }

    private fun hud(scene: Scene, hud: CourierHud, moving: Boolean) {
        val game = scene.game
        val top = cropTop + 6
        val won = game.passedGhostAt != null
        val accent = if (won) HUD_ACCENT else HUD_TEXT
        for (y in 0 until cropTop + 23) {
            for (x in 0 until width) screen.dither(x, y, HUD_SHADOW, 1.25 - (y - cropTop) / 19.0, GLOW)
        }
        label(hud.clock, margin, top, accent)
        val letters = game.letters.toString()
        val lettersX = width - margin - PixelFont.width(letters, 2)
        label(letters, lettersX, top, HUD_TEXT)
        screen.letter(lettersX - 11.0, top + 2.0, HUD_TEXT, HUD_DIM)

        val distanceX = lettersX - 20 - PixelFont.width(hud.distance, 2)
        if (hud.distance.isNotEmpty()) label(hud.distance, distanceX, top, HUD_TEXT)
        val barLeft = margin + PixelFont.width("00:00", 2) + 10
        val barRight = if (hud.distance.isEmpty()) lettersX - 20 else distanceX - 10
        progress(scene, barLeft, max(20, barRight - barLeft), top + 4, accent)

        if (hud.stats.isNotEmpty()) {
            val y = screen.height - 14
            label(hud.stats, margin, y, HUD_TEXT)
            if (hud.heartRate.isNotEmpty()) {
                val x = margin + PixelFont.width(hud.stats, 2) + 14
                screen.heart(x, y, large = moving && game.heartbeats % 1 < 0.35)
                label(hud.heartRate, x + 15, y, HUD_TEXT)
            }
            label(hud.gap, width - margin - PixelFont.width(hud.gap, 2), y, if (hud.gap.startsWith('-')) Paint.GHOST else HUD_ACCENT)
        }
        message(scene, moving)
    }

    /** One landscape from left to right, with the ghost and its finish marked on it. */
    private fun progress(scene: Scene, x: Int, length: Int, y: Int, accent: Int) {
        val game = scene.game
        val start = game.landscape * Route.METERS_PER_LANDSCAPE

        fun position(journeyMeters: Double) = snap((journeyMeters - start) / Route.METERS_PER_LANDSCAPE * length)

        val filled = position(game.journeyMeters)
        screen.rect(x - 1, y - 1, length + 2, 4, HUD_SHADOW, GLOW)
        screen.rect(x, y, length, 2, HUD_DIM, GLOW)
        screen.rect(x, y, filled, 2, accent, GLOW)
        val finish = position(game.ride.journeyStartMeters + game.ride.ghost.distanceMeters)
        if (finish in 0..length) screen.rect(x + finish, y - 3, 1, 8, if (game.passedGhostAt != null) HUD_ACCENT else Paint.GHOST, GLOW)
        val ghost = position(game.ride.journeyStartMeters + game.ghostMeters)
        if (ghost in 0..length) screen.rect(x + ghost - 1, y - 1, 2, 4, Paint.GHOST, GLOW)
        screen.rect(x + filled - 1, y - 2, 3, 6, HUD_TEXT, GLOW)
    }

    private fun message(scene: Scene, moving: Boolean) {
        fun announce(words: String, color: Int, age: Double) {
            val typed = if (moving) words.take((age * 22).toInt()) else words
            label(typed, (width - PixelFont.width(words, 2)) / 2, cropTop + 26, color)
        }

        val game = scene.game
        val sinceEntry = scene.time - game.enteredLandscapeAt - 0.3
        val sincePassing = scene.time - (game.passedGhostAt ?: CourierGame.LONG_AGO)
        when {
            sinceEntry in 0.0..3.2 -> announce(text.landscapes[Math.floorMod(game.landscape, text.landscapes.size)], HUD_TEXT, sinceEntry)
            scene.time in 3.5..7.0 && game.passedGhostAt == null -> announce(text.goal, Paint.GHOST, scene.time - 3.5)
            sincePassing in 0.0..3.0 -> announce(text.ghostBeaten, HUD_ACCENT, sincePassing)
            else -> (scene.time - game.deliveredAt - FLIGHT).let { if (it in 0.0..2.2) announce(text.delivered, HUD_TEXT, it) }
        }
    }

    private fun label(words: String, x: Int, y: Int, color: Int) = PixelFont.draw(screen, words, x, y, color, 2, HUD_SHADOW)

    private fun saveScreen() {
        screen.colors.copyInto(savedColors)
        screen.materials.copyInto(savedMaterials)
    }

    companion object {
        const val HEIGHT = 136
        const val PIXELS_PER_METER = 12.0
        private const val LANDSCAPE_PIXELS = Route.METERS_PER_LANDSCAPE * PIXELS_PER_METER
        private const val FADE_PIXELS = 150.0
        private const val PATH_FADE = 30.0
        private const val PLANT_GAP = 74
        private const val SIGN_OFFSET = 14.0
        private const val FLIGHT = 0.6
        internal const val STILL_SECONDS = 10.0
        private const val LIGHTS_ON = 0.7
        private const val UNTOUCHED = -1f
        private const val EDGE = -2f
        private const val HUD_TEXT = 0xf4ecd0
        private const val HUD_ACCENT = 0xffc850
        private const val HUD_DIM = 0x3c5a78
        private const val HUD_SHADOW = 0x0a1424

        private fun housePixels(index: Int) = Route.house(index) * PIXELS_PER_METER

        internal fun groundY(world: Double): Double = HEIGHT - 27 + 3 * sin(world * 0.013) + 2 * sin(world * 0.031 + 1)
    }
}
