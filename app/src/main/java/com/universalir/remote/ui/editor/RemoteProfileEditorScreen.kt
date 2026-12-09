package com.universalir.remote.ui.editor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.universalir.remote.domain.ir.IrProtocol
import com.universalir.remote.domain.profile.RemoteCommand
import com.universalir.remote.domain.profile.RemoteKey
import com.universalir.remote.domain.profile.RemoteProfile
import com.universalir.remote.domain.profile.RemoteProfileRepository
import com.universalir.remote.domain.profile.RemoteProfileValidator
import java.util.UUID

@Composable
fun RemoteProfileEditorScreen(
    categoryId: String,
    categoryName: String,
    manufacturer: String,
    repository: RemoteProfileRepository,
    onBack: () -> Unit,
    onSaved: (RemoteProfile) -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var keyName by remember { mutableStateOf("POWER") }
    var protocolName by remember { mutableStateOf("NEC") }
    var address by remember { mutableStateOf("0") }
    var commandCode by remember { mutableStateOf("0") }
    var sonyBits by remember { mutableStateOf("12") }
    var rawMode by remember { mutableStateOf(false) }
    var carrier by remember { mutableStateOf("38000") }
    var timings by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val commands = remember { mutableStateMapOf<RemoteKey, RemoteCommand>() }

    fun addCommand() {
        try {
            val key = RemoteKey.valueOf(keyName.trim().uppercase())
            val command = if (rawMode) {
                val values = timings.split(",").map { it.trim().toInt() }
                RemoteCommand.Raw(carrier.trim().toInt(), values)
            } else {
                val protocol = IrProtocol.valueOf(protocolName.trim().uppercase())
                RemoteCommand.Protocol(
                    protocol = protocol,
                    address = address.trim().toInt(),
                    command = commandCode.trim().toInt(),
                    sonyBitCount = sonyBits.trim().toInt()
                )
            }
            val candidate = RemoteProfile(
                id = "draft",
                categoryId = categoryId,
                brand = manufacturer,
                modelOrFamily = model.ifBlank { "Unspecified model" },
                displayName = displayName.ifBlank { "Draft profile" },
                commands = mapOf(key to command),
                source = source.ifBlank { "Not supplied" },
                verified = false,
                notes = notes
            )
            val errors = RemoteProfileValidator.validate(candidate)
            require(errors.none { it.contains(key.name) }) { errors.filter { it.contains(key.name) }.joinToString("\\n") }
            commands[key] = command
            message = "${key.name} command added. Profile remains unverified."
        } catch (error: Exception) {
            message = "Could not add command: ${error.message ?: "Check the entered values."}"
        }
    }

    fun saveProfile() {
        val profile = RemoteProfile(
            id = UUID.randomUUID().toString(),
            categoryId = categoryId,
            brand = manufacturer,
            modelOrFamily = model.trim(),
            displayName = displayName.trim(),
            commands = commands.toMap(),
            source = source.trim(),
            verified = false,
            notes = notes.trim()
        )
        val errors = RemoteProfileValidator.validate(profile)
        if (errors.isNotEmpty()) {
            message = errors.joinToString("\\n")
            return
        }
        val saveErrors = repository.save(profile)
        if (saveErrors.isNotEmpty()) {
            message = saveErrors.joinToString("\\n")
        } else {
            onSaved(profile)
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onBack) { Text("← Back to profiles") }
            Text("Create remote profile", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("$categoryName · $manufacturer", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 28.dp)) {
                item {
                    Text("Profile details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(displayName, { displayName = it }, Modifier.fillMaxWidth(), label = { Text("Profile name") }, singleLine = true)
                    OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(), label = { Text("Model / model family") }, singleLine = true)
                    OutlinedTextField(source, { source = it }, Modifier.fillMaxWidth(), label = { Text("Code source (required)") }, supportingText = { Text("Example: measured from original remote with an IR receiver") })
                    OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notes (optional)") }, minLines = 2)
                }
                item {
                    HorizontalDivider()
                    Text("Add a button command", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Key names must match the list, e.g. POWER, VOLUME_UP, CHANNEL_DOWN, DIGIT_1.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(keyName, { keyName = it }, Modifier.fillMaxWidth(), label = { Text("Remote key") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilterChip(selected = !rawMode, onClick = { rawMode = false }, label = { Text("Protocol") })
                        FilterChip(selected = rawMode, onClick = { rawMode = true }, label = { Text("Raw timings") })
                    }
                    if (!rawMode) {
                        OutlinedTextField(protocolName, { protocolName = it }, Modifier.fillMaxWidth(), label = { Text("Protocol: NEC / NEC_EXT / NEC42 / NEC42_EXT / RC5 / RC6 / KASEIKYO / RCA / PIONEER / SAMSUNG32 / SONY_SIRC") }, singleLine = true)
                        OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("Address (decimal)") }, singleLine = true)
                        OutlinedTextField(commandCode, { commandCode = it }, Modifier.fillMaxWidth(), label = { Text("Command (decimal)") }, singleLine = true)
                        if (protocolName.trim().equals("SONY_SIRC", true)) {
                            OutlinedTextField(sonyBits, { sonyBits = it }, Modifier.fillMaxWidth(), label = { Text("Sony frame size: 12, 15 or 20") }, singleLine = true)
                        }
                    } else {
                        OutlinedTextField(carrier, { carrier = it }, Modifier.fillMaxWidth(), label = { Text("Carrier frequency in Hz (e.g. 38000)") }, singleLine = true)
                        OutlinedTextField(timings, { timings = it }, Modifier.fillMaxWidth(), label = { Text("Durations in microseconds, comma separated") }, minLines = 3)
                        Text("Enter alternating mark/space durations beginning with a mark. The complete frame must be shorter than 2 seconds.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = { addCommand() }, modifier = Modifier.fillMaxWidth()) { Text("Add / replace this key") }
                }
                item {
                    Text("Commands added: ${commands.size}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                items(commands.toList().sortedBy { it.first.name }) { (key, command) ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(key.name, fontWeight = FontWeight.SemiBold)
                                Text(if (command is RemoteCommand.Raw) "Raw IR · ${command.timingsMicros.size} timings" else "Protocol · ${(command as RemoteCommand.Protocol).protocol.name}", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { commands.remove(key) }) { Text("Remove") }
                        }
                    }
                }
                item {
                    message?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    Text("Safety: every manually created profile is saved as NOT VERIFIED. Creating it does not unlock transmission.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { saveProfile() }, modifier = Modifier.fillMaxWidth()) { Text("Validate and save profile") }
                }
            }
        }
    }
}
