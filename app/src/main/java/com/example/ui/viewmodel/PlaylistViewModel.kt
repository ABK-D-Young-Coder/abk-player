package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.LibraryRepository
import com.example.database.PlaylistItemEntity
import com.example.database.PlaylistWithItems
import com.example.media.AudioItem
import com.example.media.VideoItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlaylistViewModel(
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    val playlists: StateFlow<List<PlaylistWithItems>> = libraryRepository.playlistsWithItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observePlaylist(playlistId: Long): Flow<PlaylistWithItems?> =
        libraryRepository.getPlaylistWithItems(playlistId)

    fun createPlaylist(name: String, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = libraryRepository.createPlaylist(name)
            onCreated(id)
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            libraryRepository.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            libraryRepository.deletePlaylist(playlistId)
        }
    }

    fun addAudioToPlaylist(playlistId: Long, song: AudioItem) {
        viewModelScope.launch {
            libraryRepository.addAudioToPlaylist(playlistId, song)
        }
    }

    fun addVideoToPlaylist(playlistId: Long, video: VideoItem) {
        viewModelScope.launch {
            libraryRepository.addVideoToPlaylist(playlistId, video)
        }
    }

    fun removePlaylistItem(itemId: Long) {
        viewModelScope.launch {
            libraryRepository.removePlaylistItem(itemId)
        }
    }

    fun moveItem(playlistId: Long, currentItems: List<PlaylistItemEntity>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in currentItems.indices || toIndex !in currentItems.indices) return
        val mutable = currentItems.sortedBy { it.positionIndex }.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        viewModelScope.launch {
            libraryRepository.reorderPlaylistItems(playlistId, mutable)
        }
    }

    class Factory(private val libraryRepository: LibraryRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlaylistViewModel(libraryRepository) as T
        }
    }
}
