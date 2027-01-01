package com.app.melodic.player.audio

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.app.melodic.player.MelodicApp
import com.app.melodic.player.data.DirectMusicRepository
import com.app.melodic.player.model.AudioEngineSettings
import com.app.melodic.player.model.AudioStreamSpecs
import com.app.melodic.player.model.PlayerSnapshot
import com.app.melodic.player.model.RepeatMode
import com.app.melodic.player.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class MelodicPlayerController(
    private val app: MelodicApp,
    private val repository: DirectMusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val effects = AudioEffectsManager()

    private var exoPlayer: ExoPlayer? = null
    private var progressJob: Job? = null
    private var sleepJob: Job? = null
    private var resolveJob: Job? = null
    private var fallbackAttemptedIds = mutableSetOf<String>()

    private var shuffleEnabled = false
    private var repeatMode = RepeatMode.ALL
    private var infiniteQueue = true
    private var playbackSpeed = 1.0f

    // Non-repeating shuffle cycle and history stack for genuine shuffle UX
    private val shuffleBag = mutableListOf<Int>()
    private val playHistoryIndices = mutableListOf<Int>()

    private var onTrackStarted: ((Track) -> Unit)? = null
    private var onProvideInfiniteTracks: ((Track) -> List<Track>)? = null

    private val _snapshot = MutableStateFlow(PlayerSnapshot())
    val snapshot: StateFlow<PlayerSnapshot> = _snapshot.asStateFlow()

    fun setCallbacks(
        onTrackStarted: (Track) -> Unit,
        onProvideInfiniteTracks: (Track) -> List<Track>
    ) {
        this.onTrackStarted = onTrackStarted
        this.onProvideInfiniteTracks = onProvideInfiniteTracks
    }

    fun ensurePlayer(): ExoPlayer {
        exoPlayer?.let { return it }
        val player = MelodicPlaybackService.createExoPlayer(app)
        player.setPlaybackSpeed(playbackSpeed.coerceIn(0.5f, 2.0f))
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _snapshot.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    effects.attachToSession(player.audioSessionId)
                    startProgressTicker()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                _snapshot.update {
                    it.copy(
                        isBuffering = buffering,
                        audioSessionId = player.audioSessionId,
                        durationMs = if (player.duration > 0) player.duration else it.durationMs
                    )
                }
                if (playbackState == Player.STATE_READY) {
                    effects.attachToSession(player.audioSessionId)
                    player.setPlaybackSpeed(playbackSpeed.coerceIn(0.5f, 2.0f))
                    _snapshot.update { it.copy(errorMessage = null) }
                }
                if (playbackState == Player.STATE_ENDED) {
                    handleTrackEnded()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                effects.attachToSession(audioSessionId)
                _snapshot.update { it.copy(audioSessionId = audioSessionId) }
            }

            override fun onPlayerError(error: PlaybackException) {
                val current = _snapshot.value.currentTrack
                if (current != null && fallbackAttemptedIds.add(current.id)) {
                    resolveAndPlay(current.copy(audioUrl = ""), isFallback = true)
                } else {
                    _snapshot.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorMessage = error.localizedMessage ?: "Unable to play stream"
                        )
                    }
                }
            }
        })
        exoPlayer = player
        return player
    }

    private fun startServiceIfNeeded() {
        runCatching {
            val intent = Intent(app, MelodicPlaybackService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                app.startForegroundService(intent)
            } else {
                app.startService(intent)
            }
        }
    }

    fun updatePlaybackPrefs(
        shuffle: Boolean,
        repeat: RepeatMode,
        infinite: Boolean,
        speed: Float = 1.0f
    ) {
        val shuffleChanged = shuffleEnabled != shuffle
        shuffleEnabled = shuffle
        repeatMode = repeat
        infiniteQueue = infinite
        val safeSpeed = speed.coerceIn(0.5f, 2.0f)
        if (playbackSpeed != safeSpeed) {
            playbackSpeed = safeSpeed
            exoPlayer?.setPlaybackSpeed(safeSpeed)
        }
        if (shuffleChanged) {
            rebuildShuffleBag()
        }
    }

    fun applyAudioSettings(settings: AudioEngineSettings) {
        effects.applySettings(settings)
    }

    private fun rebuildShuffleBag() {
        shuffleBag.clear()
        val snap = _snapshot.value
        if (snap.queue.size > 1) {
            shuffleBag.addAll(snap.queue.indices.filter { it != snap.currentIndex }.shuffled())
        }
    }

    fun playTrack(
        track: Track,
        newQueue: List<Track>? = null,
        preserveShuffleCycle: Boolean = false
    ) {
        fallbackAttemptedIds.remove(track.id)
        val queue = newQueue?.takeIf { it.isNotEmpty() } ?: run {
            val existing = _snapshot.value.queue
            if (existing.any { it.id == track.id }) existing else existing + track
        }
        val idx = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _snapshot.update {
            it.copy(
                currentTrack = track,
                queue = queue,
                currentIndex = idx,
                positionMs = 0L,
                durationMs = (track.durationSec * 1000.0).toLong().coerceAtLeast(0L),
                isBuffering = true,
                errorMessage = null,
                streamSpecs = buildSpecs(track)
            )
        }
        if (!preserveShuffleCycle) {
            playHistoryIndices.clear()
            shuffleBag.clear()
            if (queue.size > 1) {
                shuffleBag.addAll(queue.indices.filter { it != idx }.shuffled())
            }
        }
        onTrackStarted?.invoke(track)
        resolveAndPlay(track, isFallback = false)
    }

    private fun resolveAndPlay(track: Track, isFallback: Boolean) {
        resolveJob?.cancel()
        resolveJob = scope.launch {
            val resolved = if (
                track.audioUrl.isNotBlank() &&
                !isFallback &&
                !track.audioUrl.contains("youtube.com", true) &&
                !track.audioUrl.contains("youtu.be", true)
            ) {
                track
            } else {
                repository.resolvePlayableStream(track)
            }

            if (resolved == null || resolved.audioUrl.isBlank()) {
                _snapshot.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "Could not find a playable stream for \"${track.title}\""
                    )
                }
                return@launch
            }

            val updatedQueue = _snapshot.value.queue.map {
                if (it.id == resolved.id) resolved else it
            }
            _snapshot.update {
                it.copy(
                    currentTrack = resolved,
                    queue = updatedQueue,
                    durationMs = if (resolved.durationSec > 0) (resolved.durationSec * 1000.0).toLong() else it.durationMs,
                    streamSpecs = buildSpecs(resolved),
                    errorMessage = null
                )
            }

            val player = ensurePlayer()
            val artworkUri = resolved.coverUrl
                .takeIf { it.startsWith("http") || it.startsWith("content://") }
                ?.let { runCatching { Uri.parse(it) }.getOrNull() }

            val metadata = MediaMetadata.Builder()
                .setTitle(resolved.title)
                .setArtist(resolved.artist)
                .setAlbumTitle(resolved.album)
                .setArtworkUri(artworkUri)
                .build()

            val item = MediaItem.Builder()
                .setMediaId(resolved.id)
                .setUri(resolved.audioUrl)
                .setMediaMetadata(metadata)
                .build()

            player.setMediaItem(item)
            player.setPlaybackSpeed(playbackSpeed.coerceIn(0.5f, 2.0f))
            player.prepare()
            player.play()
            startServiceIfNeeded()
            startProgressTicker()
        }
    }

    fun togglePlayPause() {
        val player = ensurePlayer()
        if (player.mediaItemCount == 0) {
            _snapshot.value.currentTrack?.let { resolveAndPlay(it, isFallback = false) }
            return
        }
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seekTo(positionMs: Long) {
        val player = exoPlayer ?: return
        val clamped = positionMs.coerceIn(0L, player.duration.coerceAtLeast(0L))
        player.seekTo(clamped)
        _snapshot.update { it.copy(positionMs = clamped) }
    }

    fun seekBy(deltaMs: Long) {
        val current = _snapshot.value
        if (current.currentTrack?.isLive == true) return
        seekTo(current.positionMs + deltaMs)
    }

    fun next() {
        val state = _snapshot.value
        val queue = state.queue
        if (queue.isEmpty()) return

        if (repeatMode == RepeatMode.ONE) {
            seekTo(0L)
            exoPlayer?.play()
            return
        }

        if (shuffleEnabled && queue.size > 1) {
            shuffleBag.removeAll { it !in queue.indices || it == state.currentIndex }
            if (shuffleBag.isEmpty()) {
                if (repeatMode == RepeatMode.ALL) {
                    shuffleBag.addAll(queue.indices.filter { it != state.currentIndex }.shuffled())
                } else if (infiniteQueue && state.currentTrack != null) {
                    val more = onProvideInfiniteTracks?.invoke(state.currentTrack).orEmpty()
                        .filter { cand -> queue.none { it.id == cand.id } }
                    if (more.isNotEmpty()) {
                        val expanded = queue + more
                        val firstNewIdx = queue.size
                        shuffleBag.addAll((firstNewIdx + 1 until expanded.size).shuffled())
                        if (state.currentIndex in queue.indices) {
                            playHistoryIndices.add(state.currentIndex)
                        }
                        playTrack(more.first(), expanded, preserveShuffleCycle = true)
                    } else {
                        _snapshot.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                    }
                    return
                } else {
                    _snapshot.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
                    return
                }
            }

            if (shuffleBag.isNotEmpty()) {
                val nextIdx = shuffleBag.removeAt(0)
                if (state.currentIndex in queue.indices) {
                    playHistoryIndices.add(state.currentIndex)
                    if (playHistoryIndices.size > 200) playHistoryIndices.removeAt(0)
                }
                playTrack(queue[nextIdx], queue, preserveShuffleCycle = true)
                return
            }
        }

        val nextIdx = state.currentIndex + 1
        if (nextIdx < queue.size) {
            if (state.currentIndex in queue.indices) {
                playHistoryIndices.add(state.currentIndex)
                if (playHistoryIndices.size > 200) playHistoryIndices.removeAt(0)
            }
            playTrack(queue[nextIdx], queue, preserveShuffleCycle = true)
        } else if (repeatMode == RepeatMode.ALL) {
            if (state.currentIndex in queue.indices) {
                playHistoryIndices.add(state.currentIndex)
            }
            playTrack(queue.first(), queue, preserveShuffleCycle = true)
        } else if (infiniteQueue && state.currentTrack != null) {
            val more = onProvideInfiniteTracks?.invoke(state.currentTrack).orEmpty()
                .filter { cand -> queue.none { it.id == cand.id } }
            if (more.isNotEmpty()) {
                val expanded = queue + more
                playTrack(more.first(), expanded)
            } else {
                _snapshot.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
            }
        } else {
            _snapshot.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
        }
    }

    fun previous() {
        val state = _snapshot.value
        if (state.positionMs > 4000L && state.currentTrack?.isLive != true) {
            seekTo(0L)
            return
        }
        val queue = state.queue
        if (queue.isEmpty()) return
        while (playHistoryIndices.isNotEmpty()) {
            val histIdx = playHistoryIndices.removeAt(playHistoryIndices.lastIndex)
            if (histIdx in queue.indices && histIdx != state.currentIndex) {
                playTrack(queue[histIdx], queue, preserveShuffleCycle = true)
                return
            }
        }
        val prevIdx = if (state.currentIndex - 1 >= 0) state.currentIndex - 1 else queue.lastIndex
        playTrack(queue[prevIdx], queue, preserveShuffleCycle = true)
    }

    private fun handleTrackEnded() {
        val state = _snapshot.value
        if (repeatMode == RepeatMode.ONE) {
            seekTo(0L)
            exoPlayer?.play()
        } else if (shuffleEnabled || state.currentIndex + 1 < state.queue.size || repeatMode == RepeatMode.ALL || infiniteQueue) {
            next()
        } else {
            _snapshot.update { it.copy(isPlaying = false, positionMs = it.durationMs) }
        }
    }

    fun addToQueueNext(track: Track) {
        _snapshot.update { state ->
            val mutable = state.queue.toMutableList()
            val existingIdx = mutable.indexOfFirst { it.id == track.id }
            if (existingIdx >= 0 && existingIdx != state.currentIndex) {
                mutable.removeAt(existingIdx)
            }
            val insertAt = (state.currentIndex + 1).coerceIn(0, mutable.size)
            if (existingIdx != state.currentIndex) mutable.add(insertAt, track)
            state.copy(queue = mutable)
        }
        rebuildShuffleBag()
    }

    fun addToQueueEnd(track: Track) {
        _snapshot.update { state ->
            if (state.queue.any { it.id == track.id }) state
            else state.copy(queue = state.queue + track)
        }
        rebuildShuffleBag()
    }

    fun removeFromQueue(index: Int) {
        _snapshot.update { state ->
            if (index !in state.queue.indices) return@update state
            val mutable = state.queue.toMutableList().apply { removeAt(index) }
            val newIdx = when {
                mutable.isEmpty() -> -1
                index < state.currentIndex -> state.currentIndex - 1
                index == state.currentIndex -> state.currentIndex.coerceAtMost(mutable.lastIndex)
                else -> state.currentIndex
            }
            state.copy(queue = mutable, currentIndex = newIdx)
        }
        rebuildShuffleBag()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        _snapshot.update { state ->
            if (fromIndex !in state.queue.indices || toIndex !in state.queue.indices) return@update state
            val mutable = state.queue.toMutableList()
            val moved = mutable.removeAt(fromIndex)
            mutable.add(toIndex, moved)
            val newCurrent = mutable.indexOfFirst { it.id == state.currentTrack?.id }
            state.copy(queue = mutable, currentIndex = newCurrent)
        }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _snapshot.update { it.copy(sleepTimerEndMs = null) }
            return
        }
        val endMs = System.currentTimeMillis() + minutes * 60_000L
        _snapshot.update { it.copy(sleepTimerEndMs = endMs) }
        sleepJob = scope.launch {
            delay(minutes * 60_000L)
            exoPlayer?.pause()
            _snapshot.update { it.copy(sleepTimerEndMs = null) }
        }
    }

    fun restoreLastTrackSilently(track: Track, defaultQueue: List<Track>) {
        if (_snapshot.value.currentTrack != null) return
        val q = defaultQueue.ifEmpty { listOf(track) }
        val idx = q.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _snapshot.update {
            it.copy(
                currentTrack = track,
                queue = q,
                currentIndex = idx,
                durationMs = (track.durationSec * 1000.0).toLong().coerceAtLeast(0L),
                streamSpecs = buildSpecs(track)
            )
        }
        rebuildShuffleBag()
    }

    private fun startProgressTicker() {
        if (progressJob?.isActive == true) return
        var phase = 0f
        var lastPosMs = -1L
        var lastDurMs = -1L
        var lastPlaying = false
        progressJob = scope.launch {
            while (true) {
                val player = exoPlayer
                val playing = player?.isPlaying == true
                if (playing) {
                    phase += 0.34f
                    val levels = List(24) { i ->
                        val base = 0.28f + 0.42f * abs(sin(phase + i * 0.45f)).toFloat()
                        val jitter = (Random.nextFloat() - 0.5f) * 0.22f
                        (base + jitter).coerceIn(0.10f, 1.0f)
                    }
                    val pos = player?.currentPosition?.coerceAtLeast(0L) ?: _snapshot.value.positionMs
                    val dur = if (player != null && player.duration > 0) player.duration else _snapshot.value.durationMs
                    lastPosMs = pos
                    lastDurMs = dur
                    lastPlaying = true
                    _snapshot.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            isPlaying = true,
                            visualizerLevels = levels
                        )
                    }
                    delay(350L)
                } else {
                    val pos = player?.currentPosition?.coerceAtLeast(0L) ?: _snapshot.value.positionMs
                    val dur = if (player != null && player.duration > 0) player.duration else _snapshot.value.durationMs
                    if (lastPlaying || pos != lastPosMs || dur != lastDurMs) {
                        lastPosMs = pos
                        lastDurMs = dur
                        lastPlaying = false
                        _snapshot.update {
                            it.copy(
                                positionMs = pos,
                                durationMs = dur,
                                isPlaying = false,
                                visualizerLevels = List(24) { 0.08f }
                            )
                        }
                    }
                    delay(1000L)
                }
            }
        }
    }

    private fun buildSpecs(track: Track): AudioStreamSpecs {
        val codec = track.codec?.uppercase()?.ifBlank { "AAC" } ?: when {
            track.audioUrl.endsWith(".flac", true) -> "FLAC"
            track.audioUrl.endsWith(".mp3", true) -> "MP3"
            track.audioUrl.endsWith(".ogg", true) -> "OGG"
            track.audioUrl.endsWith(".wav", true) -> "WAV"
            else -> "AAC"
        }
        val bitrate = track.bitrateKbps ?: if (codec == "FLAC") 1411 else 256
        val sr = track.sampleRateHz ?: 44100
        val lossless = codec == "FLAC" || codec == "WAV" || codec == "ALAC"
        return AudioStreamSpecs(
            codec = codec,
            bitrateKbps = bitrate,
            sampleRateHz = sr,
            bitDepth = if (lossless) 24 else 16,
            channels = "Stereo",
            isLossless = lossless
        )
    }

    fun release() {
        progressJob?.cancel()
        sleepJob?.cancel()
        resolveJob?.cancel()
        effects.release()
        exoPlayer?.release()
        exoPlayer = null
    }
}
