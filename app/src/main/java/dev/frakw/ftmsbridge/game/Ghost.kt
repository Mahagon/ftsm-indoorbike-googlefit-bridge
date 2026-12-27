package dev.frakw.ftmsbridge.game

import dev.frakw.ftmsbridge.data.WorkoutEntity

/** The rival: it rides at a steady [speedMps] and stops after [distanceMeters]. */
data class Ghost(val distanceMeters: Double, val speedMps: Double) {
    fun distanceAfter(seconds: Double): Double = (speedMps * seconds).coerceIn(0.0, distanceMeters)
}

/**
 * Builds the ghost from the [history] of completed rides.
 *
 * It starts from the median of the last rides, so a single good or bad day hardly moves it. The goal is raised in one
 * dimension at a time: further on even [rideNumber]s, faster on odd ones. After a break it is lowered instead.
 */
internal fun ghostFor(history: List<WorkoutEntity>, rideNumber: Int, startedAtMillis: Long): Ghost {
    val rides = history
        .filter { it.durationSeconds() >= SHORTEST_RIDE_SECONDS && it.distanceMeters >= SHORTEST_RIDE_METERS }
        .sortedByDescending { it.startedAtMillis }
        .take(RIDES_CONSIDERED)
    if (rides.isEmpty()) return FIRST_GHOST

    val distance = rides.map { it.distanceMeters }.median()
    val speed = rides.map { it.distanceMeters / it.durationSeconds() }.median()
    val restDays = (startedAtMillis - (rides.first().endedAtMillis ?: startedAtMillis)) / MILLIS_PER_DAY
    return when {
        restDays >= 14 -> Ghost(distance * 0.75, speed * 0.95)
        restDays >= 7 -> Ghost(distance * 0.85, speed * 0.95)
        restDays >= 4 -> Ghost(distance * 0.93, speed)
        rideNumber % 2 == 0 -> Ghost(distance * 1.08, speed)
        else -> Ghost(distance, speed * 1.05)
    }
}

private fun WorkoutEntity.durationSeconds(): Double = ((endedAtMillis ?: startedAtMillis) - startedAtMillis) / 1_000.0

private fun List<Double>.median(): Double {
    val sorted = sorted()
    val middle = size / 2
    return if (size % 2 == 0) (sorted[middle - 1] + sorted[middle]) / 2 else sorted[middle]
}

private const val RIDES_CONSIDERED = 10
private const val SHORTEST_RIDE_SECONDS = 30.0
private const val SHORTEST_RIDE_METERS = 50.0
private const val MILLIS_PER_DAY = 86_400_000L
private val FIRST_GHOST = Ghost(distanceMeters = 500.0, speedMps = 15 / 3.6)
