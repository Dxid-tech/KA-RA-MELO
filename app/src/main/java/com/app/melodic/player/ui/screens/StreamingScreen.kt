package com.app.melodic.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.melodic.player.MelodicUiState
import com.app.melodic.player.data.CatalogData
import com.app.melodic.player.model.NetworkStorageEntry
import com.app.melodic.player.model.StreamingCatalogDef
import com.app.melodic.player.model.StreamingPluginEntry
import com.app.melodic.player.ui.components.EmptyStateCard
import com.app.melodic.player.ui.components.SectionHeader
import com.app.melodic.player.ui.theme.LocalMelodicColors
import com.app.melodic.player.ui.theme.ObsidianBg
import com.app.melodic.player.ui.theme.parseHexColor
import java.util.UUID

@Composable
fun StreamingScreen(
    state: MelodicUiState,
    bottomInset: PaddingValues,
    onAddPlugin: (StreamingPluginEntry) -> Unit,
    onSyncPlugin: (StreamingPluginEntry) -> Unit,
    onTogglePlugin: (StreamingPluginEntry, Boolean) -> Unit,
    onDeletePlugin: (String) -> Unit,
    onAddNetworkStorage: (NetworkStorageEntry) -> Unit,
    onDeleteNetworkStorage: (String) -> Unit,
    onToggleDlna: (Boolean) -> Unit,
    onToggleCast: (Boolean) -> Unit,
    onOpenImportUrl: () -> Unit
) {
    val s = state.strings
    val colors = LocalMelodicColors.current
    var selectedCatalog by remember { mutableStateOf<StreamingCatalogDef?>(null) }
    var serverUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var passwordOrToken by remember { mutableStateOf("") }

    var showStorageDialog by remember { mutableStateOf(false) }
    var storageName by remember { mutableStateOf("") }
    var storageProtocol by remember { mutableStateOf("WebDAV") }
    var storageHost by remember { mutableStateOf("") }
    var storagePort by remember { mutableStateOf("443") }
    var storagePath by remember { mutableStateOf("/") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("streaming_screen"),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomInset.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = s.navStreaming,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(onClick = onOpenImportUrl) {
                    Icon(Icons.Rounded.Link, contentDescription = s.addStreamUrl, tint = colors.accent)
                }
            }
        }

        // Plugin Catalog Rail
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = s.pluginCatalog)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(CatalogData.STREAMING_CATALOG, key = { it.id }) { def ->
                        val accent = parseHexColor(def.accentHex, colors.accent)
                        Surface(
                            modifier = Modifier
                                .width(220.dp)
                                .clickable {
                                    selectedCatalog = def
                                    serverUrl = def.defaultUrl
                                    username = ""
                                    passwordOrToken = ""
                                },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            def.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Icon(Icons.Rounded.Add, null, tint = accent, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    def.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    if (s.isEs) def.descEs else def.descEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Installed Plugins
        item { SectionHeader(title = s.installedPlugins) }
        if (state.plugins.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CloudDone,
                    title = "No plugins connected",
                    subtitle = "Tap Radio Browser or Internet Archive above to sync live music in one tap."
                )
            }
        } else {
            items(state.plugins, key = { it.id }) { plugin ->
                val syncing = plugin.id in state.syncingPluginIds
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Dns, null, tint = colors.accent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plugin.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                plugin.statusMessage.ifBlank { plugin.serverUrl.ifBlank { plugin.pluginType } },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = plugin.enabled,
                            onCheckedChange = { onTogglePlugin(plugin, it) }
                        )
                        if (syncing) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = colors.accent)
                        } else {
                            IconButton(onClick = { onSyncPlugin(plugin) }) {
                                Icon(Icons.Rounded.Sync, contentDescription = s.syncNow, tint = colors.accent)
                            }
                        }
                        IconButton(onClick = { onDeletePlugin(plugin.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Network Storage
        item {
            SectionHeader(
                title = s.networkStorage,
                actionLabel = "+ Add",
                onAction = { showStorageDialog = true }
            )
        }
        if (state.networkStorages.isNotEmpty()) {
            items(state.networkStorages, key = { it.id }) { entry ->
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Router, null, tint = colors.accent)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${entry.protocol} · ${entry.host}:${entry.port}${entry.path}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteNetworkStorage(entry.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = s.delete)
                        }
                    }
                }
            }
        }

        // Casting & DLNA
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Cast, null, tint = colors.accent)
                        Text("Network Discovery", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DLNA / UPnP Renderer", style = MaterialTheme.typography.bodyLarge)
                            Text("Advertise playback endpoints on LAN", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = state.settings.dlnaEnabled, onCheckedChange = onToggleDlna)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cast Discovery", style = MaterialTheme.typography.bodyLarge)
                            Text("Enable local cast target preference", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = state.settings.castEnabled, onCheckedChange = onToggleCast)
                    }
                }
            }
        }
    }

    // Plugin Connection Dialog
    selectedCatalog?.let { def ->
        AlertDialog(
            onDismissRequest = { selectedCatalog = null },
            title = { Text("${s.connectPlugin}: ${def.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (s.isEs) def.descEs else def.descEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!def.tokenOnly || def.id == "metrofuse") OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("Server / Feed URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (def.requiresAuth) {
                        if (!def.tokenOnly) OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Username (if required)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = passwordOrToken,
                            onValueChange = { passwordOrToken = it },
                            label = { Text(if (def.tokenOnly) "Token" else "Password / API Token") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val entry = StreamingPluginEntry(
                            id = "plg_${def.id}_${UUID.randomUUID().toString().take(5)}",
                            pluginType = def.id,
                            name = def.name,
                            serverUrl = serverUrl.trim(),
                            username = username.trim(),
                            passwordOrToken = passwordOrToken.trim()
                        )
                        onAddPlugin(entry)
                        selectedCatalog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) { Text(s.connectPlugin) }
            },
            dismissButton = {
                TextButton(onClick = { selectedCatalog = null }) { Text(s.cancel) }
            }
        )
    }

    if (showStorageDialog) {
        AlertDialog(
            onDismissRequest = { showStorageDialog = false },
            title = { Text(s.networkStorage) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("WebDAV", "SMB", "FTP", "SFTP").forEach { proto ->
                            FilterChip(
                                selected = storageProtocol == proto,
                                onClick = {
                                    storageProtocol = proto
                                    storagePort = when (proto) {
                                        "SMB" -> "445"
                                        "FTP" -> "21"
                                        "SFTP" -> "22"
                                        else -> "443"
                                    }
                                },
                                label = { Text(proto, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(value = storageName, onValueChange = { storageName = it }, label = { Text("Label") }, singleLine = true)
                    OutlinedTextField(value = storageHost, onValueChange = { storageHost = it }, label = { Text("Host / IP") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = storagePort, onValueChange = { storagePort = it }, label = { Text("Port") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = storagePath, onValueChange = { storagePath = it }, label = { Text("Path") }, singleLine = true, modifier = Modifier.weight(1.5f))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (storageHost.isNotBlank()) {
                        onAddNetworkStorage(
                            NetworkStorageEntry(
                                id = "net_${UUID.randomUUID().toString().take(6)}",
                                name = storageName.ifBlank { "$storageProtocol Server" },
                                protocol = storageProtocol,
                                host = storageHost.trim(),
                                port = storagePort.toIntOrNull() ?: 443,
                                path = storagePath.ifBlank { "/" }
                            )
                        )
                    }
                    showStorageDialog = false
                }) { Text(s.save, color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showStorageDialog = false }) { Text(s.cancel) }
            }
        )
    }
}
