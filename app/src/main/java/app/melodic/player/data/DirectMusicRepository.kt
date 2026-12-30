package app.melodic.player.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import app.melodic.player.model.ImportedArtist
import app.melodic.player.model.LyricLine
import app.melodic.player.model.LyricsResult
import app.melodic.player.model.PlatformId
import app.melodic.player.model.StreamingPluginEntry
import app.melodic.player.model.StreamingPluginId
import app.melodic.player.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class DirectMusicRepository(
    private val context: Context,
    private val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private suspend fun httpGet(
        url: String,
        headers: Map<String, String> = emptyMap()
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "MelodicPlayer/2.1.2 (Android)")
                .apply {
                    headers.forEach { (k, v) -> header(k, v) }
                }
                .build()
            okHttp.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }

    // ---- Multi-Source Online Search (JioSaavn + Audius + iTunes) ----

    suspend fun searchOnline(query: String): List<Track> = coroutineScope {
        val clean = query.trim()
        if (clean.isEmpty()) return@coroutineScope emptyList()

        val saavn = async { searchJioSaavn(clean) }
        val audius = async { searchAudius(clean) }
        val itunes = async { searchItunes(clean) }

        val merged = mutableListOf<Track>()
        val seen = mutableSetOf<String>()
        listOf(saavn.await(), audius.await(), itunes.await()).flatten().forEach { track ->
            val key = "${track.title.lowercase().trim()}|${track.artist.lowercase().trim()}"
            if (seen.add(key)) merged.add(track)
        }
        merged
    }

    suspend fun resolvePlayableStream(track: Track): Track? {
        if (track.audioUrl.isNotBlank() &&
            !track.audioUrl.contains("youtube.com", ignoreCase = true) &&
            !track.audioUrl.contains("youtu.be", ignoreCase = true)
        ) {
            return track
        }
        val query = "${track.title} ${track.artist}".trim()
        if (query.isEmpty()) return null

        val candidates = searchJioSaavn(query) + searchAudius(query) + searchItunes(query)
        val best = candidates.firstOrNull { it.audioUrl.isNotBlank() } ?: return null
        return track.copy(
            audioUrl = best.audioUrl,
            coverUrl = track.coverUrl.ifBlank { best.coverUrl },
            durationSec = if (track.durationSec > 0.0) track.durationSec else best.durationSec,
            codec = best.codec ?: track.codec,
            bitrateKbps = best.bitrateKbps ?: track.bitrateKbps
        )
    }

    private suspend fun searchJioSaavn(query: String): List<Track> {
        val url = "https://jiosaavn-api-privatecvc2.vercel.app/search/songs?query=${enc(query)}&page=1&limit=14"
        val body = httpGet(url) ?: return emptyList()
        return runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            val results = root["data"]?.jsonObject?.get("results")?.jsonArray ?: return@runCatching emptyList()
            results.mapNotNull { elem ->
                val obj = elem.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = obj["name"]?.jsonPrimitive?.contentOrNull?.decodeHtml() ?: return@mapNotNull null
                val artist = obj["primaryArtists"]?.jsonPrimitive?.contentOrNull?.decodeHtml()
                    ?: obj["artists"]?.jsonObject?.get("primary")?.jsonArray
                        ?.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.contentOrNull }
                        ?.joinToString(", ")
                    ?: "Unknown Artist"
                val album = obj["album"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull?.decodeHtml() ?: ""
                val duration = obj["duration"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
                    ?: obj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val cover = pickBestSaavnUrl(obj["image"])
                val audio = pickBestSaavnUrl(obj["downloadUrl"])
                if (audio.isBlank()) return@mapNotNull null
                Track(
                    id = "saavn_$id",
                    title = title,
                    artist = artist,
                    album = album,
                    durationSec = duration,
                    coverUrl = cover,
                    audioUrl = audio,
                    platform = PlatformId.YOUTUBE.id,
                    codec = "AAC",
                    bitrateKbps = 320,
                    sampleRateHz = 44100
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun pickBestSaavnUrl(element: JsonElement?): String {
        val arr = element as? JsonArray ?: return ""
        val preferred = arr.lastOrNull()?.jsonObject
        return preferred?.get("link")?.jsonPrimitive?.contentOrNull
            ?: preferred?.get("url")?.jsonPrimitive?.contentOrNull
            ?: ""
    }

    private suspend fun searchAudius(query: String): List<Track> {
        val url = "https://discoveryprovider.audius.co/v1/tracks/search?query=${enc(query)}&app_name=Melodic&limit=12"
        val body = httpGet(url) ?: return emptyList()
        return runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            val arr = root["data"]?.jsonArray ?: return@runCatching emptyList()
            arr.mapNotNull { elem ->
                val obj = elem.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val artist = obj["user"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull ?: "Audius Artist"
                val genre = obj["genre"]?.jsonPrimitive?.contentOrNull ?: ""
                val duration = obj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val artwork = obj["artwork"]?.jsonObject
                val cover = artwork?.get("480x480")?.jsonPrimitive?.contentOrNull
                    ?: artwork?.get("1000x1000")?.jsonPrimitive?.contentOrNull
                    ?: artwork?.get("150x150")?.jsonPrimitive?.contentOrNull
                    ?: ""
                Track(
                    id = "audius_$id",
                    title = title,
                    artist = artist,
                    genre = genre,
                    durationSec = duration,
                    coverUrl = cover,
                    audioUrl = "https://discoveryprovider.audius.co/v1/tracks/$id/stream?app_name=Melodic",
                    platform = PlatformId.MONOCHROME.id,
                    codec = "MP3",
                    bitrateKbps = 320,
                    sampleRateHz = 44100
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun searchItunes(query: String): List<Track> {
        val url = "https://itunes.apple.com/search?term=${enc(query)}&media=music&entity=song&limit=10"
        val body = httpGet(url) ?: return emptyList()
        return runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            val arr = root["results"]?.jsonArray ?: return@runCatching emptyList()
            arr.mapNotNull { elem ->
                val obj = elem.jsonObject
                val id = obj["trackId"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = obj["trackName"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val artist = obj["artistName"]?.jsonPrimitive?.contentOrNull ?: "Unknown Artist"
                val album = obj["collectionName"]?.jsonPrimitive?.contentOrNull ?: ""
                val genre = obj["primaryGenreName"]?.jsonPrimitive?.contentOrNull ?: ""
                val preview = obj["previewUrl"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val art = (obj["artworkUrl100"]?.jsonPrimitive?.contentOrNull ?: "")
                    .replace("100x100bb", "600x600bb")
                val durSec = (obj["trackTimeMillis"]?.jsonPrimitive?.doubleOrNull ?: 30000.0) / 1000.0
                Track(
                    id = "itunes_$id",
                    title = title,
                    artist = artist,
                    album = album,
                    genre = genre,
                    durationSec = durSec.coerceAtMost(30.0),
                    coverUrl = art,
                    audioUrl = preview,
                    platform = PlatformId.YANDEX.id,
                    codec = "M4A",
                    bitrateKbps = 256,
                    sampleRateHz = 44100
                )
            }
        }.getOrDefault(emptyList())
    }

    // ---- Lyrics (LRCLIB + LRC/VTT/SRT Parser) ----

    suspend fun fetchLyricsOnline(track: Track): LyricsResult {
        val cleanTitle = track.title
            .replace(Regex("\\s*[\\[(](official|video|audio|lyrics|remaster|hd|4k).*?[\\])]", RegexOption.IGNORE_CASE), "")
            .trim()
        val cleanArtist = track.artist.split(",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()

        val durParam = if (track.durationSec > 10.0) "&duration=${track.durationSec.toInt()}" else ""
        val exactUrl = "https://lrclib.net/api/get?track_name=${enc(cleanTitle)}&artist_name=${enc(cleanArtist)}$durParam"
        val exactBody = httpGet(exactUrl)
        if (exactBody != null) {
            parseLrclibObject(track.id, exactBody)?.let { return it }
        }

        val searchUrl = "https://lrclib.net/api/search?track_name=${enc(cleanTitle)}&artist_name=${enc(cleanArtist)}"
        val searchBody = httpGet(searchUrl)
        if (searchBody != null) {
            runCatching {
                val arr = json.parseToJsonElement(searchBody).jsonArray
                val best = arr.firstOrNull {
                    it.jsonObject["syncedLyrics"]?.jsonPrimitive?.contentOrNull?.isNotBlank() == true
                } ?: arr.firstOrNull()
                if (best != null) {
                    parseLrclibObject(track.id, best.toString())?.let { return it }
                }
            }
        }
        return LyricsResult(trackId = track.id, source = "none")
    }

    private fun parseLrclibObject(trackId: String, rawJson: String): LyricsResult? {
        return runCatching {
            val obj = json.parseToJsonElement(rawJson).jsonObject
            val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val plain = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (synced.isBlank() && plain.isBlank()) return@runCatching null
            val lines = if (synced.isNotBlank()) parseLrc(synced) else emptyList()
            LyricsResult(
                trackId = trackId,
                plainLyrics = plain.ifBlank { lines.joinToString("\n") { it.text } },
                syncedLines = lines,
                source = "lrclib",
                rawLrc = synced.ifBlank { plain }
            )
        }.getOrNull()
    }

    fun parseLrc(raw: String): List<LyricLine> {
        val timestampRegex = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
        val lines = mutableListOf<LyricLine>()
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val matches = timestampRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) return@forEach
            val lyricText = trimmed.replace(timestampRegex, "").trim()
            if (lyricText.isEmpty()) return@forEach
            matches.forEach { m ->
                val min = m.groupValues[1].toDoubleOrNull() ?: 0.0
                val sec = m.groupValues[2].toDoubleOrNull() ?: 0.0
                val fracRaw = m.groupValues.getOrNull(3).orEmpty()
                val frac = when (fracRaw.length) {
                    1 -> (fracRaw.toDoubleOrNull() ?: 0.0) / 10.0
                    2 -> (fracRaw.toDoubleOrNull() ?: 0.0) / 100.0
                    3 -> (fracRaw.toDoubleOrNull() ?: 0.0) / 1000.0
                    else -> 0.0
                }
                lines.add(LyricLine(timeSec = min * 60.0 + sec + frac, text = lyricText))
            }
        }
        return lines.sortedBy { it.timeSec }
    }

    fun buildLyricsResultFromCustom(trackId: String, rawText: String): LyricsResult {
        val parsed = parseLrc(rawText)
        return LyricsResult(
            trackId = trackId,
            plainLyrics = if (parsed.isNotEmpty()) parsed.joinToString("\n") { it.text } else rawText,
            syncedLines = parsed,
            source = "custom",
            rawLrc = rawText
        )
    }

    // ---- Streaming Plugin Sync ----

    suspend fun syncPlugin(plugin: StreamingPluginEntry): List<Track> {
        return when (plugin.pluginType) {
            StreamingPluginId.RADIO_BROWSER.id -> syncRadioBrowser(plugin)
            StreamingPluginId.INTERNET_ARCHIVE.id -> syncInternetArchive(plugin)
            StreamingPluginId.NAVIDROME.id,
            StreamingPluginId.SUBSONIC.id,
            StreamingPluginId.OPENSUBSONIC.id,
            StreamingPluginId.AIRSONIC.id,
            StreamingPluginId.AMPACHE.id -> syncSubsonicFamily(plugin)
            StreamingPluginId.MONOCHROME.id -> syncMonochrome(plugin)
            StreamingPluginId.JELLYFIN.id -> syncJellyfin(plugin)
            StreamingPluginId.PLEX.id -> syncPlex(plugin)
            StreamingPluginId.FUNKWHALE.id -> syncFunkwhale(plugin)
            StreamingPluginId.CUSTOM_M3U.id -> syncM3uUrl(plugin.serverUrl, plugin.id, plugin.name)
            else -> emptyList()
        }
    }

    private suspend fun syncRadioBrowser(plugin: StreamingPluginEntry): List<Track> {
        val base = plugin.serverUrl.trimEnd('/').ifBlank { "https://de1.api.radio-browser.info" }
        val body = httpGet("$base/json/stations/topvote/40") ?: return emptyList()
        return runCatching {
            json.parseToJsonElement(body).jsonArray.mapNotNull { elem ->
                val obj = elem.jsonObject
                val id = obj["stationuuid"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val streamUrl = obj["url_resolved"]?.jsonPrimitive?.contentOrNull
                    ?: obj["url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                if (name.isBlank() || streamUrl.isBlank()) return@mapNotNull null
                val country = obj["country"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val tags = obj["tags"]?.jsonPrimitive?.contentOrNull?.split(",")?.firstOrNull()?.trim().orEmpty()
                val favicon = obj["favicon"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val codec = obj["codec"]?.jsonPrimitive?.contentOrNull?.ifBlank { "MP3" } ?: "MP3"
                val bitrate = obj["bitrate"]?.jsonPrimitive?.intOrNull ?: 128
                Track(
                    id = "rb_$id",
                    title = name,
                    artist = if (country.isNotBlank()) "Radio · $country" else "Radio Browser",
                    album = "Live Broadcast",
                    genre = tags.ifBlank { "Radio" },
                    coverUrl = favicon,
                    audioUrl = streamUrl,
                    platform = PlatformId.RADIO.id,
                    isLive = true,
                    codec = codec,
                    bitrateKbps = bitrate,
                    pluginId = plugin.id
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun syncInternetArchive(plugin: StreamingPluginEntry): List<Track> {
        val url = "https://archive.org/advancedsearch.php?q=mediatype%3Aaudio+AND+format%3A%22VBR+MP3%22&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=creator&fl%5B%5D=year&sort%5B%5D=downloads+desc&rows=24&output=json"
        val body = httpGet(url) ?: return emptyList()
        return runCatching {
            val docs = json.parseToJsonElement(body).jsonObject["response"]
                ?.jsonObject?.get("docs")?.jsonArray ?: return@runCatching emptyList()
            docs.mapNotNull { elem ->
                val obj = elem.jsonObject
                val id = obj["identifier"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val creator = obj["creator"]?.jsonPrimitive?.contentOrNull ?: "Internet Archive"
                val year = obj["year"]?.jsonPrimitive?.intOrNull
                Track(
                    id = "ia_$id",
                    title = title,
                    artist = creator,
                    album = "Internet Archive",
                    genre = "Open Audio",
                    year = year,
                    coverUrl = "https://archive.org/services/img/$id",
                    audioUrl = "https://archive.org/download/$id/${id}_vbr.mp3",
                    platform = PlatformId.INTERNET_ARCHIVE.id,
                    codec = "MP3",
                    bitrateKbps = 192,
                    pluginId = plugin.id
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun syncSubsonicFamily(plugin: StreamingPluginEntry): List<Track> {
        val base = plugin.serverUrl.trimEnd('/')
        if (base.isBlank()) return emptyList()
        val auth = "u=${enc(plugin.username)}&p=${enc(plugin.passwordOrToken)}&v=1.16.1&c=Melodic&f=json"
        val body = httpGet("$base/rest/getRandomSongs.view?size=60&$auth") ?: return emptyList()
        return runCatching {
            val songs = json.parseToJsonElement(body).jsonObject["subsonic-response"]
                ?.jsonObject?.get("randomSongs")?.jsonObject?.get("song")?.jsonArray
                ?: return@runCatching emptyList()
            songs.mapNotNull { elem ->
                val obj = elem.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val artist = obj["artist"]?.jsonPrimitive?.contentOrNull ?: plugin.name
                val album = obj["album"]?.jsonPrimitive?.contentOrNull ?: ""
                val genre = obj["genre"]?.jsonPrimitive?.contentOrNull ?: ""
                val dur = obj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val bitrate = obj["bitRate"]?.jsonPrimitive?.intOrNull ?: 320
                val suffix = obj["suffix"]?.jsonPrimitive?.contentOrNull?.uppercase() ?: "FLAC"
                Track(
                    id = "${plugin.pluginType}_$id",
                    title = title,
                    artist = artist,
                    album = album,
                    genre = genre,
                    durationSec = dur,
                    coverUrl = "$base/rest/getCoverArt.view?id=${enc(id)}&size=500&$auth",
                    audioUrl = "$base/rest/stream.view?id=${enc(id)}&$auth",
                    platform = plugin.pluginType,
                    codec = suffix,
                    bitrateKbps = bitrate,
                    pluginId = plugin.id
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun syncMonochrome(plugin: StreamingPluginEntry): List<Track> {
        return if (plugin.serverUrl.isNotBlank() && plugin.username.isNotBlank()) {
            syncSubsonicFamily(plugin)
        } else {
            searchAudius("melodic electronic")
                .map { it.copy(pluginId = plugin.id, platform = PlatformId.MONOCHROME.id) }
        }
    }

    private suspend fun syncJellyfin(plugin: StreamingPluginEntry): List<Track> {
        val base = plugin.serverUrl.trimEnd('/')
        if (base.isBlank() || plugin.passwordOrToken.isBlank()) return emptyList()
        val url = "$base/Items?IncludeItemTypes=Audio&Recursive=true&Limit=60&Fields=Genres,ProductionYear"
        val body = httpGet(url, mapOf("X-Emby-Token" to plugin.passwordOrToken)) ?: return emptyList()
        return runCatching {
            val items = json.parseToJsonElement(body).jsonObject["Items"]?.jsonArray
                ?: return@runCatching emptyList()
            items.mapNotNull { elem ->
                val obj = elem.jsonObject
                val id = obj["Id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = obj["Name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val artist = obj["AlbumArtist"]?.jsonPrimitive?.contentOrNull
                    ?: obj["Artists"]?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull
                    ?: "Jellyfin"
                val album = obj["Album"]?.jsonPrimitive?.contentOrNull ?: ""
                val ticks = obj["RunTimeTicks"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                Track(
                    id = "jf_$id",
                    title = title,
                    artist = artist,
                    album = album,
                    durationSec = ticks / 10_000_000.0,
                    coverUrl = "$base/Items/$id/Images/Primary?api_key=${enc(plugin.passwordOrToken)}",
                    audioUrl = "$base/Audio/$id/universal?api_key=${enc(plugin.passwordOrToken)}",
                    platform = PlatformId.JELLYFIN.id,
                    codec = "FLAC",
                    pluginId = plugin.id
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun syncPlex(plugin: StreamingPluginEntry): List<Track> {
        val base = plugin.serverUrl.trimEnd('/')
        if (base.isBlank() || plugin.passwordOrToken.isBlank()) return emptyList()
        val body = httpGet(
            "$base/library/all?type=10&X-Plex-Container-Size=60&X-Plex-Token=${enc(plugin.passwordOrToken)}",
            mapOf("Accept" to "application/json")
        ) ?: return emptyList()
        return runCatching {
            val meta = json.parseToJsonElement(body).jsonObject["MediaContainer"]
                ?.jsonObject?.get("Metadata")?.jsonArray ?: return@runCatching emptyList()
            meta.mapNotNull { elem ->
                val obj = elem.jsonObject
                val key = obj["ratingKey"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val artist = obj["grandparentTitle"]?.jsonPrimitive?.contentOrNull ?: "Plex"
                val album = obj["parentTitle"]?.jsonPrimitive?.contentOrNull ?: ""
                val partKey = obj["Media"]?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("Part")?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("key")?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val thumb = obj["thumb"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val dur = (obj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0) / 1000.0
                Track(
                    id = "plex_$key",
                    title = title,
                    artist = artist,
                    album = album,
                    durationSec = dur,
                    coverUrl = if (thumb.isNotBlank()) "$base$thumb?X-Plex-Token=${enc(plugin.passwordOrToken)}" else "",
                    audioUrl = "$base$partKey?X-Plex-Token=${enc(plugin.passwordOrToken)}",
                    platform = PlatformId.PLEX.id,
                    pluginId = plugin.id
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun syncFunkwhale(plugin: StreamingPluginEntry): List<Track> {
        val base = plugin.serverUrl.trimEnd('/')
        if (base.isBlank()) return emptyList()
        val body = httpGet("$base/api/v1/tracks/?page_size=40") ?: return emptyList()
        return runCatching {
            val results = json.parseToJsonElement(body).jsonObject["results"]?.jsonArray
                ?: return@runCatching emptyList()
            results.mapNotNull { elem ->
                val obj = elem.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val artist = obj["artist"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull ?: "Funkwhale"
                val album = obj["album"]?.jsonObject?.get("title")?.jsonPrimitive?.contentOrNull ?: ""
                val listen = obj["listen_url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val fullAudio = if (listen.startsWith("http")) listen else "$base$listen"
                Track(
                    id = "fw_$id",
                    title = title,
                    artist = artist,
                    album = album,
                    audioUrl = fullAudio,
                    platform = PlatformId.FUNKWHALE.id,
                    pluginId = plugin.id
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun syncM3uUrl(url: String, pluginId: String? = null, sourceLabel: String = "M3U"): List<Track> {
        if (url.isBlank()) return emptyList()
        val body = httpGet(url) ?: return emptyList()
        return parseM3uContent(body, pluginId, sourceLabel)
    }

    fun parseM3uContent(
        content: String,
        pluginId: String? = null,
        sourceLabel: String = "M3U"
    ): List<Track> {
        val tracks = mutableListOf<Track>()
        var pendingTitle: String? = null
        var pendingLogo = ""
        var pendingGroup = sourceLabel
        content.lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                pendingTitle = line.substringAfterLast(",").trim()
                pendingLogo = Regex("""tvg-logo="([^"]+)"""").find(line)?.groupValues?.getOrNull(1).orEmpty()
                pendingGroup = Regex("""group-title="([^"]+)"""").find(line)?.groupValues?.getOrNull(1)
                    ?.ifBlank { sourceLabel } ?: sourceLabel
            } else if (line.isNotEmpty() && !line.startsWith("#")) {
                val isStream = line.startsWith("http://") || line.startsWith("https://")
                if (isStream) {
                    val title = pendingTitle?.ifBlank { line.substringAfterLast("/") }
                        ?: line.substringAfterLast("/")
                    tracks.add(
                        Track(
                            id = "m3u_${abs(line.hashCode())}",
                            title = title,
                            artist = pendingGroup,
                            album = sourceLabel,
                            genre = pendingGroup,
                            coverUrl = pendingLogo,
                            audioUrl = line,
                            platform = PlatformId.RADIO.id,
                            isLive = !line.endsWith(".mp3", true) && !line.endsWith(".m4a", true),
                            pluginId = pluginId
                        )
                    )
                }
                pendingTitle = null
                pendingLogo = ""
            }
        }
        return tracks
    }

    // ---- Device MediaStore Scanner ----

    suspend fun scanDeviceAudio(): List<Track> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<Track>()
        val collection: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATA
        )
        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown"
                    val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Unknown Artist"
                    val album = cursor.getString(albumCol)?.takeIf { it != "<unknown>" } ?: ""
                    val albumId = cursor.getLong(albumIdCol)
                    val durMs = cursor.getLong(durCol)
                    val size = cursor.getLong(sizeCol)
                    val mime = cursor.getString(mimeCol) ?: "audio/mpeg"
                    val path = cursor.getString(dataCol)
                    val folder = path?.substringBeforeLast("/")

                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val artUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    )
                    val codec = mime.substringAfter("/").uppercase().take(6)

                    tracks.add(
                        Track(
                            id = "local_ms_$id",
                            title = title,
                            artist = artist,
                            album = album,
                            durationSec = durMs / 1000.0,
                            coverUrl = artUri.toString(),
                            audioUrl = contentUri.toString(),
                            platform = PlatformId.LOCAL.id,
                            folderPath = folder,
                            fileSizeBytes = size,
                            codec = codec,
                            mimeType = mime
                        )
                    )
                }
            }
        }
        tracks
    }

    suspend fun importAudioUris(uris: List<Uri>, folderLabel: String? = null): List<Track> =
        withContext(Dispatchers.IO) {
            uris.mapNotNull { uri ->
                runCatching {
                    val mmr = MediaMetadataRetriever()
                    var title: String? = null
                    var artist: String? = null
                    var album: String? = null
                    var genre: String? = null
                    var durationMs = 0L
                    var bitrate = 0
                    try {
                        mmr.setDataSource(context, uri)
                        title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                        artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                        album = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                        genre = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                        durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull() ?: 0L
                        bitrate = (mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                            ?.toIntOrNull() ?: 0) / 1000
                    } catch (_: Exception) {
                    } finally {
                        runCatching { mmr.release() }
                    }
                    val displayName = resolveDisplayName(uri)
                        .substringBeforeLast(".")
                        .ifBlank { "Imported Track" }
                    val mime = context.contentResolver.getType(uri) ?: "audio/mpeg"
                    Track(
                        id = "local_saf_${UUID.randomUUID().toString().take(8)}",
                        title = title?.takeIf { it.isNotBlank() } ?: displayName,
                        artist = artist?.takeIf { it.isNotBlank() } ?: "Local Audio",
                        album = album.orEmpty(),
                        genre = genre.orEmpty(),
                        durationSec = durationMs / 1000.0,
                        audioUrl = uri.toString(),
                        platform = PlatformId.LOCAL.id,
                        folderPath = folderLabel ?: "Imported",
                        bitrateKbps = if (bitrate > 0) bitrate else null,
                        codec = mime.substringAfter("/").uppercase().take(6),
                        mimeType = mime
                    )
                }.getOrNull()
            }
        }

    suspend fun collectAudioUrisFromTree(treeUri: Uri): Pair<String, List<Uri>> =
        withContext(Dispatchers.IO) {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val folderName = docId.substringAfterLast("/").substringAfterLast(":").ifBlank { "Folder" }
            val result = mutableListOf<Uri>()
            val stack = ArrayDeque<String>()
            stack.add(docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            while (stack.isNotEmpty() && result.size < 400) {
                val parentId = stack.removeFirst()
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
                runCatching {
                    context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
                        while (c.moveToNext()) {
                            val childId = c.getString(0)
                            val mime = c.getString(1) ?: ""
                            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                                stack.add(childId)
                            } else if (mime.startsWith("audio/") ||
                                childId.endsWith(".mp3", true) ||
                                childId.endsWith(".flac", true) ||
                                childId.endsWith(".m4a", true) ||
                                childId.endsWith(".wav", true) ||
                                childId.endsWith(".ogg", true)
                            ) {
                                result.add(
                                    DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                                )
                            }
                        }
                    }
                }
            }
            folderName to result
        }

    private fun resolveDisplayName(uri: Uri): String {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment ?: "track"
    }

    fun parseChannelHandle(input: String): ImportedArtist? {
        val trimmed = input.trim()
        val match = Regex("youtube\\.com/@([A-Za-z0-9._-]+)|^@([A-Za-z0-9._-]+)$", RegexOption.IGNORE_CASE)
            .find(trimmed) ?: return null
        val handle = match.groupValues[1].ifBlank { match.groupValues[2] }
        return ImportedArtist(
            id = "sub_${handle.lowercase()}",
            name = handle,
            handle = "@$handle",
            platform = PlatformId.YOUTUBE.id,
            sourceUrl = "https://www.youtube.com/@$handle"
        )
    }

    private fun String.decodeHtml(): String =
        this.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
}
