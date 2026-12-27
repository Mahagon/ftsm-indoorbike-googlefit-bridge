package dev.frakw.ftmsbridge.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.frakw.ftmsbridge.data.JourneyEntity
import dev.frakw.ftmsbridge.data.WorkoutDao
import dev.frakw.ftmsbridge.data.WorkoutEntity
import dev.frakw.ftmsbridge.model.BridgeState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class CourierSummary(
    val rideMeters: Double,
    val journeyMeters: Double,
    val letters: Int,
    val ghost: Ghost,
) {
    val beatGhost: Boolean get() = rideMeters >= ghost.distanceMeters
    val metersToNextLandscape: Double get() = Route.METERS_PER_LANDSCAPE - journeyMeters % Route.METERS_PER_LANDSCAPE
    val nextLandscape: Int get() = Route.landscape(journeyMeters) + 1
}

data class CourierState(val ride: CourierRide? = null, val summary: CourierSummary? = null)

/** Prepares the ghost when a workout starts and the summary when it has been saved. */
class CourierViewModel(private val dao: WorkoutDao, bridge: Flow<BridgeState>) : ViewModel() {
    private val mutableState = MutableStateFlow(CourierState())
    val state: StateFlow<CourierState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            bridge
                .map { state -> state.recordingId?.let { it to (state.startedAt?.toEpochMilli() ?: 0L) } }
                .distinctUntilChanged()
                .collect { recording ->
                    mutableState.value = if (recording == null) finished() else started(recording.first, recording.second)
                }
        }
    }

    fun dismissSummary() {
        mutableState.value = mutableState.value.copy(summary = null)
    }

    private suspend fun started(id: String, startedAtMillis: Long): CourierState {
        val journey = dao.journey() ?: JourneyEntity()
        val ghost = ghostFor(dao.latestCompletedWorkouts(HISTORY_SIZE), journey.rides, startedAtMillis)
        return CourierState(ride = CourierRide(id, journey.distanceMeters, ghost))
    }

    /** Rides that were too short are discarded by the recorder and get no summary. */
    private suspend fun finished(): CourierState {
        val ride = mutableState.value.ride ?: return mutableState.value
        val workout = dao.workout(ride.id)?.workout?.takeIf { it.state == WorkoutEntity.STATE_COMPLETE } ?: return CourierState()
        val journeyMeters = ride.journeyStartMeters + workout.distanceMeters
        return CourierState(
            summary = CourierSummary(
                rideMeters = workout.distanceMeters,
                journeyMeters = journeyMeters,
                letters = Route.housesPassed(journeyMeters) - Route.housesPassed(ride.journeyStartMeters),
                ghost = ride.ghost,
            ),
        )
    }

    private companion object {
        const val HISTORY_SIZE = 30
    }
}
