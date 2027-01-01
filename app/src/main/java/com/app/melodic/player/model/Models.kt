package com.app.melodic.player.model

import kotlinx.serialization.Serializable

@Serializable
enum class Language {
    SYSTEM,
    ES,
    EN
}

@Serializable
enum class NavTab(val route: String) {
    HOME("home"),
    SEARCH("search"),
    LIBRARY("library"),
    STREAMING("streaming"),
    SETTINGS("settings")
}

@Serializable
enum class PlatformId(val id: String, val label: String) {
    YOUTUBE("youtube", "YouTube Music"),
    METROLIST("metrolist", "Metrolist"),
    VK("vk", "VK Music"),
    YANDEX("yandex", "Yandex"),
    LOCAL("local", "Local"),
    RADIO("radio", "Radio"),
    NAVIDROME("navidrome", "Navidrome"),
    SUBSONIC("subsonic", "Subsonic"),
    OPENSUBSONIC("opensubsonic", "OpenSubsonic"),
    MONOCHROME("monochrome", "Monochrome"),
    AIRSONIC("airsonic", "Airsonic"),
    JELLYFIN("jellyfin", "Jellyfin"),
    PLEX("plex", "Plex"),
    FUNKWHALE("funkwhale", "Funkwhale"),
    AMPACHE("ampache", "Ampache"),
    RADIO_BROWSER("radio_browser", "Radio Browser"),
    INTERNET_ARCHIVE("internet_archive", "Internet Archive"),
    CUSTOM_M3U("custom_m3u", "M3U / URL"),
    SPOTIFY("spotify", "Spotify"),
    DEEZER("deezer", "Deezer"),
    SOUNDCLOUD("soundcloud", "SoundCloud");

    companion object {
        fun fromId(value: String?): PlatformId =
            entries.firstOrNull { it.id.equals(value, ignoreCase = true) } ?: LOCAL
    }
}

@Serializable
enum class LibrarySubtab {
    HUB,
    SONGS,
    ARTISTS,
    SUBSCRIPTIONS,
    FAVORITES,
    ALBUMS,
    PLAYLISTS,
    FOLDERS,
    GENRES,
    EXPLORER,
    RADIO,
    IMPORT
}

@Serializable
enum class SearchChip {
    ALL,
    CHANNELS,
    ARTISTS,
    ALBUMS,
    TRACKS,
    PLAYLISTS
}

@Serializable
enum class SortMode {
    RECENT,
    ALPHA,
    COUNT
}

@Serializable
enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

@Serializable
enum class PlayerLayout(val id: String, val labelEn: String, val labelEs: String) {
    STANDARD("standard", "Standard", "Estándar"),
    VINYL("vinyl", "Vinyl Disc", "Vinilo"),
    BIG("big", "Big Cover", "Portada grande")
}

@Serializable
enum class PlayerBackground(val id: String, val labelEn: String, val labelEs: String) {
    NONE("none", "Obsidian", "Obsidiana"),
    TINT("tint", "Accent Tint", "Tinte de acento"),
    UNIFIED("unified", "Unified Gradient", "Degradado unificado"),
    COVER("cover", "Blurred Cover", "Portada difuminada"),
    COLOR("color", "Dynamic Color", "Color dinámico")
}

@Serializable
enum class PlayerSliderStyle(val id: String, val labelEn: String, val labelEs: String) {
    CAPSULE("capsule", "Capsule", "Cápsula"),
    MATERIAL("material", "Material 3", "Material 3"),
    WAVY("wavy", "Wavy Flow", "Onda fluida"),
    SQUIGGLY("squiggly", "Squiggly", "Serpenteante"),
    SLIM("slim", "Minimal Slim", "Minimalista"),
    NEON_GLOW("neon_glow", "Neon Glow", "Brillo neón"),
    GRADIENT_FLOW("gradient_flow", "Gradient Flow", "Flujo degradado"),
    STAR_COSMIC("star_cosmic", "Star Cosmic", "Cósmico estelar"),
    LIQUID_LAVA("liquid_lava", "Liquid Lava", "Lava líquida"),
    AUDIO_VISUALIZER("audio_visualizer", "Audio Bars", "Barras de audio"),
    RETRO_DOT_MATRIX("retro_dot_matrix", "Dot Matrix", "Matriz de puntos"),
    VINYL_GROOVE("vinyl_groove", "Vinyl Groove", "Surco de vinilo"),
    CYBER_BEAM("cyber_beam", "Cyber Beam", "Haz cibernético")
}

@Serializable
enum class MiniPlayerBgStyle(val id: String, val labelEn: String, val labelEs: String) {
    FOLLOW_THEME("follow_theme", "Follow Theme", "Seguir tema"),
    TRANSPARENT("transparent", "Glass", "Cristal"),
    BLUR("blur", "Blurred Cover", "Portada difusa"),
    GRADIENT("gradient", "Accent Gradient", "Degradado"),
    PURE_BLACK("pure_black", "Pure Black", "Negro puro")
}

