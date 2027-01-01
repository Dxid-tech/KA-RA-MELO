package com.app.melodic.player.data

import com.app.melodic.player.R
import com.app.melodic.player.model.EqPresetId
import com.app.melodic.player.model.PlatformId
import com.app.melodic.player.model.StreamingCatalogDef
import com.app.melodic.player.model.StreamingPluginId
import com.app.melodic.player.model.Track

object CatalogData {

    val RES_COVER_MAP: Map<String, Int> = mapOf(
        "res://img_hero_midnight_studio" to R.drawable.img_hero_midnight_studio,
        "res://img_cover_neon_synth" to R.drawable.img_cover_neon_synth,
        "res://img_cover_velvet_echo" to R.drawable.img_cover_velvet_echo,
        "res://img_cover_lofi_rain" to R.drawable.img_cover_lofi_rain,
        "res://img_cover_groove_radio" to R.drawable.img_cover_groove_radio,
        "res://img_melodic_logo_hd" to R.drawable.img_melodic_logo_hd,
        "res://img_melodic_logo_mini" to R.drawable.img_melodic_logo_mini
    )

    val GENRE_FILTERS: List<String> = listOf(
        "Dark",
        "Techno",
        "Tech",
        "Melodic Techno",
        "Progressive",
        "Deep",
        "House",
        "Indie",
        "Pop",
        "Rock",
        "Heavy Metal",
        "Rap",
        "Flamenco",
        "Remember"
    )

    val THEME_SWATCHES: List<String> = listOf(
        "#F59E0B",
        "#7CCBF0",
        "#B8CBD4",
        "#C4C1F0",
        "#0E5F76",
        "#4F626A",
        "#56527E",
        "#FFFFFF",
        "#1DB954",
        "#FB7185",
        "#EAB308",
        "#F97316",
        "#EF4444",
        "#EC4899",
        "#D946EF",
        "#A855F7",
        "#818CF8",
        "#3B82F6",
        "#38BDF8",
        "#06B6D4",
        "#2DD4BF",
        "#10B981",
        "#84CC16"
    )

    val EQ_FREQUENCIES: List<Float> = listOf(
        20f, 25f, 31.5f, 40f, 50f, 63f, 80f, 100f,
        125f, 160f, 200f, 250f, 315f, 400f, 500f, 630f,
        800f, 1000f, 1250f, 1600f, 2000f, 2500f, 3150f, 4000f,
        5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 18000f, 20000f
    )

    fun formatFrequency(hz: Float): String {
        return when {
            hz >= 1000f -> {
                val khz = hz / 1000f
                if (khz % 1f == 0f) "${khz.toInt()}k" else String.format("%.1fk", khz)
            }
            hz % 1f == 0f -> hz.toInt().toString()
            else -> String.format("%.1f", hz)
        }
    }

