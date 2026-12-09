package com.universalir.remote.domain.ir

import org.junit.Assert.*
import org.junit.Test

class ExpandedProtocolEncoderTest {
    @Test
    fun encodesNec42VariantsAtFortyTwoBits() {
        val nec42 = Nec42Encoder().encode(0x123, 0x45)
        val nec42ext = Nec42Encoder(extended = true).encode(0x123456, 0xABCD)
        assertEquals(38_000, nec42.carrierFrequencyHz)
        assertEquals(87, nec42.timingsMicros.size)
        assertEquals(87, nec42ext.timingsMicros.size)
    }

    @Test
    fun encodesRc6WithHeaderAndToggleChanges() {
        val first = Rc6Encoder(false).encode(0x01, 0x02)
        val second = Rc6Encoder(true).encode(0x01, 0x02)
        assertEquals(36_000, first.carrierFrequencyHz)
        assertEquals(2_666, first.timingsMicros[0])
        assertEquals(889, first.timingsMicros[1])
        assertFalse(first.timingsMicros.contentEquals(second.timingsMicros))
    }

    @Test
    fun encodesKaseikyoRcaAndPioneerFrames() {
        val kaseikyo = KaseikyoEncoder().encode(0x0202AC, 0x3D1)
        val rca = RcaEncoder().encode(0xA, 0x35)
        val pioneer = PioneerEncoder().encode(0x01, 0x23)
        assertEquals(38_000, kaseikyo.carrierFrequencyHz)
        assertEquals(99, kaseikyo.timingsMicros.size)
        assertEquals(51, rca.timingsMicros.size)
        assertEquals(40_000, pioneer.carrierFrequencyHz)
        assertEquals(135, pioneer.timingsMicros.size)
        assertTrue(listOf(kaseikyo, rca, pioneer).all { it.totalDurationMicros < 2_000_000L })
    }
}
