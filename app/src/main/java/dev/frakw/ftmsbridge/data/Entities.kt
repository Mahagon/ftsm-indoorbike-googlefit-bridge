package dev.frakw.ftmsbridge.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import dev.frakw.ftmsbridge.model.WorkoutTarget

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val startedAtMillis: Long,
    val endedAtMillis: Long? = null,
    val distanceMeters: Double = 0.0,
    val state: String = STATE_ACTIVE,
    val synced: Boolean = false,
    val syncError: String? = null,
    val targetDurationSeconds: Long? = null,
    val targetDistanceMeters: Double? = null,
    val caloriesKcal: Double? = null,
) {
    companion object {
        const val STATE_ACTIVE = "ACTIVE"
        const val STATE_COMPLETE = "COMPLETE"
    }
}

fun WorkoutEntity.target(): WorkoutTarget? = when {
    targetDurationSeconds != null -> WorkoutTarget.Duration(targetDurationSeconds)
    targetDistanceMeters != null -> WorkoutTarget.Distance(targetDistanceMeters)
    else -> null
}

@Entity(
    tableName = "samples",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutId")],
    primaryKeys = ["workoutId", "timestampMillis"],
)
data class SampleEntity(
    val workoutId: String,
    val timestampMillis: Long,
    val speedKph: Double?,
    val cadenceRpm: Double?,
    val powerWatts: Int?,
    val bikeDistanceMeters: Long?,
    val sessionDistanceMeters: Double? = null,
    val bikeEnergyKcal: Int? = null,
    val sessionEnergyKcal: Double? = null,
    val heartRateBpm: Int? = null,
)

/** Progress of the game. It outlives the workouts, which retention may delete. */
@Entity(tableName = "journey")
data class JourneyEntity(
    @PrimaryKey val id: Int = ONLY_ID,
    val distanceMeters: Double = 0.0,
    val rides: Int = 0,
) {
    companion object {
        const val ONLY_ID = 1
    }
}

data class WorkoutWithSamples(
    @androidx.room.Embedded val workout: WorkoutEntity,
    @androidx.room.Relation(parentColumn = "id", entityColumn = "workoutId")
    val samples: List<SampleEntity>,
)
