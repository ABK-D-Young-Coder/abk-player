package com.example.media

enum class MediaKind {
    VIDEO,
    AUDIO
}

data class VideoItem(
    val id: Long,
    val uri: String,
    val title: String,
    val fileName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val bucketId: String,
    val folderName: String
)

data class AudioItem(
    val id: Long,
    val uri: String,
    val title: String,
    val fileName: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val genre: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val mimeType: String,
    val bucketId: String,
    val folderName: String,
    val artworkUri: String?
)

data class MediaFolder(
    val bucketId: String,
    val name: String,
    val videoCount: Int,
    val audioCount: Int,
    val totalSizeBytes: Long,
    val previewUri: String?
)

data class ArtistGroup(
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val artworkUri: String?,
    val tracks: List<AudioItem>
)

data class AlbumGroup(
    val albumId: Long,
    val name: String,
    val artist: String,
    val trackCount: Int,
    val artworkUri: String?,
    val tracks: List<AudioItem>
)

data class LibraryStats(
    val totalVideos: Int = 0,
    val totalSongs: Int = 0,
    val totalFolders: Int = 0,
    val totalArtists: Int = 0,
    val totalAlbums: Int = 0,
    val totalStorageBytes: Long = 0L
)

data class GlobalSearchResults(
    val query: String = "",
    val videos: List<VideoItem> = emptyList(),
    val songs: List<AudioItem> = emptyList(),
    val artists: List<ArtistGroup> = emptyList(),
    val albums: List<AlbumGroup> = emptyList(),
    val folders: List<MediaFolder> = emptyList()
) {
    val isEmpty: Boolean
        get() = videos.isEmpty() && songs.isEmpty() && artists.isEmpty() && albums.isEmpty() && folders.isEmpty()
}
