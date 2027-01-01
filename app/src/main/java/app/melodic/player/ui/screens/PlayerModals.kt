package app.melodic.player.ui.screens

import app.melodic.player.data.CatalogData
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ImageNotSupported
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.melodic.player.MelodicUiState
import app.melodic.player.data.formatDuration
import app.melodic.player.model.PlayerSliderStyle
import app.melodic.player.model.Playlist
import app.melodic.player.model.RemoteCollection
import app.melodic.player.model.Track
import app.melodic.player.ui.components.CoverArt
import app.melodic.player.ui.components.ShareCardGenerator
import app.melodic.player.ui.components.WaveformSeekBar
import app.melodic.player.ui.theme.LocalMelodicColors
import app.melodic.player.ui.theme.ObsidianSurface
import java.net.URLEncoder
import java.util.Locale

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
    val currentIdx = state.player.currentIndex
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(
        initialFirstVisibleItemIndex = (currentIdx - 1).coerceAtLeast(0)
    )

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
                Column {
                    Text(state.strings.queue, style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (state.strings.isEs) "${queue.size} canciones · ${(queue.size - currentIdx - 1).coerceAtLeast(0)} a continuación"
                        else "${queue.size} songs · ${(queue.size - currentIdx - 1).coerceAtLeast(0)} up next",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onDismiss) { Text(state.strings.close, color = colors.accent) }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().height(520.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                itemsIndexed(queue, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                    val current = idx == currentIdx
                    val played = idx < currentIdx
                    if (idx == currentIdx + 1) {
                        Text(
                            if (state.strings.isEs) "A continuación" else "Up next",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent,
                            modifier = Modifier.padding(start = 8.dp, top = 14.dp, bottom = 4.dp)
                        )
                    }
                    if (current) {
                        Text(
                            if (state.strings.isEs) "Reproduciendo ahora" else "Now playing",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent,
                            modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp)
                        )
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onPlayTrack(track, queue) },
                        color = if (current) colors.accentSoft else Color.Transparent,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = if (current) 10.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverArt(
                                track.coverUrl, track.title,
                                modifier = Modifier.size(if (current) 56.dp else 46.dp).clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    track.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = when {
                                        current -> colors.accent
                                        played -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (track.durationSec > 0) {
                                Text(
                                    formatDuration(track.durationSec),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column {
                                if (idx > 0) {
                                    Icon(
                                        Icons.Rounded.ArrowUpward, contentDescription = "Move up",
                                        modifier = Modifier.padding(start = 8.dp, bottom = 6.dp).size(18.dp)
                                            .clickable { onMove(idx, idx - 1) }
                                    )
                                }
                                if (idx < queue.lastIndex) {
                                    Icon(
                                        Icons.Rounded.ArrowDownward, contentDescription = "Move down",
                                        modifier = Modifier.padding(start = 8.dp).size(18.dp)
                                            .clickable { onMove(idx, idx + 1) }
                                    )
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

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

private fun formatAudioBadge(track: Track): String {
    val codec = track.codec?.takeIf { it.isNotBlank() }?.uppercase() ?: when (track.platform.lowercase()) {
        "youtube" -> "OPUS · AAC"
        "local" -> "FLAC / MP3"
        else -> "AAC"
    }
    val kbps = track.bitrateKbps ?: if (track.platform.equals("youtube", true)) 160 else 320
    val khz = (track.sampleRateHz ?: 48000) / 1000
    val sizeMb = track.fileSizeBytes?.takeIf { it > 0 }?.let { it / (1024.0 * 1024.0) }
        ?: if (track.durationSec > 0) (track.durationSec * kbps * 1000.0 / 8.0) / (1024.0 * 1024.0) else 0.0
    val sizeLabel = if (sizeMb > 0.05) String.format(Locale.US, "~%.2f MB", sizeMb) else "Stream"
    return "$codec · 16-bit · $kbps kbps · $khz kHz · $sizeLabel"
}

private fun trackApproxSizeLabel(track: Track): String {
    val kbps = track.bitrateKbps ?: if (track.platform.equals("youtube", true)) 160 else 320
    val sizeMb = track.fileSizeBytes?.takeIf { it > 0 }?.let { it / (1024.0 * 1024.0) }
        ?: if (track.durationSec > 0) (track.durationSec * kbps * 1000.0 / 8.0) / (1024.0 * 1024.0) else 0.0
    return if (sizeMb > 0.05) String.format(Locale.US, "%.2f MB", sizeMb) else "—"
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
    onOpenAlbum: () -> Unit,
    onOpenArtist: () -> Unit,
    onOpenDetailsSheet: () -> Unit,
    onMarkPlayed: () -> Unit,
    onSyncLyrico: () -> Unit,
    onAdjustLyricsOffset: (Int) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEq: () -> Unit,
    onCycleSpeed: () -> Unit,
    onClearCache: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val s = state.strings
    val colors = LocalMelodicColors.current
    val context = LocalContext.current
    val isLiked = track.id in state.likedTrackIds
    var showDetails by remember(track.id) { mutableStateOf(false) }
    var showAudioMore by remember(track.id) { mutableStateOf(false) }
    val encQuery = remember(track.id, track.title, track.artist) {
        URLEncoder.encode("${track.title} ${track.artist}", "UTF-8")
    }
    val lyricoGreen = Color(0xFF10B981)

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row + audio quality pill
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CoverArt(
                    coverUrl = track.coverUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(56.dp),
                    shape = RoundedCornerShape(14.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist.ifBlank { if (s.isEs) "Artista desconocido" else "Unknown artist" },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9BA1AC),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { onDismiss(); onOpenDetailsSheet() }) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.accent)
                }
            }

            // Technical audio badge pill
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onDismiss(); onOpenDetailsSheet() },
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF101116),
                border = BorderStroke(1.dp, SheetBorderColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(colors.accent))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatAudioBadge(track),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 3-up Quick Icon Bar (Reproducir / Siguiente / Playlist)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = { onPlayNow(); onDismiss() }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = colors.accent, modifier = Modifier.size(28.dp))
                }
                IconButton(onClick = { onPlayNext(); onDismiss() }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.PlaylistPlay, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                IconButton(onClick = { onAddToPlaylist(); onDismiss() }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.PlaylistAdd, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }

            // Primary pill rows
            MelodicPillRow(Icons.Rounded.AutoAwesome, if (s.isEs) "Iniciar emisora" else "Start station") {
                onStartRadio(); onDismiss()
            }
            if (track.album.isNotBlank()) {
                MelodicPillRow(Icons.Rounded.Album, if (s.isEs) "Ir al álbum" else "Go to album") {
                    onOpenAlbum(); onDismiss()
                }
            }
            MelodicPillRow(Icons.Rounded.Group, if (s.isEs) "Ir a ${track.artist}" else "Go to ${track.artist}") {
                onOpenArtist(); onDismiss()
            }
            MelodicPillRow(
                icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                label = if (isLiked) (if (s.isEs) "Quitar de favoritos" else "Remove favorite") else (if (s.isEs) "Añadir a favoritos" else "Add to favorites"),
                iconTint = if (isLiked) colors.accent else Color.White
            ) {
                onToggleLike(); onDismiss()
            }
            MelodicPillRow(Icons.Rounded.CheckCircleOutline, if (s.isEs) "Marcar como reproducido" else "Mark as played") {
                onMarkPlayed(); onDismiss()
            }
            MelodicPillRow(Icons.Rounded.PlaylistAdd, if (s.isEs) "Añadir a lista de reproducción" else "Add to playlist") {
                onAddToPlaylist(); onDismiss()
            }

            // Expandable Detalles Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = SheetCardBg,
                border = BorderStroke(1.dp, SheetBorderColor)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDetails = !showDetails }
                            .padding(horizontal = 18.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(Icons.Rounded.Info, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Text(
                            text = if (s.isEs) "Detalles" else "Details",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (showDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            null,
                            tint = Color(0xFF9BA1AC)
                        )
                    }
                    if (showDetails) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .padding(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = SheetDividerColor)
                            DetailMetaLine(if (s.isEs) "Álbum" else "Album", track.album.ifBlank { "—" })
                            DetailMetaLine(if (s.isEs) "Duración" else "Duration", if (track.durationSec > 0) formatDuration(track.durationSec) else "—")
                            DetailMetaLine(if (s.isEs) "Género" else "Genre", track.genre.ifBlank { "—" })
                            DetailMetaLine(if (s.isEs) "Fuente" else "Source", track.platform.uppercase())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF23252C),
                                    modifier = Modifier.clickable { onDismiss(); onEdit() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                        Text(if (s.isEs) "Editar pista" else "Edit track", color = Color.White, fontSize = 12.sp)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.accent.copy(alpha = 0.18f),
                                    modifier = Modifier.clickable { onDismiss(); onOpenDetailsSheet() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Tune, null, tint = colors.accent, modifier = Modifier.size(15.dp))
                                        Text(if (s.isEs) "Vista completa" else "Full view", color = colors.accent, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            MelodicPillRow(Icons.Rounded.Share, if (s.isEs) "Compartir" else "Share") {
                onShare(); onDismiss()
            }
            MelodicPillRow(Icons.Rounded.Search, if (s.isEs) "Búsqueda web" else "Web search") {
                openExternalUrl(context, "https://www.google.com/search?q=$encQuery")
                onDismiss()
            }
            MelodicPillRow(Icons.Rounded.Forum, if (s.isEs) "Búsqueda en Genius" else "Search on Genius") {
                openExternalUrl(context, "https://genius.com/search?q=$encQuery")
                onDismiss()
            }
            MelodicPillRow(
                icon = Icons.Rounded.Lyrics,
                label = if (s.isEs) "Lyrico · Sincronizar carátula y letra" else "Lyrico · Sync cover & lyrics",
                iconTint = lyricoGreen
            ) {
                onSyncLyrico(); onDismiss()
            }
            MelodicPillRow(Icons.Rounded.ImageNotSupported, if (s.isEs) "Eliminar imágenes en caché" else "Clear cached images") {
                onClearCache(); onDismiss()
            }

            // Expandable "Más opciones de audio"
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = SheetCardBg,
                border = BorderStroke(1.dp, SheetBorderColor)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAudioMore = !showAudioMore }
                            .padding(horizontal = 18.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(Icons.Rounded.Tune, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        Text(
                            text = if (s.isEs) "Más opciones de audio" else "More audio options",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (showAudioMore) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            null,
                            tint = Color(0xFF9BA1AC)
                        )
                    }
                    if (showAudioMore) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AudioValueRow(
                                icon = Icons.Rounded.GraphicEq,
                                label = if (s.isEs) "Fuente de audio" else "Audio source",
                                value = track.codec?.uppercase() ?: track.platform.uppercase(),
                                valueColor = Color(0xFF22D3EE)
                            )
                            // Lyrics offset control
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF1E2028)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (s.isEs) "Desfase de letras" else "Lyrics offset",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF2B2E38),
                                        modifier = Modifier.clickable { onAdjustLyricsOffset(-500) }
                                    ) {
                                        Text("-0.5", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                    Text(
                                        text = String.format(Locale.US, "%.1f s", state.settings.lyricsOffsetMs / 1000.0),
                                        color = Color(0xFF22D3EE),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF2B2E38),
                                        modifier = Modifier.clickable { onAdjustLyricsOffset(500) }
                                    ) {
                                        Text("+0.5", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                    }
                                }
                            }
                            val timerMins = state.player.sleepTimerEndMs?.let { end ->
                                ((end - System.currentTimeMillis()) / 60000L).coerceAtLeast(1L)
                            }
                            AudioValueRow(
                                icon = Icons.Rounded.Timer,
                                label = if (s.isEs) "Temporizador" else "Sleep timer",
                                value = timerMins?.let { "${it}m" } ?: "Off",
                                valueColor = if (timerMins != null) colors.accent else Color(0xFF9BA1AC),
                                onClick = { onDismiss(); onOpenSleepTimer() }
                            )
                            AudioValueRow(
                                icon = Icons.Rounded.Equalizer,
                                label = if (s.isEs) "Ecualizador" else "Equalizer",
                                value = if (state.settings.audio.eqEnabled) "ON" else "OFF",
                                valueColor = if (state.settings.audio.eqEnabled) colors.accent else Color(0xFF9BA1AC),
                                onClick = { onDismiss(); onOpenEq() }
                            )
                            AudioValueRow(
                                icon = Icons.Rounded.Speed,
                                label = "Slowed / Nightcore",
                                value = String.format(Locale.US, "%.2fx", state.settings.playbackSpeed),
                                valueColor = Color(0xFF22D3EE),
                                onClick = onCycleSpeed
                            )
                        }
                    }
                }
            }

            // Destructive row
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onDelete(); onDismiss() },
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF261216),
                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(Icons.Rounded.Delete, null, tint = Color(0xFFFF6B6B), modifier = Modifier.size(22.dp))
                    Text(
                        text = if (s.isEs) "Eliminar de la biblioteca" else "Remove from library",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFFF6B6B)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackDetailsSheet(
    track: Track,
    state: MelodicUiState,
    onDismiss: () -> Unit,
    onStartRadio: () -> Unit,
    onAddMoreSimilar: () -> Unit,
    onToggleInfiniteQueue: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onOpenQueue: () -> Unit,
    onSyncLyrico: () -> Unit,
    onOpenEq: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onOpenArtist: () -> Unit,
    onDelete: () -> Unit
) {
    val s = state.strings
    val colors = LocalMelodicColors.current
    val context = LocalContext.current
    val isLiked = track.id in state.likedTrackIds
    val kbps = track.bitrateKbps ?: if (track.platform.equals("youtube", true)) 160 else 320
    val khz = (track.sampleRateHz ?: 48000) / 1000
    val encQuery = remember(track.id) { URLEncoder.encode("${track.title} ${track.artist}", "UTF-8") }
    val lyricoGreen = Color(0xFF10B981)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF121318),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CoverArt(
                    coverUrl = track.coverUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(62.dp),
                    shape = RoundedCornerShape(14.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD0D4DC),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = listOfNotNull(
                        track.album.takeIf { it.isNotBlank() },
                        track.year?.toString(),
                        track.genre.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = Color(0xFF8B909C), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF23252D),
                    modifier = Modifier.size(40.dp).clickable(onClick = onDismiss)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Quality pill with HQ tag
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0D0E12),
                border = BorderStroke(1.dp, SheetBorderColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(colors.accent))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatAudioBadge(track),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(6.dp), color = colors.accent) {
                        Text("HQ", color = Color(0xFF0B0B0D), fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }

            // 2-up Source / Duration
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (s.isEs) "Fuente" else "Source", fontSize = 11.sp, color = Color(0xFF8B909C))
                    Text(track.platform.uppercase(), fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (s.isEs) "Duración" else "Duration", fontSize = 11.sp, color = Color(0xFF8B909C))
                    Text(if (track.durationSec > 0) formatDuration(track.durationSec) else "—", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                }
            }

            // 4-up Tech Specs Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TechStatTile(if (s.isEs) "Tasa bits" else "Bitrate", "$kbps kbps", Modifier.weight(1f))
                TechStatTile(if (s.isEs) "Frecuencia" else "Sample rate", "$khz kHz", Modifier.weight(1f))
                TechStatTile("Bits", "16-bit", Modifier.weight(1f))
                TechStatTile(if (s.isEs) "Tamaño" else "Size", trackApproxSizeLabel(track), Modifier.weight(1f))
            }

            // Big Amber CTA
            Button(
                onClick = { onStartRadio(); onDismiss() },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color(0xFF0A0B0D)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (s.isEs) "Iniciar emisora" else "Start station", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            // 2-up pills: Más música similar / Cola infinita
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF23252D),
                    modifier = Modifier.weight(1f).clickable { onAddMoreSimilar(); onDismiss() }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (s.isEs) "Más similar" else "More similar", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (state.settings.infiniteQueue) colors.accent.copy(alpha = 0.22f) else Color(0xFF23252D),
                    border = if (state.settings.infiniteQueue) BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)) else null,
                    modifier = Modifier.weight(1f).clickable { onToggleInfiniteQueue() }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.AllInclusive,
                            null,
                            tint = if (state.settings.infiniteQueue) colors.accent else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (s.isEs) "Cola infinita" else "Infinite queue",
                            color = if (state.settings.infiniteQueue) colors.accent else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 3-up external lookup pills: Beatport / Amazon / Discogs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExternalPill("Beatport", Color(0xFF22C55E), Icons.Rounded.Headphones, Modifier.weight(1f)) {
                    openExternalUrl(context, "https://www.beatport.com/search?q=$encQuery")
                }
                ExternalPill("Amazon", colors.accent, Icons.Rounded.MusicNote, Modifier.weight(1f)) {
                    openExternalUrl(context, "https://music.amazon.com/search/$encQuery")
                }
                ExternalPill("Discogs", Color(0xFF60A5FA), Icons.Rounded.Album, Modifier.weight(1f)) {
                    openExternalUrl(context, "https://www.discogs.com/search/?q=$encQuery&type=all")
                }
            }

            // 3-column Action Tile Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetActionTile(
                    icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = if (s.isEs) "Favoritos" else "Favorites",
                    tint = if (isLiked) colors.accent else Color.White,
                    onClick = { onToggleLike(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
                SheetActionTile(
                    icon = Icons.Rounded.PlaylistAdd,
                    label = "Playlist",
                    onClick = { onAddToPlaylist(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
                SheetActionTile(
                    icon = Icons.Rounded.QueueMusic,
                    label = "${if (s.isEs) "Cola" else "Queue"} (${state.player.queue.size})",
                    onClick = { onOpenQueue(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { onSyncLyrico(); onDismiss() },
                    shape = RoundedCornerShape(16.dp),
                    color = lyricoGreen.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, lyricoGreen.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Lyrics, null, tint = lyricoGreen, modifier = Modifier.size(24.dp))
                        Text("Lyrico", style = MaterialTheme.typography.labelLarge, color = lyricoGreen, maxLines = 1)
                    }
                }
                SheetActionTile(
                    icon = Icons.Rounded.Equalizer,
                    label = if (s.isEs) "Ecualizador" else "Equalizer",
                    onClick = { onOpenEq(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
                SheetActionTile(
                    icon = Icons.Rounded.Timer,
                    label = if (s.isEs) "Temporizador" else "Timer",
                    onClick = { onOpenSleepTimer(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetActionTile(
                    icon = Icons.Rounded.Edit,
                    label = if (s.isEs) "Editar" else "Edit",
                    onClick = { onEdit(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
                SheetActionTile(
                    icon = Icons.Rounded.Share,
                    label = if (s.isEs) "Compartir" else "Share",
                    onClick = { onShare(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
                SheetActionTile(
                    icon = Icons.Rounded.Person,
                    label = if (s.isEs) "Artista" else "Artist",
                    onClick = { onOpenArtist(); onDismiss() },
                    modifier = Modifier.weight(1f)
                )
            }

            // Bottom destructive pill
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onDelete(); onDismiss() },
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF281216),
                border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Block, null, tint = Color(0xFFFF6B6B), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (s.isEs) "No me gusta · Retirar canción" else "Dislike · Remove track",
                        color = Color(0xFFFF6B6B),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun MelodicPillRow(
    icon: ImageVector,
    label: String,
    iconTint: Color = Color.White,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = SheetCardBg,
        border = BorderStroke(1.dp, SheetBorderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(22.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DetailMetaLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFF9BA1AC))
        Text(value, style = MaterialTheme.typography.bodySmall, color = Color.White, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AudioValueRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1E2028)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun TechStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF1C1E26),
        border = BorderStroke(1.dp, SheetBorderColor)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, fontSize = 10.sp, color = Color(0xFF8B909C), maxLines = 1)
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
        }
    }
}

@Composable
private fun ExternalPill(
    label: String,
    tint: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF20222A)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareTrackDialog(
    track: Track,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accentInt = LocalMelodicColors.current.accent.toArgb()
    var mode by remember(track.id) { mutableIntStateOf(1) } // 0=Carátula, 1=Audio, 2=Vídeo, 3=Solo texto
    var includeDetails by remember { mutableStateOf(true) }
    var includeAudioLink by remember { mutableStateOf(true) }
    var includeVideoLink by remember { mutableStateOf(true) }

    val ytId = track.youtubeId?.takeIf { it.isNotBlank() }
    val audioLink = when {
        ytId != null -> "https://music.youtube.com/watch?v=$ytId"
        track.audioUrl.startsWith("http") -> track.audioUrl
        else -> null
    }
    val videoLink = ytId?.let { "https://youtu.be/$it" }

    val shareText = buildString {
        append("${track.title} — ${track.artist}")
        if (includeDetails) {
            val parts = listOfNotNull(
                track.album.takeIf { it.isNotBlank() }?.let { "Álbum: $it" },
                track.platform.takeIf { it.isNotBlank() }?.uppercase(),
                track.durationSec.takeIf { it > 0 }?.let { formatDuration(it) },
                track.year?.toString()
            )
            if (parts.isNotEmpty()) {
                append("\n")
                append(parts.joinToString(" · "))
            }
        }
        if (includeAudioLink && audioLink != null) {
            append("\nAudio: $audioLink")
        }
        if (includeVideoLink && videoLink != null) {
            append("\nVídeo: $videoLink")
        }
    }

    val sendText: (String?) -> Unit = { pkg ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            if (pkg != null) setPackage(pkg)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(fallback, "Compartir canción"))
        }
    }

    val modeLabel = when (mode) {
        0 -> "CARÁTULA"
        1 -> "AUDIO"
        2 -> "VÍDEO"
        else -> "TEXTO"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF14161B),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Share, null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Compartir canción",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF23252D),
                    modifier = Modifier.size(38.dp).clickable(onClick = onDismiss)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Live Preview Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0A0B0E),
                border = BorderStroke(1.dp, SheetBorderColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF191C24), Color(0xFF0A0B0E))
                            )
                        )
                        .padding(vertical = 18.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF242731)) {
                            Text(modeLabel, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                        }
                        CoverArt(
                            coverUrl = track.coverUrl,
                            contentDescription = track.title,
                            modifier = Modifier.size(118.dp),
                            shape = RoundedCornerShape(16.dp)
                        )
                        Text(track.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist, style = MaterialTheme.typography.bodySmall, color = Color(0xFFD0D4DC), maxLines = 1)
                        val badge = listOfNotNull(
                            track.platform.uppercase(),
                            track.durationSec.takeIf { it > 0 }?.let { formatDuration(it) },
                            track.year?.toString()
                        ).joinToString(" · ")
                        Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF20232C)) {
                            Text(badge, color = Color(0xFFB3B8C4), fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                        }
                        Text("Melodic Player", color = Color(0xFF7B8190), fontSize = 10.sp)
                    }
                }
            }

            // Mode chips
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    Triple(0, "Carátula", Icons.Rounded.Image),
                    Triple(1, "Audio", Icons.Rounded.MusicNote),
                    Triple(2, "Vídeo", Icons.Rounded.Videocam),
                    Triple(3, "Texto", Icons.Rounded.ContentCopy)
                ).forEach { (id, label, icon) ->
                    val active = mode == id
                    Surface(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable { mode = id },
                        shape = RoundedCornerShape(18.dp),
                        color = if (active) Color.White else Color(0xFF22252E)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, null, tint = if (active) Color(0xFF0A0B0D) else Color.White, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(label, color = if (active) Color(0xFF0A0B0D) else Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                }
            }

            // Toggle chips
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShareToggleChip("Detalles", includeDetails) { includeDetails = !includeDetails }
                ShareToggleChip("Link audio", includeAudioLink) { includeAudioLink = !includeAudioLink }
                ShareToggleChip("Link vídeo", includeVideoLink) { includeVideoLink = !includeVideoLink }
            }

            // Text preview box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0D0F14),
                border = BorderStroke(1.dp, SheetBorderColor)
            ) {
                Text(
                    text = shareText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD0D4DC),
                    modifier = Modifier.padding(14.dp)
                )
            }

            // Big white Share button
            Button(
                onClick = {
                    if (mode == 0) {
                        ShareCardGenerator.generateAndShare(context, track, accentInt, portrait = false)
                    } else {
                        sendText(null)
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0A0B0D)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Compartir ahora", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }

            // Social targets
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SocialShareButton("WhatsApp", Color(0xFF103526), Color(0xFF22C55E), Modifier.weight(1f)) {
                    sendText("com.whatsapp")
                }
                SocialShareButton("Telegram", Color(0xFF10283A), Color(0xFF38BDF8), Modifier.weight(1f)) {
                    sendText("org.telegram.messenger")
                }
                SocialShareButton("X", Color(0xFF20232B), Color.White, Modifier.weight(1f)) {
                    sendText("com.twitter.android")
                }
                SocialShareButton("Facebook", Color(0xFF142442), Color(0xFF60A5FA), Modifier.weight(1f)) {
                    sendText("com.facebook.katana")
                }
            }

            // Bottom Copy / Save PNG
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Melodic", shareText))
                        Toast.makeText(context, "Copiado al portapapeles", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF22252E)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copiar info", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable {
                        ShareCardGenerator.generateAndShare(context, track, accentInt, portrait = true)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF22252E)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Download, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Guardar PNG", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareToggleChip(label: String, checked: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF252832),
        border = if (checked) BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (checked) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
            Text(label, color = if (checked) Color.White else Color(0xFF8B909C), fontSize = 12.sp)
        }
    }
}

@Composable
private fun SocialShareButton(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label.take(1), color = fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(label, color = fg, fontSize = 10.sp, maxLines = 1)
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SmartMixDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onLaunchMood: (String) -> Unit,
    onLaunchAi: (String) -> Unit
) {
    var prompt by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, null)
                Text("Smart Mix")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Crea un mix con IA: gustos, ánimo, artistas…") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                Button(
                    onClick = { onLaunchAi(prompt) },
                    enabled = prompt.isNotBlank() && !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (isBusy) "Creando mix…" else "Crear mix con IA") }
                Text("Géneros", style = MaterialTheme.typography.labelLarge)
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CatalogData.GENRE_FILTERS.forEach { genre ->
                        androidx.compose.material3.AssistChip(
                            onClick = { onLaunchMood(genre) },
                            label = { Text(genre, maxLines = 1) }
                        )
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
