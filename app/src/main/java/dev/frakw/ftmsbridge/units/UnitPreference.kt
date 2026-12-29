package dev.frakw.ftmsbridge.units

import android.app.LocaleManager
import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import java.util.Locale

enum class UnitPreference {
    AUTOMATIC,
    KILOMETERS,
    MILES,
    ;

    fun resolve(phoneLocale: Locale): UnitSystem = when (this) {
        AUTOMATIC -> UnitSystem.of(phoneLocale)
        KILOMETERS -> UnitSystem.METRIC
        MILES -> UnitSystem.IMPERIAL
    }

    companion object {
        private const val KEY = "units"

        fun load(preferences: SharedPreferences): UnitPreference = entries.find { it.name == preferences.getString(KEY, null) } ?: AUTOMATIC

        fun save(preferences: SharedPreferences, value: UnitPreference) = preferences.edit { putString(KEY, value.name) }
    }
}

/** The locale of the phone. The language chosen for this app alone says nothing about the region. */
internal fun Context.phoneLocale(): Locale = getSystemService(LocaleManager::class.java).systemLocales.get(0) ?: Locale.getDefault()
