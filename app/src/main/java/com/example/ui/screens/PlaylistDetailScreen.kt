package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.common.Formatters
import com.example.database.PlaylistItemEntity
import com.example.database.PlaylistWithItems
import com.example.media.AudioItem
import com.example.media.MediaKind
import com.example.media.VideoItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MediaArtwork

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlistWithItems: PlaylistWithItems?,
    availableSongs: List<AudioItem>,
    availableVideos: List<VideoItem>,
    onBack: () -> Unit,
    onPlayFromIndex: (List<PlaylistItemEntity>, Int) -> Unit,
    onAddSongToPlaylist: (AudioItem) -> Unit,
    onAddVideoToPlaylist: (VideoItem) -> Unit,
    onAddSongToQueue: (PlaylistItemEntity) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onMoveItem: (List<PlaylistItemEntity>, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddMediaSheet by remember { mutableStateOf(false) }

    val orderedItems = remember(playlistWithItems) {
        playlistWithItems?.items?.sortedBy { it.positionIndex } ?: emptyList()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("playlist_detail_screen")
    ) {
        TopAppBar(
            title = { Text(playlistWithItems?.playlist?.name ?: "Playlist") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = { showAddMediaSheet = true },
                    modifier = Modifier.size(48.dp).testTag("playlist_add_tracks_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add media to playlist")
                }
            }
        )

        if (orderedItems.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.QueueMusic,
                title = "Playlist is empty",
                subtitle = "Add songs or videos from your library to build this playlist.",
                actionLabel = "Add Media",
                onAction = { showAddMediaSheet = true },
                modifier = Modifier.padding(16.dp)
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onPlayFromIndex(orderedItems, 0) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("playlist_play_all_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play All (${orderedItems.size})")
                }
                OutlinedButton(
                    onClick = { showAddMediaSheet = true },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Media")
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(orderedItems, key = { _, item -> item.id }) { index, item ->
                    GlassCard(
                        onClick = { onPlayFromIndex(orderedItems, index) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MediaArtwork(
                                artworkUri = item.artworkUri,
                                isVideo = item.mediaType == MediaKind.VIDEO.name,
                                contentDescription = item.title,
                                modifier = Modifier.size(46.dp),
                                cornerRadius = 10.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${item.subtitle} • ${Formatters.formatDuration(item.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (index > 0) {
                                IconButton(
                                    onClick = { onMoveItem(orderedItems, index, index - 1) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (index < orderedItems.lastIndex) {
                                IconButton(
                                    onClick = { onMoveItem(orderedItems, index, index + 1) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (item.mediaType == MediaKind.AUDIO.name) {
                                IconButton(
                                    onClick = { onAddSongToQueue(item) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Rounded.QueueMusic, contentDescription = "Add to queue", modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(
                                onClick = { onRemoveItem(item.id) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove from playlist",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMediaSheet) {
        var showSongsTab by remember { mutableStateOf(true) }
        ModalBottomSheet(onDismissRequest = { showAddMediaSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showSongsTab = true },
                        modifier = Modifier.weight(1f),
                        enabled = !showSongsTab
                    ) {
                        Text("Songs (${availableSongs.size})")
                    }
                    Button(
                        onClick = { showSongsTab = false },
                        modifier = Modifier.weight(1f),
                        enabled = showSongsTab
                    ) {
                        Text("Videos (${availableVideos.size})")
                    }
                }
                LazyColumn {
                    if (showSongsTab) {
                        items(availableSongs, key = { it.uri }) { song ->
                            ListItem(
                                headlineContent = { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                supportingContent = { Text(song.artist, maxLines = 1) },
                                leadingContent = {
                                    MediaArtwork(song.artworkUri, isVideo = false, contentDescription = null, modifier = Modifier.size(42.dp))
                                },
                                trailingContent = {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add", tint = MaterialTheme.colorScheme.primary)
                                },
                                modifier = Modifier.clickable {
                                    onAddSongToPlaylist(song)
                                }
                            )
                        }
                    } else {
                        items(availableVideos, key = { it.uri }) { video ->
                            ListItem(
                                headlineContent = { Text(video.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                supportingContent = { Text(video.folderName, maxLines = 1) },
                                leadingContent = {
                                    MediaArtwork(video.uri, videoId = video.id, isVideo = true, contentDescription = null, modifier = Modifier.size(42.dp))
                                },
                                trailingContent = {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add", tint = MaterialTheme.colorScheme.primary)
                                },
                                modifier = Modifier.clickable {
                                    onAddVideoToPlaylist(video)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
