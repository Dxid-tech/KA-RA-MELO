package app.melodic.player

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.melodic.player.data.CatalogData
import app.melodic.player.data.MelodicStrings
import app.melodic.player.data.resolveStrings
import app.melodic.player.model.AppSettings
import app.melodic.player.model.AudioEngineSettings
import app.melodic.player.model.BackupPayload
import app.melodic.player.model.EqPresetId
import app.melodic.player.model.HomeSourceFilter
import app.melodic.player.model.ImportedArtist
import app.melodic.player.model.Language
import app.melodic.player.model.LibrarySubtab
import app.melodic.player.model.LyricsResult
import app.melodic.player.model.MiniPlayerBgStyle
import app.melodic.player.model.NavTab
import app.melodic.player.model.NetworkStorageEntry
import app.melodic.player.model.OnlineCollectionHit
import app.melodic.player.model.PlayerBackground
import app.melodic.player.model.PlayerLayout
import app.melodic.player.model.PlayerSliderStyle
import app.melodic.player.model.PlayerSnapshot
import app.melodic.player.model.Playlist
import app.melodic.player.model.RegisteredFolder
import app.melodic.player.model.RemoteCollection
import app.melodic.player.model.RepeatMode
import app.melodic.player.model.SearchChip
import app.melodic.player.model.SortMode
import app.melodic.player.model.StreamingPluginEntry
import app.melodic.player.model.Track
import app.melodic.player.model.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

