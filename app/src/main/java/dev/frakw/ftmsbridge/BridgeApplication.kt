package dev.frakw.ftmsbridge

import android.app.Application
import dev.frakw.ftmsbridge.data.BridgeDatabase
import dev.frakw.ftmsbridge.export.RideExport
import dev.frakw.ftmsbridge.ftms.AndroidFtmsClient
import dev.frakw.ftmsbridge.health.HealthConnectWorkoutWriter
import dev.frakw.ftmsbridge.health.HeartRateBackfill
import dev.frakw.ftmsbridge.health.WorkoutDeletion
import dev.frakw.ftmsbridge.heartrate.AndroidHeartRateClient
import dev.frakw.ftmsbridge.heartrate.HeartRateMonitor
import dev.frakw.ftmsbridge.recording.WorkoutRecorder
import dev.frakw.ftmsbridge.retention.TrainingRetentionManager
import kotlinx.coroutines.sync.Mutex

class BridgeApplication : Application() {
    val database by lazy { BridgeDatabase.create(this) }
    val ftmsClient by lazy { AndroidFtmsClient(this) }
    val heartRate by lazy { HeartRateMonitor(this, AndroidHeartRateClient(this)) }
    val healthWriter by lazy { HealthConnectWorkoutWriter(this) }
    val healthExportLock = Mutex()
    val heartRateBackfill by lazy { HeartRateBackfill(getSharedPreferences(HeartRateBackfill.PREFERENCES, MODE_PRIVATE), database.workouts()) }
    val workoutDeletion by lazy { WorkoutDeletion(database.workouts(), healthWriter, healthExportLock) }
    val rideExport by lazy { RideExport(this, database.workouts()) }
    val retention by lazy { TrainingRetentionManager(this, database) }
    val recorder by lazy { WorkoutRecorder(database.workouts()) }
    val controller by lazy { BridgeController(this, ftmsClient, recorder, heartRate) }
}
