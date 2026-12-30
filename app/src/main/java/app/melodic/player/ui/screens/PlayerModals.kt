package app.melodic.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.melodic.player.MelodicUiState
import app.melodic.player.model.PlayerSliderStyle
import app.melodic.player.model.Track
import app.melodic.player.ui.components.CoverArt
import app.melodic.player.ui.components.ShareCardGenerator
import app.melodic.player.ui.components.WaveformSeekBar
import app.melodic.player.ui.theme.LocalMelodicColors
import app.melodic.player.ui.theme.ObsidianSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueSheet(
    state: MelodicUiState,
    onDismiss: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onRemoveAt: (Int) -> Unit,
    onMove: (Int, Int) -> Unit
) {
    val colors = LocalMelodicColors.current
    val queue = state.player.queue

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = ObsidianSurface) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${state.strings.queue} (${queue.size})", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onDismiss) { Text(state.strings.close, color = colors.accent) }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(420.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                itemsIndexed(queue, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                    val current = idx == state.player.currentIndex
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onPlayTrack(track, queue) },
                        color = if (current) colors.accentSoft else androidx.compose.ui.graphics.Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverArt(track.coverUrl, track.title, modifier = Modifier.size(44.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    track.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (current) colors.accent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            if (idx > 0) {
                                IconButton(onClick = { onMove(idx, idx - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < queue.lastIndex) {
                                IconButton(onClick = { onMove(idx, idx + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { onRemoveAt(idx) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SliderStyleSheet(
    current: PlayerSliderStyle,
    visualizerLevels: List<Float>,
    isEs: Boolean,
    onSelect: (PlayerSliderStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMelodicColors.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = ObsidianSurface) {
        Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 28.dp)) {
            Text(if (isEs) "Estilo de barra (13)" else "Slider Style (13)", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.height(420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(PlayerSliderStyle.entries) { style ->
                    val selected = style == current
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(style) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) colors.accentSoft else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (selected) colors.accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = if (isEs) style.labelEs else style.labelEn,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) colors.accent else MaterialTheme.colorScheme.onSurface
                            )
                            WaveformSeekBar(
                                progress = 0.62f,
                                style = style,
                                visualizerLevels = visualizerLevels,
                                isPlaying = true,
                                onSeek = {},
                                enabled = false,
                                height = 36.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackContextSheet(
    track: Track,
    state: MelodicUiState,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onStartRadio: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val s = state.strings
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = ObsidianSurface) {
        Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                CoverArt(track.coverUrl, track.title, modifier = Modifier.size(52.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            listOf(
                Triple(Icons.Rounded.SkipNext, "Play next", onPlayNext),
                Triple(Icons.Rounded.QueueMusic, "Add to queue", onAddToQueue),
                Triple(Icons.Rounded.PlaylistAdd, s.addToPlaylist, onAddToPlaylist),
                Triple(Icons.Rounded.Radio, s.radio, onStartRadio),
                Triple(Icons.Rounded.Edit, s.editTrack, onEdit),
                Triple(Icons.Rounded.Share, s.shareCard, onShare),
                Triple(Icons.Rounded.Delete, s.delete, onDelete)
            ).forEach { (icon, label, action) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { action(); onDismiss() }
                        .padding(horizontal = 8.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(label, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
fun SleepTimerDialog(
    onDismiss: () -> Unit,
    onSelectMinutes: (Int?) -> Unit
) {
    val options = listOf(10, 15, 30, 45, 60, 90)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sleep Timer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { mins ->
                    OutlinedButton(
                        onClick = { onSelectMinutes(mins); onDismiss() },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("$mins minutes") }
                }
                TextButton(
                    onClick = { onSelectMinutes(null); onDismiss() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Turn off timer") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ShareTrackDialog(
    track: Track,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accentInt = LocalMelodicColors.current.accent.toArgb()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Track Card") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${track.title} — ${track.artist}", style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = {
                        ShareCardGenerator.generateAndShare(context, track, accentInt, portrait = false)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Share Square Card (1:1)") }
                OutlinedButton(
                    onClick = {
                        ShareCardGenerator.generateAndShare(context, track, accentInt, portrait = true)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Share Story Card (9:16)") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun SmartMixDialog(
    onDismiss: () -> Unit,
    onLaunchMood: (String) -> Unit
) {
    val moods = listOf("Melodic Techno", "Dark", "Deep", "House", "Indie", "Pop", "Progressive", "Techno")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, null)
                Text("Smart Mix")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                moods.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { mood ->
                            OutlinedButton(
                                onClick = { onLaunchMood(mood) },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) { Text(mood, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ImportUrlDialog(
    onDismiss: () -> Unit,
    onImport: (String, String) -> Unit
) {
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Stream / M3U URL") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("https://... (.mp3, .m3u, .m3u8)") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(url, title); onDismiss() },
                enabled = url.isNotBlank()
            ) { Text("Import") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun EditTrackDialog(
    track: Track,
    onDismiss: () -> Unit,
    onSave: (Track) -> Unit
) {
    var title by remember(track) { mutableStateOf(track.title) }
    var artist by remember(track) { mutableStateOf(track.artist) }
    var album by remember(track) { mutableStateOf(track.album) }
    var genre by remember(track) { mutableStateOf(track.genre) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Track Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist") }, singleLine = true)
                OutlinedTextField(value = album, onValueChange = { album = it }, label = { Text("Album") }, singleLine = true)
                OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(track.copy(title = title.trim(), artist = artist.trim(), album = album.trim(), genre = genre.trim()))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddToPlaylistDialog(
    track: Track,
    state: MelodicUiState,
    onDismiss: () -> Unit,
    onAddToPlaylist: (String, Track) -> Unit,
    onCreateAndAdd: (String, Track) -> Unit
) {
    val colors = LocalMelodicColors.current
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(state.strings.addToPlaylist) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("New playlist") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newName.isNotBlank()) {
                                onCreateAndAdd(newName, track)
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) { Icon(Icons.Rounded.Add, null) }
                }
                state.playlists.forEach { pl ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable {
                            onAddToPlaylist(pl.id, track)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(pl.name, style = MaterialTheme.typography.titleSmall)
                            Text("${pl.trackIds.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
