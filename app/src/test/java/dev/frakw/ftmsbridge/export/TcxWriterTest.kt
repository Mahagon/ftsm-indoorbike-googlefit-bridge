package dev.frakw.ftmsbridge.export

import dev.frakw.ftmsbridge.data.SampleEntity
import dev.frakw.ftmsbridge.data.WorkoutEntity
import dev.frakw.ftmsbridge.data.WorkoutWithSamples
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.w3c.dom.Element
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

class TcxWriterTest {
    private val start = Instant.parse("2026-12-30T17:15:00Z").toEpochMilli()
    private val defaultLocale = Locale.getDefault()

    @After
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    @Test
    fun `writes totals and every measurement`() {
        val root = parse(tcx(ride(listOf(sample(2, 36.0, 90.4, 210, 150), sample(1, 18.0, 80.0, 100, 130)))))

        assertEquals("60.000", root.text("TotalTimeSeconds"))
        assertEquals("10.000", root.text("MaximumSpeed"))
        assertEquals("21", root.text("Calories"))
        assertEquals(listOf("140", "150", "130", "150"), root.all("Value"))
        assertEquals(listOf("2026-12-30T17:15:01Z", "2026-12-30T17:15:02Z"), root.all("Time"))
        assertEquals(listOf("500.000", "5.000", "10.000"), root.all("DistanceMeters"))
        assertEquals(listOf("80", "90"), root.all("Cadence"))
        assertEquals(listOf("5.000", "10.000"), root.all("Speed"))
        assertEquals(listOf("100", "210"), root.all("Watts"))
    }

    /** Garmin's schema prescribes this order, and training sites reject files that break it. */
    @Test
    fun `keeps the order of elements that the format prescribes`() {
        val root = parse(tcx(ride(listOf(sample(1, 18.0, 80.0, 100, 130)))))
        assertEquals(listOf("Id", "Lap", "Notes"), root.childNames("Activity"))
        assertEquals(
            listOf("TotalTimeSeconds", "DistanceMeters", "MaximumSpeed", "Calories", "AverageHeartRateBpm", "MaximumHeartRateBpm", "Intensity", "TriggerMethod", "Track"),
            root.childNames("Lap"),
        )
        assertEquals(listOf("Time", "DistanceMeters", "HeartRateBpm", "Cadence", "Extensions"), root.childNames("Trackpoint"))
        assertEquals(listOf("Speed", "Watts"), root.childNames("TPX"))
    }

    @Test
    fun `leaves out what the bike does not send`() {
        val text = tcx(ride(listOf(sample(1, null, null, null, null))))
        parse(text)
        listOf("HeartRate", "Cadence", "Extensions", "MaximumSpeed").forEach { assertFalse(it, it in text) }
    }

    @Test
    fun `keeps values within the limits of the format`() {
        val root = parse(tcx(ride(listOf(sample(1, 20.0, 400.0, -5, 0)))))
        assertEquals(listOf("254"), root.all("Cadence"))
        assertEquals(listOf("0"), root.all("Watts"))
        assertEquals(emptyList<String>(), root.all("HeartRateBpm"))
    }

    @Test
    fun `numbers do not depend on the language of the phone`() {
        val expected = tcx(ride(listOf(sample(1, 21.5, 80.0, 100, 130))))
        Locale.setDefault(Locale.forLanguageTag("ar-EG"))
        assertEquals(expected, tcx(ride(listOf(sample(1, 21.5, 80.0, 100, 130)))))
    }

    @Test
    fun `file name shows the local start time`() {
        assertEquals("ride-2026-12-30-1815.tcx", tcxFileName(start, ZoneId.of("Europe/Berlin")))
    }

    private fun tcx(ride: WorkoutWithSamples) = buildString { ride.writeTcx(this) }

    private fun parse(text: String): Element = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        .newDocumentBuilder().parse(text.byteInputStream()).documentElement

    private fun Element.childNames(name: String): List<String> {
        val children = getElementsByTagNameNS("*", name).item(0).childNodes
        return (0 until children.length).mapNotNull { (children.item(it) as? Element)?.localName }
    }

    private fun Element.all(name: String): List<String> {
        val nodes = getElementsByTagNameNS("*", name)
        return (0 until nodes.length).map { nodes.item(it).textContent }
    }

    private fun Element.text(name: String) = all(name).first()

    private fun ride(samples: List<SampleEntity>) = WorkoutWithSamples(
        WorkoutEntity("ride", start, start + 60_000, 500.0, WorkoutEntity.STATE_COMPLETE, caloriesKcal = 21.4),
        samples,
    )

    private fun sample(second: Int, speed: Double?, cadence: Double?, power: Int?, heartRate: Int?) = SampleEntity(
        workoutId = "ride",
        timestampMillis = start + second * 1_000L,
        speedKph = speed,
        cadenceRpm = cadence,
        powerWatts = power,
        bikeDistanceMeters = null,
        sessionDistanceMeters = second * 5.0,
        heartRateBpm = heartRate,
    )
}
