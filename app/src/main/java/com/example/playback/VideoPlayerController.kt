package com.example.playback

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.LibraryRepository
import com.example.media.MediaKind
import com.example.media.MediaStoreRepository
import com.example.media.VideoItem
import com.example.settings.AspectRatioMode
import com.example.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val isSelected: Boolean
)

data class VideoPlaybackState(
    val currentVideo: VideoItem? = null,
    val playlist: List<VideoItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val audioTracks: List<TrackOption> = emptyList(),
    val subtitleTracks: List<TrackOption> = emptyList(),
    val externalSubtitleLabel: String? = null,
    val errorMessage: String? = null
)

class VideoPlayerController(
    private val context: Context,
    private val libraryRepository: LibraryRepository,
    private val mediaStoreRepository: MediaStoreRepository,
    private val settingsRepository: SettingsRepository,
    private val musicPlaybackController: PlaybackController
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var exoPlayer: ExoPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(VideoPlaybackState())
    val state: StateFlow<VideoPlaybackState> = _state.asStateFlow()

    @OptIn(UnstableApi::class)
    fun getOrCreatePlayer(): ExoPlayer {
        exoPlayer?.let { return it }
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        val player = ExoPlayer.Builder(context)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
                if (isPlaying) startProgressLoop() else {
                    stopProgressLoop()
                    saveCurrentProgress()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val dur = player.duration.coerceAtLeast(0L)
                _state.value = _state.value.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = if (dur > 0L) dur else (_state.value.currentVideo?.durationMs ?: 0L)
                )
                if (playbackState == Player.STATE_ENDED) {
                    saveCurrentProgress(resetIfCompleted = true)
                    scope.launch {
                        val autoNext = settingsRepository.settingsFlow.first().autoPlayNextVideo
                        if (autoNext && hasNext()) {
                            playNext()
                        }
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val idx = player.currentMediaItemIndex
                val video = _state.value.playlist.getOrNull(idx)
                _state.value = _state.value.copy(
                    currentIndex = idx,
                    currentVideo = video ?: _state.value.currentVideo,
                    externalSubtitleLabel = null
                )
                video?.let { recordHistory(it, 0L) }
            }

            override fun onTracksChanged(tracks: Tracks) {
                extractTracks(tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                val msg = when (error.errorCode) {
                    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                        "Video file was moved or deleted from storage."
                    PlaybackException.ERROR_CODE_DECODING_FAILED,
                    PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
                        "Video codec is unsupported on this device."
                    PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                    PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ->
                        "Unsupported or corrupted video container."
                    else -> error.localizedMessage ?: "Unable to play this video."
                }
                _state.value = _state.value.copy(errorMessage = msg)
            }
        })
        exoPlayer = player
        return player
    }

    fun playVideoList(videos: List<VideoItem>, startIndex: Int, overrideStartPositionMs: Long? = null) {
        if (videos.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, videos.lastIndex)
        val target = videos[safeIndex]

        // Pause background music cleanly when starting video
        musicPlaybackController.pauseIfPlaying()

        scope.launch {
            if (!mediaStoreRepository.isUriAccessible(target.uri)) {
                _state.value = _state.value.copy(
                    errorMessage = "Cannot open '${target.title}'. File is missing or inaccessible."
                )
                return@launch
            }

            val settings = settingsRepository.settingsFlow.first()
            val startPos = overrideStartPositionMs ?: if (settings.resumeVideoPosition) {
                val saved = libraryRepository.getSavedPosition(target.uri)
                if (saved > 3000L && (target.durationMs <= 0L || saved < target.durationMs - 5000L)) saved else 0L
            } else 0L

            val player = getOrCreatePlayer()
            val mediaItems = videos.map { MediaItem.Builder().setMediaId(it.uri).setUri(Uri.parse(it.uri)).build() }
            player.setMediaItems(mediaItems, safeIndex, startPos)
            player.setPlaybackSpeed(settings.defaultPlaybackSpeed)
            player.prepare()
            player.play()

            _state.value = _state.value.copy(
                playlist = videos,
                currentIndex = safeIndex,
                currentVideo = target,
                playbackSpeed = settings.defaultPlaybackSpeed,
                aspectRatioMode = settings.defaultAspectRatio,
                positionMs = startPos,
                durationMs = target.durationMs,
                errorMessage = null
            )
            recordHistory(target, startPos)
        }
    }

    fun togglePlayPause() {
        val player = exoPlayer ?: return
        if (player.isPlaying) player.pause() else player.play()
    }

    fun pause() {
        exoPlayer?.pause()
        saveCurrentProgress()
    }

    fun seekTo(positionMs: Long) {
        val player = exoPlayer ?: return
        val dur = player.duration.coerceAtLeast(0L)
        val target = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
        player.seekTo(target)
        _state.value = _state.value.copy(positionMs = target)
    }

    fun seekBy(deltaMs: Long) {
        val player = exoPlayer ?: return
        seekTo(player.currentPosition + deltaMs)
    }

    fun hasNext(): Boolean {
        val idx = _state.value.currentIndex
        return idx >= 0 && idx < _state.value.playlist.lastIndex
    }

    fun hasPrevious(): Boolean {
        return _state.value.currentIndex > 0
    }

    fun playNext() {
        val nextIdx = _state.value.currentIndex + 1
        if (nextIdx in _state.value.playlist.indices) {
            playVideoList(_state.value.playlist, nextIdx, overrideStartPositionMs = 0L)
        }
    }

    fun playPrevious() {
        val player = exoPlayer
        if (player != null && player.currentPosition > 3500L) {
            seekTo(0L)
        } else {
            val prevIdx = _state.value.currentIndex - 1
            if (prevIdx in _state.value.playlist.indices) {
                playVideoList(_state.value.playlist, prevIdx, overrideStartPositionMs = 0L)
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayer?.setPlaybackSpeed(speed)
        _state.value = _state.value.copy(playbackSpeed = speed)
    }

    fun setAspectRatioMode(mode: AspectRatioMode) {
        _state.value = _state.value.copy(aspectRatioMode = mode)
    }

    fun selectAudioTrack(option: TrackOption) {
        val player = exoPlayer ?: return
        val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
        val override = TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(override)
            .build()
    }

    fun selectSubtitleTrack(option: TrackOption) {
        val player = exoPlayer ?: return
        val group = player.currentTracks.groups.getOrNull(option.groupIndex) ?: return
        val override = TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex)
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(override)
            .build()
    }

    fun disableSubtitles() {
        val player = exoPlayer ?: return
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
    }

    fun attachExternalSubtitle(subtitleUri: Uri, displayName: String) {
        val player = exoPlayer ?: return
        val video = _state.value.currentVideo ?: return
        val lower = displayName.lowercase()
        val mimeType = when {
            lower.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            lower.endsWith(".ass") || lower.endsWith(".ssa") -> MimeTypes.TEXT_SSA
            lower.endsWith(".ttml") || lower.endsWith(".dfxp") -> MimeTypes.APPLICATION_TTML
            else -> MimeTypes.APPLICATION_SUBRIP
        }

        val currentPos = player.currentPosition.coerceAtLeast(0L)
        val wasPlaying = player.isPlaying

        val subtitleConfig = MediaItem.SubtitleConfiguration.Builder(subtitleUri)
            .setMimeType(mimeType)
            .setLanguage("en")
            .setLabel(displayName)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()

        val updatedItem = MediaItem.Builder()
            .setMediaId(video.uri)
            .setUri(Uri.parse(video.uri))
            .setSubtitleConfigurations(listOf(subtitleConfig))
            .build()

        val currentIndex = player.currentMediaItemIndex.coerceAtLeast(0)
        player.replaceMediaItem(currentIndex, updatedItem)
        player.seekTo(currentIndex, currentPos)
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .build()
        player.prepare()
        if (wasPlaying) player.play()
        _state.value = _state.value.copy(externalSubtitleLabel = displayName)
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun releasePlayer() {
        stopProgressLoop()
        saveCurrentProgress()
        exoPlayer?.release()
        exoPlayer = null
    }

    private fun extractTracks(tracks: Tracks) {
        val audioList = mutableListOf<TrackOption>()
        val subList = mutableListOf<TrackOption>()
        tracks.groups.forEachIndexed { groupIdx, group ->
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        val label = buildString {
                            append(fmt.label ?: fmt.language?.uppercase() ?: "Audio ${audioList.size + 1}")
                            if (fmt.channelCount > 0) append(" (${fmt.channelCount}ch)")
                        }
                        audioList.add(
                            TrackOption(
                                groupIndex = groupIdx,
                                trackIndex = i,
                                label = label,
                                language = fmt.language,
                                isSelected = group.isTrackSelected(i)
                            )
                        )
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        val label = fmt.label ?: fmt.language?.uppercase() ?: "Subtitle ${subList.size + 1}"
                        subList.add(
                            TrackOption(
                                groupIndex = groupIdx,
                                trackIndex = i,
                                label = label,
                                language = fmt.language,
                                isSelected = group.isTrackSelected(i)
                            )
                        )
                    }
                }
            }
        }
        _state.value = _state.value.copy(
            audioTracks = audioList,
            subtitleTracks = subList
        )
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var tickCount = 0
            while (isActive) {
                exoPlayer?.let { player ->
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.coerceAtLeast(0L)
                    _state.value = _state.value.copy(
                        positionMs = pos,
                        durationMs = if (dur > 0L) dur else (_state.value.currentVideo?.durationMs ?: 0L)
                    )
                    tickCount++
                    if (tickCount % 6 == 0) {
                        saveCurrentProgress()
                    }
                }
                delay(500L)
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun saveCurrentProgress(resetIfCompleted: Boolean = false) {
        val video = _state.value.currentVideo ?: return
        val pos = if (resetIfCompleted) 0L else (exoPlayer?.currentPosition?.coerceAtLeast(0L) ?: _state.value.positionMs)
        scope.launch {
            libraryRepository.updatePlaybackProgress(video.uri, pos)
        }
    }

    private fun recordHistory(video: VideoItem, positionMs: Long) {
        scope.launch {
            libraryRepository.recordPlayback(
                uri = video.uri,
                kind = MediaKind.VIDEO,
                title = video.title,
                subtitle = video.folderName,
                durationMs = video.durationMs,
                sizeBytes = video.sizeBytes,
                artworkUri = video.uri,
                positionMs = positionMs
            )
        }
    }
}
