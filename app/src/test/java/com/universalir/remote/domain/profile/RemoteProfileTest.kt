package com.universalir.remote.domain.profile

import com.universalir.remote.domain.ir.IrProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteProfileTest {
    private fun validProfile(
        id: String = "tv-sample",
        brand: String = "Sample",
        commands: Map<RemoteKey, RemoteCommand> = mapOf(
            RemoteKey.POWER to RemoteCommand.Protocol(IrProtocol.NEC, 0, 0x10)
        )
    ) = RemoteProfile(
        id, "tv", brand, "Family A", "$brand TV", commands,
        "User supplied/test fixture", verified = false
    )

    @Test fun acceptsWellFormedUnverifiedProfile() {
        assertTrue(RemoteProfileValidator.validate(validProfile()).isEmpty())
    }

    @Test fun rejectsMissingProvenanceAndCommands() {
        val errors = RemoteProfileValidator.validate(
            validProfile().copy(source = "", commands = emptyMap())
        )
        assertTrue(errors.any { it.contains("source") })
        assertTrue(errors.any { it.contains("command") })
    }

    @Test fun repositorySearchesByBrandAndCategory() {
        val repository = InMemoryRemoteProfileRepository(listOf(validProfile()))
        assertEquals(1, repository.search("tv", "sam").size)
        assertTrue(repository.search("receiver", "sam").isEmpty())
    }

    @Test fun repositoryDoesNotSaveInvalidProfile() {
        val repository = InMemoryRemoteProfileRepository()
        val invalid = validProfile().copy(commands = emptyMap())
        assertFalse(repository.save(invalid).isEmpty())
        assertEquals(null, repository.getById(invalid.id))
    }

    @Test fun repositoryReplacesAndRemovesByStableId() {
        val repository = InMemoryRemoteProfileRepository(listOf(validProfile()))
        assertTrue(repository.save(validProfile(brand = "Updated")).isEmpty())
        assertEquals("Updated", repository.getById("tv-sample")?.brand)
        assertNotNull(repository.getById("tv-sample"))
        assertTrue(repository.remove("tv-sample"))
        assertFalse(repository.remove("tv-sample"))
    }
}
