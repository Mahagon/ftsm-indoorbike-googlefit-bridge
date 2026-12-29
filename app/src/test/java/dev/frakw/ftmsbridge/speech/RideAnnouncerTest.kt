package dev.frakw.ftmsbridge.speech

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import dev.frakw.ftmsbridge.accessibility.textLocale
import dev.frakw.ftmsbridge.metrics.MetricSeries
import dev.frakw.ftmsbridge.metrics.WorkoutMetricSnapshot
import dev.frakw.ftmsbridge.model.BridgeState
import dev.frakw.ftmsbridge.model.IndoorBikeSample
import dev.frakw.ftmsbridge.units.UnitSystem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RideAnnouncerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val voice = FakeVoice()
    private var enabled = true

    @Test
    fun `each full kilometre counts once`() {
        val marks = DistanceMarks()
        fun at(meters: Double) = marks.reached("ride", meters, UnitSystem.METRIC)
        assertEquals(listOf(null, null, 1, null, null, 3), listOf(0.0, 999.0, 1_001.0, 1_500.0, 990.0, 3_050.0).map(::at))
    }

    @Test
    fun `a restored ride or a change of units does not repeat old marks`() {
        val marks = DistanceMarks()
        assertNull(marks.reached("ride", 5_400.0, UnitSystem.METRIC))
        assertNull(marks.reached("ride", 5_500.0, UnitSystem.IMPERIAL))
        assertEquals(4, marks.reached("ride", 6_500.0, UnitSystem.IMPERIAL))
        assertNull(marks.reached("next", 0.0, UnitSystem.IMPERIAL))
        assertEquals(1, marks.reached("next", 1_700.0, UnitSystem.IMPERIAL))
    }

    @Test
    fun `announcement follows language and units`() {
        assertEquals(
            "3 kilometers. 8 minutes, 20 seconds. Average 21.6 kilometers per hour.",
            localized(Locale.US).announcement(3, 500, 21.6, UnitSystem.METRIC),
        )
        assertEquals("1 mile. 1 minute, 5 seconds.", localized(Locale.US).announcement(1, 65, null, UnitSystem.IMPERIAL))
        val german = localized(Locale.GERMANY).announcement(1, 166, 21.6, UnitSystem.METRIC)
        assertTrue(german, german.startsWith("1 Kilometer. 2 Minuten") && german.endsWith("Durchschnitt 21,6 Kilometer pro Stunde."))
    }

    @Test
    fun `a language without translation is spoken in english`() {
        assertEquals(Locale.ENGLISH, localized(Locale.FRANCE).textLocale())
        assertEquals(Locale.UK, localized(Locale.UK).textLocale())
        assertEquals("3 kilometers. 5 seconds.", localized(Locale.FRANCE).announcement(3, 5, null, UnitSystem.METRIC))
    }

    @Test
    fun `speaks at the mark and lets go of the voice after the ride`() = runTest {
        announcer().follow(flowOf(ride(990.0), ride(1_004.0), ride(1_010.0), BridgeState()))
        assertEquals(listOf("1 kilometer. 3 minutes. Average 20.0 kilometers per hour."), voice.said)
        assertFalse(voice.prepared)
    }

    @Test
    fun `stays silent when turned off, and does not catch up`() = runTest {
        enabled = false
        val announcer = announcer()
        announcer.follow(flowOf(ride(990.0), ride(1_004.0)))
        assertFalse(voice.everPrepared)
        enabled = true
        announcer.follow(flowOf(ride(1_100.0)))
        assertEquals(emptyList<String>(), voice.said)
    }

    @Test
    fun `is off until the user turns it on`() {
        assertFalse(SpokenUpdates.isEnabled(context))
        SpokenUpdates.setEnabled(context, true)
        assertTrue(SpokenUpdates.isEnabled(context))
    }

    private fun announcer() = RideAnnouncer(voice, { enabled }, { UnitSystem.METRIC }, { localized(Locale.US) })

    private fun localized(locale: Locale) = context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(locale) }).resources

    private fun ride(meters: Double) = BridgeState(
        recordingId = "ride",
        startedAt = Instant.ofEpochSecond(1_000),
        latest = IndoorBikeSample(Instant.ofEpochSecond(1_180), 24.0, null, null, null, null),
        distanceMeters = meters,
        workoutMetrics = WorkoutMetricSnapshot(speedKph = MetricSeries(20.0, 25.0, emptyList())),
    )

    private class FakeVoice : Voice {
        override val status = MutableStateFlow(VoiceStatus.OFF)
        val said = mutableListOf<String>()
        var prepared = false
        var everPrepared = false

        override fun prepare() {
            prepared = true
            everPrepared = true
        }

        override fun say(text: String) {
            said += text
        }

        override fun release() {
            prepared = false
        }
    }
}
