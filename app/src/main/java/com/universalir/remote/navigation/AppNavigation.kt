package com.universalir.remote.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import com.universalir.remote.domain.model.DeviceCategory
import com.universalir.remote.domain.model.DeviceCategories
import com.universalir.remote.domain.profile.RemoteControlEngine
import com.universalir.remote.domain.profile.RemoteProfile
import com.universalir.remote.domain.profile.RemoteProfileRepository
import com.universalir.remote.hardware.ir.IRHardwareManager
import com.universalir.remote.ui.home.HomeScreen
import com.universalir.remote.ui.editor.RemoteProfileEditorScreen
import com.universalir.remote.ui.library.ProfileLibraryScreen
import com.universalir.remote.ui.catalog.OfflineCatalogScreen
import com.universalir.remote.ui.remote.RemoteScreen
import com.universalir.remote.ui.setup.DeviceSetupScreen
import com.universalir.remote.ui.settings.SettingsScreen

private sealed interface Destination {
    data object Home : Destination
    data object Settings : Destination
    data class Setup(val category: DeviceCategory) : Destination
    data class Library(val category: DeviceCategory, val manufacturer: String) : Destination
    data class Catalog(val category: DeviceCategory, val manufacturer: String) : Destination
    data class Editor(val category: DeviceCategory, val manufacturer: String) : Destination
    data class Remote(val profile: RemoteProfile) : Destination
}

@Composable
fun AppNavigation(
    irHardwareManager: IRHardwareManager,
    profileRepository: RemoteProfileRepository,
    controlEngine: RemoteControlEngine
) {
    var destination by remember { mutableStateOf<Destination>(Destination.Home) }
    BackHandler(destination !is Destination.Home) {
        destination = when (val current = destination) {
            is Destination.Remote -> {
                val category = DeviceCategories.all.firstOrNull { it.id == current.profile.categoryId }
                if (category != null) Destination.Library(category, current.profile.brand) else Destination.Home
            }
            is Destination.Catalog -> Destination.Library(current.category, current.manufacturer)
            is Destination.Library -> Destination.Setup(current.category)
            is Destination.Editor -> Destination.Library(current.category, current.manufacturer)
            is Destination.Setup -> Destination.Home
            Destination.Settings -> Destination.Home
            Destination.Home -> Destination.Home
        }
    }
    when (val current = destination) {
        Destination.Home -> HomeScreen(
            irAvailable = irHardwareManager.isIrEmitterAvailable(),
            onCategorySelected = { destination = Destination.Setup(it) },
            onSettingsClick = { destination = Destination.Settings }
        )
        Destination.Settings -> SettingsScreen(
            irHardwareManager = irHardwareManager,
            onBack = { destination = Destination.Home }
        )
        is Destination.Setup -> DeviceSetupScreen(
            category = current.category,
            onBack = { destination = Destination.Home },
            onManufacturerSelected = { destination = Destination.Library(current.category, it) }
        )
        is Destination.Library -> ProfileLibraryScreen(
            category = current.category,
            selectedManufacturer = current.manufacturer,
            repository = profileRepository,
            onBack = { destination = Destination.Setup(current.category) },
            onCreateProfile = { destination = Destination.Editor(current.category, current.manufacturer) },
            onBrowseCatalog = { destination = Destination.Catalog(current.category, current.manufacturer) },
            onProfileSelected = { destination = Destination.Remote(it) }
        )
        is Destination.Catalog -> OfflineCatalogScreen(
            category = current.category,
            selectedManufacturer = current.manufacturer,
            repository = profileRepository,
            onBack = { destination = Destination.Library(current.category, current.manufacturer) },
            onProfileSaved = { destination = Destination.Library(current.category, current.manufacturer) }
        )
        is Destination.Editor -> RemoteProfileEditorScreen(
            categoryId = current.category.id,
            categoryName = current.category.name,
            manufacturer = current.manufacturer,
            repository = profileRepository,
            onBack = { destination = Destination.Library(current.category, current.manufacturer) },
            onSaved = { destination = Destination.Library(current.category, current.manufacturer) }
        )
        is Destination.Remote -> RemoteScreen(
            profile = current.profile,
            irAvailable = irHardwareManager.isIrEmitterAvailable(),
            controlEngine = controlEngine,
            onProfileVerified = { verifiedProfile ->
                val errors = profileRepository.save(verifiedProfile)
                if (errors.isEmpty()) destination = Destination.Remote(verifiedProfile)
                errors
            },
            onBack = {
                val category = DeviceCategories.all.firstOrNull { it.id == current.profile.categoryId }
                destination = if (category != null) Destination.Library(category, current.profile.brand) else Destination.Home
            }
        )
    }
}