package app.melodic.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.melodic.player.MelodicUiState
import app.melodic.player.model.RemoteCollection
import app.melodic.player.model.Track
import app.melodic.player.ui.components.CoverArt
import app.melodic.player.ui.components.EmptyStateCard
import app.melodic.player.ui.components.TrackRowItem
import app.melodic.player.ui.theme.LocalMelodicColors
import app.melodic.player.ui.theme.ObsidianBg

@Composable
fun CollectionDetailScreen(
    collection: RemoteCollection,
    state: MelodicUiState,
    bottomInset: PaddingValues,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onShufflePlay: (List<Track>) -> Unit,
    onToggleLike: (String) -> Unit,
    onMoreTrack: (Track) -> Unit,
    onMoreCollection: (RemoteCollection) -> Unit,
    onAddAllToPlaylist: (RemoteCollection) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    val colors = LocalMelodicColors.current
    val s = state.strings

    BackHandler(onBack = onBack)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(bottom = bottomInset.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(colors.accent.copy(alpha = 0.28f), ObsidianBg)
                        )
                    )
                    .padding(top = 12.dp, start = 12.dp, end = 12.dp, bottom = 18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (collection.tracks.isNotEmpty()) {
                                IconButton(onClick = { onAddAllToPlaylist(collection) }) {
                                    Icon(
                                        Icons.Rounded.PlaylistAdd,
                                        contentDescription = if (s.isEs) "Añadir todo a playlist" else "Add all to playlist",
                                        tint = colors.accent
                                    )
                                }
                            }
                            IconButton(onClick = { onMoreCollection(collection) }) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = if (s.isEs) "Opciones" else "Options",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CoverArt(
                            coverUrl = collection.coverUrl.ifBlank { collection.tracks.firstOrNull()?.coverUrl.orEmpty() },
                            contentDescription = collection.title,
                            modifier = Modifier.size(104.dp),
                            shape = RoundedCornerShape(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = collection.kind.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent
                            )
                            Text(
                                text = collection.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = collection.subtitle.ifBlank { "${collection.tracks.size} tracks" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (collection.tracks.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onPlayTrack(collection.tracks.first(), collection.tracks) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.onAccent
                                ),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null)
                                Spacer(Modifier.width(4.dp))
                                Text(s.playNow)
                            }
                            OutlinedButton(
                                onClick = { onShufflePlay(collection.tracks) },
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shuffle, null)
                                Spacer(Modifier.width(4.dp))
                                Text(s.shufflePlay)
                            }
                        }
                    }
                }
            }
        }

        if (collection.tracks.isEmpty()) {
            item {
                Spacer(Modifier.height(12.dp))
                EmptyStateCard(
                    title = if (s.isEs) "Colección vacía" else "Collection is empty",
                    subtitle = if (s.isEs) "Añade pistas desde Inicio, Buscar o tu biblioteca local." else "Add tracks from Home, Search, or your device library."
                )
            }
        } else {
            items(collection.tracks, key = { it.id }) { track ->
                TrackRowItem(
                    track = track,
                    isCurrent = state.player.currentTrack?.id == track.id,
                    isPlaying = state.player.isPlaying,
                    isLiked = track.id in state.likedTrackIds,
                    showPlatformTag = state.settings.showPlatformTag,
                    onClick = { onPlayTrack(track, collection.tracks) },
                    onToggleLike = { onToggleLike(track.id) },
                    onMoreClick = { onMoreTrack(track) },
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
}
