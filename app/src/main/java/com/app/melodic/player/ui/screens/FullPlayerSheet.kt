package com.app.melodic.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.melodic.player.MelodicUiState
import com.app.melodic.player.data.formatDurationMs
import com.app.melodic.player.model.PlayerBackground
import com.app.melodic.player.model.PlayerLayout
import com.app.melodic.player.model.RepeatMode as PlayerRepeatMode
import com.app.melodic.player.ui.components.CodecFormatBadge
import com.app.melodic.player.ui.components.CoverArt
import com.app.melodic.player.ui.components.WaveformSeekBar
import com.app.melodic.player.ui.theme.LocalMelodicColors
import com.app.melodic.player.ui.theme.ObsidianBg

@Composable
fun FullPlayerOverlay(
    state: MelodicUiState,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onSeekByMs: (Long) -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenEq: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenSliderStyle: () -> Unit,
    onOpenShare: () -> Unit,
    onStartRadio: () -> Unit,
    onMoreTrack: () -> Unit,
    onFetchLyricsOnline: () -> Unit,
    onSaveCustomLyrics: (String) -> Unit,
    onAdjustLyricsOffset: (Int) -> Unit = {}
) {
    val track = state.player.currentTrack ?: return
    val colors = LocalMelodicColors.current
    val s = state.strings
    val isLiked = track.id in state.likedTrackIds
    var showLyrics by remember { mutableStateOf(false) }
    var showEditLyrics by remember { mutableStateOf(false) }
    var lyricsDraft by remember { mutableStateOf("") }
    val lyricsListState = rememberLazyListState()

    val lyrics = state.currentLyrics
    val currentSec = (state.player.positionMs + state.settings.lyricsOffsetMs) / 1000.0
    val activeLineIdx = lyrics?.syncedLines?.indexOfLast { it.timeSec <= currentSec } ?: -1

    LaunchedEffect(activeLineIdx, showLyrics) {
        if (showLyrics && activeLineIdx >= 0 && lyrics != null && activeLineIdx < lyrics.syncedLines.size) {
            lyricsListState.animateScrollToItem((activeLineIdx - 2).coerceAtLeast(0))
        }
    }

    BackHandler(onBack = onDismiss)

    val spinTransition = rememberInfiniteTransition(label = "vinyl")
    val vinylAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinylAngle"
    )

    val progress = if (state.player.durationMs > 0L) {
        (state.player.positionMs.toFloat() / state.player.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("full_player_overlay")
    ) {
        // Background style
        when (state.settings.playerBackground) {
            PlayerBackground.COVER -> {
                CoverArt(
                    coverUrl = track.coverUrl,
                    contentDescription = "",
                    modifier = Modifier.fillMaxSize().alpha(0.32f).blur(32.dp),
                    shape = RoundedCornerShape(0.dp)
                )
            }
            PlayerBackground.TINT, PlayerBackground.COLOR -> {
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(colors.accent.copy(alpha = 0.28f), ObsidianBg, ObsidianBg)
                        )
                    )
                )
            }
            PlayerBackground.UNIFIED -> {
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(colors.accent.copy(alpha = 0.22f), Color(0xFF0E1118), ObsidianBg)
                        )
                    )
                )
            }
            PlayerBackground.NONE -> Unit
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0x55000000), Color(0xDD070708))))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("player_close_btn")) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = s.close, modifier = Modifier.size(30.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = s.nowPlaying.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    CodecFormatBadge(specs = state.player.streamSpecs, isLive = track.isLive)
                }
                IconButton(onClick = onMoreTrack) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Options")
                }
            }

            // Artwork or Synced Lyrics View (Web parity)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                if (showLyrics) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Black.copy(alpha = 0.30f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${s.lyrics} (${lyrics?.source ?: "none"})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent
                                    )
                                    if (lyrics?.syncedLines?.isNotEmpty() == true) {
                                        Text(
                                            text = if (s.isEs) {
                                                "Toca una línea para saltar · Desfase ${state.settings.lyricsOffsetMs}ms"
                                            } else {
                                                "Tap a line to seek · Offset ${state.settings.lyricsOffsetMs}ms"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (lyrics?.syncedLines?.isNotEmpty() == true) {
                                        TextButton(
                                            onClick = { onAdjustLyricsOffset(-250) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("-0.25s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        TextButton(
                                            onClick = { onAdjustLyricsOffset(250) },
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("+0.25s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    IconButton(onClick = onFetchLyricsOnline) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = s.fetchLyrics, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = {
                                        lyricsDraft = lyrics?.rawLrc.orEmpty()
                                        showEditLyrics = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = s.editLyrics, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.08f))
                            )
                            Spacer(Modifier.height(10.dp))

                            if (state.isLoadingLyrics) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator(color = colors.accent)
                                        Spacer(Modifier.height(8.dp))
                                        Text(s.loadingLyrics, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            } else if (lyrics == null || (lyrics.syncedLines.isEmpty() && lyrics.plainLyrics.isBlank())) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Lyrics,
                                            contentDescription = null,
                                            tint = colors.accent.copy(alpha = 0.7f),
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            s.noLyricsFound,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = onFetchLyricsOnline) {
                                                Text(s.fetchLyrics)
                                            }
                                            OutlinedButton(onClick = {
                                                lyricsDraft = ""
                                                showEditLyrics = true
                                            }) {
                                                Text(s.editLyrics)
                                            }
                                        }
                                    }
                                }
                            } else if (lyrics.syncedLines.isNotEmpty()) {
                                LazyColumn(
                                    state = lyricsListState,
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    contentPadding = PaddingValues(vertical = 18.dp)
                                ) {
                                    itemsIndexed(lyrics.syncedLines) { idx, line ->
                                        val isActive = idx == activeLineIdx
                                        Text(
                                            text = line.text,
                                            fontSize = if (isActive) (state.settings.lyricsFontSizeSp + 3).sp else state.settings.lyricsFontSizeSp.sp,
                                            lineHeight = if (isActive) (state.settings.lyricsFontSizeSp + 11).sp else (state.settings.lyricsFontSizeSp + 8).sp,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isActive) colors.accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    if (state.player.durationMs > 0) {
                                                        val frac = ((line.timeSec * 1000.0) / state.player.durationMs).toFloat()
                                                        onSeekFraction(frac.coerceIn(0f, 1f))
                                                    }
                                                }
                                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    item {
                                        Text(
                                            text = lyrics.plainLyrics,
                                            fontSize = state.settings.lyricsFontSizeSp.sp,
                                            lineHeight = (state.settings.lyricsFontSizeSp + 10).sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val isVinyl = state.settings.playerLayout == PlayerLayout.VINYL
                    val artSize = if (state.settings.playerLayout == PlayerLayout.BIG) 320.dp else 280.dp

                    Box(
                        modifier = Modifier
                            .size(artSize)
                            .pointerInput(track.isLive) {
                                detectTapGestures(
                                    onDoubleTap = { offset ->
                                        if (!track.isLive) {
                                            if (offset.x < size.width / 2f) onSeekByMs(-15_000L)
                                            else onSeekByMs(15_000L)
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isVinyl) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .rotate(if (state.player.isPlaying) vinylAngle else 0f)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0A0B0F))
                                    .border(3.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                CoverArt(
                                    coverUrl = track.coverUrl,
                                    contentDescription = track.title,
                                    modifier = Modifier.size(164.dp),
                                    shape = CircleShape
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(ObsidianBg)
                                        .border(2.dp, colors.accent, CircleShape)
                                )
                            }
                        } else {
                            CoverArt(
                                coverUrl = track.coverUrl,
                                contentDescription = track.title,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp)),
                                shape = RoundedCornerShape(28.dp)
                            )
                        }
                    }
                }
            }

            // Track Info & Controls
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onToggleLike, modifier = Modifier.testTag("player_like_btn")) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isLiked) colors.accent else Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                state.player.errorMessage?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                    ) {
                        Text(
                            err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // 13-style animated seek bar
                Column {
                    WaveformSeekBar(
                        progress = if (track.isLive) 1f else progress,
                        style = state.settings.sliderStyle,
                        visualizerLevels = state.player.visualizerLevels,
                        isPlaying = state.player.isPlaying,
                        onSeek = onSeekFraction,
                        enabled = !track.isLive,
                        height = 46.dp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (track.isLive) s.liveLabel else formatDurationMs(state.player.positionMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (track.isLive) colors.liveBadge else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (track.isLive) "24/7" else formatDurationMs(state.player.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Main Transport Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (state.settings.shuffleEnabled) colors.accentSoft else Color.Transparent)
                    ) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (state.settings.shuffleEnabled) colors.accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", modifier = Modifier.size(36.dp))
                    }
                    Surface(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTogglePlay)
                            .testTag("player_play_pause_btn"),
                        shape = CircleShape,
                        color = colors.accent
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.player.isBuffering) {
                                CircularProgressIndicator(color = colors.onAccent, modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                            } else {
                                Icon(
                                    imageVector = if (state.player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (state.player.isPlaying) "Pause" else "Play",
                                    tint = colors.onAccent,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(36.dp))
                    }
                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (state.settings.repeatMode != PlayerRepeatMode.OFF) colors.accentSoft else Color.Transparent)
                    ) {
                        val icon = if (state.settings.repeatMode == PlayerRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat
                        val active = state.settings.repeatMode != PlayerRepeatMode.OFF
                        Icon(
                            icon,
                            contentDescription = "Repeat",
                            tint = if (active) colors.accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Utility Action Bar
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        IconButton(onClick = { showLyrics = !showLyrics }) {
                            Icon(Icons.Rounded.Lyrics, contentDescription = s.lyrics, tint = if (showLyrics) colors.accent else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = onOpenEq) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = s.equalizer, tint = if (state.settings.audio.eqEnabled) colors.accent else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = onOpenSliderStyle) {
                            Icon(Icons.Rounded.Tune, contentDescription = s.sliderStyle, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = onOpenSleepTimer) {
                            Icon(Icons.Rounded.Bedtime, contentDescription = s.sleepTimer, tint = if (state.player.sleepTimerEndMs != null) colors.accent else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = onStartRadio) {
                            Icon(Icons.Rounded.Radio, contentDescription = s.radio, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = onOpenShare) {
                            Icon(Icons.Rounded.Share, contentDescription = s.shareCard, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = onOpenQueue) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = s.queue, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showEditLyrics) {
        AlertDialog(
            onDismissRequest = { showEditLyrics = false },
            title = { Text(s.editLyrics) },
            text = {
                OutlinedTextField(
                    value = lyricsDraft,
                    onValueChange = { lyricsDraft = it },
                    label = {
                        Text(
                            if (s.isEs) "Texto plano o LRC [00:12.00]" else "Plain or [00:12.00] LRC lyrics"
                        )
                    },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveCustomLyrics(lyricsDraft)
                    showEditLyrics = false
                }) { Text(s.save, color = colors.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showEditLyrics = false }) { Text(s.cancel) }
            }
        )
    }
}