@Serializable
enum class EqPresetId(val id: String, val labelEn: String, val labelEs: String) {
    FLAT("flat", "Flat", "Plano"),
    BASS("bass", "Bass Boost", "Graves"),
    POP("pop", "Pop", "Pop"),
    ROCK("rock", "Rock", "Rock"),
    ELECTRONIC("electronic", "Electronic", "Electrónica"),
    VOCAL("vocal", "Vocal", "Vocal"),
    JAZZ("jazz", "Jazz", "Jazz"),
    CUSTOM("custom", "Custom", "Personalizado")
}

@Serializable
enum class HomeSourceFilter {
    ALL,
    LOCAL,
    NETWORK
}

@Serializable
enum class StreamingPluginId(val id: String) {
    NAVIDROME("navidrome"),
    SUBSONIC("subsonic"),
    OPENSUBSONIC("opensubsonic"),
    MONOCHROME("monochrome"),
    AIRSONIC("airsonic"),
    JELLYFIN("jellyfin"),
    PLEX("plex"),
    FUNKWHALE("funkwhale"),
    AMPACHE("ampache"),
    RADIO_BROWSER("radio_browser"),
    INTERNET_ARCHIVE("internet_archive"),
    CUSTOM_M3U("custom_m3u"),
    YOUTUBE_MUSIC("youtube_music"),
    METROFUSE("metrofuse"),
    SPOTIFY("spotify"),
    DEEZER("deezer"),
    SOUNDCLOUD("soundcloud"),
    VK_MUSIC("vk_music"),
    YANDEX_MUSIC("yandex_music")
}

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val genre: String = "",
    val year: Int? = null,
    val durationSec: Double = 0.0,
    val coverUrl: String = "",
    val audioUrl: String = "",
    val youtubeId: String? = null,
    val platform: String = PlatformId.LOCAL.id,
    val isLive: Boolean = false,
    val isVideo: Boolean = false,
    val folderPath: String? = null,
    val fileSizeBytes: Long? = null,
    val bitrateKbps: Int? = null,
    val sampleRateHz: Int? = null,
    val codec: String? = null,
    val bpm: Int? = null,
    val playCount: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long = 0L,
    val pluginId: String? = null,
    val lyricsHint: String? = null,
    val mimeType: String? = null
) {
    val isLocal: Boolean
        get() = platform == PlatformId.LOCAL.id ||
            audioUrl.startsWith("content://") ||
            audioUrl.startsWith("file://")

    val albumKey: String
        get() = "${album.trim().lowercase()}|${artist.trim().lowercase()}"

    val stableDurationSec: Double
        get() = if (durationSec > 0.0) durationSec else 0.0
}

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val description: String = "",
    val coverUrl: String = "",
    val trackIds: List<String> = emptyList(),
    val isSystem: Boolean = false,
    val isImported: Boolean = false,
    val sourceUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class ImportedArtist(
    val id: String,
    val name: String,
    val handle: String = "",
    val avatarUrl: String = "",
    val platform: String = PlatformId.YOUTUBE.id,
    val subscriberCount: String = "",
    val sourceUrl: String = "",
    val addedAt: Long = System.currentTimeMillis()
)

@Serializable
data class RegisteredFolder(
    val id: String,
    val name: String,
    val uriString: String,
    val trackCount: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
)

@Serializable
data class UserProfile(
    val name: String = "Melodic Listener",
    val handle: String = "@melodic",
    val bio: String = "",
    val tags: List<String> = listOf("Electronic", "Lo-Fi", "Hi-Fi"),
    val avatarUrl: String = ""
)

@Serializable
data class SpeedDialItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val kind: String, // "track" | "playlist" | "album" | "artist" | "radio"
    val targetId: String
)

@Serializable
data class OnlineCollectionHit(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: String, // "channel" | "playlist"
    val coverUrl: String = "",
    val sourceUrl: String
)

@Serializable
data class StreamingPluginEntry(
    val id: String,
    val pluginType: String,
    val name: String,
    val serverUrl: String = "",
    val username: String = "",
    val passwordOrToken: String = "",
    val enabled: Boolean = true,
    val lastSyncedAt: Long = 0L,
    val trackCount: Int = 0,
    val statusMessage: String = ""
)

@Serializable
data class NetworkStorageEntry(
    val id: String,
    val name: String,
    val protocol: String, // "WebDAV" | "SMB" | "FTP" | "SFTP"
    val host: String,
    val port: Int = 443,
    val path: String = "/",
    val username: String = "",
    val enabled: Boolean = true,
    val addedAt: Long = System.currentTimeMillis()
)

