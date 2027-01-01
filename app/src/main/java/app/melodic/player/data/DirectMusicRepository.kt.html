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
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class YoutubeImportResult(
    val kind: String,
    val title: String,
    val channel: ImportedArtist? = null,
    val tracks: List<Track> = emptyList()
)

class DirectMusicRepository(
    private val context: Context,
    private val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val pipedInstances = listOf(
        "https://pipedapi.ducks.party",
        "https://pipedapi.adminforge.de",
        "https://pipedapi.reallyaweso.me",
        "https://api.piped.yt",
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.leptons.xyz"
    )

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private suspend fun httpGet(
        url: String,
        headers: Map<String, String> = emptyMap()
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36")
                .apply { headers.forEach { (k, v) -> header(k, v) } }
                .build()
            okHttp.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }

    private suspend fun httpPostJson(
        url: String,
        payload: String,
        headers: Map<String, String> = emptyMap()
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val body = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url(url)
                .post(body)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36")
                .apply { headers.forEach { (k, v) -> header(k, v) } }
                .build()
            okHttp.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull()
    }

    // ---- YouTube / YouTube Music Helpers ----

    fun isYoutubeOrHandle(input: String): Boolean {
        val clean = input.trim()
        return clean.startsWith("@") ||
            clean.contains("youtube.com", ignoreCase = true) ||
            clean.contains("youtu.be", ignoreCase = true)
    }

    fun extractYoutubeVideoId(input: String?): String? {
        if (input.isNullOrBlank()) return null
        val patterns = listOf(
            Regex("[?&]v=([A-Za-z0-9_-]{11})"),
            Regex("youtu\\.be/([A-Za-z0-9_-]{11})"),
            Regex("youtube\\.com/shorts/([A-Za-z0-9_-]{11})"),
            Regex("/watch\\?v=([A-Za-z0-9_-]{11})")
        )
        for (p in patterns) {
            p.find(input)?.groupValues?.getOrNull(1)?.let { return it }
        }
        return null
    }

    fun extractYoutubePlaylistId(input: String): String? {
        return Regex("[?&]list=([A-Za-z0-9_-]+)").find(input)?.groupValues?.getOrNull(1)
    }

    fun parseChannelHandle(input: String): ImportedArtist? {
        val clean = input.trim().substringBefore("#").substringBefore("?")
        val handleMatch = Regex(
            "youtube\\.com/(@[A-Za-z0-9._-]+)|^(@[A-Za-z0-9._-]+)$",
            RegexOption.IGNORE_CASE
        ).find(clean)
        if (handleMatch != null) {
            val handle = handleMatch.groupValues[1].ifBlank { handleMatch.groupValues[2] }
            val cleanHandle = handle.removePrefix("@")
            return ImportedArtist(
                id = "sub_${cleanHandle.lowercase()}",
                name = cleanHandle,
                handle = "@$cleanHandle",
                platform = PlatformId.YOUTUBE.id,
                sourceUrl = "https://www.youtube.com/@$cleanHandle"
            )
        }
        val channelId = Regex("youtube\\.com/channel/(UC[A-Za-z0-9_-]{20,})", RegexOption.IGNORE_CASE)
            .find(clean)?.groupValues?.getOrNull(1)
        if (channelId != null) {
            return ImportedArtist(
                id = "sub_${channelId.lowercase()}",
                name = channelId,
                handle = channelId,
                platform = PlatformId.YOUTUBE.id,
                sourceUrl = "https://www.youtube.com/channel/$channelId"
            )
        }
        return null
    }

    suspend fun resolveChannelInfo(input: String): ImportedArtist? {
        val parsed = parseChannelHandle(input) ?: return null
        val piped = fetchPipedChannelJson(parsed)
        if (piped != null) {
            val cid = piped["id"]?.jsonPrimitive?.contentOrNull ?: parsed.id
            val name = piped["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: parsed.name
            val avatar = piped["avatarUrl"]?.jsonPrimitive?.contentOrNull.orEmpty()
            return parsed.copy(
                id = "sub_${cid.lowercase()}",
                name = name,
                avatarUrl = avatar,
                sourceUrl = "https://www.youtube.com/channel/$cid"
            )
        }
        return parsed
    }

    suspend fun importYoutubeSource(input: String): YoutubeImportResult? {
        val clean = input.trim().substringBefore("#")

        extractYoutubePlaylistId(clean)?.let { listId ->
            val tracks = fetchYoutubePlaylist(listId)
            if (tracks.isNotEmpty()) {
                return YoutubeImportResult(kind = "playlist", title = "Lista YouTube ($listId)", tracks = tracks)
            }
        }

        parseChannelHandle(clean)?.let { baseArtist ->
            val (artist, tracks) = fetchYoutubeChannel(baseArtist)
            if (tracks.isNotEmpty()) {
                return YoutubeImportResult(
                    kind = "channel",
                    title = artist.name,
                    channel = artist,
                    tracks = tracks
                )
            }
        }

        extractYoutubeVideoId(clean)?.let { vid ->
            val track = fetchSingleYoutubeVideo(vid)
            if (track != null) {
                return YoutubeImportResult(kind = "video", title = track.title, tracks = listOf(track))
            }
        }

        return null
    }

    private suspend fun fetchPipedChannelJson(artist: ImportedArtist): JsonObject? {
        val handle = artist.handle.removePrefix("@")
        val paths = buildList {
            if (artist.sourceUrl.contains("/channel/")) {
                val cid = artist.sourceUrl.substringAfter("/channel/").substringBefore("/")
                add("/channel/$cid")
            }
            add("/c/@$handle")
            add("/c/$handle")
        }
        for (inst in pipedInstances) {
            for (path in paths) {
                val body = httpGet("$inst$path") ?: continue
                val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: continue
                if (obj.containsKey("relatedStreams") || obj.containsKey("id")) return obj
            }
        }
        return null
    }

    private suspend fun fetchYoutubeChannel(base: ImportedArtist): Pair<ImportedArtist, List<Track>> {
        val piped = fetchPipedChannelJson(base)
        if (piped != null) {
            val cid = piped["id"]?.jsonPrimitive?.contentOrNull ?: ""
            val name = piped["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: base.name
            val avatar = piped["avatarUrl"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val updated = base.copy(
                id = if (cid.isNotBlank()) "sub_${cid.lowercase()}" else base.id,
                name = name,
                avatarUrl = avatar,
                sourceUrl = if (cid.isNotBlank()) "https://www.youtube.com/channel/$cid" else base.sourceUrl
            )
            val tracks = parsePipedStreamList(piped["relatedStreams"]?.jsonArray, fallbackArtist = name)
            if (tracks.isNotEmpty()) return updated to tracks
        }

        val html = httpGet(base.sourceUrl).orEmpty()
        val channelId = Regex("UC[A-Za-z0-9_-]{22}").find(html)?.value
        if (channelId != null) {
            val rssTracks = fetchYoutubeFeed("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId")
            val feedTitle = rssTracks.firstOrNull()?.artist ?: base.name
            val updated = base.copy(
                id = "sub_${channelId.lowercase()}",
                name = feedTitle,
                sourceUrl = "https://www.youtube.com/channel/$channelId"
            )
            return updated to rssTracks
        }
        return base to emptyList()
    }

    private suspend fun fetchYoutubePlaylist(listId: String): List<Track> {
        for (inst in pipedInstances) {
            val body = httpGet("$inst/playlists/$listId") ?: continue
            val tracks = runCatching {
                val obj = json.parseToJsonElement(body).jsonObject
                parsePipedStreamList(obj["relatedStreams"]?.jsonArray)
            }.getOrNull().orEmpty()
            if (tracks.isNotEmpty()) return tracks
        }
        return fetchYoutubeFeed("https://www.youtube.com/feeds/videos.xml?playlist_id=$listId")
    }

    private suspend fun fetchSingleYoutubeVideo(videoId: String): Track? {
        for (inst in pipedInstances) {
            val body = httpGet("$inst/streams/$videoId") ?: continue
            val parsed = runCatching {
                val obj = json.parseToJsonElement(body).jsonObject
                val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@runCatching null
                val artist = obj["uploader"]?.jsonPrimitive?.contentOrNull ?: "YouTube"
                val dur = obj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val thumb = obj["thumbnailUrl"]?.jsonPrimitive?.contentOrNull
                    ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                val streamUrl = pickBestPipedAudioUrl(obj["audioStreams"]?.jsonArray).orEmpty()
                Track(
                    id = "yt_$videoId",
                    title = title,
                    artist = artist,
                    durationSec = dur,
                    coverUrl = thumb,
                    audioUrl = streamUrl,
                    youtubeId = videoId,
                    platform = PlatformId.YOUTUBE.id,
                    codec = "AAC",
                    bitrateKbps = 256
                )
            }.getOrNull()
            if (parsed != null) return parsed
        }
        val oembed = httpGet("https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$videoId&format=json")
        if (oembed != null) {
            return runCatching {
                val obj = json.parseToJsonElement(oembed).jsonObject
                Track(
                    id = "yt_$videoId",
                    title = obj["title"]?.jsonPrimitive?.contentOrNull ?: "YouTube Track",
                    artist = obj["author_name"]?.jsonPrimitive?.contentOrNull ?: "YouTube",
                    coverUrl = obj["thumbnail_url"]?.jsonPrimitive?.contentOrNull
                        ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                    youtubeId = videoId,
                    platform = PlatformId.YOUTUBE.id,
                    codec = "AAC",
                    bitrateKbps = 256
                )
            }.getOrNull()
        }
        return null
    }

    private suspend fun fetchYoutubeFeed(feedUrl: String): List<Track> {
        val xml = httpGet(feedUrl) ?: return emptyList()
        val channelName = Regex("<feed[^>]*>.*?<title>(.*?)</title>", RegexOption.DOT_MATCHES_ALL)
            .find(xml)?.groupValues?.getOrNull(1)?.decodeHtml()?.trim().orEmpty()
        return Regex("<entry>(.*?)</entry>", RegexOption.DOT_MATCHES_ALL).findAll(xml).mapNotNull { m ->
            val entry = m.groupValues[1]
            val vid = Regex("<yt:videoId>(.*?)</yt:videoId>").find(entry)?.groupValues?.getOrNull(1)?.trim()
                ?: return@mapNotNull null
            val title = Regex("<title>(.*?)</title>").find(entry)?.groupValues?.getOrNull(1)
                ?.decodeHtml()?.trim() ?: return@mapNotNull null
            val author = Regex("<author>.*?<name>(.*?)</name>", RegexOption.DOT_MATCHES_ALL)
                .find(entry)?.groupValues?.getOrNull(1)?.decodeHtml()?.trim()
                ?: channelName.ifBlank { "YouTube" }
            val thumb = Regex("""<media:thumbnail[^>]+url="([^"]+)"""")
                .find(entry)?.groupValues?.getOrNull(1)
                ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
            Track(
                id = "yt_$vid",
                title = title,
                artist = author,
                coverUrl = thumb,
                youtubeId = vid,
                platform = PlatformId.YOUTUBE.id,
                codec = "AAC",
                bitrateKbps = 256
            )
        }.toList()
    }

    private fun parsePipedStreamList(arr: JsonArray?, fallbackArtist: String = "YouTube"): List<Track> {
        if (arr == null) return emptyList()
        return arr.mapNotNull { elem ->
            val obj = elem.jsonObject
            val urlPath = obj["url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val vid = extractYoutubeVideoId(urlPath) ?: return@mapNotNull null
            val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val artist = obj["uploaderName"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: fallbackArtist
            val thumb = obj["thumbnail"]?.jsonPrimitive?.contentOrNull
                ?: "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
            val dur = obj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            Track(
                id = "yt_$vid",
                title = title,
                artist = artist,
                durationSec = dur,
                coverUrl = thumb,
                youtubeId = vid,
                platform = PlatformId.YOUTUBE.id,
                codec = "AAC",
                bitrateKbps = 256
            )
        }
    }

    // ---- Multi-Source Online Search (YouTube Music + Piped + Audius + Deezer + iTunes) ----

    suspend fun searchOnline(query: String): List<Track> = coroutineScope {
        val clean = query.trim()
        if (clean.isEmpty()) return@coroutineScope emptyList()

        if (isYoutubeOrHandle(clean)) {
            val ytImported = importYoutubeSource(clean)
            if (ytImported != null && ytImported.tracks.isNotEmpty()) {
                return@coroutineScope ytImported.tracks
            }
        }

        val ytm = async { searchYouTubeMusicInnerTube(clean) }
        val piped = async { searchPiped(clean) }
        val audius = async { searchAudius(clean) }
        val deezer = async { searchDeezer(clean) }
        val itunes = async { searchItunes(clean) }

        val merged = mutableListOf<Track>()
        val seenKeys = mutableSetOf<String>()
        val seenIds = mutableSetOf<String>()
        listOf(ytm.await(), piped.await(), audius.await(), deezer.await(), itunes.await())
            .flatten()
            .forEach { track ->
                val key = "${track.title.lowercase().trim()}|${track.artist.lowercase().trim()}"
                if (seenIds.add(track.id) && seenKeys.add(key)) {
                    merged.add(track)
                }
            }
        merged
    }

    suspend fun resolvePlayableStream(track: Track): Track? {
        if (track.audioUrl.isNotBlank() &&
            !track.audioUrl.contains("youtube.com", ignoreCase = true) &&
            !track.audioUrl.contains("youtu.be", ignoreCase = true) &&
            !track.audioUrl.contains("jiosaavn", ignoreCase = true)
        ) {
            return track
        }

        val ytId = track.youtubeId?.takeIf { it.isNotBlank() } ?: extractYoutubeVideoId(track.audioUrl)
        if (ytId != null) {
            resolveViaInnerTubePlayer(ytId)?.let { audioUrl ->
                return track.copy(
                    audioUrl = audioUrl,
                    coverUrl = track.coverUrl.ifBlank { "https://i.ytimg.com/vi/$ytId/hqdefault.jpg" },
                    codec = "AAC",
                    bitrateKbps = track.bitrateKbps ?: 192
                )
            }
            resolveViaPiped(ytId)?.let { audioUrl ->
                return track.copy(
                    audioUrl = audioUrl,
                    coverUrl = track.coverUrl.ifBlank { "https://i.ytimg.com/vi/$ytId/hqdefault.jpg" },
                    codec = "AAC",
                    bitrateKbps = track.bitrateKbps ?: 192
                )
            }
        }

        val query = "${track.title} ${track.artist}".trim()
        if (query.isEmpty()) return null

        val candidates = searchAudius(query) + searchDeezer(query) + searchItunes(query)
        val best = candidates.firstOrNull { it.audioUrl.isNotBlank() } ?: return null
        return track.copy(
            audioUrl = best.audioUrl,
            coverUrl = track.coverUrl.ifBlank { best.coverUrl },
            durationSec = if (track.durationSec > 0.0) track.durationSec else best.durationSec,
            codec = best.codec ?: track.codec,
            bitrateKbps = best.bitrateKbps ?: track.bitrateKbps
        )
    }

    private suspend fun resolveViaInnerTubePlayer(videoId: String): String? {
        val clients = listOf(
            Triple("ANDROID_VR", "1.60.19", "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"),
            Triple("IOS", "19.45.4", "com.google.ios.youtube/19.45.4 (iPhone16,2; U; CPU iOS 18_1_0 like Mac OS X;)")
        )
        for ((name, version, ua) in clients) {
            val payload = buildJsonObject {
                put("videoId", videoId)
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", name)
                        put("clientVersion", version)
                        if (name == "ANDROID_VR") put("androidSdkVersion", 32)
                    }
                }
            }.toString()
            val body = httpPostJson(
                "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
                payload,
                mapOf("User-Agent" to ua)
            ) ?: continue

            val picked = runCatching {
                val root = json.parseToJsonElement(body).jsonObject
                val status = root["playabilityStatus"]?.jsonObject?.get("status")?.jsonPrimitive?.contentOrNull
                if (status != "OK") return@runCatching null
                val formats = root["streamingData"]?.jsonObject?.get("adaptiveFormats")?.jsonArray
                    ?: return@runCatching null
                val audio = formats.mapNotNull { it.jsonObject }.filter { f ->
                    val mime = f["mimeType"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val url = f["url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    mime.startsWith("audio/") && url.isNotBlank()
                }
                val best = audio.sortedWith(
                    compareByDescending<JsonObject> {
                        it["mimeType"]?.jsonPrimitive?.contentOrNull?.contains("audio/mp4") == true
                    }.thenByDescending {
                        it["bitrate"]?.jsonPrimitive?.longOrNull ?: 0L
                    }
                ).firstOrNull()
                best?.get("url")?.jsonPrimitive?.contentOrNull
            }.getOrNull()
            if (!picked.isNullOrBlank()) return picked
        }
        return null
    }

    private suspend fun resolveViaPiped(videoId: String): String? {
        for (inst in pipedInstances) {
            val body = httpGet("$inst/streams/$videoId") ?: continue
            val url = runCatching {
                val obj = json.parseToJsonElement(body).jsonObject
                pickBestPipedAudioUrl(obj["audioStreams"]?.jsonArray)
            }.getOrNull()
            if (!url.isNullOrBlank()) return url
        }
        return null
    }

    private fun pickBestPipedAudioUrl(arr: JsonArray?): String? {
        if (arr == null) return null
        val candidates = arr.mapNotNull { it.jsonObject }.filter {
            it["url"]?.jsonPrimitive?.contentOrNull?.isNotBlank() == true
        }
        val best = candidates.sortedWith(
            compareByDescending<JsonObject> {
                val fmt = it["format"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val mime = it["mimeType"]?.jsonPrimitive?.contentOrNull.orEmpty()
                fmt.contains("M4A", true) || mime.contains("mp4", true)
            }.thenByDescending {
                it["bitrate"]?.jsonPrimitive?.intOrNull ?: 0
            }
        ).firstOrNull()
        return best?.get("url")?.jsonPrimitive?.contentOrNull
    }

    private suspend fun searchYouTubeMusicInnerTube(query: String): List<Track> {
        val payload = buildJsonObject {
            put("query", query)
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", "1.20250101.01.00")
                }
            }
        }.toString()
        val body = httpPostJson(
            "https://music.youtube.com/youtubei/v1/search?prettyPrint=false",
            payload
        ) ?: return emptyList()

        return runCatching {
            val root = json.parseToJsonElement(body)
            val list = mutableListOf<Track>()
            collectYtmTracks(root, list)
            list.take(14)
        }.getOrDefault(emptyList())
    }

    private fun collectYtmTracks(elem: JsonElement, out: MutableList<Track>) {
        when (elem) {
            is JsonObject -> {
                val mr = elem["musicResponsiveListItemRenderer"]?.jsonObject
                if (mr != null) {
                    val vid = mr["playlistItemData"]?.jsonObject?.get("videoId")?.jsonPrimitive?.contentOrNull
                    val cols = mr["flexColumns"]?.jsonArray
                    val title = cols?.getOrNull(0)?.jsonObject
                        ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObject
                        ?.get("text")?.jsonObject?.get("runs")?.jsonArray
                        ?.joinToString("") { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull.orEmpty() }
                        ?.trim().orEmpty()
                    val col1Runs = cols?.getOrNull(1)?.jsonObject
                        ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObject
                        ?.get("text")?.jsonObject?.get("runs")?.jsonArray
                        ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull?.trim() }
                        .orEmpty()
                    var durSec = 0.0
                    val filtered = col1Runs.filter { tok ->
                        val isSep = tok == "•" || tok == "·" || tok.isBlank()
                        val isType = tok.equals("Song", true) || tok.equals("Video", true) ||
                            tok.equals("Canción", true) || tok.equals("Vídeo", true)
                        val isDur = Regex("^\\d{1,2}:\\d{2}(:\\d{2})?$").matches(tok)
                        if (isDur) durSec = parseDurationString(tok)
                        !isSep && !isType && !isDur
                    }
                    val artist = filtered.firstOrNull().orEmpty().ifBlank { "YouTube Music" }
                    val cover = mr["thumbnail"]?.jsonObject
                        ?.get("musicThumbnailRenderer")?.jsonObject
                        ?.get("thumbnail")?.jsonObject
                        ?.get("thumbnails")?.jsonArray
                        ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                        ?: if (vid != null) "https://i.ytimg.com/vi/$vid/hqdefault.jpg" else ""
                    if (!vid.isNullOrBlank() && title.isNotBlank()) {
                        out.add(
                            Track(
                                id = "yt_$vid",
                                title = title,
                                artist = artist,
                                durationSec = durSec,
                                coverUrl = cover,
                                youtubeId = vid,
                                platform = PlatformId.YOUTUBE.id,
                                codec = "AAC",
                                bitrateKbps = 256
                            )
                        )
                    }
                }
                elem.values.forEach { collectYtmTracks(it, out) }
            }
            is JsonArray -> elem.forEach { collectYtmTracks(it, out) }
            else -> Unit
        }
    }

    private fun parseDurationString(raw: String): Double {
        val parts = raw.split(":").mapNotNull { it.toDoubleOrNull() }
        return when (parts.size) {
            2 -> parts[0] * 60.0 + parts[1]
            3 -> parts[0] * 3600.0 + parts[1] * 60.0 + parts[2]
            else -> 0.0
        }
    }

    private suspend fun searchPiped(query: String): List<Track> {
        for (inst in pipedInstances) {
            val body = httpGet("$inst/search?q=${enc(query)}&filter=music_songs")
                ?: httpGet("$inst/search?q=${enc(query)}&filter=all")
                ?: continue
            val tracks = runCatching {
                val items = json.parseToJsonElement(body).jsonObject["items"]?.jsonArray
                    ?: return@runCatching emptyList()
                parsePipedStreamList(items)
            }.getOrNull().orEmpty()
            if (tracks.isNotEmpty()) return tracks.take(12)
        }
        return emptyList()
    }

    private suspend fun searchAudius(query: String): List<Track> {
        val hosts = listOf("https://api.audius.co", "https://discoveryprovider.audius.co")
        for (host in hosts) {
            val body = httpGet("$host/v1/tracks/search?query=${enc(query)}&app_name=Melodic&limit=12") ?: continue
            val parsed = runCatching {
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
                        audioUrl = "$host/v1/tracks/$id/stream?app_name=Melodic",
                        platform = PlatformId.MONOCHROME.id,
                        codec = "MP3",
                        bitrateKbps = 320,
                        sampleRateHz = 44100
                    )
                }
            }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) return parsed
        }
        return emptyList()
    }

    private suspend fun searchDeezer(query: String): List<Track> {
        val url = "https://api.deezer.com/search?q=${enc(query)}&limit=12"
        val body = httpGet(url) ?: return emptyList()
        return runCatching {
            val arr = json.parseToJsonElement(body).jsonObject["data"]?.jsonArray ?: return@runCatching emptyList()
            arr.mapNotNull { elem ->
                val obj = elem.jsonObject
                val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = obj["title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val preview = obj["preview"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val artist = obj["artist"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull ?: "Artist"
                val albumObj = obj["album"]?.jsonObject
                val album = albumObj?.get("title")?.jsonPrimitive?.contentOrNull ?: ""
                val cover = albumObj?.get("cover_big")?.jsonPrimitive?.contentOrNull
                    ?: albumObj?.get("cover_medium")?.jsonPrimitive?.contentOrNull ?: ""
                Track(
                    id = "deezer_$id",
                    title = title,
                    artist = artist,
                    album = album,
                    durationSec = 30.0,
                    coverUrl = cover,
                    audioUrl = preview,
                    platform = PlatformId.MONOCHROME.id,
                    codec = "MP3",
                    bitrateKbps = 128,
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

    // ---- Lyrics (LRCLIB + LRC Parser) ----

    suspend fun fetchLyricsOnline(track: Track): LyricsResult {
        val cleanTitle = track.title
            .replace(Regex("\\s*[\\[(](official|video|audio|lyrics|remaster|hd|4k).*?[\\])]", RegexOption.IGNORE_CASE), "")
            .trim()
        val cleanArtist = track.artist.split(",", "&", "feat.", "ft.").firstOrNull()?.trim().orEmpty()

        val durParam = if (track.durationSec > 10.0) "&duration=${track.durationSec.toInt()}" else ""
        val exactUrl = "https://lrclib.net/api/get?track_name=${enc(cleanTitle)}&artist_name=${enc(cleanArtist)}$durParam"
        httpGet(exactUrl)?.let { body ->
            parseLrclibObject(track.id, body)?.let { return it }
        }

        val searchUrl = "https://lrclib.net/api/search?track_name=${enc(cleanTitle)}&artist_name=${enc(cleanArtist)}"
        httpGet(searchUrl)?.let { searchBody ->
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
        val bases = if (plugin.serverUrl.isNotBlank()) {
            listOf(plugin.serverUrl.trimEnd('/'))
        } else {
            listOf(
                "https://de1.api.radio-browser.info",
                "https://fr1.api.radio-browser.info",
                "https://nl1.api.radio-browser.info"
            )
        }
        var body: String? = null
        for (base in bases) {
            body = httpGet("$base/json/stations/topvote/40")
            if (body != null) break
        }
        if (body == null) return emptyList()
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

    // ---- Device MediaStore Scanner & File Import ----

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
                val idCol = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
                val durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                if (idCol < 0) return@use
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = if (titleCol >= 0) cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown" else "Unknown"
                    val artist = if (artistCol >= 0) cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Unknown Artist" else "Unknown Artist"
                    val album = if (albumCol >= 0) cursor.getString(albumCol)?.takeIf { it != "<unknown>" } ?: "" else ""
                    val albumId = if (albumIdCol >= 0) cursor.getLong(albumIdCol) else 0L
                    val durMs = if (durCol >= 0) cursor.getLong(durCol) else 0L
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    val mime = (if (mimeCol >= 0) cursor.getString(mimeCol) else null) ?: "audio/mpeg"
                    val path = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val folder = path?.substringBeforeLast("/")

                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val artUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumId
                        ).toString()
                    } else ""
                    val codec = mime.substringAfter("/").uppercase().take(6)

                    tracks.add(
                        Track(
                            id = "local_ms_$id",
                            title = title,
                            artist = artist,
                            album = album,
                            durationSec = durMs / 1000.0,
                            coverUrl = artUri,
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
                    } catch (_: Throwable) {
                    } finally {
                        runCatching { mmr.release() }
                    }
                    val displayName = resolveDisplayName(uri)
                        .substringBeforeLast(".")
                        .ifBlank { "Imported Track" }
                    val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull() ?: "audio/mpeg"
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
            val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return@withContext "Folder" to emptyList()
            val folderName = docId.substringAfterLast("/").substringAfterLast(":").ifBlank { "Folder" }
            val result = mutableListOf<Uri>()
            val stack = ArrayDeque<String>()
            stack.add(docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            val audioExts = setOf("mp3", "flac", "m4a", "wav", "ogg", "opus", "aac", "m4b", "wma")
            while (stack.isNotEmpty() && result.size < 400) {
                val parentId = stack.removeFirst()
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
                runCatching {
                    context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
                        while (c.moveToNext()) {
                            val childId = c.getString(0) ?: continue
                            val mime = c.getString(1) ?: ""
                            val ext = childId.substringAfterLast(".", "").lowercase()
                            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                                stack.add(childId)
                            } else if (mime.startsWith("audio/") || ext in audioExts) {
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

    private fun String.decodeHtml(): String =
        this.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
}
