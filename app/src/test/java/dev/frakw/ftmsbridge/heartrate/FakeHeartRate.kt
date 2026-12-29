package dev.frakw.ftmsbridge.heartrate

import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeHeartRateClient : HeartRateClient {
    override val state = MutableStateFlow(HeartRateState())
    val connections = mutableListOf<String>()

    fun measure(bpm: Int, atMillis: Long) {
        state.value = state.value.copy(status = HeartRateStatus.CONNECTED, bpm = bpm, measuredAtMillis = atMillis)
    }

    override fun startScan() {
        state.value = HeartRateState(status = HeartRateStatus.SCANNING)
    }

    override fun stopScan() {
        if (state.value.status == HeartRateStatus.SCANNING) state.value = state.value.copy(status = HeartRateStatus.OFF)
    }

    override fun connect(address: String) {
        connections += address
        state.value = state.value.copy(status = HeartRateStatus.CONNECTING)
    }

    override fun disconnect() {
        state.value = HeartRateState()
    }
}

internal class FakeHeartRatePreferences(override var sensor: HeartRateSensor? = null) : HeartRatePreferences
