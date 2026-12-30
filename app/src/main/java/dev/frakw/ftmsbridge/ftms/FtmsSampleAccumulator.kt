package dev.frakw.ftmsbridge.ftms

import dev.frakw.ftmsbridge.heartrate.HeartRateState
import dev.frakw.ftmsbridge.model.IndoorBikeSample
import java.time.Instant

internal class FtmsSampleAccumulator {
    private var previous: IndoorBikeSample? = null
    private var heartRateAt: Instant? = null

    fun merge(sample: IndoorBikeSample): IndoorBikeSample {
        val old = previous
        if (sample.heartRateBpm != null) heartRateAt = sample.timestamp
        // Bikes may leave the heart rate out when nobody holds the grips, so an old one must not stay.
        val heartRateIsFresh = heartRateAt?.let { sample.timestamp.toEpochMilli() - it.toEpochMilli() < HeartRateState.STALE_MILLIS } == true
        return sample
            .copy(
                speedKph = sample.speedKph ?: old?.speedKph,
                cadenceRpm = sample.cadenceRpm ?: old?.cadenceRpm,
                powerWatts = sample.powerWatts ?: old?.powerWatts,
                totalDistanceMeters = sample.totalDistanceMeters ?: old?.totalDistanceMeters,
                elapsedTimeSeconds = sample.elapsedTimeSeconds ?: old?.elapsedTimeSeconds,
                totalEnergyKcal = sample.totalEnergyKcal ?: old?.totalEnergyKcal,
                heartRateBpm = sample.heartRateBpm ?: old?.heartRateBpm.takeIf { heartRateIsFresh },
            ).also { previous = it }
    }

    fun reset() {
        previous = null
        heartRateAt = null
    }
}
