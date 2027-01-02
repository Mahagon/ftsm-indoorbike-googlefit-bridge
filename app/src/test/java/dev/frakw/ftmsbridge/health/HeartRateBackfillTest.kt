package dev.frakw.ftmsbridge.health

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.frakw.ftmsbridge.data.BridgeDatabase
import dev.frakw.ftmsbridge.data.SampleEntity
import dev.frakw.ftmsbridge.data.WorkoutEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HeartRateBackfillTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room.inMemoryDatabaseBuilder(context, BridgeDatabase::class.java).allowMainThreadQueries().build()
    private val dao = database.workouts()
    private val backfill = HeartRateBackfill(context.getSharedPreferences("backfill-test", Context.MODE_PRIVATE), dao)

    @Before
    fun addRides() = runTest {
        addRide("with-heart-rate", heartRate = 130)
        addRide("without-heart-rate", heartRate = null)
        dao.upsertWorkout(ride("samples-removed"))
        dao.upsertWorkout(WorkoutEntity("active", 9_000, synced = true))
        dao.upsertSample(SampleEntity("active", 9_500, 20.0, 80.0, 150, 10, heartRateBpm = 130))
    }

    @After
    fun closeDatabase() = database.close()

    @Test
    fun `queues only finished rides that still have their heart rate`() = runTest {
        backfill.update(heartRateAllowed = true)
        assertEquals(listOf("with-heart-rate"), pending())
        assertEquals(true, dao.workout("active")?.workout?.synced)
    }

    @Test
    fun `queues once per permission grant`() = runTest {
        backfill.update(heartRateAllowed = false)
        assertEquals(emptyList<String>(), pending())

        backfill.update(heartRateAllowed = true)
        dao.markSynced("with-heart-rate")
        backfill.update(heartRateAllowed = true)
        assertEquals(emptyList<String>(), pending())

        backfill.update(heartRateAllowed = false)
        backfill.update(heartRateAllowed = true)
        assertEquals(listOf("with-heart-rate"), pending())
    }

    private suspend fun pending() = dao.pendingSync().map { it.id }

    private suspend fun addRide(id: String, heartRate: Int?) {
        dao.upsertWorkout(ride(id))
        dao.upsertSample(SampleEntity(id, 1_500, 20.0, 80.0, 150, 10, heartRateBpm = heartRate))
    }

    private fun ride(id: String) = WorkoutEntity(id, 1_000, 2_000, state = WorkoutEntity.STATE_COMPLETE, synced = true)
}
