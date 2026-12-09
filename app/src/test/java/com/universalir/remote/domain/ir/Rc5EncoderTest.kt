package com.universalir.remote.domain.ir

import org.junit.Assert.*
import org.junit.Test

class Rc5EncoderTest {
    @Test
    fun createsValidRc5FrameWithinAndroidTransmissionLimit() {
        val signal = Rc5Encoder(toggleBit = false).encode(address = 0, command = 0x0C)
        assertEquals(36_000, signal.carrierFrequencyHz)
        assertTrue(signal.timingsMicros.isNotEmpty())
        assertTrue(signal.timingsMicros.all { it > 0 })
        assertTrue(signal.totalDurationMicros < 2_000_000L)
        assertEquals(1, signal.timingsMicros.first())
        assertEquals(889, signal.timingsMicros[1])
        assertEquals(889, signal.timingsMicros[2])
    }

    @Test
    fun toggleBitChangesTheEncodedFrame() {
        val first = Rc5Encoder(toggleBit = false).encode(0, 0x0C)
        val second = Rc5Encoder(toggleBit = true).encode(0, 0x0C)
        assertFalse(first.timingsMicros.contentEquals(second.timingsMicros))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAddressOutsideFiveBits() {
        Rc5Encoder().encode(32, 0)
    }
}
