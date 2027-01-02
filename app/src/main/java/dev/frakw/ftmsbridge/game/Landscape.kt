package dev.frakw.ftmsbridge.game

import androidx.annotation.StringRes
import dev.frakw.ftmsbridge.game.landscape.BambooGrove
import dev.frakw.ftmsbridge.game.landscape.CandyLand
import dev.frakw.ftmsbridge.game.landscape.CherryGarden
import dev.frakw.ftmsbridge.game.landscape.ClockworkTown
import dev.frakw.ftmsbridge.game.landscape.CloudIslands
import dev.frakw.ftmsbridge.game.landscape.CoralReef
import dev.frakw.ftmsbridge.game.landscape.CrystalCave
import dev.frakw.ftmsbridge.game.landscape.DragonCastle
import dev.frakw.ftmsbridge.game.landscape.EmberMountain
import dev.frakw.ftmsbridge.game.landscape.Fairground
import dev.frakw.ftmsbridge.game.landscape.FrostPass
import dev.frakw.ftmsbridge.game.landscape.JungleTemple
import dev.frakw.ftmsbridge.game.landscape.LanternCity
import dev.frakw.ftmsbridge.game.landscape.MoonlitForest
import dev.frakw.ftmsbridge.game.landscape.MushroomHollow
import dev.frakw.ftmsbridge.game.landscape.PumpkinField
import dev.frakw.ftmsbridge.game.landscape.PyramidDesert
import dev.frakw.ftmsbridge.game.landscape.RedCanyon
import dev.frakw.ftmsbridge.game.landscape.RuneMoor
import dev.frakw.ftmsbridge.game.landscape.Savanna
import dev.frakw.ftmsbridge.game.landscape.SilverLake
import dev.frakw.ftmsbridge.game.landscape.StarPort
import dev.frakw.ftmsbridge.game.landscape.WhaleCoast
import dev.frakw.ftmsbridge.game.landscape.WindmillFields

internal class Ambient(val red: Double, val green: Double, val blue: Double) {
    fun towards(other: Ambient, amount: Double) = Ambient(
        red + (other.red - red) * amount,
        green + (other.green - green) * amount,
        blue + (other.blue - blue) * amount,
    )
}

internal class GroundPalette(val grass: Int, val path: Int, val pebble: Int, val soil: Int)

internal class HousePalette(val wall: Int, val roof: Int, val trim: Int, val door: Int)

/** [camera] is the left edge of the screen in world pixels. [newGround] is true once the ghost is behind the rider. */
internal class View(val camera: Double, val time: Double, val newGround: Boolean)

/**
 * One kilometre of scenery. To add a level, implement this interface and append it to [LANDSCAPES].
 * Everything is drawn from the cell seed, the camera and the time, so a landscape holds no state.
 */
internal interface Landscape {
    @get:StringRes
    val nameRes: Int
    val ambient: Ambient
    val ground: GroundPalette
    val house: HousePalette

    /** Colour of the blurred grass in front of the camera. */
    val foreground: Int

    /** Colour of lying snow, or null where there is none. */
    val snow: Int? get() = null

    fun backdrop(screen: PixelScreen, view: View)

    /** Ordinary scenery beside the path. */
    fun plant(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double)

    /** Glowing scenery that only grows beyond the ghost. */
    fun wonder(screen: PixelScreen, x: Double, y: Double, seed: Int, time: Double)

    fun weather(screen: PixelScreen, view: View, strength: Double) = Unit
}

/** Order of the journey. It starts again from the top after the last one. */
internal val LANDSCAPES: List<Landscape> = listOf(
    MoonlitForest,
    SilverLake,
    WindmillFields,
    FrostPass,
    RedCanyon,
    WhaleCoast,
    CherryGarden,
    LanternCity,
    EmberMountain,
    RuneMoor,
    CrystalCave,
    CloudIslands,
    MushroomHollow,
    Savanna,
    CoralReef,
    PumpkinField,
    BambooGrove,
    Fairground,
    PyramidDesert,
    JungleTemple,
    ClockworkTown,
    CandyLand,
    DragonCastle,
    StarPort,
)

internal fun landscapeAt(kilometre: Int): Landscape = LANDSCAPES[Math.floorMod(kilometre, LANDSCAPES.size)]
