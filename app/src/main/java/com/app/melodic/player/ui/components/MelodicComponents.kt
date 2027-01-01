package com.app.melodic.player.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.melodic.player.R
import com.app.melodic.player.data.CatalogData
import com.app.melodic.player.data.formatDuration
import com.app.melodic.player.model.AudioStreamSpecs
import com.app.melodic.player.model.MiniPlayerBgStyle
import com.app.melodic.player.model.PlayerSliderStyle
import com.app.melodic.player.model.Track
import com.app.melodic.player.ui.theme.LocalMelodicColors
import com.app.melodic.player.ui.theme.ObsidianBg
import com.app.melodic.player.ui.theme.ObsidianSurface
import com.app.melodic.player.ui.theme.ObsidianSurfaceHigh
import coil3.compose.AsyncImage
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun CoverArt(
    coverUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(12.dp)
) {
    val colors = LocalMelodicColors.current
    val localRes = CatalogData.RES_COVER_MAP[coverUrl]

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(ObsidianSurfaceHigh, colors.accent.copy(alpha = 0.25f), ObsidianSurface)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (localRes != null) {
            Image(
                painter = painterResource(localRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (coverUrl.isNotBlank()) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = colors.accent.copy(alpha = 0.55f),
                modifier = Modifier.size(26.dp)
            )
            AsyncImage(
                model = coverUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = contentDescription,
                tint = colors.accent.copy(alpha = 0.7f),
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
fun MelodicBrandMark(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = LocalMelodicColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.img_melodic_logo_mini),
            contentDescription = "Melodic logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(if (compact) 28.dp else 34.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
        )
        Text(
            text = "Melodic",
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        if (!compact) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
            )
        }
    }
}

@Composable
fun CodecFormatBadge(
    specs: AudioStreamSpecs,
    isLive: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodicColors.current
    val text = if (isLive) "LIVE · ${specs.codec} ${specs.bitrateKbps}k"
    else if (specs.isLossless) "${specs.codec} · ${specs.bitDepth}b/${specs.sampleRateHz / 1000}kHz"
    else "${specs.codec} · ${specs.bitrateKbps} kbps"
    val badgeColor = if (isLive) colors.liveBadge else if (specs.isLossless) colors.accent else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = badgeColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isLive) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.liveBadge)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor
            )
        }
    }
}

