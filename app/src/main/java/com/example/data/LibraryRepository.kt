package com.example.data

import com.example.database.AbkDatabase
import com.example.database.FavoriteEntity
import com.example.database.HistoryEntity
import com.example.database.PlaylistEntity
import com.example.database.PlaylistItemEntity
import com.example.database.PlaylistWithItems
import com.example.media.AlbumGroup
import com.example.media.ArtistGroup
import com.example.media.AudioItem
import com.example.media.GlobalSearchResults
import com.example.media.LibraryStats
import com.example.media.MediaFolder
import com.example.media.MediaKind
import com.example.media.MediaStoreRepository
import com.example.media.VideoItem
import com.example.settings.AppSettings
import com.example.settings.SettingsRepository
import com.example.settings.SortBy
import com.example.settings.SortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class LibraryRepository(
    private val mediaStoreRepository: MediaStoreRepository,
    private val database: AbkDatabase,
    private val settingsRepository: SettingsRepository
) {
    private val playlistDao = database.playlistDao()
    private val favoriteDao = database.favoriteDao()
    private val historyDao = database.historyDao()

    val isScanning = mediaStoreRepository.isScanning
    val scanError = mediaStoreRepository.lastError

    val allVideosRaw: Flow<List<VideoItem>> = mediaStoreRepository.videos
    val allSongsRaw: Flow<List<AudioItem>> = mediaStoreRepository.songs

    val visibleVideos: Flow<List<VideoItem>> = combine(
        mediaStoreRepository.videos,
        settingsRepository.settingsFlow
    ) { videos, settings ->
        val filtered = videos.filterNot { settings.hiddenFolderBuckets.contains(it.bucketId) }
        sortVideos(filtered, settings)
    }

    val visibleSongs: Flow<List<AudioItem>> = combine(
        mediaStoreRepository.songs,
        settingsRepository.settingsFlow
    ) { songs, settings ->
        val filtered = songs.filterNot { settings.hiddenFolderBuckets.contains(it.bucketId) }
        sortSongs(filtered, settings)
    }

    val allDiscoveredFolders: Flow<List<MediaFolder>> = combine(
        mediaStoreRepository.videos,
        mediaStoreRepository.songs
    ) { videos, songs ->
        buildFolders(videos, songs)
    }

    val visibleFolders: Flow<List<MediaFolder>> = combine(
        visibleVideos,
        visibleSongs
    ) { videos, songs ->
        buildFolders(videos, songs)
    }

    val artists: Flow<List<ArtistGroup>> = visibleSongs.map { songs ->
        songs.groupBy { it.artist }.map { (artist, tracks) ->
            ArtistGroup(
                name = artist,
                trackCount = tracks.size,
                albumCount = tracks.map { it.album }.distinct().size,
                artworkUri = tracks.firstOrNull { it.artworkUri != null }?.artworkUri,
                tracks = tracks.sortedBy { it.title.lowercase() }
            )
        }.sortedBy { it.name.lowercase() }
    }

    val albums: Flow<List<AlbumGroup>> = visibleSongs.map { songs ->
        songs.groupBy { it.albumId to it.album }.map { (key, tracks) ->
            AlbumGroup(
                albumId = key.first,
                name = key.second,
                artist = tracks.firstOrNull()?.artist ?: "Unknown Artist",
                trackCount = tracks.size,
                artworkUri = tracks.firstOrNull { it.artworkUri != null }?.artworkUri,
                tracks = tracks.sortedBy { it.title.lowercase() }
            )
        }.sortedBy { it.name.lowercase() }
    }

    val genres: Flow<List<String>> = visibleSongs.map { songs ->
        songs.map { it.genre }.distinct().sorted()
    }

    val libraryStats: Flow<LibraryStats> = combine(
        visibleVideos,
        visibleSongs,
        visibleFolders,
        artists,
        albums
    ) { videos, songs, folders, artistsList, albumsList ->
        LibraryStats(
            totalVideos = videos.size,
            totalSongs = songs.size,
            totalFolders = folders.size,
            totalArtists = artistsList.size,
            totalAlbums = albumsList.size,
            totalStorageBytes = videos.sumOf { it.sizeBytes } + songs.sumOf { it.sizeBytes }
        )
    }

    // Favorites
    val favorites: Flow<List<FavoriteEntity>> = favoriteDao.getAllFavorites()
    val favoriteUris: Flow<Set<String>> = favoriteDao.getFavoriteUris().map { it.toSet() }

    suspend fun toggleFavoriteVideo(video: VideoItem) {
        if (favoriteDao.isFavorite(video.uri)) {
            favoriteDao.removeFavorite(video.uri)
        } else {
            favoriteDao.addFavorite(
                FavoriteEntity(
                    mediaUri = video.uri,
                    mediaType = MediaKind.VIDEO.name,
                    title = video.title,
                    subtitle = video.folderName,
                    durationMs = video.durationMs,
                    sizeBytes = video.sizeBytes,
                    artworkUri = video.uri
                )
            )
        }
    }

    suspend fun toggleFavoriteAudio(song: AudioItem) {
        if (favoriteDao.isFavorite(song.uri)) {
            favoriteDao.removeFavorite(song.uri)
        } else {
            favoriteDao.addFavorite(
                FavoriteEntity(
                    mediaUri = song.uri,
                    mediaType = MediaKind.AUDIO.name,
                    title = song.title,
                    subtitle = "${song.artist} • ${song.album}",
                    durationMs = song.durationMs,
                    sizeBytes = song.sizeBytes,
                    artworkUri = song.artworkUri
                )
            )
        }
    }

    suspend fun toggleFavoriteGeneric(
        uri: String,
        kind: MediaKind,
        title: String,
        subtitle: String,
        durationMs: Long,
        sizeBytes: Long,
        artworkUri: String?
    ) {
        if (favoriteDao.isFavorite(uri)) {
            favoriteDao.removeFavorite(uri)
        } else {
            favoriteDao.addFavorite(
                FavoriteEntity(
                    mediaUri = uri,
                    mediaType = kind.name,
                    title = title,
                    subtitle = subtitle,
                    durationMs = durationMs,
                    sizeBytes = sizeBytes,
                    artworkUri = artworkUri
                )
            )
        }
    }

    suspend fun removeFavorite(uri: String) = favoriteDao.removeFavorite(uri)

    // History & Continue Watching
    val allHistory: Flow<List<HistoryEntity>> = historyDao.getAllHistory()
    val recentVideos: Flow<List<HistoryEntity>> = historyDao.getRecentByType(MediaKind.VIDEO.name, 12)
    val recentMusic: Flow<List<HistoryEntity>> = historyDao.getRecentByType(MediaKind.AUDIO.name, 12)
    val continueWatching: Flow<List<HistoryEntity>> = historyDao.getContinueWatching(10)

    suspend fun recordPlayback(
        uri: String,
        kind: MediaKind,
        title: String,
        subtitle: String,
        durationMs: Long,
        sizeBytes: Long,
        artworkUri: String?,
        positionMs: Long = 0L
    ) {
        val existing = historyDao.getHistoryForUri(uri)
        historyDao.upsertHistory(
            HistoryEntity(
                mediaUri = uri,
                mediaType = kind.name,
                title = title,
                subtitle = subtitle,
                durationMs = if (durationMs > 0L) durationMs else (existing?.durationMs ?: 0L),
                sizeBytes = if (sizeBytes > 0L) sizeBytes else (existing?.sizeBytes ?: 0L),
                artworkUri = artworkUri ?: existing?.artworkUri,
                lastPositionMs = if (positionMs > 0L) positionMs else (existing?.lastPositionMs ?: 0L),
                playCount = (existing?.playCount ?: 0) + 1,
                lastPlayedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updatePlaybackProgress(uri: String, positionMs: Long) {
        historyDao.updateProgress(uri, positionMs)
    }

    suspend fun getSavedPosition(uri: String): Long {
        return historyDao.getHistoryForUri(uri)?.lastPositionMs ?: 0L
    }

    suspend fun deleteHistoryItem(uri: String) = historyDao.deleteHistoryItem(uri)
    suspend fun clearHistory() = historyDao.clearHistory()

    // Playlists
    val playlistsWithItems: Flow<List<PlaylistWithItems>> = playlistDao.getAllPlaylistsWithItems()

    fun getPlaylistWithItems(playlistId: Long): Flow<PlaylistWithItems?> =
        playlistDao.getPlaylistWithItems(playlistId)

    fun getPlaylistItems(playlistId: Long): Flow<List<PlaylistItemEntity>> =
        playlistDao.getItemsForPlaylist(playlistId)

    suspend fun createPlaylist(name: String): Long {
        val trimmed = name.trim().ifBlank { "Untitled Playlist" }
        return playlistDao.insertPlaylist(PlaylistEntity(name = trimmed))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            playlistDao.renamePlaylist(playlistId, trimmed)
        }
    }

    suspend fun deletePlaylist(playlistId: Long) = playlistDao.deletePlaylist(playlistId)

    suspend fun addAudioToPlaylist(playlistId: Long, song: AudioItem) {
        playlistDao.addItemToPlaylist(
            playlistId,
            PlaylistItemEntity(
                playlistId = playlistId,
                mediaUri = song.uri,
                mediaType = MediaKind.AUDIO.name,
                title = song.title,
                subtitle = "${song.artist} • ${song.album}",
                durationMs = song.durationMs,
                sizeBytes = song.sizeBytes,
                artworkUri = song.artworkUri,
                positionIndex = 0
            )
        )
    }

    suspend fun addVideoToPlaylist(playlistId: Long, video: VideoItem) {
        playlistDao.addItemToPlaylist(
            playlistId,
            PlaylistItemEntity(
                playlistId = playlistId,
                mediaUri = video.uri,
                mediaType = MediaKind.VIDEO.name,
                title = video.title,
                subtitle = video.folderName,
                durationMs = video.durationMs,
                sizeBytes = video.sizeBytes,
                artworkUri = video.uri,
                positionIndex = 0
            )
        )
    }

    suspend fun removePlaylistItem(itemId: Long) = playlistDao.deletePlaylistItem(itemId)

    suspend fun reorderPlaylistItems(playlistId: Long, items: List<PlaylistItemEntity>) =
        playlistDao.reorderPlaylistItems(playlistId, items)

    // Search
    fun searchGlobal(queryFlow: Flow<String>): Flow<GlobalSearchResults> = combine(
        queryFlow,
        visibleVideos,
        visibleSongs,
        artists,
        albums,
        visibleFolders
    ) { values ->
        val rawQuery = values[0] as String
        @Suppress("UNCHECKED_CAST")
        val videos = values[1] as List<VideoItem>
        @Suppress("UNCHECKED_CAST")
        val songs = values[2] as List<AudioItem>
        @Suppress("UNCHECKED_CAST")
        val artistList = values[3] as List<ArtistGroup>
        @Suppress("UNCHECKED_CAST")
        val albumList = values[4] as List<AlbumGroup>
        @Suppress("UNCHECKED_CAST")
        val folderList = values[5] as List<MediaFolder>

        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) {
            GlobalSearchResults(query = rawQuery)
        } else {
            GlobalSearchResults(
                query = rawQuery,
                videos = videos.filter {
                    it.title.lowercase().contains(q) ||
                        it.fileName.lowercase().contains(q) ||
                        it.folderName.lowercase().contains(q)
                },
                songs = songs.filter {
                    it.title.lowercase().contains(q) ||
                        it.artist.lowercase().contains(q) ||
                        it.album.lowercase().contains(q) ||
                        it.fileName.lowercase().contains(q) ||
                        it.folderName.lowercase().contains(q)
                },
                artists = artistList.filter { it.name.lowercase().contains(q) },
                albums = albumList.filter {
                    it.name.lowercase().contains(q) || it.artist.lowercase().contains(q)
                },
                folders = folderList.filter { it.name.lowercase().contains(q) }
            )
        }
    }

    private fun buildFolders(videos: List<VideoItem>, songs: List<AudioItem>): List<MediaFolder> {
        val map = linkedMapOf<String, MutableList<Any>>()
        videos.forEach { map.getOrPut(it.bucketId) { mutableListOf() }.add(it) }
        songs.forEach { map.getOrPut(it.bucketId) { mutableListOf() }.add(it) }
        return map.map { (bucketId, items) ->
            val vList = items.filterIsInstance<VideoItem>()
            val aList = items.filterIsInstance<AudioItem>()
            val folderName = vList.firstOrNull()?.folderName
                ?: aList.firstOrNull()?.folderName
                ?: "Folder"
            MediaFolder(
                bucketId = bucketId,
                name = folderName,
                videoCount = vList.size,
                audioCount = aList.size,
                totalSizeBytes = vList.sumOf { it.sizeBytes } + aList.sumOf { it.sizeBytes },
                previewUri = vList.firstOrNull()?.uri ?: aList.firstOrNull { it.artworkUri != null }?.artworkUri
            )
        }.sortedBy { it.name.lowercase() }
    }

    private fun sortVideos(list: List<VideoItem>, settings: AppSettings): List<VideoItem> {
        val comparator: Comparator<VideoItem> = when (settings.sortBy) {
            SortBy.NAME -> compareBy { it.title.lowercase() }
            SortBy.DATE -> compareBy { it.dateAddedSec }
            SortBy.DURATION -> compareBy { it.durationMs }
            SortBy.SIZE -> compareBy { it.sizeBytes }
        }
        return if (settings.sortOrder == SortOrder.ASC) list.sortedWith(comparator)
        else list.sortedWith(comparator.reversed())
    }

    private fun sortSongs(list: List<AudioItem>, settings: AppSettings): List<AudioItem> {
        val comparator: Comparator<AudioItem> = when (settings.sortBy) {
            SortBy.NAME -> compareBy { it.title.lowercase() }
            SortBy.DATE -> compareBy { it.dateAddedSec }
            SortBy.DURATION -> compareBy { it.durationMs }
            SortBy.SIZE -> compareBy { it.sizeBytes }
        }
        return if (settings.sortOrder == SortOrder.ASC) list.sortedWith(comparator)
        else list.sortedWith(comparator.reversed())
    }
}
