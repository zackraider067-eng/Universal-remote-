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
        assertEquals(0xBC43, power.command)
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
duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: vol+
            type: raw
            frequency: 38000
duty_cycle: 0.33
            data: 1000000 1000000
        """.trimIndent()
        val profile = FlipperIrFileParser.parse(source, "tv", "Example", "Raw", "TVs/Example/Raw.ir")
        assertNotNull(profile)
        assertEquals(setOf(RemoteKey.POWER), profile!!.commands.keys)
        assertTrue(profile.commands[RemoteKey.POWER] is RemoteCommand.Raw)
    }


    @Test
    fun retainsLongRawFramesWithinAndroidTransmissionLimit() {
        val timings = List(1_500) { "500" }.joinToString(" ")
        val source = """
            name: long_raw
            type: raw
            frequency: 38000
            duty_cycle: 0.33
            data: $timings
        """.trimIndent()

        val profile = FlipperIrFileParser.parse(
            source, "receiver", "Example", "Long raw", "DVB-T/Example/Long.ir"
        )

        assertNotNull(profile)
        val raw = profile!!.commands[RemoteKey.POWER] as RemoteCommand.Raw
        assertEquals(1_500, raw.timingsMicros.size)
        assertEquals(750_000L, raw.timingsMicros.sumOf { it.toLong() })
    }

    @Test
    fun importsRc5AndFlipperRepeatSuffixLabels() {
        val source = """
            name: power_r
            type: parsed
            protocol: RC5
            address: 00 00 00 00
            command: 0C 00 00 00
            name: vol+_r
            type: parsed
            protocol: RC5
            address: 00 00 00 00
            command: 10 00 00 00
            name: vol-_r
            type: parsed
            protocol: RC5
            address: 00 00 00 00
            command: 11 00 00 00
        """.trimIndent()
        val profile = FlipperIrFileParser.parse(source, "tv", "Philips", "RC5 TV", "TVs/Philips/RC5.ir")
        assertNotNull(profile)
        assertTrue(profile!!.commands[RemoteKey.POWER] is RemoteCommand.Protocol)
        assertTrue(profile.commands.containsKey(RemoteKey.VOLUME_UP))
        assertTrue(profile.commands.containsKey(RemoteKey.VOLUME_DOWN))
        assertEquals(IrProtocol.RC5, (profile.commands[RemoteKey.POWER] as RemoteCommand.Protocol).protocol)
    }

    @Test
    fun parsesNec42ExtendedAndSonyTwentyBitCommands() {
        val source = """
            name: power
            type: parsed
            protocol: NEC42ext
            address: 56 34 12 00
            command: CD AB 00 00
            name: source
            type: parsed
            protocol: SIRC20
            address: 10 02 00 00
            command: 2E 00 00 00
        """.trimIndent()
        val profile = FlipperIrFileParser.parse(source, "tv", "Example", "Multi", "TVs/Example/Multi.ir")
        assertNotNull(profile)
        val nec42 = profile!!.commands[RemoteKey.POWER] as RemoteCommand.Protocol
        val sony = profile.commands[RemoteKey.SOURCE] as RemoteCommand.Protocol
        assertEquals(IrProtocol.NEC42_EXT, nec42.protocol)
        assertEquals(0x123456, nec42.address)
        assertEquals(0xABCD, nec42.command)
        assertEquals(IrProtocol.SONY_SIRC, sony.protocol)
        assertEquals(20, sony.sonyBitCount)
        assertEquals(0x210, sony.address)
    }

    @Test
    fun mapsAirConditionerPresetButtons() {
        val source = """
            name: Temp_17
            type: raw
            frequency: 38000
duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Mode_Cool
            type: raw
            frequency: 38000
duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Fan_High
            type: raw
            frequency: 38000
