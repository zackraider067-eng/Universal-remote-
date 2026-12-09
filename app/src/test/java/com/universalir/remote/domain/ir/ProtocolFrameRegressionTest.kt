package com.universalir.remote.domain.ir

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Protocol frame shape regression tests. These assert wire-level timing
 * invariants, not just that an encoder returns a non-empty signal.
 */
class ProtocolFrameRegressionTest {
    @Test
    fun necExtendedProducesHeaderAndThirtyTwoPayloadBits() {
        val signal = NecExtendedEncoder().encode(address = 0x1234, command = 0xABCD)
        assertEquals(38_000, signal.carrierFrequencyHz)
        assertEquals(67, signal.timingsMicros.size)
        assertEquals(9_000, signal.timingsMicros[0])
        assertEquals(4_500, signal.timingsMicros[1])
        assertEquals(560, signal.timingsMicros.last())
    }

    @Test
    fun nec42StandardEncodesFortyTwoBitsIncludingComplementFields() {
        val signal = Nec42Encoder().encode(address = 0x123, command = 0x5A)

        assertEquals(38_000, signal.carrierFrequencyHz)
        assertEquals(87, signal.timingsMicros.size)
        assertEquals(9_000, signal.timingsMicros[0])
        assertEquals(4_500, signal.timingsMicros[1])
        assertEquals(560, signal.timingsMicros.last())
    }

    @Test
    fun nec42ExtendedEncodesTwentySixBitAddressAndSixteenBitCommand() {
        val signal = Nec42Encoder(extended = true).encode(address = 0x123456, command = 0xABCD)

        assertEquals(38_000, signal.carrierFrequencyHz)
        assertEquals(87, signal.timingsMicros.size)
        assertEquals(9_000, signal.timingsMicros[0])
        assertEquals(4_500, signal.timingsMicros[1])
        assertEquals(560, signal.timingsMicros.last())
    }

    @Test
    fun sonySircSupportsAllThreeStandardFrameLengths() {
        val sirc12 = SonySircEncoder(bitCount = 12, repeatCount = 1).encode(1, 0x15)
        val sirc15 = SonySircEncoder(bitCount = 15, repeatCount = 1).encode(1, 0x15)
        val sirc20 = SonySircEncoder(bitCount = 20, repeatCount = 1).encode(1, 0x15)

        assertEquals(27, sirc12.timingsMicros.size)
        assertEquals(33, sirc15.timingsMicros.size)
        assertEquals(43, sirc20.timingsMicros.size)
        assertTrue(listOf(sirc12, sirc15, sirc20).all { it.carrierFrequencyHz == 40_000 })
    }

    @Test
    fun sonyRepeatFramesIncludeInterFrameGaps() {
        val signal = SonySircEncoder(bitCount = 15, repeatCount = 3).encode(1, 0x15)
        assertEquals(3 * 33 + 2, signal.timingsMicros.size)
        assertEquals(45_000, signal.timingsMicros[33])
        assertEquals(45_000, signal.timingsMicros[67])
    }

    @Test
    fun rc6ToggleChangesSignalWithoutChangingCarrierOrHeader() {
        val normal = Rc6Encoder(toggleBit = false).encode(0x10, 0x20)
        val toggled = Rc6Encoder(toggleBit = true).encode(0x10, 0x20)

        assertEquals(36_000, normal.carrierFrequencyHz)
        assertEquals(2_666, normal.timingsMicros[0])
        assertEquals(889, normal.timingsMicros[1])
        assertEquals(normal.timingsMicros[0], toggled.timingsMicros[0])
        assertEquals(normal.timingsMicros[1], toggled.timingsMicros[1])
        assertFalse(normal.timingsMicros.contentEquals(toggled.timingsMicros))
        assertTrue(normal.totalDurationMicros < IrSignal.MAX_TRANSMISSION_MICROS)
    }

    @Test
    fun pioneerUsesThirtyTwoPayloadBitsAndRepeatsTheFrame() {
        val signal = PioneerEncoder().encode(address = 0xA5, command = 0x38)

        assertEquals(40_000, signal.carrierFrequencyHz)
        // Each 32-bit frame: 2 header timings + 64 data timings + trailing mark.
        assertEquals(67 * 2 + 1, signal.timingsMicros.size)
        assertEquals(8_500, signal.timingsMicros[0])
        assertEquals(4_225, signal.timingsMicros[1])
        assertEquals(500, signal.timingsMicros[66])
        assertEquals(26_000, signal.timingsMicros[67])
        assertEquals(8_500, signal.timingsMicros[68])
        assertEquals(4_225, signal.timingsMicros[69])
        assertEquals(500, signal.timingsMicros.last())
    }

    @Test
    fun kaseikyoProducesFortyEightBitFrameWithExpectedCarrierAndHeader() {
        val signal = KaseikyoEncoder().encode(address = 0x123456, command = 0x02AB)

        assertEquals(38_000, signal.carrierFrequencyHz)
        // 48 bits, each represented by mark + space, plus header and trailing mark.
        assertEquals(99, signal.timingsMicros.size)
        assertEquals(3_456, signal.timingsMicros[0])
        assertEquals(1_728, signal.timingsMicros[1])
        assertEquals(432, signal.timingsMicros.last())
        assertTrue(signal.totalDurationMicros < IrSignal.MAX_TRANSMISSION_MICROS)
    }

    @Test
    fun rcaProducesTwentyFourBitFrameWithComplementFields() {
        val signal = RcaEncoder().encode(address = 0x5, command = 0xA6)

        assertEquals(38_000, signal.carrierFrequencyHz)
        assertEquals(51, signal.timingsMicros.size)
        assertEquals(4_000, signal.timingsMicros[0])
        assertEquals(4_000, signal.timingsMicros[1])
        assertEquals(500, signal.timingsMicros.last())
    }

    @Test
    fun samsungAndNecUseDifferentHeaderTimings() {
        val samsung = Samsung32Encoder().encode(0x07, 0x02)
        val nec = NecEncoder().encode(0x07, 0x02)

        assertEquals(4_500, samsung.timingsMicros[0])
        assertEquals(4_500, samsung.timingsMicros[1])
        assertEquals(9_000, nec.timingsMicros[0])
        assertEquals(4_500, nec.timingsMicros[1])
        assertEquals(67, samsung.timingsMicros.size)
        assertEquals(67, nec.timingsMicros.size)
    }
}
