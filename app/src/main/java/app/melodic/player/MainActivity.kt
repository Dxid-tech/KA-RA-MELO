package app.melodic.player

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Intent
import com.google.android.gms.common.AccountPicker
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.melodic.player.model.LibrarySubtab
import app.melodic.player.model.NavTab
import app.melodic.player.ui.components.MiniPlayerBar
import app.melodic.player.ui.screens.AddCollectionToPlaylistDialog
import app.melodic.player.ui.screens.AddToPlaylistDialog
import app.melodic.player.ui.screens.CollectionContextSheet
import app.melodic.player.ui.screens.CollectionDetailScreen
import app.melodic.player.ui.screens.EditPlaylistDialog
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
import app.melodic.player.ui.screens.TrackDetailsSheet
import app.melodic.player.ui.theme.LocalMelodicColors
import app.melodic.player.ui.theme.MelodicTheme
import app.melodic.player.ui.theme.ObsidianBg

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val googleAuthLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        runCatching {
            Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(result.data)
        }.onSuccess { handleGoogleAuth(it) }
            .onFailure { viewModel.showToast("Google: no se pudo iniciar sesión") }
    }

    private fun handleGoogleAuth(result: AuthorizationResult) {
        val token = result.accessToken
        if (token.isNullOrBlank()) viewModel.showToast("Google: sin permiso de YouTube")
        else viewModel.syncGoogleYouTube(token)
    }

    private val accountPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val name = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
        if (name.isNullOrBlank()) viewModel.showToast("Google: no se eligió cuenta")
        else authorizeYouTube(Account(name, "com.google"))
    }

    // Siempre muestra el selector para poder elegir entre varias cuentas de Google.
    fun connectGoogleYouTube() {
        val options = AccountPicker.AccountChooserOptions.Builder()
            .setAllowableAccountsTypes(listOf("com.google"))
            .build()
        accountPickerLauncher.launch(AccountPicker.newChooseAccountIntent(options))
    }

    private fun authorizeYouTube(account: Account) {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/youtube.readonly")))
            .setAccount(account)
            .build()
        Identity.getAuthorizationClient(this).authorize(request)
            .addOnSuccessListener { result ->
                val pending = result.pendingIntent
                if (result.hasResolution() && pending != null) {
                    googleAuthLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
                } else {
                    handleGoogleAuth(result)
                }
            }
            .addOnFailureListener { viewModel.showToast("Google: ${it.message ?: "error"}") }
    }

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
                        val url = Regex("https?://\\S+")
                            .find(sharedText)?.value
                            ?.trimEnd('.', ',', ';', ')', ']')
                            ?: sharedText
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
        val isChannel = handleMatch != null ||
            cleanUrl.contains("/channel/", ignoreCase = true) ||
            cleanUrl.contains("/c/", ignoreCase = true) ||
            cleanUrl.contains("/user/", ignoreCase = true)
        val isPlaylist = cleanUrl.contains("list=", ignoreCase = true)
        val isVideoOrStream = cleanUrl.contains("v=", ignoreCase = true) ||
            cleanUrl.contains("youtu.be/", ignoreCase = true) ||
            cleanUrl.contains("/shorts/", ignoreCase = true) ||
            cleanUrl.contains("/live/", ignoreCase = true) ||
            cleanUrl.contains("youtube.com", ignoreCase = true) ||
            cleanUrl.contains("soundcloud.com/", ignoreCase = true) ||
            cleanUrl.endsWith(".m3u", ignoreCase = true) ||
            cleanUrl.endsWith(".m3u8", ignoreCase = true)

        if (isPlaylist || isChannel || isVideoOrStream) {
            val importTarget = if (handleMatch != null && !isPlaylist) {
                handleMatch.groupValues[1]
            } else {
                cleanUrl
            }
            if (isPlaylist) {
                viewModel.selectTab(NavTab.LIBRARY)
                viewModel.selectLibrarySubtab(LibrarySubtab.PLAYLISTS)
            } else if (isChannel) {
                viewModel.selectTab(NavTab.LIBRARY)
                viewModel.selectLibrarySubtab(LibrarySubtab.SUBSCRIPTIONS)
            }
            viewModel.importDirectUrl(importTarget)
            return
        }

        viewModel.selectTab(NavTab.SEARCH)
        viewModel.setSearchQuery(cleanUrl)
        viewModel.executeSearch(cleanUrl)
    }
}

