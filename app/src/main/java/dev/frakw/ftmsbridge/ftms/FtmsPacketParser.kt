package dev.frakw.ftmsbridge.ftms

import dev.frakw.ftmsbridge.model.IndoorBikeSample
import java.time.Instant

class FtmsPacketParser {
    sealed interface Result {
        data class Success(
            val sample: IndoorBikeSample,
        ) : Result

        data class Failure(
            val reason: String,
        ) : Result
    }

    fun parse(
        bytes: ByteArray,
        timestamp: Instant = Instant.now(),
    ): Result = try {
        val reader = LittleEndianReader(bytes)
        val flags = reader.u16()
        val moreData = flags and 0x0001 != 0

        val speed = if (!moreData) reader.u16() / 100.0 else null
        if (flags and 0x0002 != 0) reader.u16() // average speed
        val cadence = if (flags and 0x0004 != 0) reader.u16() / 2.0 else null
        if (flags and 0x0008 != 0) reader.u16() // average cadence
        val distance = if (flags and 0x0010 != 0) reader.u24().toLong() else null
        if (flags and 0x0020 != 0) reader.skip(resistanceSize(flags, bytes.size))
        val power = if (flags and 0x0040 != 0) reader.s16() else null
        if (flags and 0x0080 != 0) reader.s16() // average power
        val totalEnergy = if (flags and 0x0100 != 0) {
            val value = reader.u16()
            reader.u16() // energy per hour
            reader.u8() // energy per minute
            value
        } else {
            null
        }
        val heartRate = if (flags and 0x0200 != 0) reader.u8() else null
        if (flags and 0x0400 != 0) reader.u8() // MET
        val elapsed = if (flags and 0x0800 != 0) reader.u16() else null
        if (flags and 0x1000 != 0) reader.u16() // remaining time

        Result.Success(
            IndoorBikeSample(timestamp, speed, cadence, power, distance, elapsed, totalEnergy, heartRate),
        )
    } catch (error: IllegalArgumentException) {
        Result.Failure(error.message ?: "Malformed FTMS packet")
    }

    /**
     * The specification gives the resistance level one byte, but some bikes send two. All other fields have a fixed size,
     * so the length of the packet tells which it is.
     */
    private fun resistanceSize(flags: Int, packetSize: Int): Int {
        val speedSize = if (flags and 0x0001 == 0) 2 else 0
        val otherFields = FIELD_SIZES.filterKeys { flags and it != 0 }.values.sum()
        return if (packetSize == FLAGS_SIZE + speedSize + otherFields + 1) 1 else 2
    }

    private class LittleEndianReader(
        private val bytes: ByteArray,
    ) {
        private var offset = 0

        fun skip(count: Int) = repeat(count) { u8() }

        fun u8(): Int {
            require(offset < bytes.size) { "Truncated FTMS packet at byte $offset" }
            return bytes[offset++].toInt() and 0xff
        }

        fun u16(): Int = u8() or (u8() shl 8)

        fun s16(): Int = u16().toShort().toInt()

        fun u24(): Int = u8() or (u8() shl 8) or (u8() shl 16)
    }

    private companion object {
        const val FLAGS_SIZE = 2

        /** Bytes per optional field by its flag, without speed, whose flag is inverted, and the resistance level. */
        val FIELD_SIZES = mapOf(
            0x0002 to 2, // average speed
            0x0004 to 2, // cadence
            0x0008 to 2, // average cadence
            0x0010 to 3, // distance
            0x0040 to 2, // power
            0x0080 to 2, // average power
            0x0100 to 5, // energy
            0x0200 to 1, // heart rate
            0x0400 to 1, // MET
            0x0800 to 2, // elapsed time
            0x1000 to 2, // remaining time
        )
    }
}

fun ByteArray.toHex(): String = joinToString(" ") { "%02X".format(it) }
