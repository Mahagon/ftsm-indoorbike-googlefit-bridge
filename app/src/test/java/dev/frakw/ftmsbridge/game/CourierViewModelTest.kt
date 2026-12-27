package dev.frakw.ftmsbridge.game

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.frakw.ftmsbridge.data.BridgeDatabase
import dev.frakw.ftmsbridge.data.WorkoutEntity
import dev.frakw.ftmsbridge.model.BridgeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CourierViewModelTest {
    private lateinit var database: BridgeDatabase
    private val bridge = MutableStateFlow(BridgeState())

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), BridgeDatabase::class.java).build()
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `ride continues the journey and ends with a summary`() = runBlocking<Unit> {
        val dao = database.workouts()
        dao.completeWorkout(workout("earlier", 0, 900.0))
        val model = CourierViewModel(dao, bridge)

        bridge.value = BridgeState(recordingId = "now", startedAt = Instant.ofEpochMilli(1_000_000))
        val ride = requireNotNull(withTimeout(5_000) { model.state.first { it.ride != null } }.ride)
        assertEquals(900.0, ride.journeyStartMeters, 0.0)
        assertEquals(Ghost(900.0, 5.25), ride.ghost)

        dao.completeWorkout(workout("now", 1_000_000, 1_000.0))
        bridge.value = BridgeState()
        val summary = requireNotNull(withTimeout(5_000) { model.state.first { it.summary != null } }.summary)
        assertTrue(summary.beatGhost)
        assertEquals(1_900.0, summary.journeyMeters, 0.0)
        assertEquals(4, summary.letters)
        assertEquals(100.0, summary.metersToNextLandscape, 0.001)
        assertEquals(2, summary.nextLandscape)

        model.dismissSummary()
        assertNull(model.state.value.summary)
    }

    @Test
    fun `discarded ride has no summary`() = runBlocking<Unit> {
        val model = CourierViewModel(database.workouts(), bridge)
        bridge.value = BridgeState(recordingId = "short", startedAt = Instant.EPOCH)
        withTimeout(5_000) { model.state.first { it.ride != null } }
        bridge.value = BridgeState()
        withTimeout(5_000) { model.state.first { it.ride == null } }
        assertNull(model.state.value.summary)
    }

    private fun workout(id: String, startedAt: Long, meters: Double) = WorkoutEntity(
        id = id,
        startedAtMillis = startedAt,
        endedAtMillis = startedAt + 180_000,
        distanceMeters = meters,
        state = WorkoutEntity.STATE_COMPLETE,
    )
}
