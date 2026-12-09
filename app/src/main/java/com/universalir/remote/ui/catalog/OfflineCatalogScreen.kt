package com.universalir.remote.ui.catalog

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.universalir.remote.data.catalog.FlipperCatalogCategories
import com.universalir.remote.data.catalog.FlipperIrFileParser
import com.universalir.remote.domain.model.DeviceCategory
import com.universalir.remote.domain.profile.RemoteProfileRepository
import java.io.File
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class CatalogEntry(
    val path: String,
    val categoryDirectory: String,
    val brand: String,
    val model: String
)

@Composable
fun OfflineCatalogScreen(
    category: DeviceCategory,
    selectedManufacturer: String,
    repository: RemoteProfileRepository,
    onBack: () -> Unit,
    onProfileSaved: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var entries by remember { mutableStateOf<List<CatalogEntry>>(emptyList()) }
    var archiveFile by remember { mutableStateOf<File?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(context) {
        val loaded = runCatching {
            withContext(Dispatchers.IO) {
                val cachedArchive = File(context.cacheDir, "offline_ir_catalog.zip")
                context.assets.open("ir_catalog/catalog.zip").use { input ->
                    cachedArchive.outputStream().use { output -> input.copyTo(output) }
                }
                val catalogEntries = context.assets.open("ir_catalog/catalog.tsv").bufferedReader().useLines { lines ->
                    lines.drop(1).mapNotNull { line ->
                        val columns = line.split('\t')
                        if (columns.size < 4) null else CatalogEntry(
                            path = columns[0],
                            categoryDirectory = columns[1],
                            brand = columns[2],
                            model = columns[3]
                        )
                    }.toList()
                }
                cachedArchive to catalogEntries
            }
        }
        loaded.onSuccess {
            archiveFile = it.first
            entries = it.second
        }.onFailure {
            status = "Offline catalog is not bundled in this build. Install the CI-built APK or run the catalog import script before building."
        }
        isLoading = false
    }

    val visibleEntries = remember(entries, query, category.id, selectedManufacturer) {
        entries.asSequence()
            .filter { FlipperCatalogCategories.toAppCategory(it.categoryDirectory) == category.id }
            .filter {
                selectedManufacturer.equals("Other / Generic", ignoreCase = true) ||
                    it.brand.equals(selectedManufacturer, ignoreCase = true)
            }
            .filter {
                query.isBlank() || listOf(it.brand, it.model, it.path)
                    .any { value -> value.contains(query.trim(), ignoreCase = true) }
            }
            .take(500)
            .toList()
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onBack) { Text("← Back to saved profiles") }
            Text("Offline IR database", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "${category.name} · $selectedManufacturer",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search brand or model") }
            )
            Spacer(Modifier.height(8.dp))
            Text(
                if (isLoading) "Loading bundled database…"
                else "${visibleEntries.size} matching result(s) shown (maximum 500)",
                style = MaterialTheme.typography.labelLarge
            )
            status?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(visibleEntries, key = { it.path }) { entry ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Text(entry.brand, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(entry.model, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(entry.categoryDirectory.replace('_', ' '), style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            runCatching {
                                                val archive = archiveFile ?: error("Offline catalog archive is unavailable.")
                                                val content = ZipFile(archive).use { zip ->
                                                    val item = zip.getEntry(entry.path) ?: error("Signal file is missing from the offline archive.")
                                                    zip.getInputStream(item).bufferedReader().use { it.readText() }
                                                }
                                                val profile = FlipperIrFileParser.parse(
                                                    content = content,
                                                    categoryId = category.id,
                                                    brand = entry.brand.replace('_', ' '),
                                                    model = entry.model.replace('_', ' '),
                                                    sourcePath = entry.path
                                                ) ?: error("This file has no commands currently supported by the app.")
                                                val errors = repository.save(profile)
                                                require(errors.isEmpty()) { errors.joinToString() }
                                                profile
                                            }
                                        }
                                        status = result.fold(
                                            onSuccess = { "Added as an unverified candidate: ${it.displayName}" },
                                            onFailure = { "Could not import: ${it.message ?: "Invalid database entry."}" }
                                        )
                                        if (result.isSuccess) onProfileSaved()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Add to my remotes")
                            }
                        }
                    }
                }
            }
        }
    }
}
