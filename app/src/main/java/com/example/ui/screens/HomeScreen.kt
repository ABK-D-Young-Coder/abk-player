package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.common.Formatters
import com.example.common.MediaPermissionState
import com.example.database.FavoriteEntity
import com.example.database.HistoryEntity
import com.example.media.AudioItem
import com.example.media.LibraryStats
import com.example.media.MediaKind
import com.example.media.VideoItem
import com.example.playback.MusicPlaybackState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MediaArtwork
import com.example.ui.components.PermissionRationaleCard
import com.example.ui.components.SectionHeader

@Composable
fun HomeScreen(
    permissionState: MediaPermissionState,
    isScanning: Boolean,
    stats: LibraryStats,
    musicState: MusicPlaybackState,
    continueWatching: List<HistoryEntity>,
    recentVideos: List<VideoItem>,
    recentMusicHistory: List<HistoryEntity>,
    allSongs: List<AudioItem>,
    allVideos: List<VideoItem>,
    favorites: List<FavoriteEntity>,
    onRequestPermissions: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onPlayVideo: (VideoItem, Long?) -> Unit,
    onPlaySongs: (List<AudioItem>, Int) -> Unit,
    onPlayHistoryItem: (HistoryEntity) -> Unit,
    onPlayFavoriteItem: (FavoriteEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // Top Branded Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ABK Player",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Your Media. Your Control.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row {
                    IconButton(
                        onClick = onRefreshLibrary,
                        modifier = Modifier.size(48.dp).testTag("home_refresh_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Library")
                    }
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.size(48.dp).testTag("home_search_button")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search Media")
                    }
                    IconButton(
                        onClick = onOpenFilePicker,
                        modifier = Modifier.size(48.dp).testTag("home_open_file_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = "Open Media File")
                    }
                }
            }
        }

        // Permission Gate if denied or partial
        if (permissionState == MediaPermissionState.DENIED || permissionState == MediaPermissionState.UNKNOWN) {
            item {
                PermissionRationaleCard(
                    onGrantPermission = onRequestPermissions,
                    onOpenFilePicker = onOpenFilePicker,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Prominent Now Playing Banner when media is active
        musicState.currentTrack?.let { activeTrack ->
            item {
                GlassCard(
                    onClick = onOpenMusicPlayer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("home_now_playing_card"),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MediaArtwork(
                            artworkUri = activeTrack.artworkUri,
                            isVideo = false,
                            contentDescription = activeTrack.title,
                            modifier = Modifier.size(58.dp),
                            cornerRadius = 14.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NOW PLAYING",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = activeTrack.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeTrack.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        ) {
                            IconButton(onClick = onToggleMusicPlayPause) {
                                Icon(
                                    imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (musicState.isPlaying) "Pause" else "Play",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                    if (musicState.durationMs > 0L) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = {
                                (musicState.positionMs.toFloat() / musicState.durationMs.toFloat()).coerceIn(0f, 1f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        // Quick Access Tiles + Media Library Statistics
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickAccessTile(
                        title = "Videos",
                        subtitle = "${stats.totalVideos} files",
                        icon = Icons.Rounded.Movie,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onOpenVideos,
                        modifier = Modifier.weight(1f).testTag("quick_videos_tile")
                    )
                    QuickAccessTile(
                        title = "Music",
                        subtitle = "${stats.totalSongs} tracks",
                        icon = Icons.Rounded.MusicNote,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenMusic,
                        modifier = Modifier.weight(1f).testTag("quick_music_tile")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickAccessTile(
                        title = "Folders",
                        subtitle = "${stats.totalFolders} folders",
                        icon = Icons.Rounded.Folder,
                        accent = Color(0xFF00D2FF),
                        onClick = onOpenFolders,
                        modifier = Modifier.weight(1f).testTag("quick_folders_tile")
                    )
                    QuickAccessTile(
                        title = "Favorites",
                        subtitle = "${favorites.size} saved",
                        icon = Icons.Rounded.Favorite,
                        accent = Color(0xFFFF5286),
                        onClick = onOpenFavorites,
                        modifier = Modifier.weight(1f).testTag("quick_favorites_tile")
                    )
                    QuickAccessTile(
                        title = "History",
                        subtitle = "${stats.totalArtists} artists",
                        icon = Icons.Rounded.History,
                        accent = Color(0xFF22D39A),
                        onClick = onOpenHistory,
                        modifier = Modifier.weight(1f).testTag("quick_history_tile")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatMiniItem("Videos", stats.totalVideos.toString())
                        StatMiniItem("Songs", stats.totalSongs.toString())
                        StatMiniItem("Albums", stats.totalAlbums.toString())
                        StatMiniItem("Library", Formatters.formatFileSize(stats.totalStorageBytes))
                    }
                }
            }
        }

        // Continue Watching
        if (continueWatching.isNotEmpty()) {
            item {
                SectionHeader(title = "Continue Watching", actionLabel = "History", onAction = onOpenHistory)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(continueWatching, key = { it.mediaUri }) { item ->
                        val progress = if (item.durationMs > 0L) {
                            (item.lastPositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else 0f
                        GlassCard(
                            onClick = { onPlayHistoryItem(item) },
                            modifier = Modifier.width(210.dp),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                            ) {
                                MediaArtwork(
                                    artworkUri = item.artworkUri,
                                    videoId = allVideos.firstOrNull { it.uri == item.mediaUri }?.id,
                                    isVideo = true,
                                    contentDescription = item.title,
                                    modifier = Modifier.fillMaxSize(),
                                    cornerRadius = 12.dp
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(6.dp)
                                ) {
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${Formatters.formatDuration(item.lastPositionMs)} / ${Formatters.formatDuration(item.durationMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // Recently Added Videos
        if (recentVideos.isNotEmpty()) {
            item {
                SectionHeader(title = "Recently Added Videos", actionLabel = "See All", onAction = onOpenVideos)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentVideos.take(10), key = { it.uri }) { video ->
                        GlassCard(
                            onClick = { onPlayVideo(video, null) },
                            modifier = Modifier.width(185.dp),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                            ) {
                                MediaArtwork(
                                    artworkUri = video.uri,
                                    videoId = video.id,
                                    isVideo = true,
                                    contentDescription = video.title,
                                    modifier = Modifier.fillMaxSize(),
                                    cornerRadius = 12.dp
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = Formatters.formatDuration(video.durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = video.folderName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // Recently Played Music
        if (recentMusicHistory.isNotEmpty()) {
            item {
                SectionHeader(title = "Recently Played Music", actionLabel = "Music", onAction = onOpenMusic)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentMusicHistory.take(10), key = { it.mediaUri }) { hist ->
                        GlassCard(
                            onClick = { onPlayHistoryItem(hist) },
                            modifier = Modifier.width(150.dp),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            MediaArtwork(
                                artworkUri = hist.artworkUri,
                                isVideo = false,
                                contentDescription = hist.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(124.dp),
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = hist.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = hist.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        } else if (allSongs.isNotEmpty()) {
            item {
                SectionHeader(title = "Quick Music Mix", actionLabel = "See All", onAction = onOpenMusic)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(allSongs.take(10), key = { it.uri }) { song ->
                        val idx = allSongs.indexOf(song)
                        GlassCard(
                            onClick = { onPlaySongs(allSongs, idx) },
                            modifier = Modifier.width(150.dp),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            MediaArtwork(
                                artworkUri = song.artworkUri,
                                isVideo = false,
                                contentDescription = song.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(124.dp),
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // Favorite Tracks
        if (favorites.isNotEmpty()) {
            item {
                SectionHeader(title = "Favorite Tracks", actionLabel = "See All", onAction = onOpenFavorites)
            }
            items(favorites.take(5), key = { it.mediaUri }) { fav ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPlayFavoriteItem(fav) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MediaArtwork(
                        artworkUri = fav.artworkUri,
                        isVideo = fav.mediaType == MediaKind.VIDEO.name,
                        contentDescription = fav.title,
                        modifier = Modifier.size(48.dp),
                        cornerRadius = 10.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fav.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(fav.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Text(
                        text = Formatters.formatDuration(fav.durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Empty Library Guidance
        if (!isScanning && stats.totalVideos == 0 && stats.totalSongs == 0 && permissionState == MediaPermissionState.GRANTED) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Movie,
                    title = "No local media found yet",
                    subtitle = "Add videos or music to your device storage, or pick any media file directly.",
                    actionLabel = "Open Media File",
                    onAction = onOpenFilePicker,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickAccessTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        onClick = onClick,
        modifier = modifier,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.12f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatMiniItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
