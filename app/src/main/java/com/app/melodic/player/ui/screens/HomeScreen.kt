package com.app.melodic.player.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.app.melodic.player.MelodicUiState
import com.app.melodic.player.data.CatalogData
import com.app.melodic.player.model.HomeSourceFilter
import com.app.melodic.player.model.RemoteCollection
import com.app.melodic.player.model.Track
import com.app.melodic.player.ui.components.CoverArt
import com.app.melodic.player.ui.components.MelodicBrandMark
import com.app.melodic.player.ui.components.SectionHeader
import com.app.melodic.player.ui.components.TrackRowItem
import com.app.melodic.player.ui.theme.LocalMelodicColors
import com.app.melodic.player.ui.theme.ObsidianBg

@Composable
fun HomeScreen(
    state: MelodicUiState,
    bottomInset: PaddingValues,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (String) -> Unit,
    onMoreTrack: (Track) -> Unit,
    onSourceFilter: (HomeSourceFilter) -> Unit,
    onSelectGenre: (String?) -> Unit,
    onOpenSmartMix: () -> Unit,
    onOpenEq: () -> Unit,
    onOpenCollection: (RemoteCollection) -> Unit
) {
    val s = state.strings
    val colors = LocalMelodicColors.current

    val filteredTracks by remember(state.tracks, state.homeSourceFilter, state.selectedHomeGenre) {
        derivedStateOf {
            state.tracks.filter { track ->
                val srcOk = when (state.homeSourceFilter) {
                    HomeSourceFilter.ALL -> true
                    HomeSourceFilter.LOCAL -> track.isLocal
                    HomeSourceFilter.NETWORK -> !track.isLocal
                }
                val genreOk = state.selectedHomeGenre == null ||
                    track.genre.contains(state.selectedHomeGenre, ignoreCase = true)
                srcOk && genreOk
            }
        }
    }

    val heroTrack = filteredTracks.firstOrNull() ?: state.tracks.firstOrNull()
    val liveStations = remember(filteredTracks) { filteredTracks.filter { it.isLive } }
    val recentPlayed = state.recentlyPlayedTracks.take(8)
    val mostPlayed = state.mostPlayedTracks.take(6)

    val dailyMixes = remember(state.tracks, s.isEs) {
        listOf(
            RemoteCollection(
                id = "mix_discover",
                title = if (s.isEs) "Descubrimiento" else "Discover",
                subtitle = if (s.isEs) "Nuevos sonidos" else "Fresh picks",
                kind = "mix",
                coverUrl = "res://img_cover_neon_synth",
                tracks = state.tracks.shuffled().take(12),
                description = if (s.isEs) "Selección diaria variada." else "A curated daily mix of fresh sounds."
            ),
            RemoteCollection(
                id = "mix_night",
                title = if (s.isEs) "Noche & Synth" else "Midnight Synth",
                subtitle = "Melodic · Dark",
                kind = "mix",
                coverUrl = "res://img_hero_midnight_studio",
                tracks = state.tracks.filter {
                    it.genre.contains("techno", true) || it.genre.contains("dark", true) ||
                        it.genre.contains("prog", true) || it.isLive
                }.ifEmpty { state.tracks }.take(12)
            ),
            RemoteCollection(
                id = "mix_chill",
                title = if (s.isEs) "Chill & Lo-Fi" else "Chill & Lo-Fi",
                subtitle = "Ambient · Indie",
                kind = "mix",
                coverUrl = "res://img_cover_lofi_rain",
                tracks = state.tracks.filter {
                    it.genre.contains("deep", true) || it.genre.contains("indie", true) ||
                        it.genre.contains("house", true)
                }.ifEmpty { state.tracks }.take(12)
            ),
            RemoteCollection(
                id = "mix_energy",
                title = if (s.isEs) "Energía" else "Party Mode",
                subtitle = "House · Pop",
                kind = "mix",
                coverUrl = "res://img_cover_groove_radio",
                tracks = state.tracks.filter { !it.isLive }.take(12)
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("home_screen"),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomInset.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MelodicBrandMark()
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onOpenSmartMix,
                        modifier = Modifier.testTag("home_smart_mix_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = s.smartMix,
                            tint = colors.accent
                        )
                    }
                    IconButton(
                        onClick = onOpenEq,
                        modifier = Modifier.testTag("home_eq_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = s.equalizer,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Source Filter + Genre Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        HomeSourceFilter.ALL to s.filterAll,
                        HomeSourceFilter.LOCAL to s.filterLocal,
                        HomeSourceFilter.NETWORK to s.filterNetwork
                    ).forEach { (filter, label) ->
                        val selected = state.homeSourceFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onSourceFilter(filter) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accent,
                                selectedLabelColor = colors.onAccent,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = null
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CatalogData.GENRE_FILTERS) { genre ->
                        val selected = state.selectedHomeGenre == genre
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectGenre(genre) },
                            label = { Text(genre, style = MaterialTheme.typography.labelLarge) },
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.accentSoft,
                                selectedLabelColor = colors.accent,
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                selectedBorderColor = colors.accent.copy(alpha = 0.7f)
                            )
                        )
                    }
                }
            }
        }

        // Hero Featured Card
        if (heroTrack != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(216.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .clickable { onPlayTrack(heroTrack, filteredTracks) }
                        .testTag("home_hero_card")
                ) {
                    CoverArt(
                        coverUrl = heroTrack.coverUrl.ifBlank { "res://img_hero_midnight_studio" },
                        contentDescription = heroTrack.title,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(26.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.15f),
                                        Color.Black.copy(alpha = 0.65f),
                                        Color(0xF0070708)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (heroTrack.isLive) colors.liveBadge else colors.accent
                        ) {
                            Text(
                                text = if (heroTrack.isLive) s.liveLabel else (heroTrack.genre.ifBlank { "FEATURED" }).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF070708),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = heroTrack.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = heroTrack.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable { onPlayTrack(filteredTracks.shuffled().first(), filteredTracks.shuffled()) },
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = CircleShape
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Shuffle,
                                            contentDescription = s.shufflePlay,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onPlayTrack(heroTrack, filteredTracks) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accent,
                                        contentColor = colors.onAccent
                                    ),
                                    shape = RoundedCornerShape(24.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("home_hero_play_btn")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.playNow)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Speed Dial Grid
        if (state.settings.showSpeedDial && filteredTracks.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = s.speedDial)
                    val dialItems = filteredTracks.take(6)
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        dialItems.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { track ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onPlayTrack(track, filteredTracks) },
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                        )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(end = 8.dp)
                                        ) {
                                            CoverArt(
                                                coverUrl = track.coverUrl,
                                                contentDescription = track.title,
                                                modifier = Modifier.size(54.dp),
                                                shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = track.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Daily Mixes Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = s.dailyMixes)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(dailyMixes) { mix ->
                        Column(
                            modifier = Modifier
                                .width(156.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenCollection(mix) }
                        ) {
                            CoverArt(
                                coverUrl = mix.coverUrl,
                                contentDescription = mix.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(156.dp),
                                shape = RoundedCornerShape(18.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = mix.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${mix.subtitle} · ${mix.tracks.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Live Radio Stations
        if (liveStations.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = s.liveStations)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(liveStations, key = { it.id }) { station ->
                            Surface(
                                modifier = Modifier
                                    .width(210.dp)
                                    .clickable { onPlayTrack(station, liveStations) },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, colors.liveBadge.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CoverArt(
                                        coverUrl = station.coverUrl,
                                        contentDescription = station.title,
                                        modifier = Modifier.size(56.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Radio,
                                                null,
                                                tint = colors.liveBadge,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = s.liveLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.liveBadge
                                            )
                                        }
                                        Text(
                                            text = station.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recently Played
        if (recentPlayed.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionHeader(title = s.recentlyPlayed)
                    Spacer(Modifier.height(4.dp))
                    recentPlayed.forEach { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = state.player.currentTrack?.id == track.id,
                            isPlaying = state.player.isPlaying,
                            isLiked = track.id in state.likedTrackIds,
                            showPlatformTag = state.settings.showPlatformTag,
                            onClick = { onPlayTrack(track, recentPlayed) },
                            onToggleLike = { onToggleLike(track.id) },
                            onMoreClick = { onMoreTrack(track) },
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
            }
        }

        // Quick Picks
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeader(title = s.quickPicks)
                Spacer(Modifier.height(4.dp))
                filteredTracks.take(12).forEach { track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = state.player.currentTrack?.id == track.id,
                        isPlaying = state.player.isPlaying,
                        isLiked = track.id in state.likedTrackIds,
                        showPlatformTag = state.settings.showPlatformTag,
                        onClick = { onPlayTrack(track, filteredTracks) },
                        onToggleLike = { onToggleLike(track.id) },
                        onMoreClick = { onMoreTrack(track) },
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }
        }

        // Most Played
        if (mostPlayed.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionHeader(title = s.mostPlayed)
                    Spacer(Modifier.height(4.dp))
                    mostPlayed.forEach { track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = state.player.currentTrack?.id == track.id,
                            isPlaying = state.player.isPlaying,
                            isLiked = track.id in state.likedTrackIds,
                            showPlatformTag = state.settings.showPlatformTag,
                            onClick = { onPlayTrack(track, mostPlayed) },
                            onToggleLike = { onToggleLike(track.id) },
                            onMoreClick = { onMoreTrack(track) },
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
