package dev.frakw.ftmsbridge.health

import android.content.SharedPreferences
import androidx.core.content.edit
import dev.frakw.ftmsbridge.data.WorkoutDao

/** Adds the heart rate to rides that were exported before the app was allowed to write it. */
class HeartRateBackfill(
    private val preferences: SharedPreferences,
    private val workouts: WorkoutDao,
) {
    suspend fun update(heartRateAllowed: Boolean) {
        if (heartRateAllowed == preferences.getBoolean(KEY_ALLOWED, false)) return
        if (heartRateAllowed) workouts.queueRidesWithHeartRate()
        preferences.edit { putBoolean(KEY_ALLOWED, heartRateAllowed) }
    }

    companion object {
        const val PREFERENCES = "health_export"
        private const val KEY_ALLOWED = "heart_rate_allowed"
    }
}
