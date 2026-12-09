package com.universalir.remote.data.local

import android.content.Context
import com.universalir.remote.domain.profile.RemoteProfile
import com.universalir.remote.domain.profile.RemoteProfileRepository

/**
 * Durable local profile storage backed by Android SharedPreferences.
 * Each profile is stored independently, so one damaged record does not hide others.
 */
class SharedPreferencesRemoteProfileRepository(context: Context) : RemoteProfileRepository {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME, Context.MODE_PRIVATE
    )

    override fun getById(id: String): RemoteProfile? =
        preferences.getString(storageKey(id), null)?.let(::decodeOrNull)

    override fun search(categoryId: String, query: String): List<RemoteProfile> {
        val normalizedCategory = categoryId.trim()
        val normalizedQuery = query.trim()
        return preferences.all.values
            .filterIsInstance<String>()
            .mapNotNull(::decodeOrNull)
            .filter { profile ->
                profile.categoryId.equals(normalizedCategory, ignoreCase = true) &&
                    (normalizedQuery.isEmpty() ||
                        profile.brand.contains(normalizedQuery, ignoreCase = true) ||
                        profile.modelOrFamily.contains(normalizedQuery, ignoreCase = true) ||
                        profile.displayName.contains(normalizedQuery, ignoreCase = true))
            }
            .sortedWith(compareBy<RemoteProfile> { it.brand.lowercase() }.thenBy { it.displayName.lowercase() })
    }

    override fun save(profile: RemoteProfile): List<String> {
        val errors = com.universalir.remote.domain.profile.RemoteProfileValidator.validate(profile)
        if (errors.isNotEmpty()) return errors
        val saved = preferences.edit()
            .putString(storageKey(profile.id), RemoteProfileCodec.encode(profile))
            .commit()
        return if (saved) emptyList() else listOf("Could not persist the remote profile.")
    }

    override fun remove(id: String): Boolean {
        val key = storageKey(id)
        if (!preferences.contains(key)) return false
        return preferences.edit().remove(key).commit()
    }

    private fun decodeOrNull(value: String): RemoteProfile? =
        runCatching { RemoteProfileCodec.decode(value) }.getOrNull()

    private fun storageKey(id: String): String = PROFILE_KEY_PREFIX + id.toByteArray(Charsets.UTF_8)
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private companion object {
        const val PREFERENCES_NAME = "universal_ir_profiles"
        const val PROFILE_KEY_PREFIX = "profile_"
    }
}
