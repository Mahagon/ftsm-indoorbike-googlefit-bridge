package dev.frakw.ftmsbridge.game

import dev.frakw.ftmsbridge.data.WorkoutEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GhostTest {
    private val day = 86_400_000L

    @Test
    fun `first ride gets an easy ghost`() {
        assertEquals(500.0, ghostFor(emptyList(), 0, 0).distanceMeters, 0.0)
    }

    @Test
    fun `one outlier does not move the ghost`() {
        val usual = List(9) { ride(it, seconds = 120, meters = 600.0) }
        val withOutlier = usual + ride(9, seconds = 3_600, meters = 20_000.0)
        val now = 9 * HOUR + HOUR
        assertEquals(ghostFor(usual, 1, now), ghostFor(withOutlier, 1, now))
    }

    @Test
    fun `goal rises in one dimension at a time`() {
        val rides = List(10) { ride(it, seconds = 120, meters = 600.0) }
        val further = ghostFor(rides, rideNumber = 10, startedAtMillis = 10 * HOUR)
        val faster = ghostFor(rides, rideNumber = 11, startedAtMillis = 10 * HOUR)

        assertEquals(648.0, further.distanceMeters, 0.001)
        assertEquals(5.0, further.speedMps, 0.001)
        assertEquals(600.0, faster.distanceMeters, 0.001)
        assertEquals(5.25, faster.speedMps, 0.001)
    }

    @Test
    fun `goal drops after a break and more so after a long one`() {
        val rides = List(10) { ride(it, seconds = 120, meters = 600.0) }
        val goals = listOf(0L, 5L, 8L, 20L).map { ghostFor(rides, 10, 10 * HOUR + it * day).distanceMeters }
        assertEquals(goals.sortedDescending(), goals)
        assertTrue(goals[1] < 600)
        assertEquals(450.0, goals.last(), 0.001)
    }

    @Test
    fun `very short rides and old rides are ignored`() {
        val old = List(10) { ride(it, seconds = 600, meters = 9_000.0) }
        val recent = List(10) { ride(20 + it, seconds = 120, meters = 600.0) }
        val aborted = List(10) { ride(40 + it, seconds = 18, meters = 110.0) }
        assertEquals(600.0, ghostFor(old + recent + aborted, 1, 41 * HOUR).distanceMeters, 0.001)
    }

    @Test
    fun `ghost waits where it stops`() {
        val ghost = Ghost(100.0, 5.0)
        assertEquals(50.0, ghost.distanceAfter(10.0), 0.0)
        assertEquals(100.0, ghost.distanceAfter(500.0), 0.0)
    }

    private fun ride(index: Int, seconds: Long, meters: Double) = WorkoutEntity(
        id = "ride-$index",
        startedAtMillis = index * HOUR,
        endedAtMillis = index * HOUR + seconds * 1_000,
        distanceMeters = meters,
        state = WorkoutEntity.STATE_COMPLETE,
    )

    private companion object {
        const val HOUR = 3_600_000L
    }
}
