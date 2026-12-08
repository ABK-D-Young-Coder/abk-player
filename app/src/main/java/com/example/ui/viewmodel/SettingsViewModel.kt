package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.settings.AccentOption
import com.example.settings.AppSettings
import com.example.settings.AspectRatioMode
import com.example.settings.AudioFocusBehavior
import com.example.settings.SettingsRepository
import com.example.settings.SortBy
import com.example.settings.SortOrder
import com.example.settings.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun setAccentOption(option: AccentOption) = viewModelScope.launch { settingsRepository.setAccentOption(option) }
    fun setDefaultSpeed(speed: Float) = viewModelScope.launch { settingsRepository.setDefaultPlaybackSpeed(speed) }
    fun setResumeVideoPosition(enabled: Boolean) = viewModelScope.launch { settingsRepository.setResumeVideoPosition(enabled) }
    fun setAutoPlayNextVideo(enabled: Boolean) = viewModelScope.launch { settingsRepository.setAutoPlayNextVideo(enabled) }
    fun setDefaultAspectRatio(ratio: AspectRatioMode) = viewModelScope.launch { settingsRepository.setDefaultAspectRatio(ratio) }
    fun setAudioFocusBehavior(behavior: AudioFocusBehavior) = viewModelScope.launch { settingsRepository.setAudioFocusBehavior(behavior) }
    fun setSortBy(sortBy: SortBy) = viewModelScope.launch { settingsRepository.setSortBy(sortBy) }
    fun setSortOrder(order: SortOrder) = viewModelScope.launch { settingsRepository.setSortOrder(order) }
    fun toggleFolderVisibility(bucketId: String) = viewModelScope.launch { settingsRepository.toggleFolderVisibility(bucketId) }

    class Factory(private val settingsRepository: SettingsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(settingsRepository) as T
        }
    }
}
