package dev.frakw.ftmsbridge.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.frakw.ftmsbridge.data.MetricSummary
import dev.frakw.ftmsbridge.data.WorkoutDao
import dev.frakw.ftmsbridge.data.WorkoutEntity
import dev.frakw.ftmsbridge.data.WorkoutWithSamples
import dev.frakw.ftmsbridge.health.HealthConnectVerification
import dev.frakw.ftmsbridge.health.HealthConnectWorkoutVerifier
import dev.frakw.ftmsbridge.health.WorkoutDeletion
import dev.frakw.ftmsbridge.metrics.MetricSeries
import dev.frakw.ftmsbridge.metrics.metricSnapshot
import dev.frakw.ftmsbridge.progress.RideProgress
import dev.frakw.ftmsbridge.progress.rideProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

data class WorkoutPage(
    val workouts: List<WorkoutEntity> = emptyList(),
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
)

internal fun List<WorkoutEntity>.toPage(limit: Int) = WorkoutPage(take(limit), size > limit, isLoading = false)

data class WorkoutDetails(
    val workout: WorkoutEntity,
    val hasSamples: Boolean,
    val speedKph: MetricSeries?,
    val cadenceRpm: MetricSeries?,
    val powerWatts: MetricSeries?,
    val heartRateBpm: MetricSeries?,
) {
    val hasMetrics: Boolean get() = listOf(speedKph, cadenceRpm, powerWatts, heartRateBpm).any { it != null }
}

internal fun WorkoutWithSamples.toDetails(): WorkoutDetails {
    val metrics = samples.metricSnapshot()
    return WorkoutDetails(
        workout = workout,
        hasSamples = samples.isNotEmpty(),
        speedKph = metrics.speedKph ?: workout.speedKph?.toSeries(),
        cadenceRpm = metrics.cadenceRpm ?: workout.cadenceRpm?.toSeries(),
        powerWatts = metrics.powerWatts ?: workout.powerWatts?.toSeries(),
        heartRateBpm = metrics.heartRateBpm ?: workout.heartRateBpm?.toSeries(),
    )
}

/** Without points there is no chart, but the average and maximum can still be shown. */
private fun MetricSummary.toSeries() = MetricSeries(average, maximum, points = emptyList())

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val dao: WorkoutDao,
    private val healthVerifier: HealthConnectWorkoutVerifier,
    private val deletion: WorkoutDeletion,
) : ViewModel() {
    private val requested = MutableStateFlow(PAGE_SIZE)

    val page: StateFlow<WorkoutPage> = requested
        .flatMapLatest { limit ->
            dao.completedWorkouts(limit + 1).map { rows ->
                rows.toPage(limit)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkoutPage())

    val progress: StateFlow<RideProgress?> = dao.completedWorkouts(Int.MAX_VALUE)
        .map { rides -> rideProgress(rides, LocalDate.now(), ZoneId.systemDefault(), WeekFields.of(Locale.getDefault()).firstDayOfWeek) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val mutableHealthVerification = MutableStateFlow<HealthVerificationState>(HealthVerificationState.Idle)
    val healthVerification: StateFlow<HealthVerificationState> = mutableHealthVerification

    private val mutableDeletion = MutableStateFlow(DeletionState.IDLE)
    val deletionState: StateFlow<DeletionState> = mutableDeletion

    fun loadMore() {
        if (page.value.hasMore) requested.value += PAGE_SIZE
    }

    fun details(id: String): Flow<WorkoutDetails?> = dao.observeCompletedWorkout(id).map { it?.toDetails() }

    fun delete(id: String) = runDeletion { if (deletion.delete(id)) DeletionState.DELETED else DeletionState.HEALTH_CONNECT_FAILED }

    fun deleteOnlyInApp(id: String) = runDeletion {
        deletion.deleteOnlyInApp(id)
        DeletionState.DELETED
    }

    fun resetDeletion() {
        mutableDeletion.value = DeletionState.IDLE
    }

    private fun runDeletion(delete: suspend () -> DeletionState) {
        if (mutableDeletion.value == DeletionState.DELETING) return
        mutableDeletion.value = DeletionState.DELETING
        viewModelScope.launch { mutableDeletion.value = delete() }
    }

    fun verifyHealthConnect(id: String) {
        mutableHealthVerification.value = HealthVerificationState.Loading(id)
        viewModelScope.launch {
            try {
                val workout = dao.workout(id) ?: error("Workout is no longer available")
                mutableHealthVerification.value = HealthVerificationState.Result(id, healthVerifier.verify(workout))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                mutableHealthVerification.value =
                    HealthVerificationState.Error(id, error.message ?: error.javaClass.simpleName)
            }
        }
    }

    companion object {
        internal const val PAGE_SIZE = 20
    }
}

enum class DeletionState { IDLE, DELETING, HEALTH_CONNECT_FAILED, DELETED }

sealed interface HealthVerificationState {
    data object Idle : HealthVerificationState

    data class Loading(val workoutId: String) : HealthVerificationState

    data class Result(
        val workoutId: String,
        val verification: HealthConnectVerification,
    ) : HealthVerificationState

    data class Error(
        val workoutId: String,
        val message: String,
    ) : HealthVerificationState
}
