package dev.frakw.ftmsbridge.speech

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** Whether the app may speak during a ride. Off until the user turns it on. */
internal object SpokenUpdates {
    private const val KEY = "spoken_updates"

    fun isEnabled(context: Context): Boolean = context.displayPreferences().getBoolean(KEY, false)

    fun setEnabled(context: Context, enabled: Boolean) = context.displayPreferences().edit { putBoolean(KEY, enabled) }
}

internal fun Context.displayPreferences(): SharedPreferences = getSharedPreferences("display", Context.MODE_PRIVATE)
