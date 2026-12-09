package com.universalir.remote.domain.profile

interface RemoteProfileRepository {
    fun getById(id: String): RemoteProfile?
    fun search(categoryId: String, query: String = ""): List<RemoteProfile>
    fun save(profile: RemoteProfile): List<String>
    fun remove(id: String): Boolean
}

/** In-memory domain implementation; persistent Android storage is a separate milestone. */
class InMemoryRemoteProfileRepository(
    initialProfiles: List<RemoteProfile> = emptyList()
) : RemoteProfileRepository {
    private val profiles = linkedMapOf<String, RemoteProfile>()

    init {
        initialProfiles.forEach { profile ->
            val errors = RemoteProfileValidator.validate(profile)
            require(errors.isEmpty()) { "Invalid initial profile: ${errors.joinToString()}" }
            require(profiles.put(profile.id, profile) == null) { "Duplicate profile ID: ${profile.id}" }
        }
    }

    override fun getById(id: String): RemoteProfile? = profiles[id]

    override fun search(categoryId: String, query: String): List<RemoteProfile> {
        val normalized = query.trim().lowercase()
        return profiles.values.filter { profile ->
            profile.categoryId.equals(categoryId, ignoreCase = true) &&
                (normalized.isEmpty() ||
                    profile.brand.lowercase().contains(normalized) ||
                    profile.modelOrFamily.lowercase().contains(normalized) ||
                    profile.displayName.lowercase().contains(normalized))
        }
    }

    override fun save(profile: RemoteProfile): List<String> {
        val errors = RemoteProfileValidator.validate(profile)
        if (errors.isEmpty()) profiles[profile.id] = profile
        return errors
    }

    override fun remove(id: String): Boolean = profiles.remove(id) != null
}
