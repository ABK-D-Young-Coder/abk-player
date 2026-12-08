package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.common.Formatters
import com.example.common.MediaPermissionState
import com.example.database.HistoryEntity
import com.example.media.AudioItem
import com.example.media.MediaFolder
import com.example.settings.SortBy
import com.example.settings.SortOrder
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GlassCard
import com.example.ui.components.MediaArtwork
import com.example.ui.components.PermissionRationaleCard
import com.example.ui.components.PlayingBadge
import com.example.ui.components.SortBar

@Composable
fun MusicScreen(
    permissionState: MediaPermissionState,
    songs: List<AudioItem>,
    genres: List<String>,
    folders: List<MediaFolder>,
    recentMusicHistory: List<HistoryEntity>,
    favoriteUris: Set<String>,
    activePlayingUri: String?,
    sortBy: SortBy,
    sortOrder: SortOrder,
    onSortByChange: (SortBy) -> Unit,
    onToggleSortOrder: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenArtists: () -> Unit,
    onOpenAlbums: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenHistory: () -> Unit,
    onPlaySongs: (List<AudioItem>, Int) -> Unit,
    onShufflePlay: (List<AudioItem>) -> Unit,
    onPlayNext: (AudioItem) -> Unit,
    onAddToQueue: (AudioItem) -> Unit,
    onToggleFavorite: (AudioItem) -> Unit,
    onAddToPlaylist: (AudioItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGenre by remember { mutableStateOf<String?>(null) }
    var selectedFolderBucket by remember { mutableStateOf<String?>(null) }
    var showRecentOnly by remember { mutableStateOf(false) }

    val audioFolders = remember(folders) { folders.filter { it.audioCount > 0 } }

    val displayedSongs = remember(songs, selectedGenre, selectedFolderBucket, showRecentOnly, recentMusicHistory) {
        var base = if (showRecentOnly) {
            val map = songs.associateBy { it.uri }
            recentMusicHistory.mapNotNull { map[it.mediaUri] }
        } else {
            songs
        }
        if (selectedGenre != null) {
            base = base.filter { it.genre == selectedGenre }
        }
        if (selectedFolderBucket != null) {
            base = base.filter { it.bucketId == selectedFolderBucket }
        }
        base
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("music_screen")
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
                Text("Music", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${songs.size} audio tracks",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onOpenSearch, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search Music")
                }
                IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Music")
                }
                IconButton(onClick = onOpenFilePicker, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Open Audio File")
                }
            }
        }

        // Quick Library Category Chips (Artists, Albums, Favorites, Recently Played)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                AssistChip(
                    onClick = onOpenArtists,
                    label = { Text("Artists") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("music_artists_chip")
                )
            }
            item {
                AssistChip(
                    onClick = onOpenAlbums,
                    label = { Text("Albums") },
                    leadingIcon = { Icon(Icons.Rounded.Album, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("music_albums_chip")
                )
            }
            item {
                FilterChip(
                    selected = showRecentOnly,
                    onClick = { showRecentOnly = !showRecentOnly },
                    label = { Text("Recently Played") },
                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
            item {
                AssistChip(
                    onClick = onOpenFavorites,
                    label = { Text("Favorites") },
                    leadingIcon = { Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
        }

        // Folder & Genre Filters
        if (audioFolders.isNotEmpty() || genres.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(audioFolders, key = { "f_${it.bucketId}" }) { folder ->
                    FilterChip(
                        selected = selectedFolderBucket == folder.bucketId,
                        onClick = {
                            selectedFolderBucket = if (selectedFolderBucket == folder.bucketId) null else folder.bucketId
                        },
                        label = { Text("${folder.name} (${folder.audioCount})") },
                        leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
                if (genres.size > 1) {
                    items(genres, key = { "g_$it" }) { genre ->
                        FilterChip(
                            selected = selectedGenre == genre,
                            onClick = {
                                selectedGenre = if (selectedGenre == genre) null else genre
                            },
                            label = { Text(genre) }
                        )
                    }
                }
            }
        }

        SortBar(
            sortBy = sortBy,
            sortOrder = sortOrder,
            onSortByChange = onSortByChange,
            onToggleSortOrder = onToggleSortOrder
        )

        if (displayedSongs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onPlaySongs(displayedSongs, 0) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("music_play_all_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play All")
                }
                OutlinedButton(
                    onClick = { onShufflePlay(displayedSongs) },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("music_shuffle_button")
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Shuffle")
                }
            }
        }

        if (permissionState == MediaPermissionState.DENIED) {
            PermissionRationaleCard(
                onGrantPermission = onRequestPermission,
                onOpenFilePicker = onOpenFilePicker,
                modifier = Modifier.padding(16.dp)
            )
        } else if (displayedSongs.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.MusicNote,
                title = "No songs found",
                subtitle = "Audio files stored on your device will appear here automatically, or open an audio file directly.",
                actionLabel = "Open Audio File",
                onAction = onOpenFilePicker,
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(displayedSongs, key = { _, s -> s.uri }) { index, song ->
                    AudioRowCard(
                        song = song,
                        isPlaying = song.uri == activePlayingUri,
                        isFavorite = favoriteUris.contains(song.uri),
                        onClick = { onPlaySongs(displayedSongs, index) },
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

@Composable
fun AudioRowCard(
    song: AudioItem,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    GlassCard(
        onClick = onClick,
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audio_card_${song.id}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MediaArtwork(
                artworkUri = song.artworkUri,
                isVideo = false,
                contentDescription = song.title,
                modifier = Modifier.size(52.dp),
                cornerRadius = 12.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isPlaying) {
                        Spacer(modifier = Modifier.width(6.dp))
                        PlayingBadge()
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${song.artist} • ${song.album}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${Formatters.formatDuration(song.durationMs)} • ${Formatters.formatFileSize(song.sizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Track options")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Play Next") },
                        leadingIcon = { Icon(Icons.Rounded.PlaylistPlay, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onPlayNext()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Queue") },
                        leadingIcon = { Icon(Icons.Rounded.QueueMusic, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onAddToQueue()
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
