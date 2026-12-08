package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.media.AlbumGroup
import com.example.media.AudioItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MediaArtwork

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumsScreen(
    albums: List<AlbumGroup>,
    favoriteUris: Set<String>,
    activePlayingUri: String?,
    onBack: () -> Unit,
    onPlaySongs: (List<AudioItem>, Int) -> Unit,
    onPlayNext: (AudioItem) -> Unit,
    onAddToQueue: (AudioItem) -> Unit,
    onToggleFavorite: (AudioItem) -> Unit,
    onAddToPlaylist: (AudioItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedAlbum by remember { mutableStateOf<AlbumGroup?>(null) }

    BackHandler(enabled = selectedAlbum != null) {
        selectedAlbum = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("albums_screen")
    ) {
        TopAppBar(
            title = { Text(selectedAlbum?.name ?: "Albums") },
            navigationIcon = {
                IconButton(
                    onClick = {
                        if (selectedAlbum != null) selectedAlbum = null else onBack()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
        )

        val currentAlbum = selectedAlbum
        if (currentAlbum == null) {
            if (albums.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Album,
                    title = "No albums available",
                    subtitle = "Audio tracks grouped by album will appear here.",
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(albums, key = { "${it.albumId}_${it.name}" }) { album ->
                        GlassCard(
                            onClick = { selectedAlbum = album },
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier.testTag("album_card_${album.albumId}")
                        ) {
                            MediaArtwork(
                                artworkUri = album.artworkUri,
                                isVideo = false,
                                contentDescription = album.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f),
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${album.artist} • ${album.trackCount} tracks",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Button(
                        onClick = { onPlaySongs(currentAlbum.tracks, 0) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play Album (${currentAlbum.trackCount})")
                    }
                }
                itemsIndexed(currentAlbum.tracks, key = { _, s -> s.uri }) { idx, song ->
                    AudioRowCard(
                        song = song,
                        isPlaying = song.uri == activePlayingUri,
                        isFavorite = favoriteUris.contains(song.uri),
                        onClick = { onPlaySongs(currentAlbum.tracks, idx) },
                        onToggleFavorite = { onToggleFavorite(song) },
                        onPlayNext = { onPlayNext(song) },
                        onAddToQueue = { onAddToQueue(song) },
                        onAddToPlaylist = { onAddToPlaylist(song) }
                    )
                }
            }
        }
    }
}
