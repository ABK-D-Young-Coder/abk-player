package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.common.Formatters
import com.example.media.MediaFolder
import com.example.media.VideoItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoFoldersScreen(
    folders: List<MediaFolder>,
    videos: List<VideoItem>,
    favoriteUris: Set<String>,
    onBack: () -> Unit,
    onPlayVideo: (List<VideoItem>, Int) -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onAddToPlaylist: (VideoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFolder by remember { mutableStateOf<MediaFolder?>(null) }

    BackHandler(enabled = selectedFolder != null) {
        selectedFolder = null
    }

    val videoFolders = remember(folders) {
        folders.filter { it.videoCount > 0 }
    }

    val folderVideos = remember(selectedFolder, videos) {
        val current = selectedFolder ?: return@remember emptyList()
        videos.filter { it.bucketId == current.bucketId }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("video_folders_screen")
    ) {
        TopAppBar(
            title = {
                Text(selectedFolder?.name ?: "Video Folders")
            },
            navigationIcon = {
                IconButton(
                    onClick = {
                        if (selectedFolder != null) selectedFolder = null else onBack()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
        )

        if (selectedFolder == null) {
            if (videoFolders.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Folder,
                    title = "No video folders found",
                    subtitle = "Folders containing videos on your device will appear here.",
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(videoFolders, key = { it.bucketId }) { folder ->
                        GlassCard(
                            onClick = { selectedFolder = folder },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("folder_card_${folder.bucketId}"),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${folder.videoCount} videos • ${Formatters.formatFileSize(folder.totalSizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(folderVideos, key = { _, v -> v.uri }) { idx, video ->
                    VideoRowCard(
                        video = video,
                        isFavorite = favoriteUris.contains(video.uri),
                        onClick = { onPlayVideo(folderVideos, idx) },
                        onToggleFavorite = { onToggleFavorite(video) },
                        onAddToPlaylist = { onAddToPlaylist(video) }
                    )
                }
            }
        }
    }
}