    val EQ_PRESETS: Map<EqPresetId, List<Float>> = mapOf(
        EqPresetId.FLAT to List(32) { 0f },
        EqPresetId.BASS to listOf(
            6.5f, 6.5f, 6f, 5.5f, 5f, 4.5f, 4f, 3.5f,
            2.5f, 1.5f, 1f, 0.5f, 0f, -0.5f, -1f, -1f,
            -0.5f, 0f, 0f, 0f, 0f, 0f, 0f, -0.5f,
            -0.5f, -1f, -1f, -1.5f, -1.5f, -2f, -2f, -2f
        ),
        EqPresetId.POP to listOf(
            -1.5f, -1f, -0.5f, 0f, 0.5f, 1.5f, 2f, 2.5f,
            2f, 1.5f, 0.5f, 0f, 0f, 0.5f, 1.5f, 2.5f,
            3f, 3.5f, 4f, 3.5f, 3f, 2.5f, 2f, 1.5f,
            1.5f, 2f, 2f, 1.5f, 1f, 0f, -0.5f, -1f
        ),
        EqPresetId.ROCK to listOf(
            4.5f, 5f, 5f, 4.5f, 4f, 3.5f, 3f, 2.5f,
            1.5f, 0.5f, 0f, -0.5f, -1.5f, -1.5f, -1.5f, -1f,
            -0.5f, 0f, 0.5f, 1.5f, 2.5f, 3f, 3.5f, 4f,
            4.5f, 4.5f, 4f, 3.5f, 3f, 2.5f, 2f, 1.5f
        ),
        EqPresetId.ELECTRONIC to listOf(
            6f, 6.5f, 6.5f, 6f, 5f, 4f, 3f, 2f,
            1f, 0f, -0.5f, -1f, -1f, -1f, -0.5f, 0f,
            0f, 0.5f, 1f, 1.5f, 2f, 2.5f, 3f, 3.5f,
            4f, 4.5f, 4.5f, 4f, 3.5f, 3f, 2.5f, 2f
        ),
        EqPresetId.VOCAL to listOf(
            -3.5f, -3f, -2.5f, -2f, -1.5f, -1f, -0.5f, 0f,
            0.5f, 1f, 1.5f, 2f, 2.5f, 3f, 3.5f, 4f,
            4.5f, 5f, 5.5f, 5f, 4.5f, 3.5f, 2.5f, 1.5f,
            0.5f, -0.5f, -1f, -1f, -0.5f, 0f, 0f, -0.5f
        ),
        EqPresetId.JAZZ to listOf(
            2f, 2.5f, 3f, 3f, 2.5f, 2.5f, 2f, 2f,
            1.5f, 1f, 0.5f, 0.5f, 0.5f, 1f, 1.5f, 1.5f,
            1f, 0.5f, 0.5f, 1f, 1.5f, 2f, 2.5f, 3f,
            3f, 3f, 2.5f, 2f, 1.5f, 1f, 0.5f, 0.5f
        ),
        EqPresetId.CUSTOM to List(32) { 0f }
    )

