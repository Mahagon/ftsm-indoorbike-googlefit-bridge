package dev.frakw.ftmsbridge.speech

import android.content.Context
import android.content.res.Resources
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.accessibility.SpokenUnits
import dev.frakw.ftmsbridge.accessibility.textLocale
import dev.frakw.ftmsbridge.model.BridgeState
import dev.frakw.ftmsbridge.units.UnitPreference
import dev.frakw.ftmsbridge.units.UnitSystem
import dev.frakw.ftmsbridge.units.phoneLocale
import kotlinx.coroutines.flow.Flow
import java.time.Duration
import kotlin.math.floor

/** Notices when a ride completes another kilometre or mile. */
internal class DistanceMarks {
    private var rideId: String? = null
    private var units: UnitSystem? = null
    private var completed = 0

    /** Returns the number of completed kilometres or miles, but only at the moment when it goes up. */
    fun reached(rideId: String?, meters: Double, units: UnitSystem): Int? {
        val now = floor(units.distance(meters)).toInt()
        // A ride that is already under way, for example after a restart of the app, does not catch up.
        val known = rideId != null && rideId == this.rideId && units == this.units
        val before = completed
        this.rideId = rideId
        this.units = units
        completed = if (known) maxOf(before, now) else now
        return now.takeIf { known && it > before }
    }
}

/** Speaks the distance, time and average speed of the ride at every full kilometre or mile. */
internal class RideAnnouncer(
    private val voice: Voice,
    private val enabled: () -> Boolean,
    private val units: () -> UnitSystem,
    private val resources: () -> Resources,
) {
    constructor(context: Context, voice: Voice) : this(
        voice = voice,
        enabled = { SpokenUpdates.isEnabled(context) },
        units = { UnitPreference.load(context.displayPreferences()).resolve(context.phoneLocale()) },
        resources = { context.resources },
    )

    private val marks = DistanceMarks()

    suspend fun follow(rides: Flow<BridgeState>) = try {
        rides.collect(::onState)
    } finally {
        voice.release()
    }

    private fun onState(state: BridgeState) {
        val units = units()
        val mark = marks.reached(state.recordingId, state.distanceMeters, units)
        if (state.recordingId == null || !enabled()) {
            voice.release()
            return
        }
        // Starting the speech engine takes a moment, so it happens before the first announcement.
        voice.prepare()
        if (mark == null) return
        val seconds = state.startedAt?.let { start -> state.latest?.let { Duration.between(start, it.timestamp).seconds } } ?: return
        voice.say(resources().announcement(mark, seconds.coerceAtLeast(0), state.workoutMetrics.speedKph?.average, units))
    }
}

internal fun Resources.announcement(mark: Int, seconds: Long, averageKph: Double?, units: UnitSystem): String {
    val spoken = SpokenUnits(textLocale(), units)
    val average = averageKph?.let { getString(R.string.spoken_average, spoken.speed(it)) }
    return listOfNotNull(spoken.wholeDistance(mark), spoken.duration(seconds), average).joinToString(". ", postfix = ".")
}
