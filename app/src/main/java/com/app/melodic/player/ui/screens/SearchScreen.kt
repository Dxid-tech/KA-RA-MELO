package com.app.melodic.player.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.melodic.player.MelodicUiState
import com.app.melodic.player.data.CatalogData
import com.app.melodic.player.model.OnlineCollectionHit
import com.app.melodic.player.model.RemoteCollection
import com.app.melodic.player.model.SearchChip
import com.app.melodic.player.model.Track
import com.app.melodic.player.ui.components.CoverArt
import com.app.melodic.player.ui.components.EmptyStateCard
import com.app.melodic.player.ui.components.SectionHeader
import com.app.melodic.player.ui.components.TrackRowItem
import com.app.melodic.player.ui.theme.LocalMelodicColors
import com.app.melodic.player.ui.theme.ObsidianBg

@Composable
fun SearchScreen(
    state: MelodicUiState,
    bottomInset: PaddingValues,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onSelectChip: (SearchChip) -> Unit,
    onClearHistory: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (String) -> Unit,
    onMoreTrack: (Track) -> Unit,
    onOpenCollection: (RemoteCollection) -> Unit,
    onImportCollectionUrl: (String) -> Unit,
    onOpenOnlineHit: (OnlineCollectionHit) -> Unit,
    onOpenImportUrl: () -> Unit
) {
    val s = state.strings
    val colors = LocalMelodicColors.current
    val keyboard = LocalSoftwareKeyboardController.current

    val trackMap = remember(state.tracks) {
        state.tracks.associateBy { it.id }
    }

    val localMatches by remember(state.searchQuery, state.tracks) {
        derivedStateOf {
            val q = state.searchQuery.trim()
            if (q.isEmpty()) emptyList()
            else state.tracks.filter {
                it.title.contains(q, true) || it.artist.contains(q, true) ||
                    it.album.contains(q, true) || it.genre.contains(q, true)
            }
        }
    }

    val combinedTracks by remember(localMatches, state.onlineSearchResults) {
        derivedStateOf {
            (localMatches + state.onlineSearchResults).distinctBy {
                "${it.title.lowercase().trim()}|${it.artist.lowercase().trim()}"
            }
        }
    }

    val artistGroups by remember(combinedTracks) {
        derivedStateOf {
            combinedTracks.groupBy { it.artist }.entries.take(12).toList()
        }
    }

    val albumGroups by remember(combinedTracks) {
        derivedStateOf {
            combinedTracks.filter { it.album.isNotBlank() }
                .groupBy { it.album }.entries.take(12).toList()
        }
    }

    val matchingPlaylists by remember(state.searchQuery, state.playlists) {
        derivedStateOf {
            val q = state.searchQuery.trim()
            if (q.isEmpty()) emptyList()
            else state.playlists.filter { it.name.contains(q, true) }
        }
    }

    val onlineChannelHits = remember(state.searchCollectionHits) {
        state.searchCollectionHits.filter { it.kind == "channel" }
    }
    val onlinePlaylistHits = remember(state.searchCollectionHits) {
        state.searchCollectionHits.filter { it.kind == "playlist" }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("search_screen"),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomInset.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    text = s.navSearch,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(
                    onClick = onOpenImportUrl,
                    modifier = Modifier.testTag("search_import_url_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = s.importFromUrl,
                        tint = colors.accent
                    )
                }
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text(s.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange(""); onSubmitSearch("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboard?.hide()
                        onSubmitSearch(state.searchQuery)
                    }
                ),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("search_input")
            )
        }

        // Search Chips
        item {
            val chips = listOf(
                SearchChip.ALL to s.chipAll,
                SearchChip.TRACKS to s.chipTracks,
                SearchChip.ARTISTS to s.chipArtists,
                SearchChip.ALBUMS to s.chipAlbums,
                SearchChip.PLAYLISTS to s.chipPlaylists,
                SearchChip.CHANNELS to s.chipChannels
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(chips) { (chip, label) ->
                    val selected = state.searchChip == chip
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectChip(chip) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.accent,
                            selectedLabelColor = colors.onAccent,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = null
                    )
                }
            }
        }

        if (state.isSearchingOnline) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colors.accent
                    )
                    Text(
                        text = s.searchingOnline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Empty query: recent searches + browse genres
        if (state.searchQuery.isBlank()) {
            if (state.recentSearches.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.recentSearches,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(onClick = onClearHistory) {
                                Text(s.clearAll, color = colors.accent)
                            }
                        }
                        state.recentSearches.forEach { q ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSubmitSearch(q) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = q,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = s.genres)
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CatalogData.GENRE_FILTERS.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { genre ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(64.dp)
                                            .clickable { onSubmitSearch(genre) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = genre,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else {
            val showTracks = state.searchChip == SearchChip.ALL || state.searchChip == SearchChip.TRACKS
            val showChannels = state.searchChip == SearchChip.ALL || state.searchChip == SearchChip.CHANNELS || state.searchChip == SearchChip.ARTISTS
            val showArtists = state.searchChip == SearchChip.ALL || state.searchChip == SearchChip.ARTISTS
            val showAlbums = state.searchChip == SearchChip.ALL || state.searchChip == SearchChip.ALBUMS
            val showPlaylists = state.searchChip == SearchChip.ALL || state.searchChip == SearchChip.PLAYLISTS

            if (showChannels && onlineChannelHits.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = s.chipChannels)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(onlineChannelHits, key = { it.id }) { hit ->
                                Column(
                                    modifier = Modifier
                                        .size(width = 112.dp, height = 148.dp)
                                        .clickable { onOpenOnlineHit(hit) },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CoverArt(
                                        coverUrl = hit.coverUrl,
                                        contentDescription = hit.title,
                                        modifier = Modifier.size(92.dp),
                                        shape = RoundedCornerShape(46.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = hit.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = hit.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showArtists && artistGroups.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = s.artists)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(artistGroups) { (artist, tracks) ->
                                Column(
                                    modifier = Modifier
                                        .size(width = 104.dp, height = 132.dp)
                                        .clickable {
                                            onOpenCollection(
                                                RemoteCollection(
                                                    id = "artist_${artist.lowercase()}",
                                                    title = artist,
                                                    subtitle = if (s.isEs) "${tracks.size} canciones" else "${tracks.size} tracks",
                                                    kind = "artist",
                                                    coverUrl = tracks.firstOrNull()?.coverUrl.orEmpty(),
                                                    tracks = tracks
                                                )
                                            )
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CoverArt(
                                        coverUrl = tracks.firstOrNull()?.coverUrl.orEmpty(),
                                        contentDescription = artist,
                                        modifier = Modifier.size(92.dp),
                                        shape = RoundedCornerShape(46.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showAlbums && albumGroups.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = s.albums)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(albumGroups) { (album, tracks) ->
                                Column(
                                    modifier = Modifier
                                        .size(width = 132.dp, height = 168.dp)
                                        .clickable {
                                            onOpenCollection(
                                                RemoteCollection(
                                                    id = "album_${album.lowercase()}",
                                                    title = album,
                                                    subtitle = tracks.firstOrNull()?.artist.orEmpty(),
                                                    kind = "album",
                                                    coverUrl = tracks.firstOrNull()?.coverUrl.orEmpty(),
                                                    tracks = tracks
                                                )
                                            )
                                        }
                                ) {
                                    CoverArt(
                                        coverUrl = tracks.firstOrNull()?.coverUrl.orEmpty(),
                                        contentDescription = album,
                                        modifier = Modifier.size(132.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = album,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showPlaylists && (matchingPlaylists.isNotEmpty() || onlinePlaylistHits.isNotEmpty())) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(title = s.playlists)
                        matchingPlaylists.forEach { pl ->
                            val plTracks = remember(pl.trackIds, trackMap) {
                                pl.trackIds.mapNotNull { id -> trackMap[id] }
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clickable {
                                        onOpenCollection(
                                            RemoteCollection(
                                                id = pl.id,
                                                title = pl.name,
                                                subtitle = if (s.isEs) "${plTracks.size} canciones" else "${plTracks.size} tracks",
                                                kind = "playlist",
                                                coverUrl = pl.coverUrl,
                                                tracks = plTracks,
                                                isEditablePlaylist = true,
                                                playlistId = pl.id
                                            )
                                        )
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CoverArt(
                                        coverUrl = pl.coverUrl.ifBlank { plTracks.firstOrNull()?.coverUrl.orEmpty() },
                                        contentDescription = pl.name,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Column {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            if (s.isEs) "${plTracks.size} canciones" else "${plTracks.size} tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        onlinePlaylistHits.forEach { hit ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clickable { onOpenOnlineHit(hit) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CoverArt(
                                        coverUrl = hit.coverUrl,
                                        contentDescription = hit.title,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(hit.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            hit.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showTracks && combinedTracks.isNotEmpty()) {
                item { SectionHeader(title = s.tracks) }
                items(combinedTracks, key = { it.id }) { track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = state.player.currentTrack?.id == track.id,
                        isPlaying = state.player.isPlaying,
                        isLiked = track.id in state.likedTrackIds,
                        showPlatformTag = state.settings.showPlatformTag,
                        onClick = { onPlayTrack(track, combinedTracks) },
                        onToggleLike = { onToggleLike(track.id) },
                        onMoreClick = { onMoreTrack(track) },
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }

            if (!state.isSearchingOnline && combinedTracks.isEmpty() && matchingPlaylists.isEmpty() && state.searchCollectionHits.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Search,
                        title = s.noResults,
                        subtitle = if (s.isEs) {
                            "Pulsa Buscar en el teclado para consultar YouTube, SoundCloud y Audius o pega un enlace."
                        } else {
                            "Press Search on keyboard to query YouTube, SoundCloud & Audius or paste a link."
                        }
                    )
                }
            }
        }
    }
}
