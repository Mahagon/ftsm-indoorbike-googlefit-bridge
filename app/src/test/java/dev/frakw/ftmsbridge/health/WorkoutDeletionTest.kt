package dev.frakw.ftmsbridge.health

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.frakw.ftmsbridge.data.BridgeDatabase
import dev.frakw.ftmsbridge.data.WorkoutEntity
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutDeletionTest {
    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), BridgeDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val dao = database.workouts()
    private val health = FakeHealth()
    private val lock = Mutex()
    private val deletion = WorkoutDeletion(dao, health, lock)

    @After
    fun closeDatabase() = database.close()

    @Test
    fun `removes the workout from Health Connect and the app`() = runTest {
        dao.upsertWorkout(ride(synced = true))
        assertTrue(deletion.delete("ride"))
        assertEquals(listOf("ride"), health.removed)
        assertNull(dao.workout("ride"))
    }

    @Test
    fun `keeps the workout when Health Connect fails`() = runTest {
        dao.upsertWorkout(ride(synced = true))
        health.failure = IllegalStateException("not available")
        assertFalse(deletion.delete("ride"))
        assertNotNull(dao.workout("ride"))

        deletion.deleteOnlyInApp("ride")
        assertNull(dao.workout("ride"))
    }

    @Test
    fun `needs access only for a workout that was saved to Health Connect`() = runTest {
        health.granted = false
        dao.upsertWorkout(ride(synced = true))
        assertFalse(deletion.delete("ride"))
        dao.upsertWorkout(ride(synced = false))
        assertTrue(deletion.delete("ride"))
        assertEquals(emptyList<String>(), health.removed)
    }

    @Test
    fun `waits for an export that is under way`() = runTest {
        dao.upsertWorkout(ride(synced = false))
        lock.lock()
        val deleted = async { deletion.delete("ride") }
        testScheduler.runCurrent()
        assertNotNull(dao.workout("ride"))
        lock.unlock()
        assertTrue(deleted.await())
        assertNull(dao.workout("ride"))
    }

    private fun ride(synced: Boolean) = WorkoutEntity("ride", 1_000, 61_000, state = WorkoutEntity.STATE_COMPLETE, synced = synced)

    private class FakeHealth : HealthConnectWorkoutRemover {
        var granted = true
        var failure: Exception? = null
        val removed = mutableListOf<String>()

        override suspend fun hasPermissions() = granted

        override suspend fun remove(workout: WorkoutEntity) {
            failure?.let { throw it }
            removed += workout.id
        }
    }
}
