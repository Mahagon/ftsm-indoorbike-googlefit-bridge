package dev.frakw.ftmsbridge.health

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dev.frakw.ftmsbridge.BridgeApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.withLock

class HealthSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as BridgeApplication
        if (!app.healthWriter.hasPermissions()) {
            app.retention.enforce()
            return Result.failure()
        }
        app.healthExportLock.withLock { app.heartRateBackfill.update(app.healthWriter.canWriteHeartRate()) }
        var retry = false
        app.database.workouts().pendingSync().forEach { workout ->
            try {
                app.healthExportLock.withLock {
                    // Read again under the lock, because the user may have deleted it by now.
                    val value = app.database.workouts().workout(workout.id) ?: return@forEach
                    app.healthWriter.write(value)
                    app.database.workouts().markSynced(workout.id)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                app.database.workouts().markSyncFailed(workout.id, error.message ?: error.javaClass.simpleName)
                retry = true
            }
        }
        app.retention.enforce()
        return if (retry) Result.retry() else Result.success()
    }
}
