# Melodic — Native Android Music Player

Native Kotlin + Jetpack Compose rewrite of **Melodic** (`Dxid-tech/Rrr-Melodic-`).

## Features
- **Material 3 Obsidian Dark UI** with customizable accent swatches, bundled Plus Jakarta Sans / DM Sans / JetBrains Mono fonts, and bilingual EN/ES localization.
- **Media3 ExoPlayer Background Playback** with `MediaSessionService`, media notifications, audio focus handling, sleep timer, shuffle/repeat/infinite queue, and automatic fallback stream resolution.
- **32-Band Equalizer & DSP**: Selectable 5/10/16/32 bands, live response curve, 8 presets (Flat, Bass, Pop, Rock, Electronic, Vocal, Jazz, Custom), preamp, bass boost, virtualizer, and loudness enhancer.
- **Full Player & 13 Seek Bar Styles**: Standard, Vinyl, and Big Cover layouts, double-tap ±15s seek, synced LRC lyrics via LRCLIB with custom editing, codec/bitrate badge, and PNG share cards (1:1 and 9:16).
- **Local Library & Scanning**: Android `MediaStore` scanner, SAF audio file and folder tree importer, playlists, favorites, artists, albums, folders, genres, subscriptions, duplicate detection, and SQLite + DataStore persistence.
- **Multi-Source Search & Streaming Plugins**: Direct online search (JioSaavn, Audius, iTunes), Radio Browser, Internet Archive, Subsonic/OpenSubsonic/Navidrome/Airsonic/Ampache, Jellyfin, Plex, Funkwhale, Monochrome, M3U URL import, and network storage entries.
- **Backup & Restore**: Export and import local JSON backups directly from Settings.

## Notes
- Cloud account login and remote Firestore sync from the original web build were omitted in favor of local-first SQLite and DataStore persistence with JSON backup/restore.
