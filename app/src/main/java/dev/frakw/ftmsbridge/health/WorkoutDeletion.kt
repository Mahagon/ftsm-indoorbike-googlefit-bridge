package dev.frakw.ftmsbridge.health

import dev.frakw.ftmsbridge.data.WorkoutDao
import dev.frakw.ftmsbridge.data.WorkoutEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface HealthConnectWorkoutRemover {
    suspend fun hasPermissions(): Boolean

    suspend fun remove(workout: WorkoutEntity)
}

/**
 * Deletes a finished workout from Health Connect and then from the app. In this order a failure leaves the workout in
 * the history, where the user can try again.
 *
 * The [exportLock] keeps an export that is under way from writing the workout back.
 */
class WorkoutDeletion(
    private val dao: WorkoutDao,
    private val health: HealthConnectWorkoutRemover,
    private val exportLock: Mutex,
) {
    /** Returns false if Health Connect still has the workout. Nothing is deleted then. */
    suspend fun delete(id: String): Boolean = exportLock.withLock {
        val workout = dao.workout(id)?.workout ?: return@withLock true
        if (!removeFromHealthConnect(workout)) return@withLock false
        dao.deleteCompletedWorkout(id)
        true
    }

    suspend fun deleteOnlyInApp(id: String) {
        exportLock.withLock { dao.deleteCompletedWorkout(id) }
    }

    private suspend fun removeFromHealthConnect(workout: WorkoutEntity): Boolean = try {
        if (health.hasPermissions()) {
            health.remove(workout)
            true
        } else {
            // Without access, a workout that was never saved cannot be there.
            !workout.synced
        }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        false
    }
}
