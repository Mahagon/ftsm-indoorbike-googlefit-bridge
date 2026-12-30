package dev.frakw.ftmsbridge.progress

import dev.frakw.ftmsbridge.data.WorkoutEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

data class RideTotals(val rides: Int = 0, val meters: Double = 0.0, val seconds: Long = 0)

data class PeriodTotals(val start: LocalDate, val totals: RideTotals)

data class PersonalBest(val workoutId: String, val startedAtMillis: Long, val value: Double)

data class RideProgress(
    val firstRide: LocalDate,
    val thisYear: RideTotals,
    val allTime: RideTotals,
    /** Oldest first, including weeks without a ride. The last one is the current week. */
    val weeks: List<PeriodTotals>,
    val months: List<PeriodTotals>,
    val longestMeters: PersonalBest?,
    val longestSeconds: PersonalBest?,
    val fastestKph: PersonalBest?,
    val strongestWatts: PersonalBest?,
)

/** Returns null as long as there are no finished rides. */
internal fun rideProgress(
    workouts: List<WorkoutEntity>,
    today: LocalDate,
    zone: ZoneId,
    firstDayOfWeek: DayOfWeek,
): RideProgress? {
    if (workouts.isEmpty()) return null
    val byDay = workouts.groupBy { Instant.ofEpochMilli(it.startedAtMillis).atZone(zone).toLocalDate() }

    fun totals(start: LocalDate, end: LocalDate) = byDay.filterKeys { it >= start && it < end }.values.flatten().totals()

    val week = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
    val month = today.withDayOfMonth(1)
    val year = today.withDayOfYear(1)
    // A short sprint would beat every real ride in the averages.
    val steady = workouts.filter { it.durationSeconds() >= SHORTEST_STEADY_RIDE_SECONDS }
    return RideProgress(
        firstRide = byDay.keys.min(),
        thisYear = totals(year, year.plusYears(1)),
        allTime = workouts.totals(),
        weeks = (PERIODS - 1L downTo 0L).map { ago -> week.minusWeeks(ago).let { PeriodTotals(it, totals(it, it.plusWeeks(1))) } },
        months = (PERIODS - 1L downTo 0L).map { ago -> month.minusMonths(ago).let { PeriodTotals(it, totals(it, it.plusMonths(1))) } },
        longestMeters = workouts.best { it.distanceMeters },
        longestSeconds = workouts.best { it.durationSeconds().toDouble() },
        fastestKph = steady.best { it.distanceMeters / it.durationSeconds() * 3.6 },
        strongestWatts = steady.best { it.powerWatts?.average },
    )
}

private fun List<WorkoutEntity>.totals() = RideTotals(size, sumOf { it.distanceMeters }, sumOf { it.durationSeconds() })

/** The first ride to reach a value keeps the record. */
private fun List<WorkoutEntity>.best(value: (WorkoutEntity) -> Double?): PersonalBest? = sortedBy { it.startedAtMillis }
    .mapNotNull { ride -> value(ride)?.takeIf { it > 0 }?.let { PersonalBest(ride.id, ride.startedAtMillis, it) } }
    .maxByOrNull { it.value }

private fun WorkoutEntity.durationSeconds(): Long = ((endedAtMillis ?: startedAtMillis) - startedAtMillis).coerceAtLeast(0) / 1_000

internal const val PERIODS = 12
internal const val SHORTEST_STEADY_RIDE_SECONDS = 300L