    val BUNDLED_TRACKS: List<Track> = listOf(
        // Radio live stations (directly playable)
        Track(
            id = "radio_nightride",
            title = "Nightride FM · Synthwave 24/7",
            artist = "Nightride Radio",
            album = "Live Broadcast",
            genre = "Melodic Techno",
            durationSec = 0.0,
            coverUrl = "res://img_cover_neon_synth",
            audioUrl = "https://stream.nightride.fm/nightride.mp3",
            platform = PlatformId.RADIO.id,
            isLive = true,
            codec = "MP3",
            bitrateKbps = 192,
            sampleRateHz = 44100
        ),
        Track(
            id = "radio_lofi_girl",
            title = "Lofi Beats to Relax / Study",
            artist = "Zeno Lo-Fi Stream",
            album = "Live Broadcast",
            genre = "Indie",
            durationSec = 0.0,
            coverUrl = "res://img_cover_lofi_rain",
            audioUrl = "https://stream.zeno.fm/f3wvbbqmdg8uv",
            platform = PlatformId.RADIO.id,
            isLive = true,
            codec = "AAC",
            bitrateKbps = 128,
            sampleRateHz = 44100
        ),
        Track(
            id = "radio_chillsynth",
            title = "Chillsynth · Ambient Nights",
            artist = "Nightride Chillsynth",
            album = "Live Broadcast",
            genre = "Deep",
            durationSec = 0.0,
            coverUrl = "res://img_cover_groove_radio",
            audioUrl = "https://stream.nightride.fm/chillsynth.mp3",
            platform = PlatformId.RADIO.id,
            isLive = true,
            codec = "MP3",
            bitrateKbps = 192,
            sampleRateHz = 44100
        ),
        // YouTube Music catalog entries (resolved on play via JioSaavn/Audius/iTunes)
        Track(
            id = "yt_blinding",
            title = "Blinding Lights",
            artist = "The Weeknd",
            album = "After Hours",
            genre = "Pop",
            year = 2020,
            durationSec = 200.0,
            coverUrl = "res://img_hero_midnight_studio",
            youtubeId = "4NRXx6U8ABQ",
            platform = PlatformId.YOUTUBE.id,
            codec = "OPUS",
            bitrateKbps = 160
        ),
        Track(
            id = "yt_midnight_city",
            title = "Midnight City",
            artist = "M83",
            album = "Hurry Up, We're Dreaming",
            genre = "Indie",
            year = 2011,
            durationSec = 243.0,
            coverUrl = "res://img_cover_neon_synth",
            youtubeId = "dX3k_QDnzHE",
            platform = PlatformId.YOUTUBE.id,
            codec = "OPUS",
            bitrateKbps = 160
        ),
        Track(
            id = "yt_get_lucky",
            title = "Get Lucky",
            artist = "Daft Punk",
            album = "Random Access Memories",
            genre = "House",
            year = 2013,
            durationSec = 248.0,
            coverUrl = "res://img_cover_groove_radio",
            youtubeId = "5NV6Rdv1a3I",
            platform = PlatformId.YOUTUBE.id,
            codec = "AAC",
            bitrateKbps = 256
        ),
        Track(
            id = "yt_starboy",
            title = "Starboy",
            artist = "The Weeknd",
            album = "Starboy",
            genre = "Pop",
            year = 2016,
            durationSec = 230.0,
            coverUrl = "res://img_cover_velvet_echo",
            youtubeId = "34Na4j8AVgA",
            platform = PlatformId.YOUTUBE.id,
            codec = "AAC",
            bitrateKbps = 256
        ),
        Track(
            id = "yt_resonance",
            title = "Resonance",
            artist = "HOME",
            album = "Odyssey",
            genre = "Progressive",
            year = 2014,
            durationSec = 212.0,
            coverUrl = "res://img_cover_neon_synth",
            youtubeId = "8GW6sLrK40k",
            platform = PlatformId.YOUTUBE.id,
            codec = "OPUS",
            bitrateKbps = 160
        ),
        Track(
            id = "yt_nightcall",
            title = "Nightcall",
            artist = "Kavinsky",
            album = "OutRun",
            genre = "Dark",
            year = 2010,
            durationSec = 258.0,
            coverUrl = "res://img_hero_midnight_studio",
            youtubeId = "MV_3Dpw-BRY",
            platform = PlatformId.YOUTUBE.id,
            codec = "AAC",
            bitrateKbps = 256
        ),
        // VK / Yandex demo audio tracks (direct MP3)
        Track(
            id = "vk_echo_pulse",
            title = "Echo Pulse",
            artist = "SoundHelix Collective",
            album = "Midnight Sessions",
            genre = "Techno",
            year = 2024,
            durationSec = 372.0,
            coverUrl = "res://img_cover_velvet_echo",
            audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
            platform = PlatformId.VK.id,
            codec = "MP3",
            bitrateKbps = 320,
            sampleRateHz = 44100
        ),
        Track(
            id = "vk_velvet_horizon",
            title = "Velvet Horizon",
            artist = "Solaris Drift",
            album = "Nocturne Tape",
            genre = "Deep",
            year = 2024,
            durationSec = 425.0,
            coverUrl = "res://img_cover_lofi_rain",
            audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
            platform = PlatformId.VK.id,
            codec = "MP3",
            bitrateKbps = 320,
            sampleRateHz = 44100
        ),
        Track(
            id = "vk_cobalt_drive",
            title = "Cobalt Drive",
            artist = "Kinetik Lab",
            album = "Afterglow",
            genre = "Tech",
            year = 2025,
            durationSec = 344.0,
            coverUrl = "res://img_cover_groove_radio",
            audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
            platform = PlatformId.VK.id,
            codec = "MP3",
            bitrateKbps = 320,
            sampleRateHz = 44100
        ),
        Track(
            id = "ya_horizon_glow",
            title = "Horizon Glow",
            artist = "Nordic Wave",
            album = "Amber Frequencies",
            genre = "Melodic Techno",
            year = 2025,
            durationSec = 302.0,
            coverUrl = "res://img_hero_midnight_studio",
            audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
            platform = PlatformId.YANDEX.id,
            codec = "MP3",
            bitrateKbps = 256,
            sampleRateHz = 44100
        ),
        Track(
            id = "ya_amber_rain",
            title = "Amber Rain",
            artist = "Kairo Dusk",
            album = "Quiet Hours",
            genre = "House",
            year = 2024,
            durationSec = 353.0,
            coverUrl = "res://img_cover_lofi_rain",
            audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3",
            platform = PlatformId.YANDEX.id,
            codec = "MP3",
            bitrateKbps = 256,
            sampleRateHz = 44100
        ),
        Track(
            id = "ya_glass_cathedral",
            title = "Glass Cathedral",
            artist = "Mira Sol",
            album = "Analog Echo",
            genre = "Progressive",
            year = 2025,
            durationSec = 398.0,
            coverUrl = "res://img_cover_velvet_echo",
            audioUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-10.mp3",
            platform = PlatformId.YANDEX.id,
            codec = "MP3",
            bitrateKbps = 320,
            sampleRateHz = 44100
        )
    )

