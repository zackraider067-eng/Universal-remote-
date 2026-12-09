package com.universalir.remote.domain.ir

import org.junit.Assert.assertEquals
import org.junit.Test

class NecExtendedEncoderTest {
    @Test
    fun encodesSixteenBitAddressAndSixteenBitCommand() {
        val signal = NecExtendedEncoder().encode(address = 0xE708, command = 0xBC43)
        val timings = signal.timingsMicros
        assertEquals(38_000, signal.carrierFrequencyHz)
        assertEquals(67, timings.size)
        assertEquals(9_000, timings[0])
        assertEquals(4_500, timings[1])
        // Address 0xE708 is transmitted least-significant bit first.
        assertEquals(560, timings[2])
        assertEquals(560, timings[3])
        assertEquals(1_690, timings[9])
        assertEquals(560, timings.last())
    }
}
