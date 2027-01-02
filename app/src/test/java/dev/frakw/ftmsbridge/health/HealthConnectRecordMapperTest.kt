package dev.frakw.ftmsbridge.health

import androidx.health.connect.client.records.CyclingPedalingCadenceRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.PowerRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import dev.frakw.ftmsbridge.data.SampleEntity
import dev.frakw.ftmsbridge.data.WorkoutEntity
import dev.frakw.ftmsbridge.data.WorkoutWithSamples
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class HealthConnectRecordMapperTest {
    private val start = Instant.parse("2026-08-18T12:00:00Z").toEpochMilli()
    private val mapper = HealthConnectRecordMapper(ZoneOffset.UTC)

    @Test
    fun mapsCompletedWorkoutAndAllSupportedSeries() {
        val records = mapper.map(workout(distance = 321.5, samples = listOf(sample(start + 1_000))))
        assertEquals(5, records.size)
        assertTrue(records.any { it is ExerciseSessionRecord })
        assertTrue(records.any { it is DistanceRecord })
        assertEquals(
            1,
            records
                .filterIsInstance<SpeedRecord>()
                .single()
                .samples.size,
        )
        assertEquals(
            1,
            records
                .filterIsInstance<CyclingPedalingCadenceRecord>()
                .single()
                .samples.size,
        )
        assertEquals(
            1,
            records
                .filterIsInstance<PowerRecord>()
                .single()
                .samples.size,
        )
        assertEquals(
            "ride-1:session",
            records
                .filterIsInstance<ExerciseSessionRecord>()
                .single()
                .metadata.clientRecordId,
        )
        assertEquals(
            ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY,
            records.filterIsInstance<ExerciseSessionRecord>().single().exerciseType,
        )
        assertTrue(records.all { it.metadata.clientRecordVersion == 4L })
        assertEquals(records.size, records.map { it.metadata.clientRecordId }.distinct().size)
    }

    @Test
    fun listsTheIdsOfAllRecordsForDeletion() {
        val ride = workout(distance = 900.0, samples = emptyList()).let {
            it.copy(
                workout = it.workout.copy(endedAtMillis = start + 180_000, caloriesKcal = 20.0),
                samples = (1..179).map { second -> sample(start + second * 1_000L).copy(sessionDistanceMeters = second * 5.0, heartRateBpm = 120) },
            )
        }
        val written = mapper.map(ride).groupBy({ it::class }, { it.metadata.clientRecordId })
        assertEquals(3, written.getValue(DistanceRecord::class).size)
        assertEquals(written, mapper.clientRecordIds(ride.workout))
    }

    @Test
    fun clipsSamplesOutsideWorkoutAndSortsRemainingSamples() {
        val records =
            mapper.map(
                workout(
                    samples =
                    listOf(
                        sample(start + 8_000),
                        sample(start - 1),
                        sample(start + 2_000),
                        sample(start + 10_001),
                    ),
                ),
            )
        val times =
            records
                .filterIsInstance<SpeedRecord>()
                .single()
                .samples
                .map { it.time.toEpochMilli() }
        assertEquals(listOf(start + 2_000, start + 8_000), times)
    }

    @Test
    fun omitsDistanceAndEmptyMetricSeries() {
        val records = mapper.map(workout(distance = 0.0, samples = emptyList()))
        assertEquals(1, records.size)
        assertTrue(records.single() is ExerciseSessionRecord)
        assertFalse(records.any { it is DistanceRecord })
        assertTrue((records.single() as ExerciseSessionRecord).laps.isEmpty())
    }

    @Test
    fun exportsTotalDistanceAsOneLapSpanningTheRide() {
        val session = mapper.map(workout(distance = 321.5)).filterIsInstance<ExerciseSessionRecord>().single()
        val lap = session.laps.single()
        assertEquals(session.startTime, lap.startTime)
        assertEquals(session.endTime, lap.endTime)
        assertEquals(321.5, requireNotNull(lap.length).inMeters, 0.001)
    }

    @Test
    fun exportsHeartRateWithinTheRangeHealthConnectAccepts() {
        val rates = listOf(null, 0, 1, 128, 300, 301)
        val samples = rates.mapIndexed { index, bpm -> sample(start + index * 1_000L).copy(heartRateBpm = bpm) }
        val heartRate = mapper.map(workout(samples = samples)).filterIsInstance<HeartRateRecord>().single()
        assertEquals(listOf(1L, 128L, 300L), heartRate.samples.map { it.beatsPerMinute })
        assertEquals(start + 2_000, heartRate.samples.first().time.toEpochMilli())
        assertEquals("ride-1:heart-rate", heartRate.metadata.clientRecordId)
    }

    @Test
    fun rejectsActiveWorkout() {
        val value = WorkoutWithSamples(WorkoutEntity("active", start), emptyList())
        assertThrows(IllegalArgumentException::class.java) { mapper.map(value) }
    }

    @Test
    fun splitsDistanceIntoMinuteIntervalsAndPreservesTotal() {
        val samples = listOf(
            sample(start + 30_000).copy(sessionDistanceMeters = 100.0),
            sample(start + 70_000).copy(sessionDistanceMeters = 250.0),
        )
        val value = WorkoutWithSamples(
            WorkoutEntity("ride-1", start, start + 120_000, 300.0, WorkoutEntity.STATE_COMPLETE),
            samples,
        )
        val distances = mapper.map(value).filterIsInstance<DistanceRecord>()
        assertEquals(2, distances.size)
        assertEquals(300.0, distances.sumOf { it.distance.inMeters }, 0.001)
        assertTrue(distances.zipWithNext().all { (first, second) -> first.endTime <= second.startTime })
    }

    @Test
    fun exportsReportedCaloriesWithLocalizedTitle() {
        val value = WorkoutWithSamples(
            WorkoutEntity(
                id = "ride-1",
                startedAtMillis = start,
                endedAtMillis = start + 10_000,
                state = WorkoutEntity.STATE_COMPLETE,
                caloriesKcal = 42.0,
            ),
            emptyList(),
        )
        val records = mapper.map(value, "Heimtrainer")
        assertEquals("Heimtrainer", records.filterIsInstance<ExerciseSessionRecord>().single().title)
        assertEquals(42.0, records.filterIsInstance<TotalCaloriesBurnedRecord>().single().energy.inKilocalories, 0.001)
    }

    private fun workout(
        distance: Double = 0.0,
        samples: List<SampleEntity> = emptyList(),
    ) = WorkoutWithSamples(
        WorkoutEntity("ride-1", start, start + 10_000, distance, WorkoutEntity.STATE_COMPLETE),
        samples,
    )

    private fun sample(timestamp: Long) = SampleEntity("ride-1", timestamp, 25.0, 80.0, 180, 100)
}
