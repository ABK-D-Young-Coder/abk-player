package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.common.Formatters
import com.example.common.MediaPermissionState
import com.example.database.HistoryEntity
import com.example.media.VideoItem
import com.example.settings.SortBy
import com.example.settings.SortOrder
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MediaArtwork
import com.example.ui.components.PermissionRationaleCard
import com.example.ui.components.SortBar

private enum class VideoTab(val label: String) {
    ALL("All Videos"),
    RECENT_ADDED("Recently Added"),
    RECENT_PLAYED("Recently Played"),
    FAVORITES("Favorites")
}

@Composable
fun VideosScreen(
    permissionState: MediaPermissionState,
    videos: List<VideoItem>,
    recentHistory: List<HistoryEntity>,
    favoriteUris: Set<String>,
    sortBy: SortBy,
    sortOrder: SortOrder,
    onSortByChange: (SortBy) -> Unit,
    onToggleSortOrder: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onRefresh: () -> Unit,
    onOpenFolders: () -> Unit,
    onOpenSearch: () -> Unit,
    onPlayVideo: (List<VideoItem>, Int) -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onAddToPlaylist: (VideoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(VideoTab.ALL) }

    val displayedVideos = remember(selectedTab, videos, recentHistory, favoriteUris) {
        when (selectedTab) {
            VideoTab.ALL -> videos
            VideoTab.RECENT_ADDED -> videos.sortedByDescending { it.dateAddedSec }
            VideoTab.RECENT_PLAYED -> {
                val map = videos.associateBy { it.uri }
                recentHistory.mapNotNull { map[it.mediaUri] }
            }
            VideoTab.FAVORITES -> videos.filter { favoriteUris.contains(it.uri) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("videos_screen")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Videos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${videos.size} local videos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onOpenFolders, modifier = Modifier.size(48.dp).testTag("videos_folders_button")) {
                    Icon(Icons.Rounded.Folder, contentDescription = "Video Folders")
                }
                IconButton(onClick = onOpenSearch, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search Videos")
                }
                IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Videos")
                }
                IconButton(onClick = onOpenFilePicker, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Open Video File")
                }
            }
        }

        // Category Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(VideoTab.entries) { tab ->
                FilterChip(
                    selected = tab == selectedTab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("video_tab_${tab.name.lowercase()}")
                )
            }
        }

        SortBar(
            sortBy = sortBy,
            sortOrder = sortOrder,
            onSortByChange = onSortByChange,
            onToggleSortOrder = onToggleSortOrder
        )

        if (permissionState == MediaPermissionState.DENIED) {
            PermissionRationaleCard(
                onGrantPermission = onRequestPermission,
                onOpenFilePicker = onOpenFilePicker,
                modifier = Modifier.padding(16.dp)
            )
        } else if (displayedVideos.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Movie,
                title = "No videos in ${selectedTab.label}",
                subtitle = "Videos stored on your device will appear here automatically, or open a video file directly.",
                actionLabel = "Open Video File",
                onAction = onOpenFilePicker,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(displayedVideos, key = { _, v -> v.uri }) { index, video ->
                    VideoRowCard(
                        video = video,
                        isFavorite = favoriteUris.contains(video.uri),
                        onClick = { onPlayVideo(displayedVideos, index) },
                        onToggleFavorite = { onToggleFavorite(video) },
                        onAddToPlaylist = { onAddToPlaylist(video) }
                    )
                }
            }
        }
    }
}

@Composable
fun VideoRowCard(
    video: VideoItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val resBadge = Formatters.formatResolution(video.width, video.height)

    GlassCard(
        onClick = onClick,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_card_${video.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .height(74.dp)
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
                        .padding(4.dp)
                ) {
                    Text(
                        text = Formatters.formatDuration(video.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append(video.folderName)
                        append(" • ")
                        append(Formatters.formatFileSize(video.sizeBytes))
                        if (resBadge.isNotEmpty()) append(" • $resBadge")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Video options")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(if (isFavorite) "Remove from Favorites" else "Add to Favorites") },
                        leadingIcon = {
                            Icon(
                                if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleFavorite()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Playlist") },
                        leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
                        }
                    )
                }
            }
        }
    }
}
