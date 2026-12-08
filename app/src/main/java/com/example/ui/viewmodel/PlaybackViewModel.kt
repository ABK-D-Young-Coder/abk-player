package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.media3.exoplayer.ExoPlayer
import com.example.database.PlaylistItemEntity
import com.example.media.AudioItem
import com.example.media.VideoItem
import com.example.playback.AudioEnhancementState
import com.example.playback.MusicPlaybackState
import com.example.playback.PlaybackController
import com.example.playback.SleepTimerState
import com.example.playback.TrackOption
import com.example.playback.VideoPlaybackState
import com.example.playback.VideoPlayerController
import com.example.settings.AspectRatioMode
import kotlinx.coroutines.flow.StateFlow

class PlaybackViewModel(
    private val playbackController: PlaybackController,
    private val videoPlayerController: VideoPlayerController
) : ViewModel() {

    val musicState: StateFlow<MusicPlaybackState> = playbackController.state
    val videoState: StateFlow<VideoPlaybackState> = videoPlayerController.state
    val sleepTimerState: StateFlow<SleepTimerState> = playbackController.sleepTimerManager.state
    val audioEnhancementState: StateFlow<AudioEnhancementState> = playbackController.audioEnhancementManager.state

    init {
        playbackController.ensureConnected()
    }

    // Music actions
    fun playSongs(songs: List<AudioItem>, startIndex: Int = 0) {
        playbackController.playAudioQueue(songs, startIndex)
    }

    fun playPlaylistAudio(items: List<PlaylistItemEntity>, startIndex: Int = 0) {
        playbackController.playPlaylistAudio(items, startIndex)
    }

    fun addSongToQueue(song: AudioItem) = playbackController.addToQueue(song)
    fun playSongNext(song: AudioItem) = playbackController.playNextInQueue(song)
    fun toggleMusicPlayPause() = playbackController.togglePlayPause()
    fun seekMusicTo(posMs: Long) = playbackController.seekTo(posMs)
    fun nextSong() = playbackController.next()
    fun previousSong() = playbackController.previous()
    fun toggleShuffle() = playbackController.toggleShuffle()
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
    fun setMusicSpeed(speed: Float) = playbackController.setPlaybackSpeed(speed)
    fun jumpToQueueIndex(index: Int) = playbackController.jumpToQueueIndex(index)
    fun removeFromQueue(index: Int) = playbackController.removeFromQueue(index)
    fun clearMusicError() = playbackController.clearError()

    // Sleep timer actions
    fun startSleepTimer(minutes: Int) = playbackController.startSleepTimer(minutes)
    fun cancelSleepTimer() = playbackController.cancelSleepTimer()

    // Audio enhancer actions
    fun refreshAudioOutput() = playbackController.audioEnhancementManager.refreshOutputDeviceInfo()
    fun setEffectsEnabled(enabled: Boolean) = playbackController.audioEnhancementManager.setEffectsEnabled(enabled)
    fun setEqBandLevel(bandIndex: Short, levelMb: Short) =
        playbackController.audioEnhancementManager.setBandLevel(bandIndex, levelMb)
    fun selectEqPreset(index: Int) = playbackController.audioEnhancementManager.usePreset(index)
    fun setBassStrength(strength: Int) = playbackController.audioEnhancementManager.setBassStrength(strength)
    fun setVirtualizerStrength(strength: Int) =
        playbackController.audioEnhancementManager.setVirtualizerStrength(strength)

    // Video actions
    fun getVideoPlayer(): ExoPlayer = videoPlayerController.getOrCreatePlayer()
    fun playVideos(videos: List<VideoItem>, startIndex: Int, overrideStartPositionMs: Long? = null) =
        videoPlayerController.playVideoList(videos, startIndex, overrideStartPositionMs)
    fun toggleVideoPlayPause() = videoPlayerController.togglePlayPause()
    fun pauseVideo() = videoPlayerController.pause()
    fun seekVideoTo(posMs: Long) = videoPlayerController.seekTo(posMs)
    fun seekVideoBy(deltaMs: Long) = videoPlayerController.seekBy(deltaMs)
    fun nextVideo() = videoPlayerController.playNext()
    fun previousVideo() = videoPlayerController.playPrevious()
    fun hasNextVideo(): Boolean = videoPlayerController.hasNext()
    fun hasPreviousVideo(): Boolean = videoPlayerController.hasPrevious()
    fun setVideoSpeed(speed: Float) = videoPlayerController.setPlaybackSpeed(speed)
    fun setVideoAspectRatio(mode: AspectRatioMode) = videoPlayerController.setAspectRatioMode(mode)
    fun selectAudioTrack(option: TrackOption) = videoPlayerController.selectAudioTrack(option)
    fun selectSubtitleTrack(option: TrackOption) = videoPlayerController.selectSubtitleTrack(option)
    fun disableSubtitles() = videoPlayerController.disableSubtitles()
    fun attachExternalSubtitle(uri: Uri, name: String) = videoPlayerController.attachExternalSubtitle(uri, name)
    fun clearVideoError() = videoPlayerController.clearError()

    class Factory(
        private val playbackController: PlaybackController,
        private val videoPlayerController: VideoPlayerController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PlaybackViewModel(playbackController, videoPlayerController) as T
        }
    }
}
