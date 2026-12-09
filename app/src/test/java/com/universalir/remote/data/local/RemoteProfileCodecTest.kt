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
