 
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
override fun onNewIntent(intent: Intent) {
    super.onNewIn
