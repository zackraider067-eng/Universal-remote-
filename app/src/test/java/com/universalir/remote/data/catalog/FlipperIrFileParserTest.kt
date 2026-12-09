package com.universalir.remote.data.catalog

import com.universalir.remote.domain.ir.IrProtocol
import com.universalir.remote.domain.profile.RemoteCommand
import com.universalir.remote.domain.profile.RemoteKey
import org.junit.Assert.*
import org.junit.Test

class FlipperIrFileParserTest {
    @Test
    fun parsesExtendedNecAndMapsCommonButtons() {
        val source = """
            Filetype: IR signals file
            Version: 1
            name: power
            type: parsed
            protocol: NECext
            address: 08 E7 00 00
            command: 43 BC 00 00
            name: vol+
            type: parsed
            protocol: NECext
            address: 08 E7 00 00
            command: 11 EE 00 00
            name: vol-
            type: parsed
            protocol: NECext
            address: 08 E7 00 00
            command: 1D E2 00 00
            name: ch+
            type: parsed
            protocol: NECext
            address: 08 E7 00 00
            command: 14 EB 00 00
            name: ch-
            type: parsed
            protocol: NECext
            address: 08 E7 00 00
            command: 16 E9 00 00
        """.trimIndent()

        val profile = FlipperIrFileParser.parse(source, "tv", "Example", "Model X", "TVs/Example/Model.ir")
        assertNotNull(profile)
        assertEquals(5, profile!!.commands.size)
        val power = profile.commands[RemoteKey.POWER] as RemoteCommand.Protocol
        assertEquals(IrProtocol.NEC_EXT, power.protocol)
        assertEquals(0xE708, power.address)
        assertEquals(0x43, power.command)
        assertTrue(profile.commands.containsKey(RemoteKey.VOLUME_UP))
        assertTrue(profile.commands.containsKey(RemoteKey.VOLUME_DOWN))
        assertTrue(profile.commands.containsKey(RemoteKey.CHANNEL_UP))
        assertTrue(profile.commands.containsKey(RemoteKey.CHANNEL_DOWN))
        assertFalse(profile.verified)
    }

    @Test
    fun parsesShortRawFramesAndSkipsFramesOverAndroidLimit() {
        val source = """
            name: power
            type: raw
            frequency: 38000
            data: 9000 4500 560 560 560
            name: vol+
            type: raw
            frequency: 38000
            data: 1000000 1000000
        """.trimIndent()
        val profile = FlipperIrFileParser.parse(source, "tv", "Example", "Raw", "TVs/Example/Raw.ir")
        assertNotNull(profile)
        assertEquals(setOf(RemoteKey.POWER), profile!!.commands.keys)
        assertTrue(profile.commands[RemoteKey.POWER] is RemoteCommand.Raw)
    }

    @Test
    fun ignoresUnknownProtocolsAndUnmappedLabels() {
        val source = """
            name: service
            type: parsed
            protocol: UNKNOWN_VENDOR
            address: 01 00 00 00
            command: 02 00 00 00
        """.trimIndent()
        assertNull(FlipperIrFileParser.parse(source, "tv", "Example", "Unknown", "TVs/Example/Unknown.ir"))
    }
}
