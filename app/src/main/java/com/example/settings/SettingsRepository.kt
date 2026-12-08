package com.example.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.abkDataStore: DataStore<Preferences> by preferencesDataStore(name = "abk_player_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_OPTION = stringPreferencesKey("accent_option")
        val DEFAULT_SPEED = floatPreferencesKey("default_playback_speed")
        val RESUME_VIDEO_POS = booleanPreferencesKey("resume_video_position")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next_video")
        val DEFAULT_ASPECT_RATIO = stringPreferencesKey("default_aspect_ratio")
        val AUDIO_FOCUS_BEHAVIOR = stringPreferencesKey("audio_focus_behavior")
        val SORT_BY = stringPreferencesKey("sort_by")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val HIDDEN_FOLDERS = stringSetPreferencesKey("hidden_folder_buckets")
    }

    val settingsFlow: Flow<AppSettings> = context.abkDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw exception
        }
        .map { prefs ->
            AppSettings(
                themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
                accentOption = prefs[Keys.ACCENT_OPTION]?.let { runCatching { AccentOption.valueOf(it) }.getOrNull() } ?: AccentOption.ELECTRIC_BLUE,
                defaultPlaybackSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
                resumeVideoPosition = prefs[Keys.RESUME_VIDEO_POS] ?: true,
                autoPlayNextVideo = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
                defaultAspectRatio = prefs[Keys.DEFAULT_ASPECT_RATIO]?.let { runCatching { AspectRatioMode.valueOf(it) }.getOrNull() } ?: AspectRatioMode.FIT,
                audioFocusBehavior = prefs[Keys.AUDIO_FOCUS_BEHAVIOR]?.let { runCatching { AudioFocusBehavior.valueOf(it) }.getOrNull() } ?: AudioFocusBehavior.PAUSE_AND_RESUME,
                sortBy = prefs[Keys.SORT_BY]?.let { runCatching { SortBy.valueOf(it) }.getOrNull() } ?: SortBy.DATE,
                sortOrder = prefs[Keys.SORT_ORDER]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() } ?: SortOrder.DESC,
                hiddenFolderBuckets = prefs[Keys.HIDDEN_FOLDERS] ?: emptySet()
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.abkDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentOption(option: AccentOption) {
        context.abkDataStore.edit { it[Keys.ACCENT_OPTION] = option.name }
    }

    suspend fun setDefaultPlaybackSpeed(speed: Float) {
        context.abkDataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
    }

    suspend fun setResumeVideoPosition(enabled: Boolean) {
        context.abkDataStore.edit { it[Keys.RESUME_VIDEO_POS] = enabled }
    }

    suspend fun setAutoPlayNextVideo(enabled: Boolean) {
        context.abkDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setDefaultAspectRatio(ratio: AspectRatioMode) {
        context.abkDataStore.edit { it[Keys.DEFAULT_ASPECT_RATIO] = ratio.name }
    }

    suspend fun setAudioFocusBehavior(behavior: AudioFocusBehavior) {
        context.abkDataStore.edit { it[Keys.AUDIO_FOCUS_BEHAVIOR] = behavior.name }
    }

    suspend fun setSortBy(sortBy: SortBy) {
        context.abkDataStore.edit { it[Keys.SORT_BY] = sortBy.name }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.abkDataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun toggleFolderVisibility(bucketId: String) {
        context.abkDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_FOLDERS]?.toMutableSet() ?: mutableSetOf()
            if (current.contains(bucketId)) current.remove(bucketId) else current.add(bucketId)
            prefs[Keys.HIDDEN_FOLDERS] = current
        }
    }
}
