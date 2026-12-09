package com.universalir.remote.data.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class FlipperIrParserTest {
    @Test
    fun parsesParsedSignalAndPreservesUnknownProtocol() {
        val profile = FlipperIrParser.parse(
            """
            Filetype: IR signals file
            Version: 1
            #
            name: POWER
            type: parsed
            protocol: VendorProtocolX
            address: EE 87 00 00
            command: 5D A0 00 00
            """.trimIndent()
        )

        assertEquals(1, profile.buttons.size)
        val signal = profile.buttons.single().signal as IrCatalogSignal.Parsed
        assertEquals("VendorProtocolX", signal.protocol)
        assertEquals(0x87EEL, signal.addressValue)
        assertEquals(0xA05DL, signal.commandValue)
    }

    @Test
    fun parsesRawSignal() {
        val profile = FlipperIrParser.parse(
            """
            Filetype: IR signals file
            Version: 1
            name: POWER
            type: raw
            frequency: 38000
            duty_cycle: 0.330000
            data: 9000 4500 560 560 560
            """.trimIndent()
        )
        val signal = profile.buttons.single().signal as IrCatalogSignal.Raw
        assertEquals(38000, signal.frequencyHz)
        assertEquals(0.33, signal.dutyCycle, 0.000001)
        assertTrue(signal.timingsMicros.contentEquals(intArrayOf(9000, 4500, 560, 560, 560)))
    }

    @Test
    fun rejectsMalformedRawTimings() {
        try {
            FlipperIrParser.parse(
                """
                Filetype: IR signals file
                Version: 1
                name: BROKEN
                type: raw
                frequency: 38000
                duty_cycle: 0.33
                data: 9000 nope 560
                """.trimIndent()
            )
            fail("Expected malformed raw data to be rejected")
        } catch (_: IrCatalogParseException) {
            // Expected.
        }
    }
}
