package com.app.melodic.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.melodic.player.MelodicUiState
import com.app.melodic.player.data.formatDuration
import com.app.melodic.player.model.RemoteCollection
import com.app.melodic.player.model.Track
import com.app.melodic.player.ui.components.CoverArt
import com.app.melodic.player.ui.components.EmptyStateCard
import com.app.melodic.player.ui.components.TrackRowItem
import com.app.melodic.player.ui.theme.LocalMelodicColors
import com.app.melodic.player.ui.theme.ObsidianBg

private val ArtistCardBg = Color(0xFF14161B)
private val ArtistBorder = Color.White.copy(alpha = 0.08f)

@Composable
fun CollectionDetailScreen(
    collection: RemoteCollection,
    state: MelodicUiState,
    bottomInset: PaddingValues,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onShufflePlay: (List<Track>) -> Unit,
    onStartRadio: (List<Track>, String) -> Unit,
    onToggleFollowArtist: (String, String) -> Unit,
    onOpenCollection: (RemoteCollection) -> Unit,
    onToggleLike: (String) -> Unit,
    onMoreTrack: (Track) -> Unit,
    onMoreCollection: (RemoteCollection) -> Unit,
    onAddAllToPlaylist: (RemoteCollection) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onSyncCollection: () -> Unit = {}
) {
    val colors = LocalMelodicColors.current
    val s = state.strings

    BackHandler(onBack = onBack)

    if (collection.kind.equals("artist", ignoreCase = true)) {
        ArtistDetailContent(
            collection = collection,
            state = state,
            bottomInset = bottomInset,
            onBack = onBack,
            onPlayTrack = onPlayTrack,
            onShufflePlay = onShufflePlay,
            onStartRadio = onStartRadio,
            onToggleFollowArtist = onToggleFollowArtist,
            onOpenCollection = onOpenCollection,
            onMoreTrack = onMoreTrack,
            onMoreCollection = onMoreCollection,
            onAddAllToPlaylist = onAddAllToPlaylist,
            onSyncCollection = onSyncCollection
        )
        return
    }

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
                            if (collection.sourceUrl.isNotBlank()) {
                                if (state.isCollectionSyncing) {
                                    androidx.compose.material3.CircularProgressIndicator(
                                        modifier = Modifier.padding(12.dp).size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.accent
                                    )
                                } else {
                                    IconButton(onClick = onSyncCollection) {
                                        Icon(
                                            Icons.Rounded.Sync,
                                            contentDescription = if (s.isEs) "Sincronizar" else "Sync",
                                            tint = colors.accent
                                        )
                                    }
                                }
                            }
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

@Composable
private fun ArtistDetailContent(
    collection: RemoteCollection,
    state: MelodicUiState,
    bottomInset: PaddingValues,
    onBack: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onShufflePlay: (List<Track>) -> Unit,
    onStartRadio: (List<Track>, String) -> Unit,
    onToggleFollowArtist: (String, String) -> Unit,
    onOpenCollection: (RemoteCollection) -> Unit,
    onMoreTrack: (Track) -> Unit,
    onMoreCollection: (RemoteCollection) -> Unit,
    onAddAllToPlaylist: (RemoteCollection) -> Unit,
    onSyncCollection: () -> Unit
) {
    val colors = LocalMelodicColors.current
    val s = state.strings
    var selectedTab by remember(collection.id) { mutableIntStateOf(0) }

    val avatar = collection.coverUrl.ifBlank { collection.tracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl.orEmpty() }
    val isFollowing = remember(state.subscriptions, collection.title) {
        state.subscriptions.any { it.name.equals(collection.title, ignoreCase = true) }
    }

    val albums = remember(collection.tracks) {
        collection.tracks
            .filter { it.album.isNotBlank() }
            .groupBy { it.album.trim() }
            .entries
            .sortedByDescending { it.value.size }
    }

    val relatedPlaylists = remember(state.playlists, collection.tracks) {
        val ids = collection.tracks.mapTo(HashSet()) { it.id }
        state.playlists.filter { pl -> pl.trackIds.any { it in ids } }
    }

    val suggestedArtists = remember(state.tracks, collection.title) {
        state.tracks
            .filter { it.artist.isNotBlank() && !it.artist.equals(collection.title, ignoreCase = true) }
            .groupBy { it.artist.trim() }
            .entries
            .sortedByDescending { it.value.size }
            .take(12)
    }

    val trackMap = remember(state.tracks) { state.tracks.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(bottom = bottomInset.calculateBottomPadding() + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Header bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = ArtistCardBg,
                    border = BorderStroke(1.dp, ArtistBorder),
                    modifier = Modifier.size(40.dp).clickable(onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
                Text(
                    text = collection.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (collection.sourceUrl.isNotBlank()) {
                        if (state.isCollectionSyncing) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                                color = colors.accent
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = ArtistCardBg,
                                border = BorderStroke(1.dp, ArtistBorder),
                                modifier = Modifier.size(40.dp).clickable(onClick = onSyncCollection)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Sync, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                    if (collection.tracks.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = ArtistCardBg,
                            border = BorderStroke(1.dp, ArtistBorder),
                            modifier = Modifier.size(40.dp).clickable { onAddAllToPlaylist(collection) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlaylistAdd, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = ArtistCardBg,
                        border = BorderStroke(1.dp, ArtistBorder),
                        modifier = Modifier.size(40.dp).clickable { onMoreCollection(collection) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.MoreVert, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Artist Avatar + Name + Action Pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CoverArt(
                    coverUrl = avatar,
                    contentDescription = collection.title,
                    modifier = Modifier.size(94.dp),
                    shape = CircleShape
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = collection.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "${collection.tracks.size}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF9BA1AC)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (collection.tracks.isNotEmpty()) {
                                    onPlayTrack(collection.tracks.first(), collection.tracks)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = Color(0xFF0A0B0D)
                            ),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (s.isEs) "Reproducir" else "Play", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF20222A),
                            border = BorderStroke(1.dp, ArtistBorder),
                            modifier = Modifier.size(38.dp).clickable { onShufflePlay(collection.tracks) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Shuffle, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF20222A),
                            border = BorderStroke(1.dp, ArtistBorder),
                            modifier = Modifier.size(38.dp).clickable { onStartRadio(collection.tracks, collection.title) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Radio, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = if (isFollowing) colors.accent.copy(alpha = 0.2f) else Color(0xFF20222A),
                            border = BorderStroke(1.dp, if (isFollowing) colors.accent else ArtistBorder),
                            modifier = Modifier
                                .height(38.dp)
                                .clickable { onToggleFollowArtist(collection.title, avatar) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isFollowing) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                                    contentDescription = null,
                                    tint = if (isFollowing) colors.accent else Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isFollowing) (if (s.isEs) "Siguiendo" else "Following") else (if (s.isEs) "Seguir" else "Follow"),
                                    color = if (isFollowing) colors.accent else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Underline Tabs: Artista | Álbumes N | Playlists
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf(
                    if (s.isEs) "Artista" else "Artist",
                    if (s.isEs) "Álbumes  ${albums.size}" else "Albums  ${albums.size}",
                    "Playlists  ${relatedPlaylists.size}"
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = idx }
                                .padding(top = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else Color(0xFF9BA1AC),
                                maxLines = 1
                            )
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(if (active) colors.accent else Color.Transparent)
                            )
                        }
                    }
                }
                HorizontalDivider(color = ArtistBorder, thickness = 1.dp)
            }
        }

        when (selectedTab) {
            0 -> {
                if (collection.tracks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (s.isEs) "Sin canciones" else "No tracks",
                            subtitle = if (s.isEs) "Importa este canal para cargar todo su catálogo." else "Import this channel to load its full catalog."
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (s.isEs) "CANCIONES MÁS ESCUCHADAS" else "TOP SONGS",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFB3B8C4),
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "${collection.tracks.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF8B909C)
                            )
                        }
                    }
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = ArtistCardBg,
                            border = BorderStroke(1.dp, ArtistBorder)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                collection.tracks.forEachIndexed { idx, track ->
                                    val isCurrent = state.player.currentTrack?.id == track.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onPlayTrack(track, collection.tracks) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isCurrent) colors.accent else Color(0xFF8B909C),
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.width(24.dp),
                                            textAlign = TextAlign.Center
                                        )
                                        CoverArt(
                                            coverUrl = track.coverUrl,
                                            contentDescription = track.title,
                                            modifier = Modifier.size(46.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = track.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isCurrent) colors.accent else Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(track.artist)
                                                    if (track.durationSec > 0) {
                                                        append(" · ")
                                                        append(formatDuration(track.durationSec))
                                                    } else if (track.playCount > 0) {
                                                        append(" · ${track.playCount} plays")
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF9BA1AC),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { onMoreTrack(track) }) {
                                            Icon(Icons.Rounded.MoreVert, null, tint = Color(0xFF9BA1AC))
                                        }
                                    }
                                    if (idx < collection.tracks.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 48.dp, end = 12.dp),
                                            color = ArtistBorder,
                                            thickness = 0.6.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (suggestedArtists.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (s.isEs) "PUEDE QUE TAMBIÉN TE GUSTE" else "YOU MIGHT ALSO LIKE",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFB3B8C4),
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(suggestedArtists, key = { it.key }) { entry ->
                                    val artistCover = entry.value.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl.orEmpty()
                                    Column(
                                        modifier = Modifier
                                            .width(88.dp)
                                            .clickable {
                                                onOpenCollection(
                                                    RemoteCollection(
                                                        id = "artist_${entry.key.lowercase()}",
                                                        title = entry.key,
                                                        subtitle = if (s.isEs) "${entry.value.size} canciones" else "${entry.value.size} tracks",
                                                        kind = "artist",
                                                        coverUrl = artistCover,
                                                        tracks = entry.value
                                                    )
                                                )
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CoverArt(
                                            coverUrl = artistCover,
                                            contentDescription = entry.key,
                                            modifier = Modifier.size(84.dp),
                                            shape = CircleShape
                                        )
                                        Text(
                                            text = entry.key,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (albums.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (s.isEs) "Sin álbumes" else "No albums",
                            subtitle = if (s.isEs) "Las canciones sin etiqueta de álbum aparecen en la pestaña Artista." else "Tracks without album metadata appear in the Artist tab."
                        )
                    }
                } else {
                    items(albums, key = { "alb_${it.key}" }) { entry ->
                        val albCover = entry.value.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl.orEmpty()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    onOpenCollection(
                                        RemoteCollection(
                                            id = "album_${entry.key.lowercase()}",
                                            title = entry.key,
                                            subtitle = "${collection.title} · ${entry.value.size}",
                                            kind = "album",
                                            coverUrl = albCover,
                                            tracks = entry.value
                                        )
                                    )
                                },
                            shape = RoundedCornerShape(18.dp),
                            color = ArtistCardBg,
                            border = BorderStroke(1.dp, ArtistBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CoverArt(
                                    coverUrl = albCover,
                                    contentDescription = entry.key,
                                    modifier = Modifier.size(56.dp),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.key, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = if (s.isEs) "${entry.value.size} canciones" else "${entry.value.size} tracks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF9BA1AC)
                                    )
                                }
                                Icon(Icons.Rounded.PlayArrow, null, tint = colors.accent)
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onAddAllToPlaylist(collection) },
                        shape = RoundedCornerShape(18.dp),
                        color = colors.accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.PlaylistAdd, null, tint = colors.accent)
                            Text(
                                text = if (s.isEs) "Guardar todo este artista en una nueva playlist" else "Save entire artist to a new playlist",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.accent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                items(relatedPlaylists, key = { "rel_pl_${it.id}" }) { pl ->
                    val plTracks = pl.trackIds.mapNotNull { trackMap[it] }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                onOpenCollection(
                                    RemoteCollection(
                                        id = pl.id,
                                        title = pl.name,
                                        subtitle = if (s.isEs) "${plTracks.size} canciones" else "${plTracks.size} tracks",
                                        kind = "playlist",
                                        coverUrl = pl.coverUrl.ifBlank { plTracks.firstOrNull()?.coverUrl.orEmpty() },
                                        tracks = plTracks,
                                        description = pl.description,
                                        isEditablePlaylist = true,
                                        playlistId = pl.id
                                    )
                                )
                            },
                        shape = RoundedCornerShape(18.dp),
                        color = ArtistCardBg,
                        border = BorderStroke(1.dp, ArtistBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CoverArt(
                                coverUrl = pl.coverUrl.ifBlank { plTracks.firstOrNull()?.coverUrl.orEmpty() },
                                contentDescription = pl.name,
                                modifier = Modifier.size(54.dp),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (s.isEs) "${plTracks.size} canciones" else "${plTracks.size} tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF9BA1AC)
                                )
                            }
                            Icon(Icons.Rounded.PlayArrow, null, tint = colors.accent)
                        }
                    }
                }
            }
        }
    }
}
