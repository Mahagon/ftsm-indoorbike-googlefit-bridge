package dev.frakw.ftmsbridge.progress

import dev.frakw.ftmsbridge.data.MetricSummary
import dev.frakw.ftmsbridge.data.WorkoutEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class RideProgressTest {
    private val berlin = ZoneId.of("Europe/Berlin")

    /** A Wednesday. */
    private val today = LocalDate.of(2026, 12, 30)

    @Test
    fun `nothing to show without rides`() = assertNull(progress())

    @Test
    fun `weeks start on the day the region uses`() {
        val sunday = ride("sunday", "2026-12-27T10:00")
        assertEquals(0, requireNotNull(progress(sunday)).weeks.last().totals.rides)
        assertEquals(1, requireNotNull(progress(sunday, firstDay = DayOfWeek.SUNDAY)).weeks.last().totals.rides)
    }

    @Test
    fun `periods include empty ones and end with the current one`() {
        val value = requireNotNull(progress(ride("now", "2026-12-30T08:00"), ride("before", "2026-12-15T08:00", meters = 3_000.0)))
        assertEquals(PERIODS, value.weeks.size)
        assertEquals(LocalDate.of(2026, 12, 28), value.weeks.last().start)
        assertEquals(listOf(3_000.0, 0.0, 5_000.0), value.weeks.takeLast(3).map { it.totals.meters })
        assertEquals(LocalDate.of(2026, 1, 1), value.months.first().start)
        assertEquals(RideTotals(2, 8_000.0, 1_200), value.months.last().totals)
    }

    @Test
    fun `a ride counts for the local day it started on`() {
        val newYearsEve = ride("party", "2025-12-31T23:55")
        val value = requireNotNull(progress(newYearsEve, ride("new", "2026-01-01T00:05")))
        assertEquals(1, value.thisYear.rides)
        assertEquals(2, value.allTime.rides)
        assertEquals(LocalDate.of(2025, 12, 31), value.firstRide)
    }

    @Test
    fun `bests ignore sprints for averages and keep the first record`() {
        val value = requireNotNull(
            progress(
                ride("tie", "2026-12-03T08:00", meters = 5_000.0, watts = 150.0),
                ride("first", "2026-12-01T08:00", meters = 5_000.0, watts = 150.0),
                ride("sprint", "2026-12-02T08:00", minutes = 1, meters = 900.0, watts = 600.0),
                ride("long", "2026-12-04T08:00", minutes = 40, meters = 4_000.0),
            ),
        )
        assertEquals("first", value.longestMeters?.workoutId)
        assertEquals("long", value.longestSeconds?.workoutId)
        assertEquals("first", value.fastestKph?.workoutId)
        assertEquals(30.0, value.fastestKph?.value ?: 0.0, 0.001)
        assertEquals(150.0, value.strongestWatts?.value ?: 0.0, 0.001)
    }

    @Test
    fun `no best for something the bike does not measure`() {
        assertNull(requireNotNull(progress(ride("ride", "2026-12-01T08:00"))).strongestWatts)
    }

    private fun progress(vararg rides: WorkoutEntity, firstDay: DayOfWeek = DayOfWeek.MONDAY) = rideProgress(rides.toList(), today, berlin, firstDay)

    private fun ride(id: String, start: String, minutes: Int = 10, meters: Double = 5_000.0, watts: Double? = null): WorkoutEntity {
        val startedAt = LocalDateTime.parse(start).atZone(berlin).toInstant().toEpochMilli()
        return WorkoutEntity(
            id = id,
            startedAtMillis = startedAt,
            endedAtMillis = startedAt + minutes * 60_000L,
            distanceMeters = meters,
            state = WorkoutEntity.STATE_COMPLETE,
            powerWatts = watts?.let { MetricSummary(it, it) },
        )
    }
}
