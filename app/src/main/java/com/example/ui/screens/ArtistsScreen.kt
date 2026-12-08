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
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.media.ArtistGroup
import com.example.media.AudioItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MediaArtwork

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistsScreen(
    artists: List<ArtistGroup>,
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
    var selectedArtist by remember { mutableStateOf<ArtistGroup?>(null) }

    BackHandler(enabled = selectedArtist != null) {
        selectedArtist = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("artists_screen")
    ) {
        TopAppBar(
            title = { Text(selectedArtist?.name ?: "Artists") },
            navigationIcon = {
                IconButton(
                    onClick = {
                        if (selectedArtist != null) selectedArtist = null else onBack()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
        )

        val currentArtist = selectedArtist
        if (currentArtist == null) {
            if (artists.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Person,
                    title = "No artists available",
                    subtitle = "Music tracks with artist tags will appear grouped here.",
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(artists, key = { it.name }) { artist ->
                        GlassCard(
                            onClick = { selectedArtist = artist },
                            modifier = Modifier.fillMaxWidth().testTag("artist_card_${artist.name}"),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MediaArtwork(
                                    artworkUri = artist.artworkUri,
                                    isVideo = false,
                                    contentDescription = artist.name,
                                    modifier = Modifier.size(54.dp),
                                    cornerRadius = 27.dp
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(artist.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${artist.trackCount} tracks • ${artist.albumCount} albums",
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Button(
                        onClick = { onPlaySongs(currentArtist.tracks, 0) },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play All (${currentArtist.trackCount})")
                    }
                }
                itemsIndexed(currentArtist.tracks, key = { _, s -> s.uri }) { idx, song ->
                    AudioRowCard(
                        song = song,
                        isPlaying = song.uri == activePlayingUri,
                        isFavorite = favoriteUris.contains(song.uri),
                        onClick = { onPlaySongs(currentArtist.tracks, idx) },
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
