package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.media.AlbumGroup
import com.example.media.ArtistGroup
import com.example.media.AudioItem
import com.example.media.GlobalSearchResults
import com.example.media.VideoItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MediaArtwork
import com.example.ui.components.SectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    query: String,
    results: GlobalSearchResults,
    favoriteUris: Set<String>,
    activePlayingUri: String?,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onPlayVideo: (List<VideoItem>, Int) -> Unit,
    onPlaySongs: (List<AudioItem>, Int) -> Unit,
    onToggleFavoriteVideo: (VideoItem) -> Unit,
    onToggleFavoriteAudio: (AudioItem) -> Unit,
    onAddVideoToPlaylist: (VideoItem) -> Unit,
    onAddAudioToPlaylist: (AudioItem) -> Unit,
    onAddToQueue: (AudioItem) -> Unit,
    onPlayNext: (AudioItem) -> Unit,
    onOpenFolders: () -> Unit,
    onPlayArtist: (ArtistGroup) -> Unit,
    onPlayAlbum: (AlbumGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("search_screen")
    ) {
        TopAppBar(
            title = { Text("Search Library") },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
        )

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text("Search songs, artists, albums, videos, folders...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("search_input_field")
        )

        if (query.isBlank()) {
            EmptyStateCard(
                icon = Icons.Rounded.Search,
                title = "Find any media instantly",
                subtitle = "Search by song title, artist, album, video title, file name, or folder name.",
                modifier = Modifier.padding(16.dp)
            )
        } else if (results.isEmpty) {
            EmptyStateCard(
                icon = Icons.Rounded.Search,
                title = "No results for \"$query\"",
                subtitle = "Try another keyword or refresh your media library in Settings.",
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (results.videos.isNotEmpty()) {
                    item { SectionHeader("Videos (${results.videos.size})") }
                    itemsIndexed(results.videos, key = { _, v -> "v_${v.uri}" }) { idx, video ->
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            VideoRowCard(
                                video = video,
                                isFavorite = favoriteUris.contains(video.uri),
                                onClick = { onPlayVideo(results.videos, idx) },
                                onToggleFavorite = { onToggleFavoriteVideo(video) },
                                onAddToPlaylist = { onAddVideoToPlaylist(video) }
                            )
                        }
                    }
                }

                if (results.songs.isNotEmpty()) {
                    item { SectionHeader("Songs (${results.songs.size})") }
                    itemsIndexed(results.songs, key = { _, s -> "s_${s.uri}" }) { idx, song ->
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            AudioRowCard(
                                song = song,
                                isPlaying = song.uri == activePlayingUri,
                                isFavorite = favoriteUris.contains(song.uri),
                                onClick = { onPlaySongs(results.songs, idx) },
                                onToggleFavorite = { onToggleFavoriteAudio(song) },
                                onPlayNext = { onPlayNext(song) },
                                onAddToQueue = { onAddToQueue(song) },
                                onAddToPlaylist = { onAddAudioToPlaylist(song) }
                            )
                        }
                    }
                }

                if (results.artists.isNotEmpty()) {
                    item { SectionHeader("Artists (${results.artists.size})") }
                    items(results.artists, key = { "ar_${it.name}" }) { artist ->
                        GlassCard(
                            onClick = { onPlayArtist(artist) },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(artist.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${artist.trackCount} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                if (results.albums.isNotEmpty()) {
                    item { SectionHeader("Albums (${results.albums.size})") }
                    items(results.albums, key = { "al_${it.albumId}_${it.name}" }) { album ->
                        GlassCard(
                            onClick = { onPlayAlbum(album) },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MediaArtwork(album.artworkUri, isVideo = false, contentDescription = album.name, modifier = Modifier.size(44.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(album.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${album.artist} • ${album.trackCount} tracks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                if (results.folders.isNotEmpty()) {
                    item { SectionHeader("Folders (${results.folders.size})") }
                    items(results.folders, key = { "fd_${it.bucketId}" }) { folder ->
                        GlassCard(
                            onClick = onOpenFolders,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(folder.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${folder.videoCount} videos • ${folder.audioCount} songs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
