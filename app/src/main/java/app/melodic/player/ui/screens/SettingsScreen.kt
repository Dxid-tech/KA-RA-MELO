package app.melodic.player.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.melodic.player.BuildConfig
import app.melodic.player.MelodicUiState
import app.melodic.player.data.CatalogData
import app.melodic.player.model.AppSettings
import app.melodic.player.model.Language
import app.melodic.player.model.MiniPlayerBgStyle
import app.melodic.player.model.PlayerBackground
import app.melodic.player.model.PlayerLayout
import app.melodic.player.model.RepeatMode
import app.melodic.player.model.UserProfile
import app.melodic.player.ui.theme.LocalMelodicColors
import app.melodic.player.ui.theme.ObsidianBg
import app.melodic.player.ui.theme.parseHexColor
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: MelodicUiState,
    bottomInset: PaddingValues,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenEq: () -> Unit,
    onOpenSliderStyle: () -> Unit,
    onOpenSubscriptions: () -> Unit = {},
    onOpenStreaming: () -> Unit = {},
    onConnectGoogle: () -> Unit = {},
    onExportBackup: () -> File,
    onImportBackupJson: (String) -> Unit,
    onClearCache: () -> Unit,
    onFactoryReset: () -> Unit
) {
    val s = state.strings
    val settings = state.settings
    val colors = LocalMelodicColors.current
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let(onImportBackupJson)
        }
    }

    val totalPlays = state.tracks.sumOf { it.playCount }

    fun matches(vararg keywords: String): Boolean {
        val q = query.trim()
        return q.isEmpty() || keywords.any { it.contains(q, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomInset.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = s.navSettings,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(s.searchSettings) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
        }

        // Melodic v2 Hub Overview Cards
        if (query.isBlank()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsHubRow(
                        icon = Icons.Rounded.Person,
                        title = settings.profile.name,
                        subtitle = settings.profile.handle,
                        accent = colors.accent,
                        onClick = { showProfileDialog = true }
                    )
                    SettingsHubRow(
                        icon = Icons.Rounded.Radio,
                        title = if (s.isEs) "Audio y ecualizador" else "Audio & Equalizer",
                        subtitle = "EQ ${settings.audio.eqBandCount} bandas · ${settings.playbackSpeed}x",
                        accent = colors.accent,
                        onClick = onOpenEq
                    )
                    SettingsHubRow(
                        icon = Icons.Rounded.Bookmark,
                        title = if (s.isEs) "Marcador rápido y suscripciones" else "Quick dial & subscriptions",
                        subtitle = if (s.isEs) "${state.subscriptions.size} suscripciones" else "${state.subscriptions.size} subscriptions",
                        accent = colors.accent,
                        onClick = onOpenSubscriptions
                    )
                    SettingsHubRow(
                        icon = Icons.Rounded.MusicNote,
                        title = "YouTube Music",
                        subtitle = if (settings.youtubeEnabled) (if (s.isEs) "Activo · Sin límites" else "Active · Unlimited") else (if (s.isEs) "Desactivado" else "Disabled"),
                        accent = colors.accent,
                        onClick = onOpenStreaming
                    )
                    SettingsHubRow(
                        icon = Icons.Rounded.MusicNote,
                        title = "SoundCloud",
                        subtitle = if (s.isEs) "Respaldo activo" else "Fallback active",
                        accent = colors.accent,
                        onClick = onOpenStreaming
                    )
                    SettingsHubRow(
                        icon = Icons.Rounded.Dns,
                        title = if (s.isEs) "Plugins y servidores" else "Plugins & servers",
                        subtitle = if (s.isEs) "${state.plugins.size} conectados" else "${state.plugins.size} connected",
                        accent = colors.accent,
                        onClick = onOpenStreaming
                    )
                    SettingsHubRow(
                        icon = Icons.Rounded.FavoriteBorder,
                        title = if (s.isEs) "Gusto" else "Taste",
                        subtitle = settings.tasteGenres.take(3).joinToString(" · "),
                        accent = colors.accent,
                        onClick = { showProfileDialog = true }
                    )
                }
            }
        }

        // Local Profile Card
        if (matches("profile", "perfil", settings.profile.name, settings.profile.handle)) {
            item {
                SettingsCard(title = s.profileTitle, icon = Icons.Rounded.Person) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showProfileDialog = true },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(settings.profile.name, style = MaterialTheme.typography.titleMedium)
                            Text(settings.profile.handle, style = MaterialTheme.typography.bodySmall, color = colors.accent)
                            if (settings.profile.tags.isNotEmpty()) {
                                Text(
                                    settings.profile.tags.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(onClick = { showProfileDialog = true }) {
                            Text(if (s.isEs) "Editar" else "Edit", color = colors.accent)
                        }
                    }
                }
            }
        }

        // Google / YouTube account
        item {
            SettingsCard(title = "YouTube / Google", icon = Icons.Rounded.Person) {
                Text(
                    if (s.isEs) "Sincroniza tus me gusta y tus listas de YouTube con Melodic."
                    else "Sync your YouTube likes and playlists with Melodic.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                androidx.compose.material3.Button(
                    onClick = onConnectGoogle,
                    enabled = !state.isGoogleSyncing
                ) {
                    Text(
                        when {
                            state.isGoogleSyncing -> if (s.isEs) "Sincronizando…" else "Syncing…"
                            else -> if (s.isEs) "Iniciar sesión con Google y sincronizar" else "Sign in with Google & sync"
                        }
                    )
                }
            }
        }

        // Theme & Accent Swatches
        if (matches("theme", "tema", "accent", "color", "acento")) {
            item {
                SettingsCard(title = s.appearanceTitle, icon = Icons.Rounded.Palette) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(CatalogData.THEME_SWATCHES) { hex ->
                            val swatchColor = parseHexColor(hex)
                            val selected = settings.accentHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.2f),
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdateSettings { it.copy(accentHex = hex) } }
                            )
                        }
                    }
                }
            }
        }

        // Language
        if (matches("language", "idioma", "english", "español", "sistema")) {
            item {
                SettingsCard(title = s.languageTitle, icon = Icons.Rounded.Language) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Language.SYSTEM to (if (s.isEs) "Sistema" else "System"),
                            Language.ES to "Español",
                            Language.EN to "English"
                        ).forEach { (lang, label) ->
                            FilterChip(
                                selected = settings.language == lang,
                                onClick = { onUpdateSettings { it.copy(language = lang) } },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Player & Slider Style
        if (matches("player", "reproductor", "slider", "vinyl", "vinilo", "layout", "barra", "fondo")) {
            item {
                SettingsCard(title = s.playerStyleTitle, icon = Icons.Rounded.PlayCircle) {
                    Text(
                        if (s.isEs) "Diseño del reproductor" else "Player Layout",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlayerLayout.entries.forEach { layout ->
                            FilterChip(
                                selected = settings.playerLayout == layout,
                                onClick = { onUpdateSettings { it.copy(playerLayout = layout) } },
                                label = { Text(if (s.isEs) layout.labelEs else layout.labelEn) }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (s.isEs) "Modo de fondo" else "Background Mode",
                        style = MaterialTheme.typography.labelLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PlayerBackground.entries) { bg ->
                            FilterChip(
                                selected = settings.playerBackground == bg,
                                onClick = { onUpdateSettings { it.copy(playerBackground = bg) } },
                                label = { Text(if (s.isEs) bg.labelEs else bg.labelEn) }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(onClick = onOpenSliderStyle, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${s.sliderStyle}: ${if (s.isEs) settings.sliderStyle.labelEs else settings.sliderStyle.labelEn}")
                    }
                }
            }
        }

        // Mini Player & Display
        if (matches("mini", "display", "pantalla", "speed dial", "acceso", "effects", "visual", "badges")) {
            item {
                SettingsCard(title = s.miniPlayerTitle, icon = Icons.Rounded.Tune) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MiniPlayerBgStyle.entries) { style ->
                            FilterChip(
                                selected = settings.miniPlayerBgStyle == style,
                                onClick = { onUpdateSettings { it.copy(miniPlayerBgStyle = style) } },
                                label = { Text(if (s.isEs) style.labelEs else style.labelEn) }
                            )
                        }
                    }
                    ToggleRow(
                        label = if (s.isEs) "Mini reproductor tipo cápsula" else "Capsule mini player",
                        checked = settings.miniPlayerCapsule
                    ) { v ->
                        onUpdateSettings { it.copy(miniPlayerCapsule = v) }
                    }
                    ToggleRow(
                        label = if (s.isEs) "Mostrar etiquetas de plataforma" else "Show platform tag badges",
                        checked = settings.showPlatformTag
                    ) { v ->
                        onUpdateSettings { it.copy(showPlatformTag = v) }
                    }
                    ToggleRow(
                        label = if (s.isEs) "Mostrar Acceso Rápido en Inicio" else "Show Speed Dial on Home",
                        checked = settings.showSpeedDial
                    ) { v ->
                        onUpdateSettings { it.copy(showSpeedDial = v) }
                    }
                    ToggleRow(
                        label = if (s.isEs) "Visualizador animado en vivo" else "Animated visualizer bars",
                        checked = settings.visualizerEnabled
                    ) { v ->
                        onUpdateSettings { it.copy(visualizerEnabled = v) }
                    }
                    ToggleRow(
                        label = if (s.isEs) "Reducir efectos visuales" else "Reduce visual effects",
                        checked = settings.reduceEffects
                    ) { v ->
                        onUpdateSettings { it.copy(reduceEffects = v) }
                    }
                }
            }
        }

        // Audio, Playback Modes (Shuffle / Repeat / Speed) & DSP
        if (matches("audio", "eq", "equalizer", "ecualizador", "queue", "cola", "infinite", "dsp", "shuffle", "aleatorio", "repeat", "repetir", "speed", "velocidad", "reproduccion")) {
            item {
                SettingsCard(title = s.audioTitle, icon = Icons.Rounded.GraphicEq) {
                    Button(
                        onClick = onOpenEq,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.GraphicEq, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${s.equalizer} (${settings.audio.eqBandCount}-Band)")
                    }

                    ToggleRow(
                        label = if (s.isEs) "Modo aleatorio (Shuffle sin repetir)" else "Shuffle mode (non-repeating)",
                        checked = settings.shuffleEnabled
                    ) { v ->
                        onUpdateSettings { it.copy(shuffleEnabled = v) }
                    }

                    Text(
                        if (s.isEs) "Modo de repetición" else "Repeat mode",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            RepeatMode.OFF to (if (s.isEs) "Desactivado" else "Off"),
                            RepeatMode.ALL to (if (s.isEs) "Toda la cola" else "Repeat all"),
                            RepeatMode.ONE to (if (s.isEs) "Una canción" else "Repeat one")
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = settings.repeatMode == mode,
                                onClick = { onUpdateSettings { it.copy(repeatMode = mode) } },
                                label = { Text(label) }
                            )
                        }
                    }

                    val speedFormatted = String.format(Locale.US, "%.2fx", settings.playbackSpeed)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (s.isEs) "Velocidad de reproducción: $speedFormatted" else "Playback speed: $speedFormatted",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (settings.playbackSpeed != 1.0f) {
                            TextButton(onClick = { onUpdateSettings { it.copy(playbackSpeed = 1.0f) } }) {
                                Text("1.0x", color = colors.accent, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Slider(
                        value = settings.playbackSpeed,
                        onValueChange = { raw ->
                            val snapped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.75f, 1.5f)
                            onUpdateSettings { s0 -> s0.copy(playbackSpeed = snapped) }
                        },
                        valueRange = 0.75f..1.5f
                    )

                    ToggleRow(
                        label = if (s.isEs) "Continuar cola al reiniciar app" else "Continue queue on restart",
                        checked = settings.continueQueueOnRestart
                    ) { v ->
                        onUpdateSettings { it.copy(continueQueueOnRestart = v) }
                    }
                    ToggleRow(
                        label = if (s.isEs) "Cola infinita / Radio automática" else "Infinite radio queue",
                        checked = settings.infiniteQueue
                    ) { v ->
                        onUpdateSettings { it.copy(infiniteQueue = v) }
                    }
                    ToggleRow(
                        label = if (s.isEs) "Reproducción sin pausas (Gapless)" else "Gapless playback",
                        checked = settings.audio.gaplessEnabled
                    ) { v ->
                        onUpdateSettings { it.copy(audio = it.audio.copy(gaplessEnabled = v)) }
                    }
                }
            }
        }

        // Sources & Fallback (Adapted from Melodic Web SettingsScreen.tsx)
        if (matches("youtube", "piped", "newpipe", "invidious", "metrofuse", "respaldo", "fallback", "fuentes", "sources")) {
            item {
                SettingsCard(title = s.sourcesTitle, icon = Icons.Rounded.Dns) {
                    ToggleRow(
                        label = if (s.isEs) "Buscar y reproducir desde YouTube / YT Music" else "Search & stream YouTube / YT Music",
                        checked = settings.youtubeEnabled
                    ) { v ->
                        onUpdateSettings { it.copy(youtubeEnabled = v) }
                    }
                    ToggleRow(
                        label = if (s.isEs) "InnerTube (API de YouTube Music)" else "InnerTube (YouTube Music API)",
                        checked = settings.innertubeEnabled
                    ) { v ->
                        onUpdateSettings { it.copy(innertubeEnabled = v) }
                    }
                    ToggleRow(
                        label = if (s.isEs) "Respaldo Piped / Invidious (además de NewPipe)" else "Piped / Invidious fallback (alongside NewPipe)",
                        checked = settings.pipedFallbackEnabled
                    ) { v ->
                        onUpdateSettings { it.copy(pipedFallbackEnabled = v) }
                    }
                    OutlinedTextField(
                        value = settings.pipedInstanceUrl,
                        onValueChange = { url -> onUpdateSettings { it.copy(pipedInstanceUrl = url) } },
                        label = { Text(if (s.isEs) "Instancia Piped API" else "Piped API Instance") },
                        placeholder = { Text("https://pipedapi.kavin.rocks") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = settings.metrofuseEndpoint,
                        onValueChange = { url -> onUpdateSettings { it.copy(metrofuseEndpoint = url) } },
                        label = { Text(if (s.isEs) "Endpoint MetroFuse (opcional)" else "MetroFuse Endpoint (optional)") },
                        placeholder = { Text("https://your-metrofuse-api.example") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (s.isEs) {
                            "NewPipeExtractor nativo carga pistas completas, artistas y playlists sin límite de 30s ni tope de 200 canciones, con respaldo en Piped, Invidious, SoundCloud y Audius."
                        } else {
                            "Native NewPipeExtractor loads full tracks, artists, and unlimited playlists with automatic Piped, Invidious, SoundCloud, and Audius fallback."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Lyrics
        if (matches("lyrics", "letras", "lrc", "offset", "sincronizacion")) {
            item {
                SettingsCard(title = s.lyricsSettingsTitle, icon = Icons.Rounded.Lyrics) {
                    ToggleRow(
                        label = if (s.isEs) "Buscar letras sincronizadas automáticamente" else "Auto-fetch synced lyrics online",
                        checked = settings.autoFetchLyrics
                    ) { v ->
                        onUpdateSettings { it.copy(autoFetchLyrics = v) }
                    }
                    Text(
                        if (s.isEs) "Tamaño de fuente: ${settings.lyricsFontSizeSp} sp" else "Font size: ${settings.lyricsFontSizeSp} sp",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = settings.lyricsFontSizeSp.toFloat(),
                        onValueChange = { onUpdateSettings { s0 -> s0.copy(lyricsFontSizeSp = it.toInt()) } },
                        valueRange = 14f..30f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (s.isEs) "Desfase de sincronización: ${settings.lyricsOffsetMs} ms" else "Timing offset: ${settings.lyricsOffsetMs} ms",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (settings.lyricsOffsetMs != 0) {
                            TextButton(onClick = { onUpdateSettings { it.copy(lyricsOffsetMs = 0) } }) {
                                Text("0 ms", color = colors.accent, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Slider(
                        value = settings.lyricsOffsetMs.toFloat(),
                        onValueChange = {
                            val step = ((it / 100f).roundToInt() * 100).coerceIn(-3000, 3000)
                            onUpdateSettings { s0 -> s0.copy(lyricsOffsetMs = step) }
                        },
                        valueRange = -3000f..3000f
                    )
                }
            }
        }

        // Stats
        if (matches("stats", "estadisticas", "plays", "reproducciones")) {
            item {
                SettingsCard(title = s.statsTitle, icon = Icons.Rounded.BarChart) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatPill(if (s.isEs) "Pistas" else "Tracks", "${state.tracks.size}")
                        StatPill(if (s.isEs) "Favoritos" else "Likes", "${state.likedTrackIds.size}")
                        StatPill(if (s.isEs) "Listas" else "Playlists", "${state.playlists.size}")
                        StatPill(if (s.isEs) "Reprod." else "Plays", "$totalPlays")
                    }
                }
            }
        }

        // Backup & Storage
        if (matches("backup", "export", "import", "cache", "storage", "reset", "copia", "restablecer")) {
            item {
                SettingsCard(title = s.backupTitle, icon = Icons.Rounded.Backup) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val file = onExportBackup()
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, if (s.isEs) "Exportar copia Melodic" else "Export Melodic backup"))
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (s.isEs) "Exportar JSON" else "Export JSON") }
                        OutlinedButton(
                            onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (s.isEs) "Importar JSON" else "Import JSON") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onClearCache, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (s.isEs) "Limpiar caché" else "Clear Cache")
                        }
                        OutlinedButton(
                            onClick = { showResetConfirm = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(6.dp))
                            Text(if (s.isEs) "Restablecer" else "Reset", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // About
        item {
            SettingsCard(title = "Melodic Player · KA-RA-MELO", icon = Icons.Rounded.Info) {
                Text(
                    "Native Android Edition · v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    if (s.isEs) {
                        "Reproductor multifuente con NewPipeExtractor nativo, Piped/Invidious, Media3 en segundo plano, ecualizador de 32 bandas, letras LRC sincronizadas y carga ilimitada de artistas, canales y playlists."
                    } else {
                        "Multi-source player with native NewPipeExtractor, Piped/Invidious, Media3 background audio, 32-band EQ, synced LRC lyrics, and unlimited playlist & channel loading."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showProfileDialog) {
        var name by remember { mutableStateOf(settings.profile.name) }
        var handle by remember { mutableStateOf(settings.profile.handle) }
        var tags by remember { mutableStateOf(settings.profile.tags.joinToString(", ")) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text(s.profileTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (s.isEs) "Nombre visible" else "Display name") }, singleLine = true)
                    OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Handle") }, singleLine = true)
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text(if (s.isEs) "Etiquetas (separadas por coma)" else "Tags (comma separated)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsedTags = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onUpdateSettings {
                        it.copy(
                            profile = UserProfile(
                                name = name.ifBlank { "Melodic Listener" },
                                handle = handle.ifBlank { "@melodic" },
                                tags = parsedTags
                            )
                        )
                    }
                    showProfileDialog = false
                }) { Text(s.save, color = colors.accent) }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text(s.cancel) } }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(if (s.isEs) "Restablecer de fábrica" else "Factory Reset") },
            text = {
                Text(
                    if (s.isEs) "Esto borrará listas locales, favoritos, plugins, ajustes y datos en caché en este dispositivo."
                    else "This clears local playlists, likes, plugins, settings, and cached data on this device."
                )
            },
            confirmButton = {
                TextButton(onClick = { onFactoryReset(); showResetConfirm = false }) {
                    Text(if (s.isEs) "Restablecer" else "Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text(s.cancel) } }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    val colors = LocalMelodicColors.current
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            content()
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    val colors = LocalMelodicColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = colors.accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsHubRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF14161B),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF22252D)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = accent, maxLines = 1)
                }
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color(0xFF8B909C))
        }
    }
}
