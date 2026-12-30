package app.melodic.player

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.melodic.player.model.NavTab
import app.melodic.player.ui.components.MiniPlayerBar
import app.melodic.player.ui.screens.AddToPlaylistDialog
import app.melodic.player.ui.screens.CollectionDetailScreen
import app.melodic.player.ui.screens.EditTrackDialog
import app.melodic.player.ui.screens.EqualizerSheet
import app.melodic.player.ui.screens.FullPlayerOverlay
import app.melodic.player.ui.screens.HomeScreen
import app.melodic.player.ui.screens.ImportUrlDialog
import app.melodic.player.ui.screens.LibraryScreen
import app.melodic.player.ui.screens.QueueSheet
import app.melodic.player.ui.screens.SearchScreen
import app.melodic.player.ui.screens.SettingsScreen
import app.melodic.player.ui.screens.ShareTrackDialog
import app.melodic.player.ui.screens.SleepTimerDialog
import app.melodic.player.ui.screens.SliderStyleSheet
import app.melodic.player.ui.screens.SmartMixDialog
import app.melodic.player.ui.screens.StreamingScreen
import app.melodic.player.ui.screens.TrackContextSheet
import app.melodic.player.ui.theme.LocalMelodicColors
import app.melodic.player.ui.theme.MelodicTheme
import app.melodic.player.ui.theme.ObsidianBg

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingAudioIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            MelodicTheme(accentHex = state.settings.accentHex) {
                MelodicRoot(state = state, viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingAudioIntent(intent)
    }

    private fun handleIncomingAudioIntent(intent: Intent?) {
        if (intent == null) return
        try {
            when (intent.action) {
                Intent.ACTION_VIEW -> {
                    val uri = intent.data ?: return
                    val scheme = uri.scheme?.lowercase()
                    if (scheme == "content" || scheme == "file") {
                        viewModel.importAudioFiles(listOf(uri))
                    } else if (scheme == "http" || scheme == "https") {
                        handleSharedWebLink(uri.toString())
                    }
                }
                Intent.ACTION_SEND -> {
                    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                        ?.trim()
                        .orEmpty()
                    if (sharedText.isNotEmpty()) {
                        val url = Regex("https?://\\S+").find(sharedText)?.value ?: sharedText
                        handleSharedWebLink(url)
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun handleSharedWebLink(rawUrl: String) {
        val cleanUrl = rawUrl.trim().substringBefore("#")
        val noQuery = cleanUrl.substringBefore("?")
        val handleMatch = Regex(
            "(?:music\\.|www\\.|m\\.)?youtube\\.com/(@[A-Za-z0-9._-]+)",
            RegexOption.IGNORE_CASE
        ).find(noQuery)

        val searchTarget = when {
            handleMatch != null -> handleMatch.groupValues[1]
            cleanUrl.contains("youtube.com", ignoreCase = true) ||
                cleanUrl.contains("youtu.be", ignoreCase = true) -> noQuery
            else -> cleanUrl
        }

        viewModel.selectTab(NavTab.SEARCH)
        viewModel.setSearchQuery(searchTarget)
        viewModel.executeSearch(searchTarget)
    }
}

@Composable
private fun MelodicRoot(
    state: MelodicUiState,
    viewModel: MainViewModel
) {
    val colors = LocalMelodicColors.current
    val s = state.strings
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    val navItems = remember(s) {
        listOf(
            Triple(NavTab.HOME, s.navHome, Icons.Rounded.Home),
            Triple(NavTab.SEARCH, s.navSearch, Icons.Rounded.Search),
            Triple(NavTab.LIBRARY, s.navLibrary, Icons.Rounded.LibraryMusic),
            Triple(NavTab.STREAMING, s.navStreaming, Icons.Rounded.Podcasts),
            Triple(NavTab.SETTINGS, s.navSettings, Icons.Rounded.Settings)
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isExpanded) {
                    Column(
                        modifier = Modifier
                            .background(Color(0xE80A0B0F))
                            .navigationBarsPadding()
                    ) {
                        state.player.currentTrack?.let { current ->
                            val progress = if (state.player.durationMs > 0L) {
                                (state.player.positionMs.toFloat() / state.player.durationMs.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            MiniPlayerBar(
                                track = current,
                                isPlaying = state.player.isPlaying,
                                isBuffering = state.player.isBuffering,
                                isLiked = current.id in state.likedTrackIds,
                                progress = progress,
                                bgStyle = state.settings.miniPlayerBgStyle,
                                capsule = state.settings.miniPlayerCapsule,
                                onOpenPlayer = { viewModel.setFullPlayerOpen(true) },
                                onTogglePlay = { viewModel.togglePlayPause() },
                                onNext = { viewModel.nextTrack() },
                                onToggleLike = { viewModel.toggleLike(current.id) },
                                modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
                            )
                        }

                        NavigationBar(
                            containerColor = Color(0xFF0A0B0F),
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { (tab, label, icon) ->
                                val selected = state.activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = colors.accent,
                                        selectedTextColor = colors.accent,
                                        indicatorColor = colors.accentSoft,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                if (isExpanded) {
                    NavigationRail(containerColor = Color(0xFF0A0B0F)) {
                        navItems.forEach { (tab, label, icon) ->
                            val selected = state.activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.accent,
                                    selectedTextColor = colors.accent,
                                    indicatorColor = colors.accentSoft
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val contentBottom = PaddingValues(bottom = innerPadding.calculateBottomPadding())

                    val activeCol = state.activeCollection
                    if (activeCol != null) {
                        CollectionDetailScreen(
                            collection = activeCol,
                            state = state,
                            bottomInset = contentBottom,
                            onBack = { viewModel.closeCollection() },
                            onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onMoreTrack = { viewModel.setContextTrack(it) },
                            onDeletePlaylist = { viewModel.deletePlaylist(it) }
                        )
                    } else {
                        when (state.activeTab) {
                            NavTab.HOME -> HomeScreen(
                                state = state,
                                bottomInset = contentBottom,
                                onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                                onToggleLike = { viewModel.toggleLike(it) },
                                onMoreTrack = { viewModel.setContextTrack(it) },
                                onSourceFilter = { viewModel.setHomeSourceFilter(it) },
                                onSelectGenre = { viewModel.setHomeGenre(it) },
                                onOpenSmartMix = { viewModel.setSmartMixModalOpen(true) },
                                onOpenEq = { viewModel.setEqOpen(true) },
                                onOpenCollection = { viewModel.openCollection(it) }
                            )
                            NavTab.SEARCH -> SearchScreen(
                                state = state,
                                bottomInset = contentBottom,
                                onQueryChange = { viewModel.setSearchQuery(it) },
                                onSubmitSearch = { viewModel.executeSearch(it) },
                                onSelectChip = { viewModel.setSearchChip(it) },
                                onClearHistory = { viewModel.clearRecentSearches() },
                                onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                                onToggleLike = { viewModel.toggleLike(it) },
                                onMoreTrack = { viewModel.setContextTrack(it) },
                                onOpenCollection = { viewModel.openCollection(it) },
                                onOpenImportUrl = { viewModel.setImportModalOpen(true) }
                            )
                            NavTab.LIBRARY -> LibraryScreen(
                                state = state,
                                bottomInset = contentBottom,
                                onSelectSubtab = { viewModel.selectLibrarySubtab(it) },
                                onSortChange = { viewModel.setLibrarySort(it) },
                                onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                                onToggleLike = { viewModel.toggleLike(it) },
                                onMoreTrack = { viewModel.setContextTrack(it) },
                                onCreatePlaylist = { name, desc -> viewModel.createPlaylist(name, desc) },
                                onOpenCollection = { viewModel.openCollection(it) },
                                onScanDevice = { viewModel.scanDeviceMediaStore() },
                                onImportFiles = { viewModel.importAudioFiles(it) },
                                onImportFolder = { viewModel.importFolderTree(it) },
                                onFindDuplicates = { viewModel.scanDuplicates() },
                                onDeleteSubscription = { viewModel.deleteSubscription(it) },
                                onOpenImportModal = { viewModel.setImportModalOpen(true) }
                            )
                            NavTab.STREAMING -> StreamingScreen(
                                state = state,
                                bottomInset = contentBottom,
                                onAddPlugin = { viewModel.addOrUpdatePlugin(it) },
                                onSyncPlugin = { viewModel.syncPlugin(it) },
                                onDeletePlugin = { viewModel.deletePlugin(it) },
                                onAddNetworkStorage = { viewModel.addNetworkStorage(it) },
                                onDeleteNetworkStorage = { viewModel.deleteNetworkStorage(it) },
                                onToggleDlna = { on -> viewModel.updateSettings { it.copy(dlnaEnabled = on) } },
                                onToggleCast = { on -> viewModel.updateSettings { it.copy(castEnabled = on) } },
                                onOpenImportUrl = { viewModel.setImportModalOpen(true) }
                            )
                            NavTab.SETTINGS -> SettingsScreen(
                                state = state,
                                bottomInset = contentBottom,
                                onUpdateSettings = { viewModel.updateSettings(it) },
                                onOpenEq = { viewModel.setEqOpen(true) },
                                onOpenSliderStyle = { viewModel.setSliderStyleModalOpen(true) },
                                onExportBackup = { viewModel.exportBackupJsonFile() },
                                onImportBackupJson = { viewModel.importBackupJson(it) },
                                onClearCache = { viewModel.clearCache() },
                                onFactoryReset = { viewModel.factoryReset() }
                            )
                        }
                    }

                    // Expanded layout mini player overlay
                    if (isExpanded && state.player.currentTrack != null) {
                        val current = state.player.currentTrack
                        val progress = if (state.player.durationMs > 0L) {
                            (state.player.positionMs.toFloat() / state.player.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        MiniPlayerBar(
                            track = current,
                            isPlaying = state.player.isPlaying,
                            isBuffering = state.player.isBuffering,
                            isLiked = current.id in state.likedTrackIds,
                            progress = progress,
                            bgStyle = state.settings.miniPlayerBgStyle,
                            capsule = state.settings.miniPlayerCapsule,
                            onOpenPlayer = { viewModel.setFullPlayerOpen(true) },
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onNext = { viewModel.nextTrack() },
                            onToggleLike = { viewModel.toggleLike(current.id) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 12.dp)
                        )
                    }
                }
            }
        }

        // Full Screen Player Overlay
        AnimatedVisibility(
            visible = state.isFullPlayerOpen && state.player.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            FullPlayerOverlay(
                state = state,
                onDismiss = { viewModel.setFullPlayerOpen(false) },
                onTogglePlay = { viewModel.togglePlayPause() },
                onNext = { viewModel.nextTrack() },
                onPrevious = { viewModel.previousTrack() },
                onSeekFraction = { frac ->
                    val target = (state.player.durationMs * frac).toLong()
                    viewModel.seekTo(target)
                },
                onSeekByMs = { viewModel.seekBy(it) },
                onToggleLike = {
                    state.player.currentTrack?.id?.let { viewModel.toggleLike(it) }
                },
                onToggleShuffle = { viewModel.toggleShuffle() },
                onCycleRepeat = { viewModel.cycleRepeatMode() },
                onOpenEq = { viewModel.setEqOpen(true) },
                            onOpenCollection = { viewModel.openCollection(it) }
                        )
                        NavTab.SEARCH -> SearchScreen(
                            state = state,
                            bottomInset = contentBottom,
                            onQueryChange = { viewModel.setSearchQuery(it) },
                            onSubmitSearch = { viewModel.executeSearch(it) },
                            onSelectChip = { viewModel.setSearchChip(it) },
                            onClearHistory = { viewModel.clearRecentSearches() },
                            onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onMoreTrack = { viewModel.setContextTrack(it) },
                            onOpenCollection = { viewModel.openCollection(it) },
                            onOpenImportUrl = { viewModel.setImportModalOpen(true) }
                        )
                        NavTab.LIBRARY -> LibraryScreen(
                            state = state,
                            bottomInset = contentBottom,
                            onSelectSubtab = { viewModel.selectLibrarySubtab(it) },
                            onSortChange = { viewModel.setLibrarySort(it) },
                            onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onMoreTrack = { viewModel.setContextTrack(it) },
                            onCreatePlaylist = { name, desc -> viewModel.createPlaylist(name, desc) },
                            onOpenCollection = { viewModel.openCollection(it) },
                            onScanDevice = { viewModel.scanDeviceMediaStore() },
                            onImportFiles = { viewModel.importAudioFiles(it) },
                            onImportFolder = { viewModel.importFolderTree(it) },
                            onFindDuplicates = { viewModel.scanDuplicates() },
                            onDeleteSubscription = { viewModel.deleteSubscription(it) },
                            onOpenImportModal = { viewModel.setImportModalOpen(true) }
                        )
                        NavTab.STREAMING -> StreamingScreen(
                            state = state,
                            bottomInset = contentBottom,
                            onAddPlugin = { viewModel.addOrUpdatePlugin(it) },
                            onSyncPlugin = { viewModel.syncPlugin(it) },
                            onDeletePlugin = { viewModel.deletePlugin(it) },
                            onAddNetworkStorage = { viewModel.addNetworkStorage(it) },
                            onDeleteNetworkStorage = { viewModel.deleteNetworkStorage(it) },
                            onToggleDlna = { on -> viewModel.updateSettings { it.copy(dlnaEnabled = on) } },
                            onToggleCast = { on -> viewModel.updateSettings { it.copy(castEnabled = on) } },
                            onOpenImportUrl = { viewModel.setImportModalOpen(true) }
                        )
                        NavTab.SETTINGS -> SettingsScreen(
                            state = state,
                            bottomInset = contentBottom,
                            onUpdateSettings = { viewModel.updateSettings(it) },
                            onOpenEq = { viewModel.setEqOpen(true) },
                            onOpenSliderStyle = { viewModel.setSliderStyleModalOpen(true) },
                            onExportBackup = { viewModel.exportBackupJsonFile() },
                            onImportBackupJson = { viewModel.importBackupJson(it) },
                            onClearCache = { viewModel.clearCache() },
                            onFactoryReset = { viewModel.factoryReset() }
                        )
                    }
                }

                // Expanded layout mini player overlay
                if (isExpanded && state.player.currentTrack != null) {
                    val current = state.player.currentTrack
                    val progress = if (state.player.durationMs > 0L) {
                        (state.player.positionMs.toFloat() / state.player.durationMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    MiniPlayerBar(
                        track = current,
                        isPlaying = state.player.isPlaying,
                        isBuffering = state.player.isBuffering,
                        isLiked = current.id in state.likedTrackIds,
                        progress = progress,
                        bgStyle = state.settings.miniPlayerBgStyle,
                        capsule = state.settings.miniPlayerCapsule,
                        onOpenPlayer = { viewModel.setFullPlayerOpen(true) },
                        onTogglePlay = { viewModel.togglePlayPause() },
                        onNext = { viewModel.nextTrack() },
                        onToggleLike = { viewModel.toggleLike(current.id) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 12.dp)
                    )
                }
            }
        }
    }

    // Full Screen Player Overlay
    AnimatedVisibility(
        visible = state.isFullPlayerOpen && state.player.currentTrack != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
    ) {
        FullPlayerOverlay(
            state = state,
            onDismiss = { viewModel.setFullPlayerOpen(false) },
            onTogglePlay = { viewModel.togglePlayPause() },
            onNext = { viewModel.nextTrack() },
            onPrevious = { viewModel.previousTrack() },
            onSeekFraction = { frac ->
                val target = (state.player.durationMs * frac).toLong()
                viewModel.seekTo(target)
            },
            onSeekByMs = { viewModel.seekBy(it) },
            onToggleLike = {
                state.player.currentTrack?.id?.let { viewModel.toggleLike(it) }
            },
            onToggleShuffle = { viewModel.toggleShuffle() },
            onCycleRepeat = { viewModel.cycleRepeatMode() },
            onOpenEq = { viewModel.setEqOpen(true) },
            onOpenQueue = { viewModel.setQueueOpen(true) },
            onOpenSleepTimer = { viewModel.setSleepTimerOpen(true) },
            onOpenSliderStyle = { viewModel.setSliderStyleModalOpen(true) },
            onOpenShare = { viewModel.setShareModalOpen(true) },
            onStartRadio = {
                state.player.currentTrack?.let { viewModel.startRadioForTrack(it) }
            },
            onMoreTrack = {
                state.player.currentTrack?.let { viewModel.setContextTrack(it) }
            },
            onFetchLyricsOnline = {
                state.player.currentTrack?.let { viewModel.loadLyricsForTrack(it, forceOnline = true) }
            },
            onSaveCustomLyrics = { raw ->
                state.player.currentTrack?.id?.let { viewModel.saveCustomLyrics(it, raw) }
            }
        )
    }

    // Modal Sheets & Dialogs
    if (state.isEqOpen) {
        EqualizerSheet(
            audio = state.settings.audio,
            strings = s,
            onDismiss = { viewModel.setEqOpen(false) },
            onToggleEnabled = { on -> viewModel.updateAudioSettings { it.copy(eqEnabled = on) } },
            onSelectBandCount = { c -> viewModel.updateAudioSettings { it.copy(eqBandCount = c) } },
            onSelectPreset = { p -> viewModel.selectEqPreset(p) },
            onBandGainChange = { idx, g -> viewModel.setEqBandGain(idx, g) },
            onPreampChange = { p -> viewModel.updateAudioSettings { it.copy(preampDb = p) } },
            onBassBoostChange = { v -> viewModel.updateAudioSettings { it.copy(bassBoostStrength = v) } },
            onVirtualizerChange = { v -> viewModel.updateAudioSettings { it.copy(virtualizerStrength = v) } },
            onLoudnessChange = { v -> viewModel.updateAudioSettings { it.copy(loudnessGainMb = v) } }
        )
    }

    if (state.isQueueOpen) {
        QueueSheet(
            state = state,
            onDismiss = { viewModel.setQueueOpen(false) },
            onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
            onRemoveAt = { viewModel.removeFromQueue(it) },
            onMove = { from, to -> viewModel.moveQueueItem(from, to) }
        )
    }

    if (state.isSliderStyleModalOpen) {
        SliderStyleSheet(
            current = state.settings.sliderStyle,
            visualizerLevels = state.player.visualizerLevels,
            isEs = s.isEs,
            onSelect = { style -> viewModel.setSliderStyle(style) },
            onDismiss = { viewModel.setSliderStyleModalOpen(false) }
        )
    }

    state.contextTrack?.let { track ->
        TrackContextSheet(
            track = track,
            state = state,
            onDismiss = { viewModel.setContextTrack(null) },
            onPlayNext = { viewModel.addToQueueNext(track) },
            onAddToQueue = { viewModel.addToQueueEnd(track) },
            onAddToPlaylist = { viewModel.setAddToPlaylistTrack(track) },
            onStartRadio = { viewModel.startRadioForTrack(track) },
            onEdit = { viewModel.setEditTrackTarget(track) },
            onShare = {
                if (state.player.currentTrack?.id != track.id) viewModel.playTrack(track)
                viewModel.setShareModalOpen(true)
            },
            onDelete = { viewModel.deleteTrack(track.id) }
        )
    }

    if (state.isSleepTimerOpen) {
        SleepTimerDialog(
            onDismiss = { viewModel.setSleepTimerOpen(false) },
            onSelectMinutes = { viewModel.setSleepTimer(it) }
        )
    }

    if (state.isShareModalOpen && state.player.currentTrack != null) {
        ShareTrackDialog(
            track = state.player.currentTrack,
            onDismiss = { viewModel.setShareModalOpen(false) }
        )
    }

    if (state.isSmartMixModalOpen) {
        SmartMixDialog(
            onDismiss = { viewModel.setSmartMixModalOpen(false) },
            onLaunchMood = { viewModel.launchSmartMix(it) }
        )
    }

    if (state.isImportModalOpen) {
        ImportUrlDialog(
            onDismiss = { viewModel.setImportModalOpen(false) },
            onImport = { url, title -> viewModel.importDirectUrl(url, title) }
        )
    }

    state.editTrackTarget?.let { target ->
        EditTrackDialog(
            track = target,
            onDismiss = { viewModel.setEditTrackTarget(null) },
            onSave = { viewModel.saveEditedTrack(it) }
        )
    }
