package com.universalir.remote.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.universalir.remote.data.local.RemoteProfileCodec
import com.universalir.remote.domain.model.DeviceCategory
import com.universalir.remote.domain.profile.RemoteProfile
import com.universalir.remote.domain.profile.RemoteProfileRepository

@Composable
fun ProfileLibraryScreen(
    category: DeviceCategory,
    selectedManufacturer: String,
    repository: RemoteProfileRepository,
    onBack: () -> Unit,
    onCreateProfile: () -> Unit,
    onBrowseCatalog: () -> Unit,
    onProfileSelected: (RemoteProfile) -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var refreshKey by remember { mutableIntStateOf(0) }
    var profilePendingDelete by remember { mutableStateOf<RemoteProfile?>(null) }
    var profilePendingExport by remember { mutableStateOf<RemoteProfile?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                val encoded = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("Could not open the selected file.")
                val profile = RemoteProfileCodec.decode(encoded).copy(verified = false)
                require(profile.categoryId.equals(category.id, ignoreCase = true)) {
                    "This profile belongs to a different device category."
                }
                require(
                    selectedManufacturer.equals("Other / Generic", ignoreCase = true) ||
                        profile.brand.equals(selectedManufacturer, ignoreCase = true)
                ) { "This profile belongs to a different manufacturer." }
                val errors = repository.save(profile)
                require(errors.isEmpty()) { errors.joinToString("\\n") }
                profile
            }
            statusMessage = result.fold(
                onSuccess = { "Imported as unverified: ${it.displayName}" },
                onFailure = { "Import failed: ${it.message ?: "Invalid profile file."}" }
            )
            if (result.isSuccess) refreshKey++
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val profile = profilePendingExport
        if (uri != null && profile != null) {
            val result = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(RemoteProfileCodec.encode(profile))
                } ?: error("Could not create the destination file.")
            }
            statusMessage = result.fold(
                onSuccess = { "Exported: ${profile.displayName}" },
                onFailure = { "Export failed: ${it.message ?: "Storage error."}" }
            )
        }
        profilePendingExport = null
    }

    val profiles = remember(category.id, query, selectedManufacturer, refreshKey) {
        repository.search(category.id, query).filter {
            selectedManufacturer.contains("generic", ignoreCase = true) ||
                it.brand.equals(selectedManufacturer, ignoreCase = true)
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onBack) { Text("← Change manufacturer") }
            Text("Saved remote profiles", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("${selectedManufacturer} · ${category.name}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCreateProfile) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add remote")
                }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("text/*", "application/octet-stream")) }) {
                    Text("Import profile")
                }
            }
            OutlinedButton(onClick = onBrowseCatalog, modifier = Modifier.fillMaxWidth()) {
                Text("Browse offline IR database")
            }
            statusMessage?.let { message ->
                Spacer(Modifier.height(8.dp))
                Text(message, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search brand, model or profile") }
            )
            Spacer(Modifier.height(12.dp))
            if (profiles.isEmpty()) {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(18.dp)) {
                        Text("No matching remote yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "No saved remote matches this selection. Add a remote, import a profile, or browse the offline database. Generic mode shows profiles from every manufacturer in this category.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text("${profiles.size} profile(s)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(profiles, key = { it.id }) { profile ->
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.padding(16.dp)) {
                                Text(profile.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    listOf(profile.brand, profile.modelOrFamily).filter { it.isNotBlank() }.joinToString(" · "),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    if (profile.verified) "Verified profile" else "Not verified · sending disabled",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (profile.verified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                                Text("${profile.commands.size} available command(s)", style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onProfileSelected(profile) }) { Text("Open remote") }
                                    OutlinedButton(onClick = { profilePendingExport = profile; exportLauncher.launch("${profile.id}.uirprofile") }) {
                                        Text("Export")
                                    }
                                    TextButton(onClick = { profilePendingDelete = profile }) { Text("Delete") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    profilePendingDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { profilePendingDelete = null },
            title = { Text("Delete profile?") },
            text = { Text("Delete ${profile.displayName} from this phone? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    repository.remove(profile.id)
                    profilePendingDelete = null
                    refreshKey++
                    statusMessage = "Profile deleted."
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { profilePendingDelete = null }) { Text("Cancel") } }
        )
    }
}