@Composable
private fun MelodicRoot(
    state: MelodicUiState,
    viewModel: MainViewModel
) {
    val context = androidx.compose.ui.platform.LocalContext.current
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

    val pillItems = listOf(
        Triple(NavTab.HOME, s.navHome, Icons.Rounded.Home),
        Triple(NavTab.STREAMING, if (s.isEs) "Radio" else s.navStreaming, Icons.Rounded.Podcasts),
        Triple(NavTab.LIBRARY, s.navLibrary, Icons.Rounded.LibraryMusic),
        Triple(NavTab.SETTINGS, s.navSettings, Icons.Rounded.Settings)
    )
    val railItems = pillItems + Triple(NavTab.SEARCH, s.navSearch, Icons.Rounded.Search)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val isExpanded = maxWidth >= 700.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(
                        bottom = if (!isExpanded) {
                            if (state.player.currentTrack != null) 166.dp else 94.dp
                        } else 16.dp
                    )
                )
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                if (isExpanded) {
                    NavigationRail(containerColor = Color(0xFF0A0B0F)) {
                        railItems.forEach { (tab, label, icon) ->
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
                    val navInset = innerPadding.calculateBottomPadding()
                    val hasFloatingMini = !isExpanded && state.player.currentTrack != null
                    val contentBottom = PaddingValues(
                        bottom = navInset + when {
                            isExpanded && state.player.currentTrack != null -> 96.dp
                            isExpanded -> 20.dp
                            hasFloatingMini -> 168.dp
                            else -> 96.dp
                        }
                    )

                    val activeCol = state.activeCollection
                    if (activeCol != null) {
                        CollectionDetailScreen(
                            collection = activeCol,
                            state = state,
                            bottomInset = contentBottom,
                            onBack = { viewModel.closeCollection() },
                            onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                            onShufflePlay = { list -> viewModel.shufflePlay(list) },
                            onStartRadio = { list, label -> viewModel.startRadioForTracks(list, label) },
                            onToggleFollowArtist = { name, avatar -> viewModel.toggleFollowArtist(name, avatar) },
                            onOpenCollection = { col -> viewModel.openCollection(col) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onMoreTrack = { viewModel.setContextTrack(it) },
                            onMoreCollection = { viewModel.setContextCollection(it) },
                            onAddAllToPlaylist = { viewModel.setAddToPlaylistCollection(it) },
                            onDeletePlaylist = { viewModel.deletePlaylist(it) },
                            onSyncCollection = { viewModel.syncActiveCollection() }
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
                                onImportCollectionUrl = { url -> viewModel.importDirectUrl(url) },
                                onOpenOnlineHit = { viewModel.openOnlineProfile(it) },
                                onOpenImportUrl = { viewModel.setImportModalOpen(true) }
                            )
                            NavTab.LIBRARY -> LibraryScreen(
                                state = state,
                                bottomInset = contentBottom,
                                onSelectSubtab = { viewModel.selectLibrarySubtab(it) },
                                onSortChange = { viewModel.setLibrarySort(it) },
                                onPlayTrack = { t, q -> viewModel.playTrack(t, q) },
                                onShufflePlay = { list -> viewModel.shufflePlay(list) },
                                onToggleLike = { viewModel.toggleLike(it) },
                                onMoreTrack = { viewModel.setContextTrack(it) },
                                onCreatePlaylist = { name, desc -> viewModel.createPlaylist(name, desc) },
                                onOpenCollection = { viewModel.openCollection(it) },
                                onMoreCollection = { viewModel.setContextCollection(it) },
                                onOpenSubscription = { sub -> viewModel.openSubscription(sub) },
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
                                onTogglePlugin = { plugin, on -> viewModel.setPluginEnabled(plugin, on) },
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
                                onOpenSubscriptions = { viewModel.navigateToSubscriptions() },
                                onOpenStreaming = { viewModel.selectTab(NavTab.STREAMING) },
                                onConnectGoogle = { (context as? MainActivity)?.connectGoogleYouTube() },
                                onExportBackup = { viewModel.exportBackupJsonFile() },
                                onImportBackupJson = { viewModel.importBackupJson(it) },
                                onClearCache = { viewModel.clearCache() },
                                onFactoryReset = { viewModel.factoryReset() }
                            )
                        }
                    }

                    // Floating translucent pill bottom bar + detached Search button (mobile)
                    if (!isExpanded) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color(0x99070708),
                                            Color(0xD9070708)
                                        )
                                    )
                                )
                                .navigationBarsPadding()
                                .padding(bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    onToggleLike = { viewModel.toggleLike(current.id) }
                                )
                            }
                            FloatingGlassNavBar(
                                items = pillItems,
                                activeTab = state.activeTab,
                                searchLabel = s.navSearch,
                                onSelectTab = { tab -> viewModel.selectTab(tab) }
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
                },
                onAdjustLyricsOffset = { delta ->
                    viewModel.adjustLyricsOffset(delta)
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
                onPlayNow = { viewModel.playTrack(track) },
                onToggleLike = { viewModel.toggleLike(track.id) },
                onPlayNext = { viewModel.addToQueueNext(track) },
                onAddToQueue = { viewModel.addToQueueEnd(track) },
                onAddToPlaylist = { viewModel.setAddToPlaylistTrack(track) },
                onStartRadio = { viewModel.startRadioForTrack(track) },
                onOpenAlbum = { viewModel.openAlbumCollection(track.album, track.artist, track) },
                onOpenArtist = { viewModel.openArtistCollection(track.artist, track) },
                onOpenDetailsSheet = { viewModel.setDetailsTrack(track) },
                onMarkPlayed = { viewModel.markTrackAsPlayed(track) },
                onSyncLyrico = { viewModel.fetchLyricsAndOpenPlayer(track) },
                onAdjustLyricsOffset = { viewModel.adjustLyricsOffset(it) },
                onOpenSleepTimer = { viewModel.setSleepTimerOpen(true) },
                onOpenEq = { viewModel.setEqOpen(true) },
                onCycleSpeed = { viewModel.cyclePlaybackSpeed() },
                onClearCache = { viewModel.clearCache() },
                onEdit = { viewModel.setEditTrackTarget(track) },
                onShare = { viewModel.setShareTrackTarget(track) },
                onDelete = { viewModel.deleteTrack(track.id) }
            )
        }

        state.detailsTrack?.let { track ->
            TrackDetailsSheet(
                track = track,
                state = state,
                onDismiss = { viewModel.setDetailsTrack(null) },
                onStartRadio = { viewModel.startRadioForTrack(track) },
                onAddMoreSimilar = { viewModel.addMoreSimilarToQueue(track) },
                onToggleInfiniteQueue = { viewModel.toggleInfiniteQueue() },
                onToggleLike = { viewModel.toggleLike(track.id) },
                onAddToPlaylist = { viewModel.setAddToPlaylistTrack(track) },
                onOpenQueue = { viewModel.setQueueOpen(true) },
                onSyncLyrico = { viewModel.fetchLyricsAndOpenPlayer(track) },
                onOpenEq = { viewModel.setEqOpen(true) },
                onOpenSleepTimer = { viewModel.setSleepTimerOpen(true) },
                onEdit = { viewModel.setEditTrackTarget(track) },
                onShare = { viewModel.setShareTrackTarget(track) },
                onOpenArtist = { viewModel.openArtistCollection(track.artist, track) },
                onDelete = { viewModel.deleteTrack(track.id) }
            )
        }

        state.contextCollection?.let { col ->
            val pl = col.playlistId?.let { id -> state.playlists.firstOrNull { it.id == id } }
            CollectionContextSheet(
                collection = col,
                playlist = pl,
                state = state,
                onDismiss = { viewModel.setContextCollection(null) },
                onPlayAll = { viewModel.playTrackList(col.tracks) },
                onShuffleAll = { viewModel.shufflePlay(col.tracks) },
                onOpenCollection = { viewModel.openCollection(col) },
                onStartRadio = { viewModel.startRadioForTracks(col.tracks, col.title) },
                onPlayNext = { viewModel.addTracksToQueueNext(col.tracks) },
                onAddToQueue = { viewModel.addTracksToQueueEnd(col.tracks) },
                onAddAllToPlaylist = if (col.tracks.isNotEmpty()) {
                    { viewModel.setAddToPlaylistCollection(col) }
                } else null,
                onEditPlaylist = pl?.let { target -> { viewModel.setEditPlaylistTarget(target) } },
                onSyncPlaylist = pl?.takeIf { !it.sourceUrl.isNullOrBlank() }?.let { target ->
                    { viewModel.refreshImportedPlaylist(target.id) }
                },
                onDeletePlaylist = if (col.isEditablePlaylist && col.playlistId != null) {
                    { viewModel.deletePlaylist(col.playlistId) }
                } else null
            )
        }

        if (state.isSleepTimerOpen) {
            SleepTimerDialog(
                onDismiss = { viewModel.setSleepTimerOpen(false) },
                onSelectMinutes = { viewModel.setSleepTimer(it) }
            )
        }

        val shareTarget = state.shareTrackTarget ?: if (state.isShareModalOpen) state.player.currentTrack else null
        if (shareTarget != null) {
            ShareTrackDialog(
                track = shareTarget,
                onDismiss = {
                    viewModel.setShareTrackTarget(null)
                    viewModel.setShareModalOpen(false)
                }
            )
        }

        if (state.isSmartMixModalOpen) {
            SmartMixDialog(
                isBusy = state.isAiMixLoading,
                onLaunchAi = { viewModel.launchAiMix(it) },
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

        state.editPlaylistTarget?.let { target ->
            EditPlaylistDialog(
                playlist = target,
                isEs = s.isEs,
                onDismiss = { viewModel.setEditPlaylistTarget(null) },
                onSave = { newName, newDesc -> viewModel.renameOrEditPlaylist(target.id, newName, newDesc) }
            )
        }

        state.addToPlaylistTrack?.let { target ->
            AddToPlaylistDialog(
                track = target,
                state = state,
                onDismiss = { viewModel.setAddToPlaylistTrack(null) },
                onAddToPlaylist = { plId, t -> viewModel.addTrackToPlaylist(plId, t) },
                onCreateAndAdd = { name, t -> viewModel.createPlaylistWithTracks(name, tracks = listOf(t)) }
            )
        }

        state.addToPlaylistCollection?.let { targetCol ->
            AddCollectionToPlaylistDialog(
                collection = targetCol,
                state = state,
                onDismiss = { viewModel.setAddToPlaylistCollection(null) },
                onAddAllToPlaylist = { plId, list -> viewModel.addTracksToPlaylist(plId, list) },
                onCreateAndAddAll = { name, desc, list -> viewModel.createPlaylistWithTracks(name, desc, list) }
            )
        }
    }
}