    val STREAMING_CATALOG: List<StreamingCatalogDef> = listOf(
        StreamingCatalogDef(
            id = StreamingPluginId.YOUTUBE_MUSIC.id,
            name = "YouTube Music",
            category = "Cloud",
            descEn = "Sync your liked songs and history. Token: paste your music.youtube.com cookie. Leave empty for public charts.",
            descEs = "Sincroniza tus me gusta e historial. Token: pega la cookie de music.youtube.com. Vacío para listas públicas.",
            defaultUrl = "https://music.youtube.com",
            requiresAuth = true,
            tokenOnly = true,
            accentHex = "#FF0033"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.SPOTIFY.id,
            name = "Spotify",
            category = "Cloud",
            descEn = "Import your liked songs with an access token. Playback uses matching full tracks.",
            descEs = "Importa tus canciones guardadas con un token de acceso. Se reproduce con la versión completa equivalente.",
            requiresAuth = true,
            tokenOnly = true,
            accentHex = "#1DB954"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.DEEZER.id,
            name = "Deezer",
            category = "Cloud",
            descEn = "Your Deezer favorites with an access token. Empty token loads public charts.",
            descEs = "Tus favoritos de Deezer con token de acceso. Sin token carga los éxitos públicos.",
            requiresAuth = true,
            tokenOnly = true,
            accentHex = "#A238FF"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.SOUNDCLOUD.id,
            name = "SoundCloud",
            category = "Cloud",
            descEn = "Your SoundCloud likes with an OAuth token. Empty token loads trending.",
            descEs = "Tus me gusta de SoundCloud con token OAuth. Sin token carga tendencias.",
            requiresAuth = true,
            tokenOnly = true,
            accentHex = "#FF5500"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.VK_MUSIC.id,
            name = "VK Music",
            category = "Cloud",
            descEn = "Your VK audio library with an access token.",
            descEs = "Tu biblioteca de audio de VK con token de acceso.",
            requiresAuth = true,
            tokenOnly = true,
            accentHex = "#0077FF"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.YANDEX_MUSIC.id,
            name = "Yandex Music",
            category = "Cloud",
            descEn = "Your Yandex Music likes with an OAuth token.",
            descEs = "Tus me gusta de Yandex Music con token OAuth.",
            requiresAuth = true,
            tokenOnly = true,
            accentHex = "#FFCC00"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.METROFUSE.id,
            name = "MetroFuse",
            category = "Cloud",
            descEn = "Connect your MetroFuse endpoint. Token: API token (optional).",
            descEs = "Conecta tu servidor MetroFuse. Token API (opcional).",
            requiresAuth = true,
            accentHex = "#8B5CF6"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.RADIO_BROWSER.id,
            name = "Radio Browser",
            category = "Radio",
            descEn = "Global community directory with 30,000+ free internet radio stations.",
            descEs = "Directorio comunitario global con más de 30.000 emisoras de radio online.",
            defaultUrl = "https://de1.api.radio-browser.info",
            requiresAuth = false,
            accentHex = "#38BDF8"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.INTERNET_ARCHIVE.id,
            name = "Internet Archive",
            category = "Open Audio",
            descEn = "Stream free concerts, netlabels, podcasts, and public domain recordings.",
            descEs = "Escucha conciertos, sellos libres, podcasts y grabaciones de dominio público.",
            defaultUrl = "https://archive.org",
            requiresAuth = false,
            accentHex = "#F59E0B"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.NAVIDROME.id,
            name = "Navidrome",
            category = "Self-Hosted",
            descEn = "Modern Subsonic-compatible music server for your personal FLAC/MP3 library.",
            descEs = "Servidor de música moderno compatible con Subsonic para tu biblioteca personal.",
            defaultUrl = "https://demo.navidrome.org",
            requiresAuth = true,
            accentHex = "#818CF8"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.SUBSONIC.id,
            name = "Subsonic / SBB",
            category = "Self-Hosted",
            descEn = "Connect to any classic Subsonic server using REST API v1.16.",
            descEs = "Conéctate a cualquier servidor Subsonic clásico usando la API REST v1.16.",
            requiresAuth = true,
            accentHex = "#10B981"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.OPENSUBSONIC.id,
            name = "OpenSubsonic",
            category = "Self-Hosted",
            descEn = "Open-spec successor with richer metadata, lyrics, and hi-res streaming.",
            descEs = "Estándar abierto con metadatos enriquecidos, letras y audio de alta resolución.",
            requiresAuth = true,
            accentHex = "#2DD4BF"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.MONOCHROME.id,
            name = "Monochrome",
            category = "Hi-Fi",
            descEn = "Lightweight music API & Subsonic-style endpoint for clean streaming.",
            descEs = "API de música ligera para streaming limpio de alta calidad.",
            requiresAuth = false,
            accentHex = "#B8CBD4"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.AIRSONIC.id,
            name = "Airsonic",
            category = "Self-Hosted",
            descEn = "Free community media streamer with smart playlists and transcoding.",
            descEs = "Servidor comunitario libre con listas inteligentes y transcodificación.",
            requiresAuth = true,
            accentHex = "#06B6D4"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.JELLYFIN.id,
            name = "Jellyfin",
            category = "Self-Hosted",
            descEn = "Stream audio libraries directly from your Jellyfin server with API token.",
            descEs = "Reproduce tu biblioteca de audio desde tu servidor Jellyfin con token API.",
            requiresAuth = true,
            accentHex = "#A855F7"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.PLEX.id,
            name = "Plex",
            category = "Self-Hosted",
            descEn = "Sync tracks from your Plex Media Server using X-Plex-Token.",
            descEs = "Sincroniza canciones desde tu servidor Plex usando X-Plex-Token.",
            requiresAuth = true,
            accentHex = "#EAB308"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.FUNKWHALE.id,
            name = "Funkwhale",
            category = "Federated",
            descEn = "Decentralized, privacy-friendly audio platform powered by ActivityPub.",
            descEs = "Plataforma de audio descentralizada basada en ActivityPub.",
            requiresAuth = false,
            accentHex = "#EC4899"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.AMPACHE.id,
            name = "Ampache",
            category = "Self-Hosted",
            descEn = "Open-source web audio server supporting Subsonic API endpoints.",
            descEs = "Servidor web de audio libre compatible con la API Subsonic.",
            requiresAuth = true,
            accentHex = "#F97316"
        ),
        StreamingCatalogDef(
            id = StreamingPluginId.CUSTOM_M3U.id,
            name = "M3U / Playlist URL",
            category = "Import",
            descEn = "Load live IPTV/radio channels or track lists from any M3U/M3U8 URL.",
            descEs = "Carga emisoras de radio o listas de pistas desde cualquier URL M3U/M3U8.",
            requiresAuth = false,
            accentHex = "#FB7185"
        )
    )
}