@Serializable
data class LyricLine(
    val timeSec: Double,
    val text: String
)

@Serializable
data class LyricsResult(
    val trackId: String,
    val plainLyrics: String = "",
    val syncedLines: List<LyricLine> = emptyList(),
    val source: String = "none", // "custom" | "lrclib" | "embedded" | "none"
    val rawLrc: String = ""
)

@Serializable
data class AudioStreamSpecs(
    val codec: String = "AAC",
    val bitrateKbps: Int = 256,
    val sampleRateHz: Int = 44100,
    val bitDepth: Int = 16,
    val channels: String = "Stereo",
    val isLossless: Boolean = false
)

@Serializable
data class AudioEngineSettings(
    val eqEnabled: Boolean = false,
    val eqBandCount: Int = 10, // 5, 10, 16, 32
    val eqPreset: EqPresetId = EqPresetId.FLAT,
    val eqGainsDb: List<Float> = List(32) { 0f },
    val preampDb: Float = 0f,
    val bassBoostStrength: Int = 0, // 0..1000
    val virtualizerStrength: Int = 0, // 0..1000
    val loudnessGainMb: Int = 0, // 0..1200
    val monoAudio: Boolean = false,
    val crossfadeSec: Int = 0,
    val gaplessEnabled: Boolean = true,
    val autoVolumeLeveling: Boolean = false
)

@Serializable
data class AppSettings(
    val language: Language = Language.SYSTEM,
    val accentHex: String = "#F59E0B",
    val playerLayout: PlayerLayout = PlayerLayout.STANDARD,
    val playerBackground: PlayerBackground = PlayerBackground.UNIFIED,
    val sliderStyle: PlayerSliderStyle = PlayerSliderStyle.CAPSULE,
    val miniPlayerBgStyle: MiniPlayerBgStyle = MiniPlayerBgStyle.FOLLOW_THEME,
    val miniPlayerCapsule: Boolean = true,
    val visualizerEnabled: Boolean = true,
    val uiScale: Float = 1.0f,
    val reduceEffects: Boolean = false,
    val showPlatformTag: Boolean = true,
    val showSpeedDial: Boolean = true,
    val speedDialColumns: Int = 3,
    val continueQueueOnRestart: Boolean = true,
    val infiniteQueue: Boolean = true,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val playbackSpeed: Float = 1.0f,
    val lyricsFontSizeSp: Int = 20,
    val lyricsOffsetMs: Int = 0,
    val autoFetchLyrics: Boolean = true,
    val profile: UserProfile = UserProfile(),
    val tasteGenres: List<String> = listOf("Melodic Techno", "House", "Indie"),
    val enabledPlatforms: List<String> = listOf(
        PlatformId.YOUTUBE.id,
        PlatformId.LOCAL.id,
        PlatformId.RADIO.id,
        PlatformId.VK.id,
        PlatformId.YANDEX.id
    ),
    val dlnaEnabled: Boolean = false,
    val castEnabled: Boolean = false,
    val youtubeEnabled: Boolean = true,
    val pipedFallbackEnabled: Boolean = true,
    val pipedInstanceUrl: String = "https://pipedapi.kavin.rocks",
    val metrofuseEndpoint: String = "",
    val innertubeEnabled: Boolean = true,
    val audio: AudioEngineSettings = AudioEngineSettings()
)

@Serializable
data class RemoteCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: String, // "playlist" | "album" | "artist" | "folder" | "genre" | "favorites" | "mix" | "radio"
    val coverUrl: String = "",
    val tracks: List<Track> = emptyList(),
    val description: String = "",
    val isEditablePlaylist: Boolean = false,
    val playlistId: String? = null,
    val sourceUrl: String = ""
)

@Serializable
data class BackupPayload(
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val settings: AppSettings,
    val playlists: List<Playlist>,
    val likedTrackIds: List<String>,
    val subscriptions: List<ImportedArtist>,
    val streamingPlugins: List<StreamingPluginEntry>,
    val customTracks: List<Track>
)

@Serializable
data class StreamingCatalogDef(
    val id: String,
    val name: String,
    val category: String,
    val descEn: String,
    val descEs: String,
    val defaultUrl: String = "",
    val requiresAuth: Boolean = false,
    val tokenOnly: Boolean = false,
    val isOpenSource: Boolean = true,
    val accentHex: String = "#F59E0B"
)

data class PlayerSnapshot(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val audioSessionId: Int = 0,
    val errorMessage: String? = null,
    val streamSpecs: AudioStreamSpecs = AudioStreamSpecs(),
    val sleepTimerEndMs: Long? = null,
    val visualizerLevels: List<Float> = List(24) { 0.08f }
)
