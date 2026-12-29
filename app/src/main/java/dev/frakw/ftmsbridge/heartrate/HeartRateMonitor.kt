package dev.frakw.ftmsbridge.heartrate

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

internal interface HeartRatePreferences {
    var sensor: HeartRateSensor?
}

internal class AndroidHeartRatePreferences(context: Context) : HeartRatePreferences {
    private val preferences = context.getSharedPreferences("heart_rate", Context.MODE_PRIVATE)

    override var sensor: HeartRateSensor?
        get() {
            val address = preferences.getString(KEY_ADDRESS, null) ?: return null
            return HeartRateSensor(preferences.getString(KEY_NAME, null) ?: address, address)
        }
        set(value) = preferences.edit {
            if (value == null) {
                clear()
            } else {
                putString(KEY_ADDRESS, value.address)
                putString(KEY_NAME, value.name)
            }
        }

    private companion object {
        const val KEY_ADDRESS = "address"
        const val KEY_NAME = "name"
    }
}

/**
 * Decides when the heart rate sensor is connected: while the bike is, or while the user sets the sensor up.
 * Trackers often accept a single connection and lose battery while sharing, so it is released otherwise.
 */
class HeartRateMonitor internal constructor(
    private val client: HeartRateClient,
    private val preferences: HeartRatePreferences,
    private val retryMillis: Long = RETRY_MILLIS,
) {
    constructor(context: Context, client: HeartRateClient) : this(client, AndroidHeartRatePreferences(context))

    private val sensor = MutableStateFlow(preferences.sensor)
    private val settingUp = MutableStateFlow(false)

    val state: Flow<HeartRateState> = combine(client.state, sensor) { state, sensor -> state.copy(sensor = sensor) }.distinctUntilChanged()

    /** Keeps the sensor connected for as long as it is needed. Never returns. */
    suspend fun follow(bikeConnected: Flow<Boolean>) {
        val needed = combine(bikeConnected, settingUp) { bike, setup -> bike || setup }.distinctUntilChanged()
        combine(needed, sensor) { active, sensor -> sensor?.address.takeIf { active } }
            .distinctUntilChanged()
            .collectLatest { address ->
                if (address == null) {
                    if (client.state.value.status != HeartRateStatus.SCANNING) client.disconnect()
                    return@collectLatest
                }
                while (true) {
                    if (client.state.value.status == HeartRateStatus.OFF) client.connect(address)
                    delay(retryMillis)
                }
            }
    }

    fun openSetup() {
        settingUp.value = true
        if (sensor.value == null) client.startScan()
    }

    fun closeSetup() {
        client.stopScan()
        settingUp.value = false
    }

    fun scan() = client.startScan()

    fun select(choice: HeartRateSensor) {
        client.stopScan()
        preferences.sensor = choice
        sensor.value = choice
    }

    fun forget() {
        preferences.sensor = null
        sensor.value = null
        client.disconnect()
    }

    private companion object {
        const val RETRY_MILLIS = 10_000L
    }
}
