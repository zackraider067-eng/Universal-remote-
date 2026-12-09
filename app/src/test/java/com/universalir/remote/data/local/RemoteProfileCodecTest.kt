package com.universalir.remote.data.local

import com.universalir.remote.domain.ir.IrProtocol
import com.universalir.remote.domain.profile.RemoteCommand
import com.universalir.remote.domain.profile.RemoteKey
import com.universalir.remote.domain.profile.RemoteProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteProfileCodecTest {
    private fun sample() = RemoteProfile(
        id = "living-room|tv",
        categoryId = "tv",
        brand = "Acme\nElectronics",
        modelOrFamily = "Model A",
        displayName = "Living room / TV",
        commands = mapOf(
            RemoteKey.POWER to RemoteCommand.Protocol(IrProtocol.NEC, 0x12, 0x34),
            RemoteKey.VOLUME_UP to RemoteCommand.Raw(38_000, listOf(9000, 4500, 560, 560))
        ),
        source = "User supplied",
        verified = false,
        notes = "line one\nline two | safe"
    )

    @Test fun roundTripsProtocolAndRawCommandsAndText() {
        val original = sample()
        assertEquals(original, RemoteProfileCodec.decode(RemoteProfileCodec.encode(original)))
    }

    @Test fun roundTripsExtendedNecCommands() {
        val profile = sample().copy(
            commands = mapOf(
                RemoteKey.POWER to RemoteCommand.Protocol(IrProtocol.NEC_EXT, 0xE708, 0xBC43)
            )
        )
        assertEquals(profile, RemoteProfileCodec.decode(RemoteProfileCodec.encode(profile)))
    }


    @Test fun roundTripsArbitraryNamedCommands() {
        val original = sample().copy(
            extraCommands = linkedMapOf(
                "HDMI 2" to RemoteCommand.Raw(38_000, listOf(9000, 4500, 560, 560)),
                "Custom|Button" to RemoteCommand.Protocol(IrProtocol.NEC, 0x02, 0x03)
            )
        )
        assertEquals(original, RemoteProfileCodec.decode(RemoteProfileCodec.encode(original)))
        val customOnly = original.copy(commands = emptyMap())
        assertEquals(customOnly, RemoteProfileCodec.decode(RemoteProfileCodec.encode(customOnly)))
    }

    @Test fun readsLegacyV1Profiles() {
        val legacy = """
            UNIVERSAL_IR_PROFILE_V1
            P|6c6567616379|7476|41|4d|4c6567616379|5573657220737570706c696564|66616c7365|
            C|POWER|P|NEC|18|52|12
        """.trimIndent()
        val decoded = RemoteProfileCodec.decode(legacy)
        assertEquals("legacy", decoded.id)
        assertEquals(RemoteCommand.Protocol(IrProtocol.NEC, 18, 52), decoded.commands[RemoteKey.POWER])
        assertTrue(decoded.extraCommands.isEmpty())
    }

    @Test fun rejectsOversizedProfileFiles() {
        val oversized = "x".repeat(256 * 1024 + 1)
        val result = runCatching { RemoteProfileCodec.decode(oversized) }
        assertTrue(result.isFailure)
    }

    @Test fun rejectsRawCommandsWithTooManyTimingValues() {
        val profile = sample().copy(
            commands = mapOf(RemoteKey.POWER to RemoteCommand.Raw(38_000, List(4_097) { 500 }))
        )
        val result = runCatching { RemoteProfileCodec.decode(RemoteProfileCodec.encode(profile)) }
        assertTrue(result.isFailure)
    }

    @Test fun rejectsUnknownFormat() {
        val result = runCatching { RemoteProfileCodec.decode("not-a-profile") }
        assertTrue(result.isFailure)
    }

    @Test fun encodedTextDoesNotLeakDelimitersOrNewlines() {
        val encoded = RemoteProfileCodec.encode(sample())
        assertFalse(encoded.contains("Acme\nElectronics"))
        assertFalse(encoded.contains("line one\nline two"))
        assertEquals(sample(), RemoteProfileCodec.decode(encoded))
    }
}
