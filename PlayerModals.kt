package app.melodic.player.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.melodic.player.MelodicUiState
import app.melodic.player.model.PlayerSliderStyle
import app.melodic.player.model.Playlist
import app.melodic.player.model.RemoteCollection
import app.melodic.player.model.Track
import app.melodic.player.ui.components.CoverArt
import app.melodic.player.ui.components.ShareCardGenerator
import app.melodic.player.ui.components.WaveformSeekBar
import app.melodic.player.ui.theme.LocalMelodicColors
import app.melodic.player.ui.theme.ObsidianSurface

private val SheetDeepBg = Color(0xFF0A0B0D)
private val SheetCardBg = Color(0xFF17181D)
private val SheetTileBg = Color(0xFF23252C)
private val SheetDividerColor = Color.White.copy(alpha = 0.08f)
private val SheetBorderColor = Color.White.copy(alpha = 0.06f)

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SheetDeepBg,
        dragHandle = { SheetDragHandle() }
    ) {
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SheetDeepBg,
        dragHandle = { SheetDragHandle() }
    ) {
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

@Composable
private fun SheetDragHandle() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 40.dp, height = 4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.28f))
        )
    }
}

@Composable
private fun SheetActionTile(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = SheetTileBg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private data class SheetRowSpec(
    val icon: ImageVector,
    val label: String,
    val tint: Color = Color.White,
    val onClick: () -> Unit
)

@Composable
private fun SheetActionGroup(
    rows: List<SheetRowSpec>,
    onAfterClick: () -> Unit
) {
    if (rows.isEmpty()) return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SheetCardBg,
        border = BorderStroke(1.dp, SheetBorderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            rows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            row.onClick()
                            onAfterClick()
                        }
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Icon(
                        imageVector = row.icon,
                        contentDescription = null,
                        tint = row.tint.copy(alpha = 0.92f),
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = row.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = row.tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 60.dp, end = 16.dp),
                        thickness = 0.7.dp,
                        color = SheetDividerColor
                    )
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
    onPlayNow: () -> Unit,
    onToggleLike: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onStartRadio: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val s = state.strings
    val colors = LocalMelodicColors.current
    val isLiked = track.id in state.likedTrackIds
    val subtitle = buildString {
        append(track.artist.ifBlank { if (s.isEs) "Artista desconocido" else "Unknown artist" })
        if (track.album.isNotBlank()) {
            append(" · ")
            append(track.album)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SheetDeepBg,
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SheetCardBg,
                border = BorderStroke(1.dp, SheetBorderColor)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CoverArt(
                        coverUrl = track.coverUrl,
                        contentDescription = track.title,
                        modifier = Modifier.size(54.dp),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9BA1AC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3-up Quick Actions card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SheetCardBg,
                border = BorderStroke(1.dp, SheetBorderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SheetActionTile(
                        icon = Icons.Rounded.PlayArrow,
                        label = if (s.isEs) "Reproducir" else "Play",
                        onClick = {
                            onPlayNow()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SheetActionTile(
                        icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        label = if (isLiked) (if (s.isEs) "Favorito" else "Liked") else (if (s.isEs) "Me gusta" else "Like"),
                        tint = if (isLiked) colors.accent else Color.White,
                        onClick = {
                            onToggleLike()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SheetActionTile(
                        icon = Icons.Rounded.Share,
                        label = if (s.isEs) "Compartir" else "Share",
                        onClick = {
                            onShare()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Main grouped actions card
            SheetActionGroup(
                rows = listOf(
                    SheetRowSpec(
                        icon = Icons.Rounded.Radio,
                        label = if (s.isEs) "Empezar radio" else "Start radio",
                        onClick = onStartRadio
                    ),
                    SheetRowSpec(
                        icon = Icons.Rounded.PlaylistPlay,
                        label = if (s.isEs) "Reproducir siguiente" else "Play next",
                        onClick = onPlayNext
                    ),
                    SheetRowSpec(
                        icon = Icons.Rounded.QueueMusic,
                        label = if (s.isEs) "Añadir a la cola" else "Add to queue",
                        onClick = onAddToQueue
                    ),
                    SheetRowSpec(
                        icon = Icons.Rounded.PlaylistAdd,
                        label = s.addToPlaylist,
                        onClick = onAddToPlaylist
                    ),
                    SheetRowSpec(
                        icon = Icons.Rounded.Edit,
                        label = if (s.isEs) "Editar" else "Edit",
                        onClick = onEdit
                    )
                ),
                onAfterClick = onDismiss
            )

            // Secondary / destructive card
            SheetActionGroup(
                rows = listOf(
                    SheetRowSpec(
                        icon = Icons.Rounded.Delete,
                        label = if (s.isEs) "Eliminar de la biblioteca" else "Remove from library",
                        tint = Color(0xFFFF6B6B),
                        onClick = onDelete
                    )
                ),
                onAfterClick = onDismiss
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionContextSheet(
    collection: RemoteCollection,
    playlist: Playlist?,
    state: MelodicUiState,
    onDismiss: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onOpenCollection: () -> Unit,
    onStartRadio: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddAllToPlaylist: (() -> Unit)?,
    onEditPlaylist: (() -> Unit)?,
    onSyncPlaylist: (() -> Unit)?,
    onDeletePlaylist: (() -> Unit)?
) {
    val s = state.strings
    val context = LocalContext.current
    val cover = collection.coverUrl.ifBlank { collection.tracks.firstOrNull()?.coverUrl.orEmpty() }
    val countText = if (s.isEs) "${collection.tracks.size} canciones" else "${collection.tracks.size} tracks"
    val shareCollection: () -> Unit = {
        val shareText = buildString {
            append(collection.title)
            val src = playlist?.sourceUrl?.takeIf { it.isNotBlank() }
            if (src != null) {
                append("\n")
                append(src)
            } else {
                append(" ($countText)")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(
            Intent.createChooser(
                intent,
                if (s.isEs) "Compartir ${collection.title}" else "Share ${collection.title}"
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SheetDeepBg,
        dragHandle = { SheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SheetCardBg,
                border = BorderStroke(1.dp, SheetBorderColor)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CoverArt(
                        coverUrl = cover,
                        contentDescription = collection.title,
                        modifier = Modifier.size(54.dp),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = collection.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = collection.subtitle.ifBlank { countText },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9BA1AC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3-up Quick Actions card (Reproducir / Aleatorio / Compartir)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SheetCardBg,
                border = BorderStroke(1.dp, SheetBorderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SheetActionTile(
                        icon = Icons.Rounded.PlayArrow,
                        label = if (s.isEs) "Reproducir" else "Play",
                        onClick = {
                            onPlayAll()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SheetActionTile(
                        icon = Icons.Rounded.Shuffle,
                        label = if (s.isEs) "Aleatorio" else "Shuffle",
                        onClick = {
                            onShuffleAll()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SheetActionTile(
                        icon = Icons.Rounded.Share,
                        label = if (s.isEs) "Compartir" else "Share",
                        onClick = {
                            shareCollection()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Main grouped actions card
            val mainRows = buildList {
                add(
                    SheetRowSpec(
                        icon = Icons.Rounded.Radio,
                        label = if (s.isEs) "Empezar radio" else "Start radio",
                        onClick = onStartRadio
                    )
                )
                add(
                    SheetRowSpec(
                        icon = Icons.Rounded.PlaylistPlay,
                        label = if (s.isEs) "Reproducir siguiente" else "Play next",
                        onClick = onPlayNext
                    )
                )
                add(
                    SheetRowSpec(
                        icon = Icons.Rounded.QueueMusic,
                        label = if (s.isEs) "Añadir a la cola" else "Add to queue",
                        onClick = onAddToQueue
                    )
                )
                if (onAddAllToPlaylist != null && collection.tracks.isNotEmpty()) {
                    add(
                        SheetRowSpec(
                            icon = Icons.Rounded.PlaylistAdd,
                            label = if (s.isEs) "Añadir todo a playlist" else "Add all to playlist",
                            onClick = onAddAllToPlaylist
                        )
                    )
                }
                add(
                    SheetRowSpec(
                        icon = Icons.Rounded.LibraryMusic,
                        label = if (s.isEs) "Abrir" else "Open",
                        onClick = onOpenCollection
                    )
                )
                if (onEditPlaylist != null) {
                    add(
                        SheetRowSpec(
                            icon = Icons.Rounded.Edit,
                            label = if (s.isEs) "Editar" else "Edit",
                            onClick = onEditPlaylist
                        )
                    )
                }
            }
            SheetActionGroup(rows = mainRows, onAfterClick = onDismiss)

            // Sync / Delete secondary card
            val secondaryRows = buildList {
                if (onSyncPlaylist != null) {
                    add(
                        SheetRowSpec(
                            icon = Icons.Rounded.Sync,
                            label = if (s.isEs) "Playlist sincronizada" else "Sync playlist",
                            onClick = onSyncPlaylist
                        )
                    )
                }
                if (onDeletePlaylist != null) {
                    add(
                        SheetRowSpec(
                            icon = Icons.Rounded.Delete,
                            label = if (s.isEs) "Eliminar playlist" else "Delete playlist",
                            tint = Color(0xFFFF6B6B),
                            onClick = onDeletePlaylist
                        )
                    )
                }
            }
            if (secondaryRows.isNotEmpty()) {
                SheetActionGroup(rows = secondaryRows, onAfterClick = onDismiss)
            }
        }
    }
}

@Composable
fun EditPlaylistDialog(
    playlist: Playlist,
    isEs: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember(playlist.id) { mutableStateOf(playlist.name) }
    var description by remember(playlist.id) { mutableStateOf(playlist.description) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetCardBg,
        title = { Text(if (isEs) "Editar playlist" else "Edit playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isEs) "Nombre" else "Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isEs) "Descripción (opcional)" else "Description (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name, description) },
                enabled = name.isNotBlank()
            ) { Text(if (isEs) "Guardar" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isEs) "Cancelar" else "Cancel") }
        }
    )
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
    val isEs = state.strings.isEs
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetCardBg,
        title = { Text(state.strings.addToPlaylist) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${track.title} · ${track.artist}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9BA1AC),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(if (isEs) "Nueva playlist" else "New playlist") },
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
                        enabled = newName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                    ) { Icon(Icons.Rounded.Add, null) }
                }
                if (state.playlists.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.playlists.forEach { pl ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddToPlaylist(pl.id, track)
                                        onDismiss()
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF1D2027),
                                border = BorderStroke(1.dp, SheetBorderColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CoverArt(
                                        coverUrl = pl.coverUrl,
                                        contentDescription = pl.name,
                                        modifier = Modifier.size(38.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isEs) "${pl.trackIds.size} canciones" else "${pl.trackIds.size} tracks",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF9BA1AC)
                                        )
                                    }
                                    Icon(Icons.Rounded.PlaylistAdd, null, tint = colors.accent)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isEs) "Cerrar" else "Close") }
        }
    )
}

@Composable
fun AddCollectionToPlaylistDialog(
    collection: RemoteCollection,
    state: MelodicUiState,
    onDismiss: () -> Unit,
    onAddAllToPlaylist: (String, List<Track>) -> Unit,
    onCreateAndAddAll: (String, String, List<Track>) -> Unit
) {
    val colors = LocalMelodicColors.current
    val isEs = state.strings.isEs
    var newName by remember(collection.id) { mutableStateOf(collection.title) }
    val countText = if (isEs) "${collection.tracks.size} canciones" else "${collection.tracks.size} tracks"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SheetCardBg,
        title = { Text(if (isEs) "Añadir todo a playlist" else "Add all to playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${collection.title} · $countText",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9BA1AC),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(if (isEs) "Nombre de nueva playlist" else "New playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (newName.isNotBlank() && collection.tracks.isNotEmpty()) {
                            onCreateAndAddAll(
                                newName,
                                collection.subtitle.ifBlank { countText },
                                collection.tracks
                            )
                            onDismiss()
                        }
                    },
                    enabled = newName.isNotBlank() && collection.tracks.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isEs) "Crear nueva y añadir ($countText)" else "Create new & add ($countText)")
                }
                if (state.playlists.isNotEmpty()) {
                    HorizontalDivider(color = SheetBorderColor)
                    Text(
                        text = if (isEs) "O añadir a una playlist existente" else "Or add to existing playlist",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF9BA1AC)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.playlists.forEach { pl ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddAllToPlaylist(pl.id, collection.tracks)
                                        onDismiss()
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF1D2027),
                                border = BorderStroke(1.dp, SheetBorderColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CoverArt(
                                        coverUrl = pl.coverUrl,
                                        contentDescription = pl.name,
                                        modifier = Modifier.size(38.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isEs) "${pl.trackIds.size} canciones" else "${pl.trackIds.size} tracks",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF9BA1AC)
                                        )
                                    }
                                    Icon(Icons.Rounded.PlaylistAdd, null, tint = colors.accent)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isEs) "Cerrar" else "Close") }
        }
    )
}
