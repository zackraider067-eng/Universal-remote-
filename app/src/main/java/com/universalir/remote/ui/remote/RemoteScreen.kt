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
    RemoteKey.FAST_FORWARD -> "FAST FORWARD"
    RemoteKey.REWIND -> "REWIND"
    RemoteKey.NEXT_TRACK -> "NEXT TRACK"
    RemoteKey.PREVIOUS_TRACK -> "PREVIOUS TRACK"
    in RemoteKey.DIGIT_0..RemoteKey.DIGIT_9 -> name.removePrefix("DIGIT_")
    else -> name.replace('_', ' ')
}

@Composable
fun RemoteScreen(
    profile: RemoteProfile,
    irAvailable: Boolean,
    controlEngine: RemoteControlEngine,
    onBack: () -> Unit,
    onProfileVerified: (RemoteProfile) -> List<String>
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var testPermission by remember(profile.id, profile.verified) { mutableStateOf(profile.verified) }
    var testCommandSent by remember(profile.id) { mutableStateOf(false) }
    var showTestDialog by remember { mutableStateOf(false) }
    var pendingTestKey by remember { mutableStateOf<RemoteKey?>(null) }
    val commands = remember(profile.id, profile.commands) {
        profile.commands.entries.sortedBy { it.key.ordinal }
    }

    fun sendCommand(key: RemoteKey) {
        if (!irAvailable) {
            scope.launch { snackbarHostState.showSnackbar("This phone has no IR emitter.") }
            return
        }
        when (val result = controlEngine.send(profile, key)) {
            IRTransmitResult.Sent -> {
                if (!profile.verified) testCommandSent = true
                scope.launch { snackbarHostState.showSnackbar("${key.label()} command transmitted. Check whether the device responded.") }
            }
            is IRTransmitResult.Failure -> scope.launch {
                snackbarHostState.showSnackbar(result.reason)
            }
        }
    }

    if (showTestDialog) {
        AlertDialog(
            onDismissRequest = { showTestDialog = false; pendingTestKey = null },
            title = { Text("Test an unverified code?") },
            text = {
                Text(
                    "This is a community-sourced candidate, not a confirmed match. Keep the target device in line of sight. Sending the code does not mark it verified."
                )
            },
            confirmButton = {
                Button(onClick = {
                    testPermission = true
                    showTestDialog = false
                    pendingTestKey?.let { sendCommand(it) }
                    pendingTestKey = null
                }) { Text("Send test command") }
            },
            dismissButton = {
                TextButton(onClick = { showTestDialog = false; pendingTestKey = null }) {
                    Text("Cancel")
                }
            }
        )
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
                if (profile.verified) "Verified code profile" else "Unverified database candidate",
                style = MaterialTheme.typography.labelMedium,
                color = if (profile.verified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(14.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (irAvailable) "IR emitter available" else "No IR emitter detected", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (profile.verified) "Only commands stored in this profile are shown."
                        else "Test a command first. Mark this profile verified only after the target device actually responds.",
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
                                if (!profile.verified && !testPermission) {
                                    pendingTestKey = entry.key
                                    showTestDialog = true
                                } else {
                                    sendCommand(entry.key)
                                }
                            },
                            enabled = irAvailable,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(entry.key.label()) }
                    }
                }
            }
            if (!profile.verified && testCommandSent) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("Did the target device respond?", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Only confirm if you observed the device react to the test command.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val errors = onProfileVerified(profile.copy(verified = true))
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (errors.isEmpty()) "Profile marked verified."
                                        else errors.joinToString()
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("The device responded — mark verified") }
                    }
                }
            }
            Text(
                "Only commands stored in this profile can be transmitted. No guessed codes are used.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 10.dp)
            )
        }
    }
}
