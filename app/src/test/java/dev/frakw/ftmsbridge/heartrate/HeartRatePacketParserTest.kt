package dev.frakw.ftmsbridge.heartrate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeartRatePacketParserTest {
    @Test
    fun `reads narrow and wide values`() {
        assertEquals(72, parse(0x00, 72))
        assertEquals(200, parse(0x00, 200))
        assertEquals(300, parse(0x01, 0x2c, 0x01))
    }

    @Test
    fun `ignores energy and beat intervals after the value`() {
        assertEquals(128, parse(0x18, 128, 0x10, 0x00, 0x00, 0x02))
    }

    @Test
    fun `reports nothing while the sensor is not worn`() {
        assertNull(parse(0x04, 72))
        assertEquals(72, parse(0x06, 72))
        assertNull(parse(0x00, 0))
    }

    @Test
    fun `rejects damaged packets`() {
        assertNull(parse())
        assertNull(parse(0x00))
        assertNull(parse(0x01, 72))
    }

    private fun parse(vararg bytes: Int) = HeartRatePacketParser.parse(ByteArray(bytes.size) { bytes[it].toByte() })
}
