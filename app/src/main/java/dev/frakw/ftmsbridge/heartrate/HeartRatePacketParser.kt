package dev.frakw.ftmsbridge.heartrate

/** Reads the Heart Rate Measurement characteristic (0x2A37). */
internal object HeartRatePacketParser {
    private const val WIDE_VALUE = 0x01
    private const val CONTACT_DETECTED = 0x02
    private const val CONTACT_SUPPORTED = 0x04

    /** Returns the beats per minute, or null if the packet is damaged or the sensor is not worn. */
    fun parse(packet: ByteArray): Int? {
        val flags = packet.byteAt(0) ?: return null
        if (flags and CONTACT_SUPPORTED != 0 && flags and CONTACT_DETECTED == 0) return null
        val low = packet.byteAt(1) ?: return null
        val high = if (flags and WIDE_VALUE != 0) packet.byteAt(2) ?: return null else 0
        return (low or (high shl 8)).takeIf { it > 0 }
    }

    private fun ByteArray.byteAt(index: Int): Int? = getOrNull(index)?.let { it.toInt() and 0xff }
}
