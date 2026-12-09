package com.universalir.remote.ui.remote
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import com.universalir.remote.domain.model.DeviceCategory
@Composable fun RemoteScreen(category:DeviceCategory,manufacturer:String,irAvailable:Boolean,onBack:()->Unit) {
 val keys=when(category.id){
  "tv"->listOf("SOURCE","MENU","HOME","VOL −","OK","VOL +","CH −","BACK","CH +","1","2","3","4","5","6","7","8","9","−/−−","0","MUTE")
  "receiver"->listOf("MENU","EPG","FAV","VOL −","OK","VOL +","CH −","EXIT","CH +","1","2","3","4","5","6","7","8","9","RECALL","0","INFO")
  "ac"->listOf("POWER","MODE","TEMP +","TEMP −","FAN","SWING","TIMER","SLEEP","ON/OFF")
  else->listOf("POWER","MODE","UP","DOWN","LEFT","OK","RIGHT","MENU","BACK")
 }
 Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background) {
  Column(Modifier.fillMaxSize().padding(horizontal=20.dp),horizontalAlignment=Alignment.CenterHorizontally) {
   Spacer(Modifier.height(12.dp)); Row(Modifier.fillMaxWidth()){TextButton(onClick=onBack){Text("← Change device")}}
   Text(manufacturer+" "+category.name,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
   Text("Universal remote template",color=MaterialTheme.colorScheme.onSurfaceVariant)
   Spacer(Modifier.height(16.dp))
   Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
    Column(Modifier.fillMaxWidth().padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally){
     Text("POWER",style=MaterialTheme.typography.labelLarge); Spacer(Modifier.height(6.dp))
     OutlinedButton(onClick={},enabled=false){Text("⏻")}
     Text(if(irAvailable)"IR detected · profile not configured" else "No IR emitter detected",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
   }
   Spacer(Modifier.height(12.dp))
   LazyVerticalGrid(columns=GridCells.Fixed(3),modifier=Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
    items(keys){key->OutlinedButton(onClick={},enabled=false,modifier=Modifier.fillMaxWidth()){Text(key)}}
   }
   Text("Buttons remain disabled until a verified IR profile is assigned.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(vertical=10.dp))
  }
 }
}