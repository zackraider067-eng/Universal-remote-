package com.universalir.remote.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceCategoriesTest {
    @Test
    fun categoriesHaveUniqueIds() {
        val ids = DeviceCategories.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun initialCatalogContainsTenCategories() {
        assertEquals(10, DeviceCategories.all.size)
    }

    @Test
    fun everyCategoryHasDisplayContent() {
        assertTrue(
            DeviceCategories.all.all {
                it.name.isNotBlank() &&
                    it.description.isNotBlank() &&
                    it.emoji.isNotBlank()
            }
        )
    }
}
