package com.app.melodic.player.data

import com.app.melodic.player.model.Language
import java.util.Locale

data class MelodicStrings(
    val isEs: Boolean,
    // Navigation
    val navHome: String = if (isEs) "Inicio" else "Home",
    val navSearch: String = if (isEs) "Buscar" else "Search",
    val navLibrary: String = if (isEs) "Biblioteca" else "Library",
    val navStreaming: String = if (isEs) "Streaming" else "Streaming",
    val navSettings: String = if (isEs) "Ajustes" else "Settings",
    // Home
    val filterAll: String = if (isEs) "Todo" else "All",
    val filterLocal: String = if (isEs) "Local" else "Local",
    val filterNetwork: String = if (isEs) "Red" else "Network",
    val speedDial: String = if (isEs) "Acceso rápido" else "Speed dial",
    val dailyMixes: String = if (isEs) "Mixes diarios" else "Daily mixes",
    val quickPicks: String = if (isEs) "Selección rápida" else "Quick picks",
    val recentlyPlayed: String = if (isEs) "Escuchado recientemente" else "Recently played",
    val recentlyAdded: String = if (isEs) "Añadido recientemente" else "Recently added",
    val mostPlayed: String = if (isEs) "Más escuchado" else "Most played",
    val liveStations: String = if (isEs) "Emisoras en directo" else "Live stations",
    val themedMixes: String = if (isEs) "Mixes temáticos" else "Themed mixes",
    val smartMix: String = if (isEs) "Mix inteligente" else "Smart mix",
    val playNow: String = if (isEs) "Reproducir" else "Play",
    val shufflePlay: String = if (isEs) "Aleatorio" else "Shuffle",
    val radio: String = if (isEs) "Radio" else "Radio",
    val seeAll: String = if (isEs) "Ver todo" else "See all",
    // Search
    val searchPlaceholder: String = if (isEs) "Canciones, artistas, álbumes o URL..." else "Songs, artists, albums, or URL...",
    val recentSearches: String = if (isEs) "Búsquedas recientes" else "Recent searches",
    val clearAll: String = if (isEs) "Borrar todo" else "Clear all",
    val chipAll: String = if (isEs) "Todo" else "All",
    val chipChannels: String = if (isEs) "Canales" else "Channels",
    val chipArtists: String = if (isEs) "Artistas" else "Artists",
    val chipAlbums: String = if (isEs) "Álbumes" else "Albums",
    val chipTracks: String = if (isEs) "Canciones" else "Tracks",
    val chipPlaylists: String = if (isEs) "Listas" else "Playlists",
    val searchingOnline: String = if (isEs) "Buscando en vivo..." else "Searching online...",
    val noResults: String = if (isEs) "Sin resultados" else "No results found",
    val importFromUrl: String = if (isEs) "Importar desde URL" else "Import from URL",
    // Library
    val tracks: String = if (isEs) "Canciones" else "Tracks",
    val artists: String = if (isEs) "Artistas" else "Artists",
    val albums: String = if (isEs) "Álbumes" else "Albums",
    val playlists: String = if (isEs) "Listas" else "Playlists",
    val favorites: String = if (isEs) "Favoritos" else "Favorites",
    val folders: String = if (isEs) "Carpetas" else "Folders",
    val genres: String = if (isEs) "Géneros" else "Genres",
    val subscriptions: String = if (isEs) "Suscripciones" else "Subscriptions",
    val explorer: String = if (isEs) "Explorador" else "Explorer",
    val scanDevice: String = if (isEs) "Escanear dispositivo" else "Scan device",
    val importFiles: String = if (isEs) "Importar archivos" else "Import files",
    val importFolder: String = if (isEs) "Añadir carpeta" else "Add folder",
    val newPlaylist: String = if (isEs) "Nueva lista" else "New playlist",
    val findDuplicates: String = if (isEs) "Buscar duplicados" else "Find duplicates",
    val sortRecent: String = if (isEs) "Reciente" else "Recent",
    val sortAlpha: String = if (isEs) "A–Z" else "A–Z",
    val sortCount: String = if (isEs) "Más reproducido" else "Most played",
    // Streaming
    val pluginCatalog: String = if (isEs) "Catálogo de plugins" else "Plugin catalog",
    val installedPlugins: String = if (isEs) "Plugins instalados" else "Installed plugins",
    val networkStorage: String = if (isEs) "Almacenamiento en red" else "Network storage",
    val syncNow: String = if (isEs) "Sincronizar" else "Sync",
    val connectPlugin: String = if (isEs) "Conectar" else "Connect",
    val addStreamUrl: String = if (isEs) "Añadir URL de stream" else "Add stream URL",
    // Player
    val nowPlaying: String = if (isEs) "Reproduciendo" else "Now playing",
    val lyrics: String = if (isEs) "Letras" else "Lyrics",
    val queue: String = if (isEs) "Cola" else "Queue",
    val equalizer: String = if (isEs) "Ecualizador" else "Equalizer",
    val sleepTimer: String = if (isEs) "Temporizador" else "Sleep timer",
    val shareCard: String = if (isEs) "Compartir" else "Share",
    val addToPlaylist: String = if (isEs) "Añadir a lista" else "Add to playlist",
    val editTrack: String = if (isEs) "Editar detalles" else "Edit details",
    val sliderStyle: String = if (isEs) "Estilo de barra" else "Slider style",
    val liveLabel: String = if (isEs) "EN DIRECTO" else "LIVE",
    val loadingLyrics: String = if (isEs) "Buscando letra..." else "Fetching lyrics...",
    val noLyricsFound: String = if (isEs) "No se encontró letra para esta canción" else "No lyrics found for this track",
    val editLyrics: String = if (isEs) "Editar letra" else "Edit lyrics",
    val fetchLyrics: String = if (isEs) "Buscar online" else "Fetch online",
    // Settings
    val searchSettings: String = if (isEs) "Buscar ajustes..." else "Search settings...",
    val profileTitle: String = if (isEs) "Perfil" else "Profile",
    val appearanceTitle: String = if (isEs) "Temas y acento" else "Themes & accent",
    val playerStyleTitle: String = if (isEs) "Reproductor y barra" else "Player & slider",
    val miniPlayerTitle: String = if (isEs) "Mini reproductor y pantalla" else "Mini player & display",
    val displayTitle: String = if (isEs) "Pantalla y escala" else "Display & scale",
    val audioTitle: String = if (isEs) "Audio, reproducción y DSP" else "Audio, playback & DSP",
    val sourcesTitle: String = if (isEs) "Fuentes y respaldo" else "Sources & fallback",
    val lyricsSettingsTitle: String = if (isEs) "Letras" else "Lyrics",
    val backupTitle: String = if (isEs) "Copia de seguridad" else "Backup & export",
    val statsTitle: String = if (isEs) "Estadísticas" else "Listening stats",
    val storageTitle: String = if (isEs) "Almacenamiento y caché" else "Storage & cache",
    val languageTitle: String = if (isEs) "Idioma" else "Language",
    val resetTitle: String = if (isEs) "Restablecer" else "Reset data",
    val save: String = if (isEs) "Guardar" else "Save",
    val cancel: String = if (isEs) "Cancelar" else "Cancel",
    val delete: String = if (isEs) "Eliminar" else "Delete",
    val close: String = if (isEs) "Cerrar" else "Close",
    val done: String = if (isEs) "Listo" else "Done"
)

fun resolveStrings(language: Language): MelodicStrings {
    val isEs = when (language) {
        Language.ES -> true
        Language.EN -> false
        Language.SYSTEM -> Locale.getDefault().language.startsWith("es", ignoreCase = true)
    }
    return MelodicStrings(isEs = isEs)
}

fun formatDuration(seconds: Double): String {
    if (seconds <= 0.0 || !seconds.isFinite()) return "0:00"
    val total = seconds.toLong().coerceAtLeast(0L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%d:%02d", m, s)
    }
}

fun formatDurationMs(ms: Long): String = formatDuration(ms / 1000.0)
