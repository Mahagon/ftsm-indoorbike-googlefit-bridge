package dev.frakw.ftmsbridge.heartrate

import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs

data class HeartRateSensor(val name: String, val address: String)

enum class HeartRateStatus { OFF, SCANNING, CONNECTING, CONNECTED }

data class HeartRateState(
    val status: HeartRateStatus = HeartRateStatus.OFF,
    /** Sensors found by the current search. */
    val found: List<HeartRateSensor> = emptyList(),
    /** The remembered sensor. */
    val sensor: HeartRateSensor? = null,
    val bpm: Int? = null,
    val measuredAtMillis: Long = 0,
    val error: String? = null,
) {
    /** The heart rate at the given time, or null if the last measurement is too old to show. */
    fun bpmAt(millis: Long): Int? = bpm?.takeIf { abs(millis - measuredAtMillis) < STALE_MILLIS }

    private companion object {
        const val STALE_MILLIS = 5_000L
    }
}

interface HeartRateClient {
    val state: StateFlow<HeartRateState>

    fun startScan()

    fun stopScan()

    fun connect(address: String)

    fun disconnect()
}