@Composable
fun PlatformTagPill(
    platform: String,
    modifier: Modifier = Modifier
) {
    val label = when (platform.lowercase()) {
        "youtube" -> "YT"
        "local" -> "LOCAL"
        "radio" -> "LIVE"
        "vk" -> "VK"
        "yandex" -> "YM"
        "monochrome" -> "HI-FI"
        "navidrome", "subsonic", "opensubsonic", "airsonic", "ampache" -> "SRV"
        "jellyfin" -> "JF"
        "plex" -> "PLEX"
        "internet_archive" -> "ARCH"
        else -> platform.uppercase().take(4)
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun TrackRowItem(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    showPlatformTag: Boolean,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingDuration: Boolean = true
) {
    val colors = LocalMelodicColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("track_row_${track.id}"),
        color = if (isCurrent) colors.accentSoft else Color.Transparent,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(50.dp)) {
                CoverArt(
                    coverUrl = track.coverUrl,
                    contentDescription = "${track.title} cover",
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(10.dp)
                )
                if (isCurrent && isPlaying) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Playing",
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) colors.accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (showPlatformTag) {
                        PlatformTagPill(platform = track.platform)
                    }
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (trailingDuration && !track.isLive && track.durationSec > 0.0) {
                        Text(
                            text = "· ${formatDuration(track.durationSec)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleLike,
                modifier = Modifier.testTag("like_btn_${track.id}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) "Remove from favorites" else "Add to favorites",
                    tint = if (isLiked) colors.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onMoreClick,
                modifier = Modifier.testTag("more_btn_${track.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Track options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun NeonHubCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(accentColor.copy(alpha = 0.65f), ObsidianSurfaceHigh, accentColor.copy(alpha = 0.2f))
            )
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun WaveformSeekBar(
    progress: Float,
    style: PlayerSliderStyle,
    visualizerLevels: List<Float>,
    isPlaying: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    enabled: Boolean = true
) {
    val colors = LocalMelodicColors.current
    val accent = colors.accent
    val trackBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(progress) }
    val displayProgress = (if (isDragging) dragProgress else progress).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height.coerceAtLeast(44.dp))
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onSeek(frac)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragProgress = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragProgress = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        isDragging = false
                        onSeek(dragProgress)
                    },
                    onDragCancel = { isDragging = false }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val w = size.width
            val h = size.height
            val cy = h / 2f
            val px = w * displayProgress

            when (style) {
                PlayerSliderStyle.CAPSULE -> {
                    val trackH = 12.dp.toPx()
                    drawRoundRect(
                        color = trackBg,
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(w, trackH),
                        cornerRadius = CornerRadius(trackH / 2f)
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.78f), accent)),
                        topLeft = Offset(0f, cy - trackH / 2f),
                        size = Size(px.coerceAtLeast(trackH), trackH),
                        cornerRadius = CornerRadius(trackH / 2f)
                    )
                }

                PlayerSliderStyle.MATERIAL -> {
                    val stroke = 4.dp.toPx()
                    drawLine(trackBg, Offset(0f, cy), Offset(w, cy), stroke, StrokeCap.Round)
                    drawLine(accent, Offset(0f, cy), Offset(px, cy), stroke, StrokeCap.Round)
                    drawCircle(accent, radius = 8.dp.toPx(), center = Offset(px, cy))
                }

                PlayerSliderStyle.SLIM -> {
                    val stroke = 2.5.dp.toPx()
                    drawLine(trackBg, Offset(0f, cy), Offset(w, cy), stroke, StrokeCap.Round)
                    drawLine(accent, Offset(0f, cy), Offset(px, cy), stroke, StrokeCap.Round)
                    drawCircle(Color.White, radius = 5.dp.toPx(), center = Offset(px, cy))
                }

                PlayerSliderStyle.WAVY, PlayerSliderStyle.SQUIGGLY -> {
                    val amp = if (isPlaying) {
                        if (style == PlayerSliderStyle.SQUIGGLY) 7.dp.toPx() else 5.dp.toPx()
                    } else 1.5.dp.toPx()
                    val freq = if (style == PlayerSliderStyle.SQUIGGLY) 0.11f else 0.06f
                    val phase = (visualizerLevels.firstOrNull() ?: 0.3f) * 6f
                    val wavePath = Path()
                    val step = 4f
                    var x = 0f
                    while (x <= px) {
                        val y = cy + sin((x * freq + phase).toDouble()).toFloat() * amp
                        if (x == 0f) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                        x += step
                    }
                    drawLine(trackBg, Offset(px, cy), Offset(w, cy), 3.dp.toPx(), StrokeCap.Round)
                    drawPath(wavePath, color = accent, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))
                    drawCircle(accent, radius = 7.dp.toPx(), center = Offset(px, cy))
                }

                PlayerSliderStyle.NEON_GLOW, PlayerSliderStyle.CYBER_BEAM -> {
                    val glowH = if (style == PlayerSliderStyle.CYBER_BEAM) 14.dp.toPx() else 12.dp.toPx()
                    drawLine(trackBg, Offset(0f, cy), Offset(w, cy), 3.dp.toPx(), StrokeCap.Round)
                    drawLine(accent.copy(alpha = 0.28f), Offset(0f, cy), Offset(px, cy), glowH, StrokeCap.Round)
                    drawLine(accent, Offset(0f, cy), Offset(px, cy), 3.5.dp.toPx(), StrokeCap.Round)
                    drawCircle(accent.copy(alpha = 0.35f), radius = 12.dp.toPx(), center = Offset(px, cy))
                    drawCircle(Color.White, radius = 4.5.dp.toPx(), center = Offset(px, cy))
                }

                PlayerSliderStyle.GRADIENT_FLOW, PlayerSliderStyle.LIQUID_LAVA -> {
                    val barH = if (style == PlayerSliderStyle.LIQUID_LAVA) 10.dp.toPx() else 7.dp.toPx()
                    val brush = Brush.horizontalGradient(
                        listOf(
                            Color(0xFFFB7185),
                            accent,
                            Color(0xFF38BDF8),
                            Color(0xFFA855F7)
                        )
                    )
                    drawRoundRect(trackBg, Offset(0f, cy - barH / 2f), Size(w, barH), CornerRadius(barH / 2f))
                    drawRoundRect(brush, Offset(0f, cy - barH / 2f), Size(px.coerceAtLeast(barH), barH), CornerRadius(barH / 2f))
                    drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(px, cy))
                }

                PlayerSliderStyle.STAR_COSMIC -> {
                    drawLine(trackBg, Offset(0f, cy), Offset(w, cy), 3.dp.toPx(), StrokeCap.Round)
                    drawLine(
                        Brush.horizontalGradient(listOf(Color(0xFF818CF8), accent, Color.White)),
                        Offset(0f, cy),
                        Offset(px, cy),
                        4.dp.toPx(),
                        StrokeCap.Round
                    )
                    for (i in 0..8) {
                        val sx = w * (i / 8f)
                        val sy = cy + sin((i * 1.9f).toDouble()).toFloat() * 8.dp.toPx()
                        drawCircle(
                            color = if (sx <= px) accent else Color.White.copy(alpha = 0.25f),
                            radius = if (i % 2 == 0) 2.5.dp.toPx() else 1.5.dp.toPx(),
                            center = Offset(sx, sy)
                        )
                    }
                    drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(px, cy))
                }

                PlayerSliderStyle.AUDIO_VISUALIZER -> {
                    val count = 32
                    val barGap = w / count
                    val barW = (barGap * 0.56f).coerceAtLeast(3f)
                    for (i in 0 until count) {
                        val bx = i * barGap + barGap / 2f
                        val lvl = visualizerLevels.getOrElse(i % visualizerLevels.size) { 0.35f }
                        val shaped = 0.25f + 0.75f * abs(sin(i * 0.65f + lvl * PI.toFloat()))
                        val bh = (h * 0.78f * shaped).coerceAtLeast(6.dp.toPx())
                        drawRoundRect(
                            color = if (bx <= px) accent else trackBg,
                            topLeft = Offset(bx - barW / 2f, cy - bh / 2f),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(barW / 2f)
                        )
                    }
                }

                PlayerSliderStyle.RETRO_DOT_MATRIX -> {
                    val dots = 28
                    val step = w / dots
                    for (i in 0 until dots) {
                        val dx = i * step + step / 2f
                        val active = dx <= px
                        drawCircle(
                            color = if (active) accent else trackBg,
                            radius = if (active) 3.8.dp.toPx() else 2.5.dp.toPx(),
                            center = Offset(dx, cy)
                        )
                    }
                }

                PlayerSliderStyle.VINYL_GROOVE -> {
                    val grooveOffsets = listOf(-4.dp.toPx(), 0f, 4.dp.toPx())
                    grooveOffsets.forEachIndexed { idx, oy ->
                        drawLine(
                            trackBg,
                            Offset(0f, cy + oy),
                            Offset(w, cy + oy),
                            if (idx == 1) 2.5.dp.toPx() else 1.dp.toPx()
                        )
                        drawLine(
                            accent.copy(alpha = if (idx == 1) 1f else 0.45f),
                            Offset(0f, cy + oy),
                            Offset(px, cy + oy),
                            if (idx == 1) 3.dp.toPx() else 1.2.dp.toPx()
                        )
                    }
                    drawCircle(accent, radius = 7.dp.toPx(), center = Offset(px, cy))
                    drawCircle(ObsidianBg, radius = 2.5.dp.toPx(), center = Offset(px, cy))
                }
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    track: Track,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    progress: Float,
    bgStyle: MiniPlayerBgStyle,
    capsule: Boolean,
    onOpenPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onToggleLike: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodicColors.current
    val shape = if (capsule) RoundedCornerShape(28.dp) else RoundedCornerShape(14.dp)

    val containerBrush = when (bgStyle) {
        MiniPlayerBgStyle.PURE_BLACK -> Brush.horizontalGradient(listOf(Color(0xF0000000), Color(0xF0050507)))
        MiniPlayerBgStyle.TRANSPARENT -> Brush.horizontalGradient(listOf(Color(0xAA161A22), Color(0xAA12151C)))
        MiniPlayerBgStyle.GRADIENT -> Brush.horizontalGradient(
            listOf(colors.accent.copy(alpha = 0.28f), Color(0xEB11141B), Color(0xEB0E1016))
        )
        MiniPlayerBgStyle.BLUR, MiniPlayerBgStyle.FOLLOW_THEME -> Brush.horizontalGradient(
            listOf(Color(0xF2151821), Color(0xF2101218))
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (capsule) 12.dp else 8.dp)
            .clip(shape)
            .clickable(onClick = onOpenPlayer)
            .testTag("mini_player_bar"),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            if (isPlaying) colors.accent.copy(alpha = 0.42f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
        ),
        shadowElevation = 10.dp
    ) {
        Box(modifier = Modifier.background(containerBrush)) {
            if (bgStyle == MiniPlayerBgStyle.BLUR && track.coverUrl.isNotBlank()) {
                CoverArt(
                    coverUrl = track.coverUrl,
                    contentDescription = "",
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.28f)
                        .blur(18.dp)
                )
            }
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverArt(
                        coverUrl = track.coverUrl,
                        contentDescription = "${track.title} artwork",
                        modifier = Modifier.size(44.dp),
                        shape = if (capsule) CircleShape else RoundedCornerShape(8.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onToggleLike) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isLiked) colors.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier.testTag("mini_player_play_pause")
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.accent
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.testTag("mini_player_next")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                // Thin progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .height(2.5.dp)
                            .background(colors.accent)
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodicColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector = Icons.Rounded.AutoAwesome,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalMelodicColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent.copy(alpha = 0.8f),
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