@Composable
private fun FloatingGlassNavBar(
    items: List<Triple<NavTab, String, ImageVector>>,
    activeTab: NavTab,
    searchLabel: String,
    onSelectTab: (NavTab) -> Unit
) {
    val pillShape = RoundedCornerShape(36.dp)
    val glassBg = Color(0xC214161B)
    val glassBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Translucent floating pill with 4 destinations
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(66.dp),
            shape = pillShape,
            color = glassBg,
            border = glassBorder,
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 5.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                items.forEach { (tab, label, icon) ->
                    val selected = activeTab == tab
                    val itemInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(30.dp))
                            .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                            .clickable(
                                interactionSource = itemInteraction,
                                indication = null
                            ) { onSelectTab(tab) }
                            .testTag("nav_${tab.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (selected) Color.White else Color(0xFFB7BCC6),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                lineHeight = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) Color.White else Color(0xFFB7BCC6),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Detached circular Search button
        val searchSelected = activeTab == NavTab.SEARCH
        val searchInteraction = remember { MutableInteractionSource() }
        Surface(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = searchInteraction,
                    indication = null
                ) { onSelectTab(NavTab.SEARCH) }
                .testTag("nav_${NavTab.SEARCH.route}"),
            shape = CircleShape,
            color = if (searchSelected) Color(0xDE242730) else glassBg,
            border = BorderStroke(
                width = if (searchSelected) 1.4.dp else 1.dp,
                color = if (searchSelected) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.14f)
            ),
            shadowElevation = 10.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = searchLabel,
                    tint = Color.White,
                    modifier = Modifier.size(27.dp)
                )
            }
        }
    }
}
