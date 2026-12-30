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
    if (intent?.action == Intent.ACTION_VIEW) {
        intent.data?.let { uri ->
            viewModel.importAudioFiles(listOf(uri))
        }
    }
}LaunchedEffect(state.toastMessage) {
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
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()private fun handleIncomingAudioIntent(intent: Intent?) {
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
            onPreampChange = { p -> viewModel.updateAudioSettings { it.copy(preampprivate fun handleIncomingAudioIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                viewModel.importAudioFiles(listOf(uri))
            }
        }
            }<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />
<uses-permission
    android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32" />
<uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />

<application
    android:name=".MelodicApp"
    android:allowBackup="true"
    android:icon="@mipmap/ic_launcher"
    android:roundIcon="@mipmap/ic_launcher_round"
    android:label="@string/app_name"
    android:supportsRtl="true"
    android:theme="@style/Theme.Melodic"
    android:usesCleartextTraffic="true">

    <activity
        android:name=".MainActivity"
        android:exported="true"
        android:launchMode="singleTop"
        android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden"
        android:windowSoftInputMode="adjustResize"
        android:theme="@style/Theme.Melodic">
        <intent-filter>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent-filter>
        <intent-filter>
            <action android:name="android.intent.action.VIEW" />
            <category android:name="android.intent.category.DEFAULT" />
            <data android:scheme="content" />
            <data android:scheme="file" />
            <data android:mimeType="audio/*" />
        </intent-filter>
    </activity>

    <service
        android:name=".audio.MelodicPlaybackService"
        android:exported="true"
        android:foregroundServiceType="mediaPlayback">
        <intent-filter>
            <action android:name="androidx.media3.session.MediaSessionService" />
        </intent-filter>
    </service>

    <provider
        android:name="androidx.core.content.FileProvider"
        android:authorities="${applicationId}.fileprovider"
        android:exported="false"
        android:grantUriPermissions="true">
        <meta-data
            android:name="android.support.FILE_PROVIDER_PATHS"
            android:resource="@xml/file_paths" />
    </provider>
</application>