duty_cycle: 0.33
            data: 9000 4500 560 560 560
        """.trimIndent()
        val profile = FlipperIrFileParser.parse(source, "ac", "Beko", "AC", "ACs/Beko/Beko.ir")
        assertNotNull(profile)
        assertTrue(profile!!.commands.containsKey(RemoteKey.TEMP_17))
        assertTrue(profile.commands.containsKey(RemoteKey.COOL))
        assertTrue(profile.commands.containsKey(RemoteKey.FAN_HIGH))
    }


    @Test
    fun preservesStandardFlipperAirConditionerPresetButtons() {
        val source = """
            name: Cool_hi
            type: raw
            frequency: 38000
            duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Cool_lo
            type: raw
            frequency: 38000
            duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Heat_hi
            type: raw
            frequency: 38000
            duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Heat_lo
            type: raw
            frequency: 38000
            duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Dh
            type: raw
            frequency: 38000
            duty_cycle: 0.33
            data: 9000 4500 560 560 560
        """.trimIndent()

        val profile = FlipperIrFileParser.parse(source, "ac", "Example", "AC presets", "ACs/Example/AC.ir")
        assertNotNull(profile)
        assertEquals(
            setOf(RemoteKey.COOL_HIGH, RemoteKey.COOL_LOW, RemoteKey.HEAT_HIGH, RemoteKey.HEAT_LOW, RemoteKey.DRY),
            profile!!.commands.keys
        )
    }

    @Test
    fun mapsReceiverAndMediaLabelsFromDatabase() {
        val source = """
            name: Guide
            type: raw
            frequency: 38000
duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Info
            type: raw
            frequency: 38000
duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Audio Description
            type: raw
            frequency: 38000
duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Subtitles
            type: raw
            frequency: 38000
duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: SmartHub
            type: raw
            frequency: 38000
duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Next
            type: raw
            frequency: 38000
duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Prev
            type: raw
            frequency: 38000
duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Last
            type: raw
            frequency: 38000
duty_cycle: 0.33
            data: 9000 4500 560 560 560
        """.trimIndent()
        val profile = FlipperIrFileParser.parse(source, "receiver", "Manhattan", "Receiver", "DVB-T/Manhattan/Remote.ir")
        assertNotNull(profile)
        assertTrue(profile!!.commands.containsKey(RemoteKey.GUIDE))
        assertTrue(profile.commands.containsKey(RemoteKey.INFO))
        assertTrue(profile.commands.containsKey(RemoteKey.AUDIO_DESCRIPTION))
        assertTrue(profile.commands.containsKey(RemoteKey.SUBTITLE))
        assertTrue(profile.commands.containsKey(RemoteKey.SMART_HUB))
        assertTrue(profile.commands.containsKey(RemoteKey.NEXT_TRACK))
        assertTrue(profile.commands.containsKey(RemoteKey.PREVIOUS_TRACK))
        assertTrue(profile.commands.containsKey(RemoteKey.LAST_CHANNEL))
        assertFalse(profile.commands.containsKey(RemoteKey.CHANNEL_DOWN))
    }

    @Test
    fun mapsConvertedAndTopLevelCategories() {
        assertEquals("ac", FlipperCatalogCategories.toAppCategory("ACs"))
        assertEquals("projector", FlipperCatalogCategories.toAppCategory("Video_Projector"))
        assertEquals("audio", FlipperCatalogCategories.toAppCategory("DVD_Player"))
        assertEquals("receiver", FlipperCatalogCategories.toAppCategory("DVB-T"))
    }


    @Test
    fun preservesUnmappedButtonNamesAsCustomCommands() {
        val source = """
            name: HDMI 2
            type: raw
            frequency: 38000
            duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: My Special Key
            type: raw
            frequency: 38000
            duty_cycle: 0.33
            data: 9100 4500 560 560 560
            name: My Special Key
            type: raw
            frequency: 38000
            duty_cycle: 0.33
            data: 9200 4500 560 560 560
        """.trimIndent()

        val profile = FlipperIrFileParser.parse(
            source, "receiver", "Example", "Custom receiver", "DVB-T/Example/Custom.ir"
        )

        assertNotNull(profile)
        assertEquals(
            listOf("HDMI 2", "My Special Key", "My Special Key (2)"),
            profile!!.extraCommands.keys.toList()
        )
        assertEquals(3, profile.extraCommands.size)
        assertTrue(profile.commands.isEmpty())
    }


    @Test
    fun preservesAlternateSignalsThatShareAStandardButtonMapping() {
        val source = """
            name: Power
            type: raw
            frequency: 38000
            duty_cycle: 0.33
            data: 9000 4500 560 560 560
            name: Power Off
            type: raw
            frequency: 38000
            duty_cycle: 0.33
            data: 9100 4500 560 560 560
            name: Power_r
            type: raw
            frequency: 38000
            duty_cycle: 0.33
            data: 9200 4500 560 560 560
        """.trimIndent()

        val profile = FlipperIrFileParser.parse(
            source, "tv", "Example", "Power variants", "TVs/Example/Power.ir"
        )

        assertNotNull(profile)
        assertTrue(profile!!.commands.containsKey(RemoteKey.POWER))
        assertEquals(listOf("Power Off"), profile.extraCommands.keys.toList())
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
