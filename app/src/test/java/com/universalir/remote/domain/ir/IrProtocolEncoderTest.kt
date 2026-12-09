package com.universalir.remote.domain.ir

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IrProtocolEncoderTest {
    @Test
    fun necEncodesHeaderAndComplementedBytes() {
        val signal = NecEncoder().encode(address = 0x00, command = 0x10)
        val timings = signal.timingsMicros

        assertEquals(38_000, signal.carrierFrequencyHz)
        assertEquals(67, timings.size)
        assertEquals(9_000, timings[0])
        assertEquals(4_500, timings[1])
        // First address bit is zero; the complemented address starts with one.
        assertEquals(560, timings[2])
        assertEquals(560, timings[3])
        assertEquals(560, timings[18])
        assertEquals(1_690, timings[19])
        assertEquals(560, timings.last())
    }

    @Test
    fun samsungUsesSamsungHeaderAnd32BitPayload() {
        val signal = Samsung32Encoder().encode(address = 0x07, command = 0x02)

        assertEquals(38_000, signal.carrierFrequencyHz)
        assertEquals(67, signal.timingsMicros.size)
        assertEquals(4_500, signal.timingsMicros[0])
        assertEquals(4_500, signal.timingsMicros[1])
        assertEquals(560, signal.timingsMicros.last())
    }

    @Test
    fun sonySircEncodesThreeFramesWithRepeatGaps() {
        val signal = SonySircEncoder(bitCount = 12).encode(address = 1, command = 0x15)
        val timings = signal.timingsMicros

        assertEquals(40_000, signal.carrierFrequencyHz)
        assertEquals(3 * 27 + 2, timings.size)
        assertEquals(2_400, timings[0])
        assertEquals(600, timings[1])
        assertEquals(45_000, timings[27])
        assertTrue(signal.totalDurationMicros < IrSignal.MAX_TRANSMISSION_MICROS)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOutOfRangeNecAddress() {
        NecEncoder().encode(address = 256, command = 1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRawFramesLongerThanAndroidTransmissionLimit() {
        RawIrFrame(38_000, listOf(1_000, 1_999_000)).toSignal()
    }
}
