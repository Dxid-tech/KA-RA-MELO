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
  private fun String.decodeHtml(): String =
        this.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
}

Finalizad
         o          o
