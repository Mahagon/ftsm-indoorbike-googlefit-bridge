package dev.frakw.ftmsbridge.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Where things stand along the journey, in metres from its very beginning. */
internal object Route {
    const val METERS_PER_LANDSCAPE = 1_000.0
    const val METERS_PER_HOUSE = 250.0
    const val FIRST_HOUSE = 125.0

    fun house(index: Int): Double = FIRST_HOUSE + index * METERS_PER_HOUSE

    fun housesPassed(journeyMeters: Double): Int = max(0, floor((journeyMeters - FIRST_HOUSE) / METERS_PER_HOUSE).toInt() + 1)

    fun landscape(journeyMeters: Double): Int = floor(journeyMeters / METERS_PER_LANDSCAPE).toInt()
}

data class CourierRide(val id: String, val journeyStartMeters: Double, val ghost: Ghost)

/** What the bike reports right now. */
internal class BikeInput(
    val distanceMeters: Double,
    val elapsedSeconds: Double,
    val speedKph: Double? = null,
    val cadenceRpm: Double? = null,
    val powerWatts: Int? = null,
    val heartRateBpm: Int? = null,
)

/**
 * Turns bike measurements, which arrive about once per second, into smooth movement.
 * The measured distance always wins, so the game cannot drift away from the recorded workout.
 */
internal class CourierGame(val ride: CourierRide, input: BikeInput) {
    var time = 0.0
        private set
    var rideMeters = input.distanceMeters
        private set
    var speedMps = 0.0
        private set
    var lamp = 0.3
        private set
    var pedalAngle = 0.0
        private set

    /** Counts heartbeats, so the pixel heart beats at the measured pulse. */
    var heartbeats = 0.0
        private set
    var ghostMeters = ride.ghost.distanceAfter(input.elapsedSeconds)
        private set
    var passedGhostAt: Double? = if (input.distanceMeters >= ride.ghost.distanceMeters) LONG_AGO else null
        private set
    var deliveredAt = LONG_AGO
        private set
    var enteredLandscapeAt = 0.0
        private set
    var housesPassed = Route.housesPassed(ride.journeyStartMeters + input.distanceMeters)
        private set

    val journeyMeters get() = ride.journeyStartMeters + rideMeters
    val letters get() = housesPassed - Route.housesPassed(ride.journeyStartMeters)
    val landscape get() = Route.landscape(journeyMeters)
    val ghostWaiting get() = ghostMeters >= ride.ghost.distanceMeters

    fun step(seconds: Double, input: BikeInput) {
        time += seconds
        val follow = min(1.0, seconds * 2.5)
        speedMps += ((input.speedKph ?: 0.0) / 3.6 - speedMps) * follow
        lamp += (lampFor(input) - lamp) * follow

        val before = landscape
        val error = input.distanceMeters - rideMeters
        if (abs(error) > JUMP_METERS) {
            rideMeters = input.distanceMeters
            housesPassed = Route.housesPassed(journeyMeters)
        } else {
            val correction = if (speedMps > 0.3 || error > 5) error * 0.3 else 0.0
            rideMeters += max(0.0, speedMps + correction) * seconds
        }
        val turnsPerSecond = input.cadenceRpm?.div(60) ?: (speedMps / 5)
        pedalAngle += turnsPerSecond * 2 * PI * seconds
        heartbeats += (input.heartRateBpm ?: 0) / 60.0 * seconds
        ghostMeters = ride.ghost.distanceAfter(input.elapsedSeconds)

        if (passedGhostAt == null && rideMeters >= ride.ghost.distanceMeters) passedGhostAt = time
        if (landscape != before) enteredLandscapeAt = time
        val passed = Route.housesPassed(journeyMeters + THROW_METERS)
        if (passed > housesPassed) {
            housesPassed = passed
            deliveredAt = time
        }
    }

    private fun lampFor(input: BikeInput): Double {
        val effort = input.powerWatts?.div(170.0) ?: ((input.speedKph ?: 0.0) / 32)
        return (0.2 + 0.8 * effort).coerceIn(0.2, 1.0)
    }

    companion object {
        const val LONG_AGO = -1_000.0
        private const val JUMP_METERS = 60.0
        private const val THROW_METERS = 1.3
    }
}
