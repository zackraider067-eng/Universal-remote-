package com.universalir.remote.ui.remote

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.universalir.remote.domain.profile.RemoteControlEngine
import com.universalir.remote.domain.profile.RemoteKey
import com.universalir.remote.domain.profile.RemoteProfile
import com.universalir.remote.hardware.ir.IRTransmitResult
import kotlinx.coroutines.launch

private fun RemoteKey.label(): String = when (this) {
    RemoteKey.POWER -> "POWER"
    RemoteKey.MUTE -> "MUTE"
    RemoteKey.VOLUME_UP -> "VOL +"
    RemoteKey.VOLUME_DOWN -> "VOL −"
    RemoteKey.CHANNEL_UP -> "CH +"
    RemoteKey.CHANNEL_DOWN -> "CH −"
    RemoteKey.TEMP_UP -> "TEMP +"
    RemoteKey.TEMP_DOWN -> "TEMP −"
    RemoteKey.FAN_SPEED -> "FAN"
    RemoteKey.FAST_FORWARD -> "NEXT"
    RemoteKey.REWIND -> "PREV"
    in RemoteKey.DIGIT_0..RemoteKey.DIGIT_9 -> name.removePrefix("DIGIT_")
    else -> name.replace('_', ' ')
}

@Composable
fun RemoteScreen(
    profile: RemoteProfile,
    irAvailable: Boolean,
    controlEngine: RemoteControlEngine,
    onBack: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val commands = remember(profile.id, profile.commands) {
        profile.commands.entries.sortedBy { it.key.ordinal }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) { TextButton(onClick = onBack) { Text("← Saved profiles") } }
            Text(profile.displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("${profile.brand} · ${profile.modelOrFamily}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                if (profile.verified) "Verified code profile" else "Unverified profile",
                style = MaterialTheme.typography.labelMedium,
                color = if (profile.verified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(14.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (irAvailable) "IR emitter available" else "No IR emitter detected", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (profile.verified) "Only commands stored in this profile are shown."
                        else "This profile is not marked as verified. Confirm its source before transmitting.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (commands.isEmpty()) {
                Text("This profile contains no commands.")
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(commands, key = { it.key.name }) { entry ->
                        OutlinedButton(
                            onClick = {
                                when {
                                    !irAvailable -> scope.launch { snackbarHostState.showSnackbar("This phone has no IR emitter.") }
                                    !profile.verified -> scope.launch { snackbarHostState.showSnackbar("Transmission blocked: this profile is not verified.") }
                                    else -> when (val result = controlEngine.send(profile, entry.key)) {
                                        IRTransmitResult.Sent -> scope.launch { snackbarHostState.showSnackbar("${entry.key.label()} command sent.") }
                                        is IRTransmitResult.Failure -> scope.launch { snackbarHostState.showSnackbar(result.reason) }
                                    }
                                }
                            },
                            enabled = irAvailable && profile.verified,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(entry.key.label()) }
                    }
                }
            }
            Text(
                "Only saved profile commands can be transmitted. No generic or guessed codes are used.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 10.dp)
            )
        }
    }
}