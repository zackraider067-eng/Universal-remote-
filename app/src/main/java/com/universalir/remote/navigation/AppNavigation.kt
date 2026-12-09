package com.universalir.remote.navigation
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import com.universalir.remote.domain.model.DeviceCategory
import com.universalir.remote.hardware.ir.IRHardwareManager
import com.universalir.remote.ui.home.HomeScreen
import com.universalir.remote.ui.setup.DeviceSetupScreen
import com.universalir.remote.ui.remote.RemoteScreen
private sealed interface Destination {
 data object Home: Destination
 data class Setup(val category:DeviceCategory): Destination
 data class Remote(val category:DeviceCategory,val manufacturer:String): Destination
}
@Composable fun AppNavigation(irHardwareManager:IRHardwareManager) {
 var destination by remember { mutableStateOf<Destination>(Destination.Home) }
 BackHandler(destination !is Destination.Home) {
  destination=when(val d=destination){ is Destination.Remote->Destination.Setup(d.category); is Destination.Setup->Destination.Home; Destination.Home->Destination.Home }
 }
 when(val d=destination) {
  Destination.Home->HomeScreen(irAvailable=irHardwareManager.isIrEmitterAvailable(),onCategorySelected={destination=Destination.Setup(it)})
  is Destination.Setup->DeviceSetupScreen(d.category,{destination=Destination.Home}) { destination=Destination.Remote(d.category,it) }
  is Destination.Remote->RemoteScreen(d.category,d.manufacturer,irHardwareManager.isIrEmitterAvailable()){destination=Destination.Setup(d.category)}
 }
}