package dev.frakw.ftmsbridge

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.frakw.ftmsbridge.data.SampleEntity
import dev.frakw.ftmsbridge.data.WorkoutEntity
import dev.frakw.ftmsbridge.data.WorkoutWithSamples
import dev.frakw.ftmsbridge.health.HealthConnectVerificationIssue
import dev.frakw.ftmsbridge.health.HealthConnectWorkoutWriter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/** Checks against the real Health Connect that deleting a ride removes that ride and nothing else. */
@RunWith(AndroidJUnit4::class)
class HealthConnectInstrumentedTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val health = HealthConnectWorkoutWriter(instrumentation.targetContext)

    @Before
    fun allowAccess() = health.requestedPermissions.forEach {
        instrumentation.uiAutomation.grantRuntimePermission(instrumentation.targetContext.packageName, it)
    }

    @Test
    fun removesOneRideAndKeepsTheNext() = runBlocking {
        val now = System.currentTimeMillis()
        val first = ride("test-first", now - 600_000)
        val second = ride("test-second", now - 400_000)
        health.write(first)
        health.write(second)
        assertTrue(health.verify(first).verified)
        assertEquals(179, heartRates(first.workout))

        health.remove(first.workout)

        val removed = health.verify(first)
        assertEquals(
            listOf(
                HealthConnectVerificationIssue.SESSION_MISSING,
                HealthConnectVerificationIssue.DISTANCE_MISSING,
                HealthConnectVerificationIssue.DISTANCE_TOTAL_MISMATCH,
            ),
            removed.issues,
        )
        assertEquals(0, removed.distanceRecordCount)
        assertEquals(0, heartRates(first.workout))
        assertEquals(179, heartRates(second.workout))
        assertTrue(health.verify(second).verified)

        // Nothing is left of it, which must not be an error.
        health.remove(first.workout)
        health.remove(second.workout)
    }

    private suspend fun heartRates(workout: WorkoutEntity): Int {
        val context = instrumentation.targetContext
        val request = ReadRecordsRequest(
            HeartRateRecord::class,
            TimeRangeFilter.between(Instant.ofEpochMilli(workout.startedAtMillis), Instant.ofEpochMilli(requireNotNull(workout.endedAtMillis))),
            setOf(DataOrigin(context.packageName)),
        )
        return HealthConnectClient.getOrCreate(context).readRecords(request).records.sumOf { it.samples.size }
    }

    /** Three minutes long, so that it has several distance records. */
    private fun ride(id: String, startedAt: Long) = WorkoutWithSamples(
        WorkoutEntity(id, startedAt, startedAt + 180_000, distanceMeters = 900.0, state = WorkoutEntity.STATE_COMPLETE, caloriesKcal = 20.0),
        (1..179).map { second ->
            SampleEntity(id, startedAt + second * 1_000L, 18.0, 80.0, 120, null, sessionDistanceMeters = second * 5.0, heartRateBpm = 120)
        },
    )
}
