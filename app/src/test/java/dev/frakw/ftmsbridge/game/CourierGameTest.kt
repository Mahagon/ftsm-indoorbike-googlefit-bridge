package dev.frakw.ftmsbridge.game

import dev.frakw.ftmsbridge.heartrate.HeartRateState
import dev.frakw.ftmsbridge.model.BridgeState
import dev.frakw.ftmsbridge.model.IndoorBikeSample
import dev.frakw.ftmsbridge.units.UnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.Locale

class CourierGameTest {
    private val ride = CourierRide("ride", journeyStartMeters = 0.0, ghost = Ghost(200.0, 5.0))

    @Test
    fun `movement is smooth and stays with the measured distance`() {
        val game = CourierGame(ride, at(0.0))
        var previous = 0.0
        ride(game, seconds = 60) { before, after ->
            assertTrue("moved backwards", after >= before)
            assertTrue("jumped by ${after - before} m", after - before < 0.5)
            previous = after
        }
        assertEquals(300.0, previous, 8.0)
    }

    @Test
    fun `coarse bike distance does not make the courier stutter`() {
        val game = CourierGame(ride, at(0.0))
        repeat(60 * FPS) { frame ->
            val seconds = frame / FPS.toDouble()
            val meters = (seconds * 5).toInt() / 10 * 10.0
            val before = game.rideMeters
            game.step(1.0 / FPS, at(seconds, meters))
            if (seconds > 3) assertTrue("stopped at $seconds s", game.rideMeters > before)
        }
        assertEquals(300.0, game.rideMeters, 20.0)
    }

    @Test
    fun `courier stands still when the bike stops`() {
        val game = CourierGame(ride, at(0.0))
        ride(game, seconds = 20)
        repeat(10 * FPS) { game.step(1.0 / FPS, BikeInput(game.rideMeters, 30.0, speedKph = 0.0, cadenceRpm = 0.0)) }
        val stopped = game.rideMeters
        repeat(5 * FPS) { game.step(1.0 / FPS, BikeInput(stopped, 40.0, speedKph = 0.0, cadenceRpm = 0.0)) }
        assertEquals(stopped, game.rideMeters, 0.01)
    }

    @Test
    fun `passing the ghost opens new ground once`() {
        val game = CourierGame(ride, at(0.0))
        ride(game, seconds = 30)
        assertNull(game.passedGhostAt)
        ride(game, seconds = 60, from = 30)
        val passed = game.passedGhostAt
        assertNotNull(passed)
        ride(game, seconds = 70, from = 60)
        assertEquals(passed, game.passedGhostAt)
        assertTrue(game.ghostWaiting)
    }

    @Test
    fun `letters count only this ride and the journey carries over`() {
        val game = CourierGame(ride.copy(journeyStartMeters = 900.0), at(0.0))
        assertEquals(0, game.letters)
        assertEquals(0, game.landscape)
        ride(game, seconds = 60)
        assertEquals(1, game.landscape)
        // Houses stand at 1125 m; the next one at 1375 m is out of reach.
        assertEquals(1, game.letters)
    }

    @Test
    fun `opening the game during a ride continues without replaying it`() {
        val game = CourierGame(ride, at(180.0, 900.0))
        assertEquals(900.0, game.rideMeters, 0.0)
        assertEquals(4, game.letters)
        assertNotNull(game.passedGhostAt)
        assertTrue(game.deliveredAt < 0)
    }

    @Test
    fun `heart beats at the measured pulse and rests without one`() {
        val game = CourierGame(ride, at(0.0))
        repeat(10 * FPS) { game.step(1.0 / FPS, BikeInput(0.0, 0.0, heartRateBpm = 120)) }
        assertEquals(20.0, game.heartbeats, 0.01)
        repeat(FPS) { game.step(1.0 / FPS, BikeInput(0.0, 0.0)) }
        assertEquals(20.0, game.heartbeats, 0.01)
    }

    @Test
    fun `heart rate takes the place of the cadence`() {
        val sample = IndoorBikeSample(Instant.ofEpochMilli(1_000), 18.0, 62.0, 110, null, null)
        val state = BridgeState(latest = sample)
        val measured = state.copy(heartRate = HeartRateState(bpm = 128, measuredAtMillis = 1_000))
        val game = CourierGame(ride, at(0.0))

        val without = state.hud(game, state.bikeInput(1_000), Locale.US, sideways = true, UnitSystem.METRIC)
        assertEquals("18.0 KM/H  62 RPM  110 W", without.stats)
        assertEquals("", without.heartRate)
        val with = measured.hud(game, measured.bikeInput(1_000), Locale.US, sideways = true, UnitSystem.METRIC)
        assertEquals("18.0 KM/H  110 W", with.stats)
        assertEquals("128", with.heartRate)
        val bike = state.copy(latest = sample.copy(heartRateBpm = 117))
        assertEquals(117, bike.bikeInput(1_000).heartRateBpm)
        assertEquals(null, bike.bikeInput(9_000).heartRateBpm)
    }

    @Test
    fun `miles change the numbers but not the route`() {
        val state = BridgeState(latest = IndoorBikeSample(Instant.ofEpochMilli(1_000), 32.18688, null, 110, null, null), distanceMeters = 1_609.344)
        val game = CourierGame(ride, at(0.0))
        val hud = state.hud(game, state.bikeInput(1_000), Locale.US, sideways = true, UnitSystem.IMPERIAL)
        assertEquals("20.0 MPH  110 W", hud.stats)
        assertEquals("1.00 MI", hud.distance)
        assertTrue(hud.gap.endsWith(" FT"))

        val miles = CourierText(emptyList(), "", "", "", UnitSystem.IMPERIAL)
        assertEquals(listOf("NO 2", "NO 12", "NO 1"), listOf(1, 11, 12).map(miles::gate))
        assertEquals("3 KM", CourierText(emptyList(), "", "", "").gate(3))
    }

    @Test
    fun `route counts houses and landscapes`() {
        assertEquals(0, Route.housesPassed(0.0))
        assertEquals(1, Route.housesPassed(125.0))
        assertEquals(4, Route.housesPassed(1_000.0))
        assertEquals(LANDSCAPES[0], landscapeAt(LANDSCAPES.size))
    }

    private fun ride(game: CourierGame, seconds: Int, from: Int = 0, check: (Double, Double) -> Unit = { _, _ -> }) {
        for (frame in from * FPS until seconds * FPS) {
            val before = game.rideMeters
            // The bike only reports whole seconds.
            val measured = frame / FPS * 5.0
            game.step(1.0 / FPS, at(frame / FPS.toDouble(), measured))
            check(before, game.rideMeters)
        }
    }

    private fun at(seconds: Double, meters: Double = seconds * 5) = BikeInput(meters, seconds, speedKph = 18.0, cadenceRpm = 60.0, powerWatts = 100)

    private companion object {
        const val FPS = 30
    }
}
