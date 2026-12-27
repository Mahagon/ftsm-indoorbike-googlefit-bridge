package dev.frakw.ftmsbridge.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    /** Stores the finished workout and moves the journey on in one step, so a ride is never counted twice or lost. */
    @Transaction
    suspend fun completeWorkout(workout: WorkoutEntity) {
        upsertWorkout(workout)
        advanceJourney(workout.distanceMeters)
    }

    @Query(
        """
        INSERT INTO journey (id, distanceMeters, rides) VALUES (1, :meters, 1)
        ON CONFLICT(id) DO UPDATE SET distanceMeters = distanceMeters + :meters, rides = rides + 1
        """,
    )
    suspend fun advanceJourney(meters: Double)

    @Query("SELECT * FROM journey WHERE id = 1")
    suspend fun journey(): JourneyEntity?

    @Query("SELECT * FROM workouts WHERE state = 'COMPLETE' ORDER BY startedAtMillis DESC LIMIT :limit")
    suspend fun latestCompletedWorkouts(limit: Int): List<WorkoutEntity>

    @Upsert
    suspend fun upsertWorkout(workout: WorkoutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSample(sample: SampleEntity)

    @Query("SELECT * FROM workouts WHERE state = 'ACTIVE' ORDER BY startedAtMillis DESC LIMIT 1")
    suspend fun activeWorkout(): WorkoutEntity?

    @Query("SELECT MAX(timestampMillis) FROM samples WHERE workoutId = :workoutId")
    suspend fun latestSampleTimestamp(workoutId: String): Long?

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :id")
    suspend fun workout(id: String): WorkoutWithSamples?

    @Query("SELECT * FROM workouts WHERE state = 'COMPLETE' ORDER BY startedAtMillis DESC LIMIT :limit")
    fun completedWorkouts(limit: Int): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts WHERE state = 'COMPLETE' ORDER BY startedAtMillis")
    suspend fun completedWorkoutsForRetention(): List<WorkoutEntity>

    @Query("DELETE FROM workouts WHERE id = :id AND state = 'COMPLETE'")
    suspend fun deleteCompletedWorkout(id: String): Int

    @Query("DELETE FROM workouts WHERE id = :id AND state = 'ACTIVE'")
    suspend fun deleteActiveWorkout(id: String): Int

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :id AND state = 'COMPLETE'")
    fun observeCompletedWorkout(id: String): Flow<WorkoutWithSamples?>

    @Query("SELECT * FROM workouts WHERE state = 'COMPLETE' AND synced = 0 ORDER BY startedAtMillis")
    suspend fun pendingSync(): List<WorkoutEntity>

    @Query("UPDATE workouts SET synced = 1, syncError = NULL WHERE id = :id")
    suspend fun markSynced(id: String)

    @Query("UPDATE workouts SET syncError = :message WHERE id = :id")
    suspend fun markSyncFailed(
        id: String,
        message: String,
    )
}
