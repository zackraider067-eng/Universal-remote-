package com.universalir.remote.ui.setup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.universalir.remote.domain.model.DeviceCategory
private val brands=mapOf(
 "tv" to listOf("Samsung","LG","Sony","TCL","Hisense","Toshiba","Philips","Panasonic","Sharp","Apex","Other / Generic"),
 "receiver" to listOf("Manhattan","Apex","ICOM","Starsat","Tiger","Geant","Strong","Other / Generic"),
 "ac" to listOf("Gree","Midea","Carrier","Daikin","LG","Samsung","Sharp","Beko","Other / Generic"),
 "audio" to listOf("Sony","Samsung","LG","JBL","Yamaha","Pioneer","Other / Generic"),
 "projector" to listOf("Epson","BenQ","ViewSonic","Optoma","Sony","Other / Generic"),
 "fan" to listOf("Midea","Gree","Generic IR"), "led" to listOf("RGB LED","Generic IR"),
 "purifier" to listOf("Philips","Xiaomi","Sharp","Generic IR"), "heater" to listOf("Generic IR"), "other" to listOf("Other / Generic")
)
@Composable fun DeviceSetupScreen(category:DeviceCategory,onBack:()->Unit,onManufacturerSelected:(String)->Unit) {
 var query by remember { mutableStateOf("") }
 val options=(brands[category.id]?:listOf("Other / Generic")).filter{it.contains(query,true)}
 Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
  Column(Modifier.fillMaxSize().padding(horizontal=20.dp)) {
   Spacer(Modifier.height(16.dp)); TextButton(onClick=onBack){Text("← Back")}
   Text(category.name,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
   Text("Choose the manufacturer",color=MaterialTheme.colorScheme.onSurfaceVariant)
   Spacer(Modifier.height(14.dp))
   OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,label={Text("Search brands")})
   Spacer(Modifier.height(10.dp))
   LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
    items(options){ brand-> Card(Modifier.fillMaxWidth().clickable{onManufacturerSelected(brand)},colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
     Text(brand,Modifier.padding(18.dp),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
    }}
   }
  }
 }
}