data class MelodicUiState(
    val initialized: Boolean = false,
    val activeTab: NavTab = NavTab.HOME,
    val librarySubtab: LibrarySubtab = LibrarySubtab.HUB,
    val settings: AppSettings = AppSettings(),
    val strings: MelodicStrings = resolveStrings(Language.SYSTEM),
    val homeSourceFilter: HomeSourceFilter = HomeSourceFilter.ALL,
    val selectedHomeGenre: String? = null,
    val tracks: List<Track> = CatalogData.BUNDLED_TRACKS,
    val playlists: List<Playlist> = emptyList(),
    val likedTrackIds: Set<String> = emptySet(),
    val recentHistoryIds: List<String> = emptyList(),
    val subscriptions: List<ImportedArtist> = emptyList(),
    val folders: List<RegisteredFolder> = emptyList(),
    val plugins: List<StreamingPluginEntry> = emptyList(),
    val networkStorages: List<NetworkStorageEntry> = emptyList(),
    val hiddenAlbumKeys: Set<String> = emptySet(),
    val recentSearches: List<String> = emptyList(),
    val searchQuery: String = "",
    val searchChip: SearchChip = SearchChip.ALL,
    val onlineSearchResults: List<Track> = emptyList(),
    val searchCollectionHits: List<OnlineCollectionHit> = emptyList(),
    val isSearchingOnline: Boolean = false,
    val librarySortMode: SortMode = SortMode.RECENT,
    val librarySortAsc: Boolean = false,
    val player: PlayerSnapshot = PlayerSnapshot(),
    val isFullPlayerOpen: Boolean = false,
    val isEqOpen: Boolean = false,
    val isQueueOpen: Boolean = false,
    val isSleepTimerOpen: Boolean = false,
    val isSliderStyleModalOpen: Boolean = false,
    val isShareModalOpen: Boolean = false,
    val isSmartMixModalOpen: Boolean = false,
    val isAiMixLoading: Boolean = false,
    val isCollectionSyncing: Boolean = false,
    val isGoogleSyncing: Boolean = false,
    val isImportModalOpen: Boolean = false,
    val contextTrack: Track? = null,
    val detailsTrack: Track? = null,
    val contextCollection: RemoteCollection? = null,
    val editTrackTarget: Track? = null,
    val editPlaylistTarget: Playlist? = null,
    val shareTrackTarget: Track? = null,
    val addToPlaylistTrack: Track? = null,
    val addToPlaylistCollection: RemoteCollection? = null,
    val activeCollection: RemoteCollection? = null,
    val currentLyrics: LyricsResult? = null,
    val isLoadingLyrics: Boolean = false,
    val isScanningLocal: Boolean = false,
    val syncingPluginIds: Set<String> = emptySet(),
    val duplicateGroups: List<List<Track>> = emptyList(),
    val toastMessage: String? = null
) {
    val favoriteTracks: List<Track>
        get() = tracks.filter { it.id in likedTrackIds }

    val recentlyPlayedTracks: List<Track>
        get() {
            val map = tracks.associateBy { it.id }
            return recentHistoryIds.mapNotNull { map[it] }
        }

    val mostPlayedTracks: List<Track>
        get() = tracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount }

    val localTracks: List<Track>
        get() = tracks.filter { it.isLocal }

    val liveRadioTracks: List<Track>
        get() = tracks.filter { it.isLive || it.platform == "radio" }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MelodicApp
    private val db = app.container.database
    private val settingsStore = app.container.settingsStore
    private val repo = app.container.musicRepository
    private val playerController = app.container.playerController
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

    private val _uiState = MutableStateFlow(MelodicUiState())
    val uiState: StateFlow<MelodicUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var lyricsJob: Job? = null
    private var lastLyricsTrackId: String? = null

    init {
        playerController.setCallbacks(
            onTrackStarted = { track -> onTrackStarted(track) },
            onProvideInfiniteTracks = { current -> provideInfiniteMixTracks(current) }
        )

        viewModelScope.launch {
            var lastPushMs = 0L
            playerController.snapshot.collect { snap ->
                // Los ticks de posición llegan cada 350 ms y recomponen toda la app; fuera del reproductor completo basta 1 s.
                val now = System.currentTimeMillis()
                val cur = _uiState.value
                val onlyTick = cur.player.copy(positionMs = snap.positionMs, visualizerLevels = snap.visualizerLevels) == snap
                if (!onlyTick || cur.isFullPlayerOpen || now - lastPushMs >= 1000L) {
                    lastPushMs = now
                    _uiState.update { it.copy(player = snap) }
                }
                val track = snap.currentTrack
                if (track != null && track.id != lastLyricsTrackId && _uiState.value.settings.autoFetchLyrics) {
                    lastLyricsTrackId = track.id
                    loadLyricsForTrack(track, forceOnline = false)
                }
            }
        }

        viewModelScope.launch {
            settingsStore.settingsFlow.collect { settings ->
                _uiState.update {
                    it.copy(
                        settings = settings,
                        strings = resolveStrings(settings.language)
                    )
                }
                repo.updateSourceConfig(
                    youtubeEnabled = settings.youtubeEnabled,
                    pipedFallbackEnabled = settings.pipedFallbackEnabled,
                    pipedInstanceUrl = settings.pipedInstanceUrl,
                    metrofuseEndpoint = settings.metrofuseEndpoint,
                    innertubeEnabled = settings.innertubeEnabled
                )
                playerController.updatePlaybackPrefs(
                    shuffle = settings.shuffleEnabled,
                    repeat = settings.repeatMode,
                    infinite = settings.infiniteQueue,
                    speed = settings.playbackSpeed
                )
                playerController.applyAudioSettings(settings.audio)
            }
        }

        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val savedTracks = db.getAllTracks()
            val mergedTracks = mergeCatalogAndSaved(savedTracks)
            val playlists = db.getAllPlaylists()
            val liked = db.getLikedIds()
            val recent = db.getRecentHistoryIds()
            val subs = db.getAllSubscriptions()
            val folders = db.getAllFolders()
            val plugins = db.getAllPlugins()
            val storages = db.getAllNetworkStorages()
            val hiddenAlbums = db.getHiddenAlbumKeys()
            val searches = db.getRecentSearches()
            val lastTrackId = settingsStore.lastTrackIdFlow.first()

            val settings = settingsStore.settingsFlow.first()
            if (settings.continueQueueOnRestart && lastTrackId != null) {
                mergedTracks.firstOrNull { it.id == lastTrackId }?.let { last ->
                    playerController.restoreLastTrackSilently(last, mergedTracks.take(40))
                }
            }

            _uiState.update {
                it.copy(
                    initialized = true,
                    tracks = mergedTracks,
                    playlists = playlists,
                    likedTrackIds = liked,
                    recentHistoryIds = recent,
                    subscriptions = subs,
                    folders = folders,
                    plugins = plugins,
                    networkStorages = storages,
                    hiddenAlbumKeys = hiddenAlbums,
                    recentSearches = searches
                )
            }
        }
    }

    private fun mergeCatalogAndSaved(saved: List<Track>): List<Track> {
        val map = linkedMapOf<String, Track>()
        val disabled = _uiState.value.plugins.filter { !it.enabled }.map { it.id }.toSet()
        saved.forEach { if (it.pluginId !in disabled) map[it.id] = it }
        CatalogData.BUNDLED_TRACKS.forEach { bundled ->
            if (!map.containsKey(bundled.id)) map[bundled.id] = bundled
        }
        return map.values.toList()
    }

    // ---- Navigation ----

    fun selectTab(tab: NavTab) {
        _uiState.update { it.copy(activeTab = tab, activeCollection = null) }
    }

    fun selectLibrarySubtab(subtab: LibrarySubtab) {
        _uiState.update { it.copy(librarySubtab = subtab, activeCollection = null) }
    }

    fun openCollection(collection: RemoteCollection) {
        _uiState.update { it.copy(activeCollection = collection) }
    }

    // Abre el perfil al instante; el contenido se carga dentro, y se puede volver a sincronizar a mano.
    fun openOnlineProfile(hit: OnlineCollectionHit) {
        _uiState.update {
            it.copy(
                activeCollection = RemoteCollection(
                    id = hit.id,
                    title = hit.title,
                    subtitle = hit.subtitle,
                    kind = if (hit.kind == "channel") "artist" else "playlist",
                    coverUrl = hit.coverUrl,
                    sourceUrl = hit.sourceUrl
                )
            )
        }
        syncActiveCollection()
    }

    fun syncActiveCollection() {
        val col = _uiState.value.activeCollection ?: return
        if (col.sourceUrl.isBlank() || _uiState.value.isCollectionSyncing) return
        val isEs = _uiState.value.strings.isEs
        viewModelScope.launch {
            _uiState.update { it.copy(isCollectionSyncing = true) }
            val imported = runCatching { repo.importYoutubeSource(col.sourceUrl) }.getOrNull()
            if (imported == null || imported.tracks.isEmpty()) {
                _uiState.update { it.copy(isCollectionSyncing = false) }
                showToast(if (isEs) "No se pudieron cargar pistas" else "Could not load tracks")
                return@launch
            }
            db.upsertTracks(imported.tracks)
            imported.channel?.let { db.upsertSubscription(it) }
            val merged = mergeCatalogAndSaved(db.getAllTracks())
            _uiState.update { st ->
                val stillOpen = st.activeCollection?.sourceUrl == col.sourceUrl
                st.copy(
                    tracks = merged,
                    subscriptions = db.getAllSubscriptions(),
                    isCollectionSyncing = false,
                    activeCollection = if (stillOpen) col.copy(
                        subtitle = "${imported.tracks.size} canciones",
                        coverUrl = col.coverUrl.ifBlank { imported.channel?.avatarUrl.orEmpty() },
                        tracks = imported.tracks
                    ) else st.activeCollection
                )
            }
            showToast(if (isEs) "Sincronizado: ${imported.tracks.size} pistas" else "Synced: ${imported.tracks.size} tracks")
        }
    }

    fun closeCollection() {
        _uiState.update { it.copy(activeCollection = null) }
    }

    // ---- Playback ----

    fun playTrack(track: Track, queue: List<Track>? = null) {
        viewModelScope.launch {
            if (_uiState.value.tracks.none { it.id == track.id }) {
                db.upsertTrack(track)
                _uiState.update { it.copy(tracks = listOf(track) + it.tracks) }
            }
            settingsStore.saveLastTrackId(track.id)
        }
        playerController.playTrack(track, queue ?: _uiState.value.tracks)
    }

    fun shufflePlay(tracksToShuffle: List<Track>) {
        if (tracksToShuffle.isEmpty()) return
        val shuffled = tracksToShuffle.shuffled()
        updateSettings { it.copy(shuffleEnabled = true) }
        playTrack(shuffled.first(), shuffled)
        val isEs = _uiState.value.strings.isEs
        showToast(if (isEs) "Modo aleatorio activado (${shuffled.size} pistas)" else "Shuffle on (${shuffled.size} tracks)")
    }

    private fun onTrackStarted(track: Track) {
        viewModelScope.launch {
            db.recordPlay(track)
            val recent = db.getRecentHistoryIds()
            _uiState.update { state ->
                val updatedTracks = state.tracks.map {
                    if (it.id == track.id) it.copy(
                        playCount = it.playCount + 1,
                        lastPlayedAt = System.currentTimeMillis()
                    ) else it
                }
                state.copy(tracks = updatedTracks, recentHistoryIds = recent)
            }
            settingsStore.saveLastTrackId(track.id)
        }
    }

    private fun provideInfiniteMixTracks(current: Track): List<Track> {
        val all = _uiState.value.tracks
        val sameGenre = all.filter {
            it.id != current.id && current.genre.isNotBlank() &&
                it.genre.equals(current.genre, ignoreCase = true)
        }
        return (sameGenre + all.filter { it.id != current.id }.shuffled()).distinctBy { it.id }.take(15)
    }

    fun togglePlayPause() = playerController.togglePlayPause()
    fun seekTo(ms: Long) = playerController.seekTo(ms)
    fun seekBy(deltaMs: Long) = playerController.seekBy(deltaMs)
    fun nextTrack() = playerController.next()
    fun previousTrack() = playerController.previous()

    fun addToQueueNext(track: Track) {
        playerController.addToQueueNext(track)
        val isEs = _uiState.value.strings.isEs
        showToast(if (isEs) "Añadida a siguiente" else "Added to play next")
    }

    fun addToQueueEnd(track: Track) {
        playerController.addToQueueEnd(track)
        val isEs = _uiState.value.strings.isEs
        showToast(if (isEs) "Añadida a la cola" else "Added to queue")
    }

    fun removeFromQueue(index: Int) = playerController.removeFromQueue(index)
    fun moveQueueItem(from: Int, to: Int) = playerController.moveQueueItem(from, to)

    fun setSleepTimer(minutes: Int?) {
        playerController.setSleepTimer(minutes)
        showToast(if (minutes == null) "Sleep timer cleared" else "Sleep timer set: $minutes min")
    }

    fun toggleShuffle() {
        val next = !_uiState.value.settings.shuffleEnabled
        updateSettings { it.copy(shuffleEnabled = next) }
        val isEs = _uiState.value.strings.isEs
        showToast(
            if (next) (if (isEs) "Modo aleatorio activado" else "Shuffle enabled")
            else (if (isEs) "Modo aleatorio desactivado" else "Shuffle disabled")
        )
    }

    fun cycleRepeatMode() {
        val cur = _uiState.value.settings.repeatMode
        val next = when (cur) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        updateSettings { it.copy(repeatMode = next) }
        val isEs = _uiState.value.strings.isEs
        val msg = when (next) {
            RepeatMode.ALL -> if (isEs) "Repetir: Toda la lista" else "Repeat: All"
            RepeatMode.ONE -> if (isEs) "Repetir: Una canción" else "Repeat: One"
            RepeatMode.OFF -> if (isEs) "Repetición desactivada" else "Repeat: Off"
        }
        showToast(msg)
    }

    fun startRadioForTrack(track: Track) {
        val similar = provideInfiniteMixTracks(track)
        playTrack(track, listOf(track) + similar)
        showToast("Radio: ${track.title}")
    }

    // ---- Likes & Playlists ----

    fun toggleLike(trackId: String) {
        val currentlyLiked = trackId in _uiState.value.likedTrackIds
        viewModelScope.launch {
            db.setLiked(trackId, !currentlyLiked)
            _uiState.update { state ->
                val next = if (currentlyLiked) state.likedTrackIds - trackId else state.likedTrackIds + trackId
                state.copy(likedTrackIds = next)
            }
        }
    }

    fun createPlaylist(name: String, description: String = "", initialTrackId: String? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val pl = Playlist(
            id = "pl_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            description = description.trim(),
            trackIds = listOfNotNull(initialTrackId)
        )
        viewModelScope.launch {
            db.upsertPlaylist(pl)
            _uiState.update { it.copy(playlists = listOf(pl) + it.playlists) }
            showToast("Playlist: $clean")
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            db.deletePlaylist(playlistId)
            _uiState.update { state ->
                state.copy(
                    playlists = state.playlists.filterNot { it.id == playlistId },
                    activeCollection = if (state.activeCollection?.playlistId == playlistId) null else state.activeCollection,
                    contextCollection = if (state.contextCollection?.playlistId == playlistId) null else state.contextCollection
                )
            }
            val isEs = _uiState.value.strings.isEs
            showToast(if (isEs) "Playlist eliminada" else "Playlist deleted")
        }
    }

    fun renameOrEditPlaylist(playlistId: String, newName: String, newDesc: String) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return
        val cleanDesc = newDesc.trim()
        viewModelScope.launch {
            val updated = _uiState.value.playlists.map { pl ->
                if (pl.id == playlistId) {
                    pl.copy(name = cleanName, description = cleanDesc, updatedAt = System.currentTimeMillis())
                } else pl
            }
            updated.firstOrNull { it.id == playlistId }?.let { db.upsertPlaylist(it) }
            _uiState.update { state ->
                val nextCol = state.activeCollection?.let { col ->
                    if (col.playlistId == playlistId) col.copy(title = cleanName, description = cleanDesc) else col
                }
                state.copy(playlists = updated, activeCollection = nextCol, editPlaylistTarget = null)
            }
            val isEs = _uiState.value.strings.isEs
            showToast(if (isEs) "Playlist actualizada" else "Playlist updated")
        }
    }

    fun playTrackList(tracks: List<Track>) {
        if (tracks.isEmpty()) {
            val isEs = _uiState.value.strings.isEs
            showToast(if (isEs) "No hay canciones en esta colección" else "Collection is empty")
            return
        }
        playTrack(tracks.first(), tracks)
    }

    fun addTracksToQueueNext(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        tracks.asReversed().forEach { playerController.addToQueueNext(it) }
        val isEs = _uiState.value.strings.isEs
        showToast(if (isEs) "${tracks.size} canciones añadidas a siguiente" else "${tracks.size} tracks added to play next")
    }

    fun addTracksToQueueEnd(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        tracks.forEach { playerController.addToQueueEnd(it) }
        val isEs = _uiState.value.strings.isEs
        showToast(if (isEs) "${tracks.size} canciones añadidas a la cola" else "${tracks.size} tracks added to queue")
    }

    fun startRadioForTracks(tracks: List<Track>, label: String) {
        val seed = tracks.firstOrNull()
        if (seed == null) {
            val isEs = _uiState.value.strings.isEs
            showToast(if (isEs) "No hay canciones para iniciar radio" else "No tracks to start radio")
            return
        }
        val similar = provideInfiniteMixTracks(seed).filter { cand -> tracks.none { it.id == cand.id } }
        val queue = (tracks + similar).distinctBy { it.id }
        playTrack(seed, queue)
        showToast("Radio: $label")
    }

    fun refreshImportedPlaylist(playlistId: String) {
        val pl = _uiState.value.playlists.firstOrNull { it.id == playlistId } ?: return
        val url = pl.sourceUrl?.takeIf { it.isNotBlank() } ?: return
        importDirectUrl(url, customTitle = pl.name)
    }

    fun addTrackToPlaylist(playlistId: String, track: Track) {
        viewModelScope.launch {
            if (_uiState.value.tracks.none { it.id == track.id }) {
                db.upsertTrack(track)
            }
            val updated = _uiState.value.playlists.map { pl ->
                if (pl.id == playlistId) {
                    val nextIds = if (track.id in pl.trackIds) pl.trackIds else pl.trackIds + track.id
                    pl.copy(
                        trackIds = nextIds,
                        coverUrl = pl.coverUrl.ifBlank { track.coverUrl },
                        updatedAt = System.currentTimeMillis()
                    )
                } else pl
            }
            updated.firstOrNull { it.id == playlistId }?.let { db.upsertPlaylist(it) }
            _uiState.update { state ->
                val tracks = if (state.tracks.none { it.id == track.id }) listOf(track) + state.tracks else state.tracks
                state.copy(playlists = updated, tracks = tracks)
            }
            showToast("Added to playlist")
        }
    }

    fun addTracksToPlaylist(playlistId: String, tracks: List<Track>) {
        if (tracks.isEmpty()) return
        val isEs = _uiState.value.strings.isEs
        viewModelScope.launch {
            val existingIds = _uiState.value.tracks.mapTo(HashSet()) { it.id }
            val newTracks = tracks.filter { it.id !in existingIds }.distinctBy { it.id }
            if (newTracks.isNotEmpty()) {
                db.upsertTracks(newTracks)
            }
            var addedCount = 0
            var targetName = ""
            val updated = _uiState.value.playlists.map { pl ->
                if (pl.id == playlistId) {
                    targetName = pl.name
                    val currentSet = pl.trackIds.toHashSet()
                    val toAdd = tracks.map { it.id }.distinct().filter { it !in currentSet }
                    addedCount = toAdd.size
                    pl.copy(
                        trackIds = pl.trackIds + toAdd,
                        coverUrl = pl.coverUrl.ifBlank { tracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl.orEmpty() },
                        updatedAt = System.currentTimeMillis()
                    )
                } else pl
            }
            updated.firstOrNull { it.id == playlistId }?.let { db.upsertPlaylist(it) }
            _uiState.update { state ->
                val mergedTracks = if (newTracks.isNotEmpty()) newTracks + state.tracks else state.tracks
                state.copy(
                    playlists = updated,
                    tracks = mergedTracks,
                    addToPlaylistCollection = null
                )
            }
            showToast(
                if (addedCount == 0) {
                    if (isEs) "Ya estaban en \"$targetName\"" else "Already in \"$targetName\""
                } else {
                    if (isEs) "$addedCount canciones añadidas a \"$targetName\"" else "$addedCount tracks added to \"$targetName\""
                }
            )
        }
    }

    fun createPlaylistWithTracks(name: String, description: String = "", tracks: List<Track>) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val isEs = _uiState.value.strings.isEs
        val distinctTracks = tracks.distinctBy { it.id }
        val pl = Playlist(
            id = "pl_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            description = description.trim(),
            coverUrl = distinctTracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl.orEmpty(),
            trackIds = distinctTracks.map { it.id }
        )
        viewModelScope.launch {
            val existingIds = _uiState.value.tracks.mapTo(HashSet()) { it.id }
            val newTracks = distinctTracks.filter { it.id !in existingIds }
            if (newTracks.isNotEmpty()) {
                db.upsertTracks(newTracks)
            }
            db.upsertPlaylist(pl)
            _uiState.update { state ->
                val mergedTracks = if (newTracks.isNotEmpty()) newTracks + state.tracks else state.tracks
                state.copy(
                    playlists = listOf(pl) + state.playlists,
                    tracks = mergedTracks,
                    addToPlaylistTrack = null,
                    addToPlaylistCollection = null
                )
            }
            showToast(
                if (isEs) "Playlist \"$clean\" creada (${distinctTracks.size})"
                else "Playlist \"$clean\" created (${distinctTracks.size})"
            )
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            val updated = _uiState.value.playlists.map { pl ->
                if (pl.id == playlistId) {
                    pl.copy(trackIds = pl.trackIds - trackId, updatedAt = System.currentTimeMillis())
                } else pl
            }
            updated.firstOrNull { it.id == playlistId }?.let { db.upsertPlaylist(it) }
            _uiState.update { state ->
                val nextCol = state.activeCollection?.let { col ->
                    if (col.playlistId == playlistId) {
                        col.copy(tracks = col.tracks.filterNot { it.id == trackId })
                    } else col
                }
                state.copy(playlists = updated, activeCollection = nextCol)
            }
        }
    }

    fun saveEditedTrack(updated: Track) {
        viewModelScope.launch {
            db.upsertTrack(updated)
            _uiState.update { state ->
                state.copy(
                    tracks = state.tracks.map { if (it.id == updated.id) updated else it },
                    editTrackTarget = null
                )
            }
            showToast("Track updated")
        }
    }

    fun deleteTrack(trackId: String) {
        viewModelScope.launch {
            db.deleteTrack(trackId)
            _uiState.update { state ->
                state.copy(
                    tracks = state.tracks.filterNot { it.id == trackId },
                    likedTrackIds = state.likedTrackIds - trackId
                )
            }
        }
    }

    fun hideAlbum(albumKey: String, hidden: Boolean) {
        viewModelScope.launch {
            db.setAlbumHidden(albumKey, hidden)
            _uiState.update { state ->
                val next = if (hidden) state.hiddenAlbumKeys + albumKey else state.hiddenAlbumKeys - albumKey
                state.copy(hiddenAlbumKeys = next)
            }
        }
    }

    // ---- Search ----

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSearchChip(chip: SearchChip) {
        _uiState.update { it.copy(searchChip = chip) }
    }

    fun executeSearch(query: String) {
        val clean = query.trim()
        _uiState.update { it.copy(searchQuery = clean) }
        if (clean.isEmpty()) {
            _uiState.update {
                it.copy(
                    onlineSearchResults = emptyList(),
                    searchCollectionHits = emptyList(),
                    isSearchingOnline = false
                )
            }
            return
        }

        if (repo.isYoutubeOrHandle(clean)) {
            importDirectUrl(clean)
            return
        }

        viewModelScope.launch {
            db.addRecentSearch(clean)
            _uiState.update { it.copy(recentSearches = db.getRecentSearches()) }
        }

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingOnline = true) }
            coroutineScope {
                val tracksDeferred = async { repo.searchOnline(clean) }
                val colsDeferred = async { repo.searchOnlineCollections(clean) }
                val ytChannelDeferred = async { repo.resolveChannelInfo(clean) }

                val ytChannel = ytChannelDeferred.await()
                if (ytChannel != null) {
                    db.upsertSubscription(ytChannel)
                    _uiState.update { it.copy(subscriptions = db.getAllSubscriptions()) }
                }

                _uiState.update {
                    it.copy(
                        onlineSearchResults = tracksDeferred.await(),
                        searchCollectionHits = colsDeferred.await(),
                        isSearchingOnline = false
                    )
                }
            }
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            db.clearRecentSearches()
            _uiState.update { it.copy(recentSearches = emptyList()) }
        }
    }

    // ---- Home Filters & Smart Mix ----

    fun setHomeSourceFilter(filter: HomeSourceFilter) {
        _uiState.update { it.copy(homeSourceFilter = filter) }
    }

    fun setHomeGenre(genre: String?) {
        _uiState.update { it.copy(selectedHomeGenre = if (it.selectedHomeGenre == genre) null else genre) }
    }

    fun setLibrarySort(mode: SortMode) {
        _uiState.update { state ->
            if (state.librarySortMode == mode) state.copy(librarySortAsc = !state.librarySortAsc)
            else state.copy(librarySortMode = mode, librarySortAsc = mode == SortMode.ALPHA)
        }
    }

    fun launchSmartMix(mood: String, targetCount: Int = 24) {
        val all = _uiState.value.tracks
        val filtered = all.filter { t ->
            t.genre.contains(mood, true) || t.title.contains(mood, true) || t.artist.contains(mood, true)
        }
        val pool = (filtered + all.shuffled()).distinctBy { it.id }.take(targetCount)
        if (pool.isNotEmpty()) {
            playTrack(pool.first(), pool)
            _uiState.update { it.copy(isSmartMixModalOpen = false, isFullPlayerOpen = true) }
            showToast("Smart Mix: $mood")
        }
    }

    // Mix a partir de texto libre: cruza la biblioteca con búsqueda online según las palabras clave.
    fun launchAiMix(prompt: String, targetCount: Int = 30) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _uiState.value.isAiMixLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAiMixLoading = true) }
            val terms = clean.lowercase()
                .split(Regex("[^\\p{L}\\p{N}&]+"))
                .filter { it.length > 2 && it !in AI_STOPWORDS }
            val local = _uiState.value.tracks.filter { t ->
                val hay = "${t.title} ${t.artist} ${t.genre}".lowercase()
                terms.any { hay.contains(it) }
            }
            val online = runCatching { repo.searchOnline("$clean mix") }.getOrDefault(emptyList())
            val pool = (local.shuffled().take(targetCount / 2) + online + local.shuffled())
                .distinctBy { it.id }
                .take(targetCount)
            _uiState.update { it.copy(isAiMixLoading = false) }
            if (pool.isEmpty()) {
                showToast("No encontré canciones para ese mix")
            } else {
                playTrack(pool.first(), pool)
                _uiState.update { it.copy(isSmartMixModalOpen = false, isFullPlayerOpen = true) }
                showToast("Smart Mix IA: $clean")
            }
        }
    }

    // ---- Local Audio Scan & Imports ----

    fun scanDeviceMediaStore() {
        if (_uiState.value.isScanningLocal) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningLocal = true) }
            val found = repo.scanDeviceAudio()
            if (found.isNotEmpty()) {
                db.upsertTracks(found)
                val merged = mergeCatalogAndSaved(db.getAllTracks())
                _uiState.update { it.copy(tracks = merged, isScanningLocal = false) }
                showToast("Scanned ${found.size} local tracks")
            } else {
                _uiState.update { it.copy(isScanningLocal = false) }
                showToast("No audio files found on device")
            }
        }
    }

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningLocal = true) }
            val imported = repo.importAudioUris(uris)
            if (imported.isNotEmpty()) {
                db.upsertTracks(imported)
                val merged = mergeCatalogAndSaved(db.getAllTracks())
                _uiState.update { it.copy(tracks = merged, isScanningLocal = false) }
                showToast("Imported ${imported.size} track(s)")
            } else {
                _uiState.update { it.copy(isScanningLocal = false) }
                showToast("Could not read selected files")
            }
        }
    }

    fun importFolderTree(treeUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningLocal = true) }
            val (folderName, uris) = repo.collectAudioUrisFromTree(treeUri)
            val imported = repo.importAudioUris(uris, folderLabel = folderName)
            if (imported.isNotEmpty()) {
                db.upsertTracks(imported)
            }
            val folder = RegisteredFolder(
                id = "fld_${UUID.randomUUID().toString().take(8)}",
                name = folderName,
                uriString = treeUri.toString(),
                trackCount = imported.size
            )
            db.upsertFolder(folder)
            val merged = mergeCatalogAndSaved(db.getAllTracks())
            _uiState.update {
                it.copy(
                    tracks = merged,
                    folders = db.getAllFolders(),
                    isScanningLocal = false
                )
            }
            showToast("Added folder \"$folderName\" (${imported.size} tracks)")
        }
    }

    fun openSubscription(sub: ImportedArtist) {
        val target = sub.sourceUrl.ifBlank { sub.handle.ifBlank { sub.name } }
        importDirectUrl(target, customTitle = sub.name)
    }

    fun importDirectUrl(rawUrl: String, customTitle: String = "") {
        val url = rawUrl.trim()
        if (url.isBlank()) return
        val isEs = _uiState.value.strings.isEs
        viewModelScope.launch {
            when {
                repo.isYoutubeOrHandle(url) -> {
                    _uiState.update { it.copy(isSearchingOnline = true) }
                    showToast(if (isEs) "Cargando canciones sin límite..." else "Loading full catalog...")
                    val imported = repo.importYoutubeSource(url)
                    _uiState.update { it.copy(isSearchingOnline = false) }
                    if (imported == null || imported.tracks.isEmpty()) {
                        showToast(
                            if (isEs) "No se pudieron cargar pistas de ese enlace"
                            else "Could not load tracks from that link"
                        )
                        return@launch
                    }
                    db.upsertTracks(imported.tracks)
                    val merged = mergeCatalogAndSaved(db.getAllTracks())
                    imported.channel?.let { ch -> db.upsertSubscription(ch) }
                    if (imported.kind == "playlist") {
                        val plId = repo.extractYoutubePlaylistId(url)?.let { "ytpl_$it" }
                            ?: "pl_${UUID.randomUUID().toString().take(8)}"
                        val pl = Playlist(
                            id = plId,
                            name = customTitle.ifBlank { imported.title },
                            description = "YouTube Import · ${imported.tracks.size}",
                            coverUrl = imported.tracks.firstOrNull()?.coverUrl.orEmpty(),
                            trackIds = imported.tracks.map { it.id },
                            isImported = true,
                            sourceUrl = url
                        )
                        db.upsertPlaylist(pl)
                        _uiState.update {
                            it.copy(
                                tracks = merged,
                                playlists = db.getAllPlaylists(),
                                subscriptions = db.getAllSubscriptions(),
                                activeCollection = RemoteCollection(
                                    id = pl.id,
                                    title = pl.name,
                                    subtitle = "${imported.tracks.size} canciones",
                                    kind = "playlist",
                                    coverUrl = pl.coverUrl,
                                    tracks = imported.tracks,
                                    isEditablePlaylist = true,
                                    playlistId = pl.id
                                )
                            )
                        }
                    } else if (imported.kind == "channel") {
                        _uiState.update {
                            it.copy(
                                tracks = merged,
                                subscriptions = db.getAllSubscriptions(),
                                activeCollection = RemoteCollection(
                                    id = imported.channel?.id ?: "ch_${UUID.randomUUID().toString().take(8)}",
                                    title = customTitle.ifBlank { imported.title },
                                    subtitle = "${imported.tracks.size} canciones",
                                    kind = "artist",
                                    coverUrl = imported.channel?.avatarUrl?.ifBlank { imported.tracks.firstOrNull()?.coverUrl.orEmpty() }
                                        ?: imported.tracks.firstOrNull()?.coverUrl.orEmpty(),
                                    tracks = imported.tracks
                                )
                            )
                        }
                    } else {
                        val first = imported.tracks.first()
                        _uiState.update {
                            it.copy(
                                tracks = merged,
                                subscriptions = db.getAllSubscriptions()
                            )
                        }
                        playTrack(first, imported.tracks)
                    }
                    showToast(
                        if (isEs) "Importado: ${imported.title} (${imported.tracks.size} pistas)"
                        else "Imported: ${imported.title} (${imported.tracks.size} tracks)"
                    )
                }
                url.endsWith(".m3u", true) || url.endsWith(".m3u8", true) -> {
                    val parsed = repo.syncM3uUrl(url, sourceLabel = customTitle.ifBlank { "M3U Stream" })
                    if (parsed.isNotEmpty()) {
                        db.upsertTracks(parsed)
                        _uiState.update { it.copy(tracks = mergeCatalogAndSaved(db.getAllTracks())) }
                        showToast("Imported ${parsed.size} stream(s) from M3U")
                    } else {
                        showToast("No playable entries found in M3U")
                    }
                }
                else -> {
                    val title = customTitle.ifBlank { url.substringAfterLast("/").substringBefore("?").ifBlank { "Stream" } }
                    val track = Track(
                        id = "url_${UUID.randomUUID().toString().take(8)}",
                        title = title,
                        artist = "Direct Stream",
                        album = "URL Import",
                        audioUrl = url,
                        platform = "radio",
                        isLive = !url.endsWith(".mp3", true) && !url.endsWith(".m4a", true)
                    )
                    db.upsertTrack(track)
                    _uiState.update { it.copy(tracks = mergeCatalogAndSaved(db.getAllTracks())) }
                    playTrack(track)
                    showToast("Added stream: $title")
                }
            }
        }
    }

    fun scanDuplicates() {
        val grouped = _uiState.value.tracks
            .groupBy { "${it.title.trim().lowercase()}|${it.artist.trim().lowercase()}" }
            .values
            .filter { it.size > 1 }
        _uiState.update { it.copy(duplicateGroups = grouped) }
        showToast(
            if (grouped.isEmpty()) "No duplicate tracks found"
            else "Found ${grouped.size} duplicate group(s)"
        )
    }

    // ---- Streaming Plugins & Network Storage ----

    fun addOrUpdatePlugin(entry: StreamingPluginEntry, syncImmediately: Boolean = true) {
        viewModelScope.launch {
            db.upsertPlugin(entry)
            _uiState.update { it.copy(plugins = db.getAllPlugins()) }
            if (syncImmediately) syncPlugin(entry)
        }
    }

    fun deletePlugin(pluginId: String) {
        viewModelScope.launch {
            db.deletePlugin(pluginId)
            _uiState.update { it.copy(plugins = db.getAllPlugins()) }
        }
    }

    fun setPluginEnabled(entry: StreamingPluginEntry, enabled: Boolean) {
        viewModelScope.launch {
            db.upsertPlugin(entry.copy(enabled = enabled))
            _uiState.update { it.copy(plugins = db.getAllPlugins()) }
            _uiState.update { it.copy(tracks = mergeCatalogAndSaved(db.getAllTracks())) }
            if (enabled) syncPlugin(entry.copy(enabled = true))
        }
    }

    fun syncGoogleYouTube(accessToken: String) {
        if (_uiState.value.isGoogleSyncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGoogleSyncing = true) }
            val lib = repo.syncGoogleYouTube(accessToken)
            val all = lib.liked + lib.others
            if (all.isNotEmpty()) db.upsertTracks(all)
            lib.liked.forEach { db.setLiked(it.id, true) }
            val liked = db.getLikedIds()
            _uiState.update {
                it.copy(
                    tracks = mergeCatalogAndSaved(db.getAllTracks()),
                    likedTrackIds = liked,
                    isGoogleSyncing = false
                )
            }
            showToast(
                if (all.isEmpty()) "YouTube: no se encontraron canciones"
                else "YouTube: ${lib.liked.size} me gusta y ${lib.others.size} de tus listas"
            )
        }
    }

    fun syncPlugin(entry: StreamingPluginEntry) {
        if (!entry.enabled) return
        viewModelScope.launch {
            _uiState.update { it.copy(syncingPluginIds = it.syncingPluginIds + entry.id) }
            val fetched = repo.syncPlugin(entry)
            if (fetched.isNotEmpty()) {
                db.upsertTracks(fetched)
            }
            val updatedEntry = entry.copy(
                lastSyncedAt = System.currentTimeMillis(),
                trackCount = fetched.size,
                statusMessage = if (fetched.isNotEmpty()) "Synced ${fetched.size} tracks" else "No tracks returned"
            )
            db.upsertPlugin(updatedEntry)
            _uiState.update {
                it.copy(
                    tracks = mergeCatalogAndSaved(db.getAllTracks()),
                    plugins = db.getAllPlugins(),
                    syncingPluginIds = it.syncingPluginIds - entry.id
                )
            }
            showToast(updatedEntry.statusMessage)
        }
    }

    fun addNetworkStorage(entry: NetworkStorageEntry) {
        viewModelScope.launch {
            db.upsertNetworkStorage(entry)
            _uiState.update { it.copy(networkStorages = db.getAllNetworkStorages()) }
            showToast("Saved ${entry.protocol}: ${entry.name}")
        }
    }

    fun deleteNetworkStorage(id: String) {
        viewModelScope.launch {
            db.deleteNetworkStorage(id)
            _uiState.update { it.copy(networkStorages = db.getAllNetworkStorages()) }
        }
    }

    fun deleteSubscription(id: String) {
        viewModelScope.launch {
            db.deleteSubscription(id)
            _uiState.update { it.copy(subscriptions = db.getAllSubscriptions()) }
        }
    }

    // ---- Lyrics ----

    fun loadLyricsForTrack(track: Track, forceOnline: Boolean = false) {
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLyrics = true) }
            if (!forceOnline) {
                val custom = db.getCustomLyrics(track.id)
                if (!custom.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(
                            currentLyrics = repo.buildLyricsResultFromCustom(track.id, custom),
                            isLoadingLyrics = false
                        )
                    }
                    return@launch
                }
            }
            val online = repo.fetchLyricsOnline(track)
            _uiState.update { it.copy(currentLyrics = online, isLoadingLyrics = false) }
        }
    }

    fun saveCustomLyrics(trackId: String, rawLrc: String) {
        viewModelScope.launch {
            db.saveCustomLyrics(trackId, rawLrc)
            _uiState.update {
                it.copy(currentLyrics = repo.buildLyricsResultFromCustom(trackId, rawLrc))
            }
            showToast(if (_uiState.value.strings.isEs) "Letra guardada" else "Lyrics saved")
        }
    }

    fun adjustLyricsOffset(deltaMs: Int) {
        updateSettings { s ->
            s.copy(lyricsOffsetMs = (s.lyricsOffsetMs + deltaMs).coerceIn(-5000, 5000))
        }
    }

    // ---- Settings & Audio EQ ----

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            settingsStore.updateSettings(transform)
        }
    }

    fun setAccentHex(hex: String) = updateSettings { it.copy(accentHex = hex) }
    fun setLanguage(lang: Language) = updateSettings { it.copy(language = lang) }
    fun setPlayerLayout(layout: PlayerLayout) = updateSettings { it.copy(playerLayout = layout) }
    fun setPlayerBackground(bg: PlayerBackground) = updateSettings { it.copy(playerBackground = bg) }
    fun setSliderStyle(style: PlayerSliderStyle) = updateSettings { it.copy(sliderStyle = style) }
    fun setMiniPlayerBg(style: MiniPlayerBgStyle) = updateSettings { it.copy(miniPlayerBgStyle = style) }
    fun updateProfile(profile: UserProfile) = updateSettings { it.copy(profile = profile) }

    fun updateAudioSettings(transform: (AudioEngineSettings) -> AudioEngineSettings) {
        updateSettings { it.copy(audio = transform(it.audio)) }
    }

    fun selectEqPreset(preset: EqPresetId) {
        val gains = CatalogData.EQ_PRESETS[preset] ?: List(32) { 0f }
        updateAudioSettings { it.copy(eqEnabled = true, eqPreset = preset, eqGainsDb = gains) }
    }

    fun setEqBandGain(index: Int, gainDb: Float) {
        updateAudioSettings { audio ->
            val next = audio.eqGainsDb.toMutableList()
            while (next.size < 32) next.add(0f)
            if (index in 0 until 32) next[index] = gainDb.coerceIn(-12f, 12f)
            audio.copy(eqEnabled = true, eqPreset = EqPresetId.CUSTOM, eqGainsDb = next)
        }
    }

    // ---- Backup Export / Import & Reset ----

    fun exportBackupJsonFile(): File {
        val state = _uiState.value
        val payload = BackupPayload(
            settings = state.settings,
            playlists = state.playlists,
            likedTrackIds = state.likedTrackIds.toList(),
            subscriptions = state.subscriptions,
            streamingPlugins = state.plugins,
            customTracks = state.tracks.filterNot { t -> CatalogData.BUNDLED_TRACKS.any { it.id == t.id } }
        )
        val dir = File(app.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, "melodic_backup.json")
        file.writeText(json.encodeToString(payload))
        return file
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            runCatching { json.decodeFromString<BackupPayload>(rawJson) }
                .onSuccess { payload ->
                    settingsStore.saveSettings(payload.settings)
                    db.upsertTracks(payload.customTracks)
                    payload.playlists.forEach { db.upsertPlaylist(it) }
                    payload.likedTrackIds.forEach { db.setLiked(it, true) }
                    payload.subscriptions.forEach { db.upsertSubscription(it) }
                    payload.streamingPlugins.forEach { db.upsertPlugin(it) }
                    loadInitialData()
                    showToast("Backup restored successfully")
                }
                .onFailure {
                    showToast("Invalid backup JSON file")
                }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            runCatching {
                app.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            }
            showToast("Cache cleared")
        }
    }

    fun factoryReset() {
        viewModelScope.launch {
            db.clearAllUserData()
            settingsStore.clearAll()
            _uiState.update {
                MelodicUiState(initialized = true, tracks = CatalogData.BUNDLED_TRACKS)
            }
            showToast("App reset to defaults")
        }
    }

    // ---- Overlays & Modals ----

    fun setFullPlayerOpen(open: Boolean) = _uiState.update { it.copy(isFullPlayerOpen = open) }
    fun setEqOpen(open: Boolean) = _uiState.update { it.copy(isEqOpen = open) }
    fun setQueueOpen(open: Boolean) = _uiState.update { it.copy(isQueueOpen = open) }
    fun setSleepTimerOpen(open: Boolean) = _uiState.update { it.copy(isSleepTimerOpen = open) }
    fun setSliderStyleModalOpen(open: Boolean) = _uiState.update { it.copy(isSliderStyleModalOpen = open) }
    fun setShareModalOpen(open: Boolean) = _uiState.update { it.copy(isShareModalOpen = open) }
    fun setSmartMixModalOpen(open: Boolean) = _uiState.update { it.copy(isSmartMixModalOpen = open) }
    fun setImportModalOpen(open: Boolean) = _uiState.update { it.copy(isImportModalOpen = open) }
    fun setContextTrack(track: Track?) = _uiState.update { it.copy(contextTrack = track) }
    fun setDetailsTrack(track: Track?) = _uiState.update { it.copy(detailsTrack = track) }
    fun setContextCollection(collection: RemoteCollection?) = _uiState.update { it.copy(contextCollection = collection) }
    fun setEditTrackTarget(track: Track?) = _uiState.update { it.copy(editTrackTarget = track) }
    fun setEditPlaylistTarget(playlist: Playlist?) = _uiState.update { it.copy(editPlaylistTarget = playlist) }
    fun setShareTrackTarget(track: Track?) = _uiState.update { it.copy(shareTrackTarget = track) }
    fun setAddToPlaylistTrack(track: Track?) = _uiState.update { it.copy(addToPlaylistTrack = track) }
    fun setAddToPlaylistCollection(collection: RemoteCollection?) = _uiState.update { it.copy(addToPlaylistCollection = collection) }

    fun navigateToSubscriptions() {
        _uiState.update {
            it.copy(
                activeCollection = null,
                activeTab = NavTab.LIBRARY,
                librarySubtab = LibrarySubtab.SUBSCRIPTIONS
            )
        }
    }

    fun openArtistCollection(artistName: String, fallbackTrack: Track? = null) {
        val clean = artistName.trim()
        if (clean.isEmpty()) return
        val matched = _uiState.value.tracks.filter {
            it.artist.equals(clean, ignoreCase = true) ||
                it.artist.contains(clean, ignoreCase = true)
        }.ifEmpty { listOfNotNull(fallbackTrack) }
        val isEs = _uiState.value.strings.isEs
        openCollection(
            RemoteCollection(
                id = "artist_${clean.lowercase()}",
                title = clean,
                subtitle = if (isEs) "${matched.size} canciones" else "${matched.size} tracks",
                kind = "artist",
                coverUrl = matched.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl.orEmpty(),
                tracks = matched
            )
        )
    }

    fun openAlbumCollection(albumName: String, artistHint: String = "", fallbackTrack: Track? = null) {
        val clean = albumName.trim()
        if (clean.isEmpty()) {
            if (artistHint.isNotBlank()) openArtistCollection(artistHint, fallbackTrack)
            return
        }
        val matched = _uiState.value.tracks.filter {
            it.album.equals(clean, ignoreCase = true)
        }.ifEmpty { listOfNotNull(fallbackTrack) }
        val isEs = _uiState.value.strings.isEs
        openCollection(
            RemoteCollection(
                id = "album_${clean.lowercase()}",
                title = clean,
                subtitle = listOfNotNull(
                    artistHint.takeIf { it.isNotBlank() },
                    if (isEs) "${matched.size} canciones" else "${matched.size} tracks"
                ).joinToString(" · "),
                kind = "album",
                coverUrl = matched.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl.orEmpty(),
                tracks = matched
            )
        )
    }

    fun toggleFollowArtist(artistName: String, avatarUrl: String = "") {
        val clean = artistName.trim()
        if (clean.isEmpty()) return
        val isEs = _uiState.value.strings.isEs
        val existing = _uiState.value.subscriptions.firstOrNull {
            it.name.equals(clean, ignoreCase = true) || it.id == "sub_artist_${clean.lowercase()}"
        }
        viewModelScope.launch {
            if (existing != null) {
                db.deleteSubscription(existing.id)
                _uiState.update { it.copy(subscriptions = it.subscriptions.filterNot { sub -> sub.id == existing.id }) }
                showToast(if (isEs) "Dejaste de seguir a $clean" else "Unfollowed $clean")
            } else {
                val created = ImportedArtist(
                    id = "sub_artist_${clean.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                    name = clean,
                    handle = "@${clean.lowercase().replace(Regex("[^a-z0-9]+"), "")}",
                    avatarUrl = avatarUrl,
                    platform = "youtube",
                    sourceUrl = ""
                )
                db.upsertSubscription(created)
                _uiState.update { it.copy(subscriptions = listOf(created) + it.subscriptions) }
                showToast(if (isEs) "Siguiendo a $clean" else "Following $clean")
            }
        }
    }

    fun markTrackAsPlayed(track: Track) {
        val isEs = _uiState.value.strings.isEs
        val updated = track.copy(
            playCount = track.playCount + 1,
            lastPlayedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            db.upsertTrack(updated)
            _uiState.update { state ->
                state.copy(
                    tracks = state.tracks.map { if (it.id == updated.id) updated else it },
                    recentHistoryIds = (listOf(updated.id) + state.recentHistoryIds.filterNot { it == updated.id }).take(60)
                )
            }
            showToast(if (isEs) "Marcada como reproducida" else "Marked as played")
        }
    }

    fun cyclePlaybackSpeed() {
        val cur = _uiState.value.settings.playbackSpeed
        val speeds = listOf(0.85f, 1.0f, 1.15f, 1.25f)
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - cur) < 0.04f }
        val next = speeds[(idx + 1) % speeds.size]
        updateSettings { it.copy(playbackSpeed = next) }
        val isEs = _uiState.value.strings.isEs
        val label = when {
            next < 0.95f -> "Slowed ${next}x"
            next > 1.05f -> "Nightcore ${next}x"
            else -> if (isEs) "Normal 1.0x" else "Normal 1.0x"
        }
        showToast(label)
    }

    fun toggleInfiniteQueue() {
        val next = !_uiState.value.settings.infiniteQueue
        updateSettings { it.copy(infiniteQueue = next) }
        val isEs = _uiState.value.strings.isEs
        showToast(
            if (next) (if (isEs) "Cola infinita activada" else "Infinite queue enabled")
            else (if (isEs) "Cola infinita desactivada" else "Infinite queue disabled")
        )
    }

    fun addMoreSimilarToQueue(track: Track) {
        val isEs = _uiState.value.strings.isEs
        val similar = provideInfiniteMixTracks(track).take(10)
        if (similar.isEmpty()) {
            showToast(if (isEs) "No hay pistas similares todavía" else "No similar tracks yet")
            return
        }
        similar.forEach { playerController.addToQueueEnd(it) }
        showToast(if (isEs) "+${similar.size} canciones similares en cola" else "+${similar.size} similar tracks queued")
    }

    fun fetchLyricsAndOpenPlayer(track: Track) {
        val isEs = _uiState.value.strings.isEs
        playTrack(track)
        loadLyricsForTrack(track, forceOnline = true)
        _uiState.update { it.copy(isFullPlayerOpen = true) }
        showToast(if (isEs) "Lyrico sincronizando letra y carátula…" else "Lyrico syncing lyrics & cover…")
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
    }
}

private val AI_STOPWORDS = setOf(
    "para", "con", "una", "uno", "los", "las", "del", "que", "mix", "musica", "música",
    "quiero", "algo", "the", "and", "for", "with", "some", "music", "want", "like"
)
