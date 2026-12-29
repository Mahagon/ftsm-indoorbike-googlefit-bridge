package dev.frakw.ftmsbridge.heartrate

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HeartRateMonitorTest {
    private val strap = HeartRateSensor("Strap", "AA")
    private val client = FakeHeartRateClient()
    private val preferences = FakeHeartRatePreferences()
    private val bike = MutableStateFlow(false)

    @Test
    fun `sensor is connected only while the bike is`() = runTest {
        preferences.sensor = strap
        start()
        assertEquals(emptyList<String>(), client.connections)

        bike.value = true
        runCurrent()
        assertEquals(listOf("AA"), client.connections)

        bike.value = false
        runCurrent()
        assertEquals(HeartRateStatus.OFF, client.state.value.status)
    }

    @Test
    fun `lost sensor is connected again but a working one is left alone`() = runTest {
        preferences.sensor = strap
        bike.value = true
        start()
        client.measure(120, 0)
        advanceTimeBy(5_000)
        assertEquals(1, client.connections.size)

        client.state.value = HeartRateState(error = "lost")
        advanceTimeBy(1_001)
        assertEquals(2, client.connections.size)
    }

    @Test
    fun `setup searches, connects without the bike and lets go when closed`() = runTest {
        val monitor = start()
        monitor.openSetup()
        runCurrent()
        assertEquals(HeartRateStatus.SCANNING, client.state.value.status)

        monitor.select(strap)
        runCurrent()
        assertEquals(listOf("AA"), client.connections)
        assertEquals(strap, preferences.sensor)
        assertEquals(strap, monitor.state.first().sensor)

        monitor.closeSetup()
        runCurrent()
        assertEquals(HeartRateStatus.OFF, client.state.value.status)
    }

    @Test
    fun `closing an unfinished search stops it`() = runTest {
        val monitor = start()
        monitor.openSetup()
        runCurrent()
        monitor.closeSetup()
        runCurrent()
        assertEquals(HeartRateStatus.OFF, client.state.value.status)
        assertEquals(emptyList<String>(), client.connections)
    }

    @Test
    fun `removed sensor is not connected again`() = runTest {
        preferences.sensor = strap
        bike.value = true
        val monitor = start()
        monitor.forget()
        advanceTimeBy(5_000)
        assertEquals(1, client.connections.size)
        assertNull(preferences.sensor)
    }

    @Test
    fun `old measurements are not shown`() {
        val state = HeartRateState(bpm = 120, measuredAtMillis = 10_000)
        assertEquals(120, state.bpmAt(14_999))
        assertNull(state.bpmAt(15_000))
    }

    private fun TestScope.start(): HeartRateMonitor {
        val monitor = HeartRateMonitor(client, preferences, retryMillis = 1_000)
        backgroundScope.launch { monitor.follow(bike) }
        runCurrent()
        return monitor
    }
}
