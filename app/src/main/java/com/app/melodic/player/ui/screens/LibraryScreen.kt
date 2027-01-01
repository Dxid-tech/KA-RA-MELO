package com.app.melodic.player.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.app.melodic.player.MelodicUiState
import com.app.melodic.player.model.ImportedArtist
import com.app.melodic.player.model.LibrarySubtab
import com.app.melodic.player.model.RemoteCollection
import com.app.melodic.player.model.SortMode
import com.app.melodic.player.model.Track
import com.app.melodic.player.ui.components.CoverArt
import com.app.melodic.player.ui.components.EmptyStateCard
import com.app.melodic.player.ui.components.NeonHubCard
import com.app.melodic.player.ui.components.TrackRowItem
import com.app.melodic.player.ui.theme.LocalMelodicColors
import com.app.melodic.player.ui.theme.ObsidianBg

@Composable
fun LibraryScreen(
    state: MelodicUiState,
    bottomInset: PaddingValues,
    onSelectSubtab: (LibrarySubtab) -> Unit,
    onSortChange: (SortMode) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onShufflePlay: (List<Track>) -> Unit,
    onToggleLike: (String) -> Unit,
    onMoreTrack: (Track) -> Unit,
    onCreatePlaylist: (String, String) -> Unit,
    onOpenCollection: (RemoteCollection) -> Unit,
    onMoreCollection: (RemoteCollection) -> Unit,
    onOpenSubscription: (ImportedArtist) -> Unit,
    onScanDevice: () -> Unit,
    onImportFiles: (List<android.net.Uri>) -> Unit,
    onImportFolder: (android.net.Uri) -> Unit,
    onFindDuplicates: () -> Unit,
    onDeleteSubscription: (String) -> Unit,
    onOpenImportModal: () -> Unit
) {
    val s = state.strings
    val colors = LocalMelodicColors.current
    val context = LocalContext.current
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlName by remember { mutableStateOf("") }
    var newPlDesc by remember { mutableStateOf("") }

    BackHandler(enabled = state.librarySubtab != LibrarySubtab.HUB) {
        onSelectSubtab(LibrarySubtab.HUB)
    }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onScanDevice()
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportFiles(uris)
    }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) onImportFolder(treeUri)
    }

    val triggerScan = {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) onScanDevice() else permissionLauncher.launch(audioPermission)
    }

    val trackMap = remember(state.tracks) {
        state.tracks.associateBy { it.id }
    }

    val sortedTracks by remember(state.tracks, state.librarySortMode, state.librarySortAsc) {
        derivedStateOf {
            val base = when (state.librarySortMode) {
                SortMode.RECENT -> state.tracks.sortedBy { it.addedAt }
                SortMode.ALPHA -> state.tracks.sortedBy { it.title.lowercase() }
                SortMode.COUNT -> state.tracks.sortedBy { it.playCount }
            }
            if (state.librarySortAsc) base else base.reversed()
        }
    }

    val artists by remember(state.tracks) {
        derivedStateOf { state.tracks.groupBy { it.artist }.entries.sortedBy { it.key.lowercase() } }
    }
    val albums by remember(state.tracks, state.hiddenAlbumKeys) {
        derivedStateOf {
            state.tracks.filter { it.album.isNotBlank() && it.albumKey !in state.hiddenAlbumKeys }
                .groupBy { it.album }.entries.sortedBy { it.key.lowercase() }
        }
    }
    val genres by remember(state.tracks) {
        derivedStateOf {
            state.tracks.filter { it.genre.isNotBlank() }
                .groupBy { it.genre }.entries.sortedByDescending { it.value.size }
        }
    }
    val folderGroups by remember(state.tracks) {
        derivedStateOf {
            state.tracks.groupBy { it.folderPath ?: if (it.isLocal) "Device Audio" else "Streaming" }
                .entries.sortedBy { it.key.lowercase() }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("library_screen"),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomInset.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.librarySubtab != LibrarySubtab.HUB) {
                        IconButton(onClick = { onSelectSubtab(LibrarySubtab.HUB) }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Text(
                        text = when (state.librarySubtab) {
                            LibrarySubtab.HUB -> s.navLibrary
                            LibrarySubtab.SONGS -> s.tracks
                            LibrarySubtab.ARTISTS -> s.artists
                            LibrarySubtab.ALBUMS -> s.albums
                            LibrarySubtab.PLAYLISTS -> s.playlists
                            LibrarySubtab.FAVORITES -> s.favorites
                            LibrarySubtab.FOLDERS -> s.folders
                            LibrarySubtab.GENRES -> s.genres
                            LibrarySubtab.SUBSCRIPTIONS -> s.subscriptions
                            LibrarySubtab.RADIO -> s.radio
                            LibrarySubtab.EXPLORER -> s.explorer
                            LibrarySubtab.IMPORT -> s.importFiles
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.isScanningLocal || state.isSearchingOnline) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp).padding(end = 4.dp),
                            strokeWidth = 2.dp,
                            color = colors.accent
                        )
                    }
                    IconButton(onClick = onOpenImportModal) {
                        Icon(Icons.Rounded.Link, contentDescription = s.importFromUrl, tint = colors.accent)
                    }
                    IconButton(onClick = { showCreatePlaylistDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = s.newPlaylist, tint = colors.accent)
                    }
                }
            }
        }

        when (state.librarySubtab) {
            LibrarySubtab.HUB -> {
                // Quick Local Action Bar
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = triggerScan,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("scan_device_btn")
                        ) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.scanDevice, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Surface(
                            modifier = Modifier
                                .clickable { filePicker.launch(arrayOf("audio/*")) }
                                .testTag("import_audio_btn"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.AudioFile, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                Text(if (s.isEs) "Archivos" else "Files", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Neon Hub Grid
                val hubItems = listOf(
                    Triple(LibrarySubtab.SONGS, s.tracks, "${state.tracks.size}") to (Icons.Rounded.MusicNote to colors.accent),
                    Triple(LibrarySubtab.FAVORITES, s.favorites, "${state.likedTrackIds.size}") to (Icons.Rounded.Favorite to Color(0xFFFB7185)),
                    Triple(LibrarySubtab.PLAYLISTS, s.playlists, "${state.playlists.size}") to (Icons.Rounded.PlaylistPlay to Color(0xFF818CF8)),
                    Triple(LibrarySubtab.ARTISTS, s.artists, "${artists.size}") to (Icons.Rounded.People to Color(0xFF38BDF8)),
                    Triple(LibrarySubtab.ALBUMS, s.albums, "${albums.size}") to (Icons.Rounded.Album to Color(0xFF2DD4BF)),
                    Triple(LibrarySubtab.FOLDERS, s.folders, "${folderGroups.size}") to (Icons.Rounded.Folder to Color(0xFFEAB308)),
                    Triple(LibrarySubtab.GENRES, s.genres, "${genres.size}") to (Icons.Rounded.Category to Color(0xFFA855F7)),
                    Triple(LibrarySubtab.RADIO, s.radio, "${state.liveRadioTracks.size}") to (Icons.Rounded.Radio to Color(0xFF10B981)),
                    Triple(LibrarySubtab.SUBSCRIPTIONS, s.subscriptions, "${state.subscriptions.size}") to (Icons.Rounded.PersonAdd to Color(0xFFF97316)),
                    Triple(LibrarySubtab.EXPLORER, s.explorer, "${state.localTracks.size} local") to (Icons.Rounded.LibraryMusic to Color(0xFF7CCBF0))
                )

                items(hubItems.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { (info, visual) ->
                            val (tab, title, sub) = info
                            val (icon, tint) = visual
                            NeonHubCard(
                                title = title,
                                subtitle = sub,
                                icon = icon,
                                accentColor = tint,
                                onClick = { onSelectSubtab(tab) },
                                modifier = Modifier.weight(1f).testTag("hub_card_${tab.name.lowercase()}")
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }

                // Utility row: Add folder / Duplicates
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { folderPicker.launch(null) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CreateNewFolder, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                Text(s.importFolder, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onFindDuplicates),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.FilterNone, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                Text(s.findDuplicates, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            }
                        }
                    }
                }

                if (state.duplicateGroups.isNotEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    if (s.isEs) "${state.duplicateGroups.size} grupo(s) duplicados detectados"
                                    else "${state.duplicateGroups.size} duplicate group(s) detected",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                state.duplicateGroups.take(4).forEach { grp ->
                                    Text(
                                        "• ${grp.first().title} (${grp.size}x)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LibrarySubtab.SONGS, LibrarySubtab.FAVORITES, LibrarySubtab.RADIO, LibrarySubtab.EXPLORER -> {
                val list = when (state.librarySubtab) {
                    LibrarySubtab.FAVORITES -> state.favoriteTracks
                    LibrarySubtab.RADIO -> state.liveRadioTracks
                    LibrarySubtab.EXPLORER -> state.localTracks
                    else -> sortedTracks
                }

                if (state.librarySubtab == LibrarySubtab.SONGS) {
                    item {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                SortMode.RECENT to s.sortRecent,
                                SortMode.ALPHA to s.sortAlpha,
                                SortMode.COUNT to s.sortCount
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = state.librarySortMode == mode,
                                    onClick = { onSortChange(mode) },
                                    leadingIcon = { Icon(Icons.Rounded.SortByAlpha, null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }

                if (list.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onPlayTrack(list.first(), list) },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null)
                                Spacer(Modifier.width(6.dp))
                                Text(s.playNow)
                            }
                            OutlinedButton(
                                onClick = { onShufflePlay(list) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Shuffle, null, tint = colors.accent)
                                Spacer(Modifier.width(6.dp))
                                Text(s.shufflePlay, color = colors.accent)
                            }
                        }
                    }
                }

                if (list.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.MusicNote,
                            title = if (state.librarySubtab == LibrarySubtab.EXPLORER) {
                                if (s.isEs) "Sin audio local todavía" else "No local audio files yet"
                            } else {
                                if (s.isEs) "Nada por aquí todavía" else "Nothing here yet"
                            },
                            subtitle = if (state.librarySubtab == LibrarySubtab.EXPLORER) {
                                if (s.isEs) "Pulsa Escanear dispositivo o importa archivos." else "Tap Scan device or pick audio files from the hub."
                            } else {
                                if (s.isEs) "Añade pistas para llenar esta colección." else "Add tracks to populate this collection."
                            }
                        )
                    }
                } else {
                    items(list, key = { it.id }) { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = state.player.currentTrack?.id == track.id,
                            isPlaying = state.player.isPlaying,
                            isLiked = track.id in state.likedTrackIds,
                            showPlatformTag = state.settings.showPlatformTag,
                            onClick = { onPlayTrack(track, list) },
                            onToggleLike = { onToggleLike(track.id) },
                            onMoreClick = { onMoreTrack(track) },
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
            }

            LibrarySubtab.PLAYLISTS -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showCreatePlaylistDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Add, null)
                            Spacer(Modifier.width(6.dp))
                            Text(s.newPlaylist, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onOpenImportModal,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Link, null, tint = colors.accent)
                            Spacer(Modifier.width(6.dp))
                            Text(s.importFromUrl, color = colors.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (state.playlists.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.PlaylistPlay,
                            title = if (s.isEs) "Sin listas todavía" else "No playlists yet",
                            subtitle = if (s.isEs) "Crea una lista o importa un enlace de YouTube / SoundCloud." else "Create a custom playlist or import a YouTube / SoundCloud link."
                        )
                    }
                } else {
                    items(state.playlists, key = { it.id }) { pl ->
                        val plTracks = pl.trackIds.mapNotNull { id -> trackMap[id] }
                        val col = RemoteCollection(
                            id = pl.id,
                            title = pl.name,
                            subtitle = if (s.isEs) "${plTracks.size} canciones" else "${plTracks.size} tracks",
                            kind = "playlist",
                            coverUrl = pl.coverUrl,
                            tracks = plTracks,
                            description = pl.description,
                            isEditablePlaylist = true,
                            playlistId = pl.id
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { onOpenCollection(col) },
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF14161B),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CoverArt(
                                    coverUrl = pl.coverUrl.ifBlank { plTracks.firstOrNull()?.coverUrl.orEmpty() },
                                    contentDescription = pl.name,
                                    modifier = Modifier.size(56.dp),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (s.isEs) "${plTracks.size} canciones" else "${plTracks.size} tracks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onMoreCollection(col) }) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = if (s.isEs) "Opciones" else "Options",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LibrarySubtab.ARTISTS -> {
                items(artists, key = { "artist_${it.key}" }) { (artist, artistTracks) ->
                    val col = RemoteCollection(
                        id = "artist_$artist",
                        title = artist,
                        subtitle = if (s.isEs) "${artistTracks.size} canciones" else "${artistTracks.size} tracks",
                        kind = "artist",
                        coverUrl = artistTracks.firstOrNull()?.coverUrl.orEmpty(),
                        tracks = artistTracks
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { onOpenCollection(col) },
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF14161B),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CoverArt(
                                coverUrl = artistTracks.firstOrNull()?.coverUrl.orEmpty(),
                                contentDescription = artist,
                                modifier = Modifier.size(50.dp),
                                shape = RoundedCornerShape(25.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(artist, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (s.isEs) "${artistTracks.size} canciones" else "${artistTracks.size} tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onMoreCollection(col) }) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = if (s.isEs) "Opciones" else "Options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            LibrarySubtab.ALBUMS -> {
                items(albums, key = { "album_${it.key}" }) { (album, albumTracks) ->
                    val col = RemoteCollection(
                        id = "album_$album",
                        title = album,
                        subtitle = albumTracks.firstOrNull()?.artist.orEmpty(),
                        kind = "album",
                        coverUrl = albumTracks.firstOrNull()?.coverUrl.orEmpty(),
                        tracks = albumTracks
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { onOpenCollection(col) },
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF14161B),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CoverArt(
                                coverUrl = albumTracks.firstOrNull()?.coverUrl.orEmpty(),
                                contentDescription = album,
                                modifier = Modifier.size(52.dp),
                                shape = RoundedCornerShape(14.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(album, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${albumTracks.firstOrNull()?.artist.orEmpty()} · ${albumTracks.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onMoreCollection(col) }) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = if (s.isEs) "Opciones" else "Options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            LibrarySubtab.GENRES -> {
                items(genres, key = { "genre_${it.key}" }) { (genre, genreTracks) ->
                    val col = RemoteCollection(
                        id = "genre_$genre",
                        title = genre,
                        subtitle = if (s.isEs) "${genreTracks.size} canciones" else "${genreTracks.size} tracks",
                        kind = "genre",
                        coverUrl = genreTracks.firstOrNull()?.coverUrl.orEmpty(),
                        tracks = genreTracks
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { onOpenCollection(col) },
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF14161B),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(genre, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (s.isEs) "${genreTracks.size} canciones" else "${genreTracks.size} tracks",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accent
                                )
                            }
                            IconButton(onClick = { onMoreCollection(col) }) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = if (s.isEs) "Opciones" else "Options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            LibrarySubtab.FOLDERS -> {
                items(folderGroups, key = { "folder_${it.key}" }) { (folder, folderTracks) ->
                    val col = RemoteCollection(
                        id = "folder_$folder",
                        title = folder.substringAfterLast("/"),
                        subtitle = folder,
                        kind = "folder",
                        coverUrl = folderTracks.firstOrNull()?.coverUrl.orEmpty(),
                        tracks = folderTracks
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { onOpenCollection(col) },
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF14161B),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Folder, null, tint = colors.accent)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(folder.substringAfterLast("/"), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(folder, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text("${folderTracks.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            IconButton(onClick = { onMoreCollection(col) }) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = if (s.isEs) "Opciones" else "Options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            LibrarySubtab.SUBSCRIPTIONS -> {
                item {
                    OutlinedButton(
                        onClick = onOpenImportModal,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Icon(Icons.Rounded.Link, null, tint = colors.accent)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (s.isEs) "Importar canal / artista por enlace" else "Import channel / artist from link",
                            color = colors.accent
                        )
                    }
                }
                if (state.subscriptions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.PersonAdd,
                            title = if (s.isEs) "Sin suscripciones todavía" else "No subscriptions yet",
                            subtitle = if (s.isEs) "Comparte o pega un @canal o enlace para cargar toda su música." else "Paste or share a channel @handle or link to load their catalog."
                        )
                    }
                } else {
                    items(state.subscriptions, key = { it.id }) { sub ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clickable { onOpenSubscription(sub) },
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF14161B),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CoverArt(
                                    coverUrl = sub.avatarUrl,
                                    contentDescription = sub.name,
                                    modifier = Modifier.size(46.dp),
                                    shape = RoundedCornerShape(23.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sub.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        sub.handle.ifBlank { sub.sourceUrl },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeleteSubscription(sub.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = s.delete, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            LibrarySubtab.IMPORT -> {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(onClick = onOpenImportModal, modifier = Modifier.fillMaxWidth()) {
                            Text(if (s.isEs) "Importar YouTube / Playlist / Canal / M3U" else "Import YouTube / Playlist / Channel / M3U")
                        }
                        Button(onClick = { filePicker.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxWidth()) {
                            Text(s.importFiles)
                        }
                        Button(onClick = { folderPicker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                            Text(s.importFolder)
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text(s.newPlaylist) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPlName,
                        onValueChange = { newPlName = it },
                        label = { Text(if (s.isEs) "Nombre" else "Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPlDesc,
                        onValueChange = { newPlDesc = it },
                        label = { Text(if (s.isEs) "Descripción (opcional)" else "Description (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreatePlaylist(newPlName, newPlDesc)
                        newPlName = ""
                        newPlDesc = ""
                        showCreatePlaylistDialog = false
                    }
                ) { Text(s.save, color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) { Text(s.cancel) }
            }
        )
    }
}
