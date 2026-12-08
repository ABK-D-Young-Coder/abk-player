package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.common.MediaPermissionState
import com.example.data.LibraryRepository
import com.example.database.FavoriteEntity
import com.example.database.HistoryEntity
import com.example.media.AlbumGroup
import com.example.media.ArtistGroup
import com.example.media.AudioItem
import com.example.media.GlobalSearchResults
import com.example.media.LibraryStats
import com.example.media.MediaFolder
import com.example.media.MediaKind
import com.example.media.MediaStoreRepository
import com.example.media.VideoItem
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class LibraryViewModel(
    private val mediaStoreRepository: MediaStoreRepository,
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    private val _permissionState = MutableStateFlow(mediaStoreRepository.checkPermissionState())
    val permissionState: StateFlow<MediaPermissionState> = _permissionState.asStateFlow()

    val isScanning: StateFlow<Boolean> = libraryRepository.isScanning
    val scanError: StateFlow<String?> = libraryRepository.scanError

    val videos: StateFlow<List<VideoItem>> = libraryRepository.visibleVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val songs: StateFlow<List<AudioItem>> = libraryRepository.visibleSongs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visibleFolders: StateFlow<List<MediaFolder>> = libraryRepository.visibleFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDiscoveredFolders: StateFlow<List<MediaFolder>> = libraryRepository.allDiscoveredFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<ArtistGroup>> = libraryRepository.artists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<AlbumGroup>> = libraryRepository.albums
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<String>> = libraryRepository.genres
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val libraryStats: StateFlow<LibraryStats> = libraryRepository.libraryStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryStats())

    val favorites: StateFlow<List<FavoriteEntity>> = libraryRepository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteUris: StateFlow<Set<String>> = libraryRepository.favoriteUris
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val allHistory: StateFlow<List<HistoryEntity>> = libraryRepository.allHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentVideos: StateFlow<List<HistoryEntity>> = libraryRepository.recentVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentMusic: StateFlow<List<HistoryEntity>> = libraryRepository.recentMusic
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val continueWatching: StateFlow<List<HistoryEntity>> = libraryRepository.continueWatching
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<GlobalSearchResults> = libraryRepository.searchGlobal(_searchQuery)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GlobalSearchResults())

    init {
        refreshPermissionAndScan()
        mediaStoreRepository.observeMediaStoreChanges()
            .debounce(600L)
            .onEach { mediaStoreRepository.refreshLibrary() }
            .launchIn(viewModelScope)
    }

    fun getRequiredPermissions(): Array<String> =
        mediaStoreRepository.getRequiredMediaPermissions().toTypedArray()

    fun refreshPermissionAndScan() {
        _permissionState.value = mediaStoreRepository.checkPermissionState()
        viewModelScope.launch {
            mediaStoreRepository.refreshLibrary()
        }
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            mediaStoreRepository.refreshLibrary()
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavoriteVideo(video: VideoItem) {
        viewModelScope.launch { libraryRepository.toggleFavoriteVideo(video) }
    }

    fun toggleFavoriteAudio(song: AudioItem) {
        viewModelScope.launch { libraryRepository.toggleFavoriteAudio(song) }
    }

    fun toggleFavoriteGeneric(
        uri: String,
        kind: MediaKind,
        title: String,
        subtitle: String,
        durationMs: Long,
        sizeBytes: Long,
        artworkUri: String?
    ) {
        viewModelScope.launch {
            libraryRepository.toggleFavoriteGeneric(uri, kind, title, subtitle, durationMs, sizeBytes, artworkUri)
        }
    }

    fun removeFavorite(uri: String) {
        viewModelScope.launch { libraryRepository.removeFavorite(uri) }
    }

    fun deleteHistoryItem(uri: String) {
        viewModelScope.launch { libraryRepository.deleteHistoryItem(uri) }
    }

    fun clearHistory() {
        viewModelScope.launch { libraryRepository.clearHistory() }
    }

    suspend fun resolvePickedMedia(uri: Uri): Pair<MediaKind, Any>? =
        mediaStoreRepository.resolvePickedMedia(uri)

    class Factory(
        private val mediaStoreRepository: MediaStoreRepository,
        private val libraryRepository: LibraryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LibraryViewModel(mediaStoreRepository, libraryRepository) as T
        }
    }
}
