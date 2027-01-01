package com.app.melodic.player.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.app.melodic.player.model.ImportedArtist
import com.app.melodic.player.model.NetworkStorageEntry
import com.app.melodic.player.model.Playlist
import com.app.melodic.player.model.RegisteredFolder
import com.app.melodic.player.model.StreamingPluginEntry
import com.app.melodic.player.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class MelodicDatabase(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS tracks (
                id TEXT PRIMARY KEY,
                payload TEXT NOT NULL,
                added_at INTEGER NOT NULL DEFAULT 0,
                last_played_at INTEGER NOT NULL DEFAULT 0,
                play_count INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS playlists (
                id TEXT PRIMARY KEY,
                payload TEXT NOT NULL,
                updated_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS liked_track_ids (
                track_id TEXT PRIMARY KEY,
                liked_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS recent_history (
                track_id TEXT PRIMARY KEY,
                played_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS subscriptions (
                id TEXT PRIMARY KEY,
                payload TEXT NOT NULL,
                added_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS registered_folders (
                id TEXT PRIMARY KEY,
                payload TEXT NOT NULL,
                added_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS streaming_plugins (
                id TEXT PRIMARY KEY,
                payload TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS network_storages (
                id TEXT PRIMARY KEY,
                payload TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS custom_lyrics (
                track_id TEXT PRIMARY KEY,
                raw_lrc TEXT NOT NULL,
                updated_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS hidden_album_keys (
                album_key TEXT PRIMARY KEY
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS recent_searches (
                query TEXT PRIMARY KEY,
                searched_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    // ---- Tracks ----

    suspend fun getAllTracks(): List<Track> = withContext(Dispatchers.IO) {
        val result = mutableListOf<Track>()
        readableDatabase.rawQuery(
            "SELECT payload FROM tracks ORDER BY added_at DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                runCatching { json.decodeFromString<Track>(cursor.getString(0)) }
                    .onSuccess { result.add(it) }
            }
        }
        result
    }

    suspend fun upsertTrack(track: Track) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", track.id)
            put("payload", json.encodeToString(track))
            put("added_at", track.addedAt)
            put("last_played_at", track.lastPlayedAt)
            put("play_count", track.playCount)
        }
        writableDatabase.insertWithOnConflict("tracks", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    suspend fun upsertTracks(tracks: List<Track>) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            tracks.forEach { track ->
                val values = ContentValues().apply {
                    put("id", track.id)
                    put("payload", json.encodeToString(track))
                    put("added_at", track.addedAt)
                    put("last_played_at", track.lastPlayedAt)
                    put("play_count", track.playCount)
                }
                db.insertWithOnConflict("tracks", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun deleteTrack(trackId: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("tracks", "id = ?", arrayOf(trackId))
        writableDatabase.delete("liked_track_ids", "track_id = ?", arrayOf(trackId))
        writableDatabase.delete("recent_history", "track_id = ?", arrayOf(trackId))
    }

    suspend fun recordPlay(track: Track) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = track.copy(playCount = track.playCount + 1, lastPlayedAt = now)
        val db = writableDatabase
        db.beginTransaction()
        try {
            val tv = ContentValues().apply {
                put("id", updated.id)
                put("payload", json.encodeToString(updated))
                put("added_at", updated.addedAt)
                put("last_played_at", updated.lastPlayedAt)
                put("play_count", updated.playCount)
            }
            db.insertWithOnConflict("tracks", null, tv, SQLiteDatabase.CONFLICT_REPLACE)

            val hv = ContentValues().apply {
                put("track_id", updated.id)
                put("played_at", now)
            }
            db.insertWithOnConflict("recent_history", null, hv, SQLiteDatabase.CONFLICT_REPLACE)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun getRecentHistoryIds(limit: Int = 50): List<String> = withContext(Dispatchers.IO) {
        val ids = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT track_id FROM recent_history ORDER BY played_at DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) ids.add(cursor.getString(0))
        }
        ids
    }

    // ---- Likes ----

    suspend fun getLikedIds(): Set<String> = withContext(Dispatchers.IO) {
        val ids = linkedSetOf<String>()
        readableDatabase.rawQuery(
            "SELECT track_id FROM liked_track_ids ORDER BY liked_at DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) ids.add(cursor.getString(0))
        }
        ids
    }

    suspend fun setLiked(trackId: String, liked: Boolean) = withContext(Dispatchers.IO) {
        if (liked) {
            val values = ContentValues().apply {
                put("track_id", trackId)
                put("liked_at", System.currentTimeMillis())
            }
            writableDatabase.insertWithOnConflict(
                "liked_track_ids",
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )
        } else {
            writableDatabase.delete("liked_track_ids", "track_id = ?", arrayOf(trackId))
        }
    }

    // ---- Playlists ----

    suspend fun getAllPlaylists(): List<Playlist> = withContext(Dispatchers.IO) {
        val result = mutableListOf<Playlist>()
        readableDatabase.rawQuery(
            "SELECT payload FROM playlists ORDER BY updated_at DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                runCatching { json.decodeFromString<Playlist>(cursor.getString(0)) }
                    .onSuccess { result.add(it) }
            }
        }
        result
    }

    suspend fun upsertPlaylist(playlist: Playlist) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", playlist.id)
            put("payload", json.encodeToString(playlist))
            put("updated_at", playlist.updatedAt)
        }
        writableDatabase.insertWithOnConflict("playlists", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    suspend fun deletePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("playlists", "id = ?", arrayOf(playlistId))
    }

    // ---- Subscriptions ----

    suspend fun getAllSubscriptions(): List<ImportedArtist> = withContext(Dispatchers.IO) {
        val result = mutableListOf<ImportedArtist>()
        readableDatabase.rawQuery(
            "SELECT payload FROM subscriptions ORDER BY added_at DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                runCatching { json.decodeFromString<ImportedArtist>(cursor.getString(0)) }
                    .onSuccess { result.add(it) }
            }
        }
        result
    }

    suspend fun upsertSubscription(artist: ImportedArtist) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", artist.id)
            put("payload", json.encodeToString(artist))
            put("added_at", artist.addedAt)
        }
        writableDatabase.insertWithOnConflict("subscriptions", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    suspend fun deleteSubscription(id: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("subscriptions", "id = ?", arrayOf(id))
    }

    // ---- Folders ----

    suspend fun getAllFolders(): List<RegisteredFolder> = withContext(Dispatchers.IO) {
        val result = mutableListOf<RegisteredFolder>()
        readableDatabase.rawQuery(
            "SELECT payload FROM registered_folders ORDER BY added_at DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                runCatching { json.decodeFromString<RegisteredFolder>(cursor.getString(0)) }
                    .onSuccess { result.add(it) }
            }
        }
        result
    }

    suspend fun upsertFolder(folder: RegisteredFolder) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", folder.id)
            put("payload", json.encodeToString(folder))
            put("added_at", folder.addedAt)
        }
        writableDatabase.insertWithOnConflict(
            "registered_folders",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    suspend fun deleteFolder(id: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("registered_folders", "id = ?", arrayOf(id))
    }

    // ---- Streaming Plugins ----

    suspend fun getAllPlugins(): List<StreamingPluginEntry> = withContext(Dispatchers.IO) {
        val result = mutableListOf<StreamingPluginEntry>()
        readableDatabase.rawQuery("SELECT payload FROM streaming_plugins", null).use { cursor ->
            while (cursor.moveToNext()) {
                runCatching { json.decodeFromString<StreamingPluginEntry>(cursor.getString(0)) }
                    .onSuccess { result.add(it) }
            }
        }
        result
    }

    suspend fun upsertPlugin(entry: StreamingPluginEntry) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", entry.id)
            put("payload", json.encodeToString(entry))
        }
        writableDatabase.insertWithOnConflict(
            "streaming_plugins",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    suspend fun deletePlugin(id: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("streaming_plugins", "id = ?", arrayOf(id))
    }

    // ---- Network Storages ----

    suspend fun getAllNetworkStorages(): List<NetworkStorageEntry> = withContext(Dispatchers.IO) {
        val result = mutableListOf<NetworkStorageEntry>()
        readableDatabase.rawQuery("SELECT payload FROM network_storages", null).use { cursor ->
            while (cursor.moveToNext()) {
                runCatching { json.decodeFromString<NetworkStorageEntry>(cursor.getString(0)) }
                    .onSuccess { result.add(it) }
            }
        }
        result
    }

    suspend fun upsertNetworkStorage(entry: NetworkStorageEntry) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("id", entry.id)
            put("payload", json.encodeToString(entry))
        }
        writableDatabase.insertWithOnConflict(
            "network_storages",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    suspend fun deleteNetworkStorage(id: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("network_storages", "id = ?", arrayOf(id))
    }

    // ---- Custom Lyrics ----

    suspend fun getCustomLyrics(trackId: String): String? = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery(
            "SELECT raw_lrc FROM custom_lyrics WHERE track_id = ?",
            arrayOf(trackId)
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    suspend fun saveCustomLyrics(trackId: String, rawLrc: String) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("track_id", trackId)
            put("raw_lrc", rawLrc)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(
            "custom_lyrics",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    // ---- Hidden Albums ----

    suspend fun getHiddenAlbumKeys(): Set<String> = withContext(Dispatchers.IO) {
        val set = mutableSetOf<String>()
        readableDatabase.rawQuery("SELECT album_key FROM hidden_album_keys", null).use { cursor ->
            while (cursor.moveToNext()) set.add(cursor.getString(0))
        }
        set
    }

    suspend fun setAlbumHidden(albumKey: String, hidden: Boolean) = withContext(Dispatchers.IO) {
        if (hidden) {
            val values = ContentValues().apply { put("album_key", albumKey) }
            writableDatabase.insertWithOnConflict(
                "hidden_album_keys",
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )
        } else {
            writableDatabase.delete("hidden_album_keys", "album_key = ?", arrayOf(albumKey))
        }
    }

    // ---- Recent Searches ----

    suspend fun getRecentSearches(limit: Int = 14): List<String> = withContext(Dispatchers.IO) {
        val list = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT query FROM recent_searches ORDER BY searched_at DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) list.add(cursor.getString(0))
        }
        list
    }

    suspend fun addRecentSearch(query: String) = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isEmpty()) return@withContext
        val values = ContentValues().apply {
            put("query", clean)
            put("searched_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(
            "recent_searches",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    suspend fun clearRecentSearches() = withContext(Dispatchers.IO) {
        writableDatabase.delete("recent_searches", null, null)
    }

    suspend fun clearAllUserData() = withContext(Dispatchers.IO) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            listOf(
                "tracks", "playlists", "liked_track_ids", "recent_history",
                "subscriptions", "registered_folders", "streaming_plugins",
                "network_storages", "custom_lyrics", "hidden_album_keys", "recent_searches"
            ).forEach { table ->
                db.delete(table, null, null)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        private const val DB_NAME = "melodic_player.db"
        private const val DB_VERSION = 1
    }
}
