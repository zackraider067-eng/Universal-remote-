package com.universalir.remote.ui.home
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.universalir.remote.domain.model.DeviceCategories
import com.universalir.remote.domain.model.DeviceCategory
@Composable fun HomeScreen(irAvailable:Boolean,onCategorySelected:(DeviceCategory)->Unit,onSettingsClick:()->Unit){
 Surface(Modifier.fillMaxSize(),color=MaterialTheme.colorScheme.background){
  Column(Modifier.fillMaxSize().padding(horizontal=20.dp)){
   Spacer(Modifier.height(24.dp))
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
    Column{Text("UNIVERSAL",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold);Text("IR Remote",style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)}
    IconButton(onClick=onSettingsClick){Icon(Icons.Default.Settings,contentDescription="Settings")}
   }
   Spacer(Modifier.height(18.dp))
   Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
    Column(Modifier.padding(16.dp)){Text(if(irAvailable)"IR emitter detected" else "No IR emitter detected",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold);Text(if(irAvailable)"Your phone can send infrared commands." else "Browse categories. IR control requires a phone with an IR blaster.",color=MaterialTheme.colorScheme.onSurfaceVariant)}
   }
   Spacer(Modifier.height(20.dp));Text("Choose a device",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold);Spacer(Modifier.height(10.dp))
   LazyVerticalGrid(columns=GridCells.Fixed(2),modifier=Modifier.weight(1f),contentPadding=PaddingValues(bottom=20.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
    items(DeviceCategories.all,key={it.id}){c->Card(Modifier.fillMaxWidth().height(142.dp).clickable{onCategorySelected(c)},shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
     Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.SpaceBetween){Text(c.emoji,style=MaterialTheme.typography.headlineMedium);Column{Text(c.name,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text(c.description,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}
    }}
   }
  }
 }
}