package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.LibraryRepository
import com.example.database.PlaylistItemEntity
import com.example.media.AudioItem
import com.example.media.MediaKind
import com.example.media.MediaStoreRepository
import com.example.service.PlaybackBridge
import com.example.service.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class QueueTrack(
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val artworkUri: String?
)

data class MusicPlaybackState(
    val currentTrack: QueueTrack? = null,
    val queue: List<QueueTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null
)

class PlaybackController(
    private val context: Context,
    private val libraryRepository: LibraryRepository,
    private val mediaStoreRepository: MediaStoreRepository,
    val audioEnhancementManager: AudioEnhancementManager,
    val sleepTimerManager: SleepTimerManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var pendingAction: ((MediaController) -> Unit)? = null

    private val _state = MutableStateFlow(MusicPlaybackState())
    val state: StateFlow<MusicPlaybackState> = _state.asStateFlow()

    init {
        scope.launch {
            PlaybackBridge.audioSessionId.collect { sessionId ->
                if (sessionId > 0) {
                    audioEnhancementManager.attachToSession(sessionId)
                }
            }
        }
        scope.launch {
            PlaybackBridge.serviceErrors.collect { err ->
                _state.value = _state.value.copy(errorMessage = err)
            }
        }
    }

    fun ensureConnected() {
        if (mediaController != null || controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    attachControllerListener(controller)
                    syncFromController(controller)
                    pendingAction?.invoke(controller)
                    pendingAction = null
                }.onFailure {
                    _state.value = _state.value.copy(
                        errorMessage = "Playback service connection failed. Tap to retry."
                    )
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    private fun attachControllerListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncFromController(controller)
                if (isPlaying) startProgressLoop() else stopProgressLoop()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncFromController(controller)
                val current = _state.value.currentTrack
                if (current != null) {
                    scope.launch {
                        libraryRepository.recordPlayback(
                            uri = current.uri,
                            kind = MediaKind.AUDIO,
                            title = current.title,
                            subtitle = "${current.artist} • ${current.album}",
                            durationMs = current.durationMs,
                            sizeBytes = current.sizeBytes,
                            artworkUri = current.artworkUri
                        )
                    }
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _state.value = _state.value.copy(shuffleEnabled = shuffleModeEnabled)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                _state.value = _state.value.copy(repeatMode = repeatMode)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncFromController(controller)
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.value = _state.value.copy(
                    errorMessage = error.localizedMessage ?: "Failed to play audio track."
                )
            }
        })
    }

    private fun withController(block: (MediaController) -> Unit) {
        val controller = mediaController
        if (controller != null) {
            block(controller)
        } else {
            pendingAction = block
            ensureConnected()
        }
    }

    fun playAudioQueue(songs: List<AudioItem>, startIndex: Int = 0) {
        if (songs.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        val queueTracks = songs.map { it.toQueueTrack() }
        scope.launch {
            val target = queueTracks[safeIndex]
            if (!mediaStoreRepository.isUriAccessible(target.uri)) {
                _state.value = _state.value.copy(
                    errorMessage = "Audio file '${target.title}' is no longer accessible on storage."
                )
                return@launch
            }
            withController { controller ->
                val mediaItems = queueTracks.map { it.toMediaItem() }
                controller.setMediaItems(mediaItems, safeIndex, 0L)
                controller.prepare()
                controller.play()
                _state.value = _state.value.copy(
                    queue = queueTracks,
                    currentIndex = safeIndex,
                    currentTrack = queueTracks[safeIndex],
                    errorMessage = null
                )
            }
            libraryRepository.recordPlayback(
                uri = target.uri,
                kind = MediaKind.AUDIO,
                title = target.title,
                subtitle = "${target.artist} • ${target.album}",
                durationMs = target.durationMs,
                sizeBytes = target.sizeBytes,
                artworkUri = target.artworkUri
            )
        }
    }

    fun playPlaylistAudio(items: List<PlaylistItemEntity>, startIndex: Int = 0) {
        val audioItems = items.filter { it.mediaType == MediaKind.AUDIO.name }
        if (audioItems.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, audioItems.lastIndex)
        val queueTracks = audioItems.map {
            val parts = it.subtitle.split(" • ")
            QueueTrack(
                uri = it.mediaUri,
                title = it.title,
                artist = parts.getOrNull(0) ?: "Unknown Artist",
                album = parts.getOrNull(1) ?: "Playlist",
                durationMs = it.durationMs,
                sizeBytes = it.sizeBytes,
                artworkUri = it.artworkUri
            )
        }
        withController { controller ->
            controller.setMediaItems(queueTracks.map { it.toMediaItem() }, safeIndex, 0L)
            controller.prepare()
            controller.play()
            _state.value = _state.value.copy(
                queue = queueTracks,
                currentIndex = safeIndex,
                currentTrack = queueTracks[safeIndex],
                errorMessage = null
            )
        }
    }

    fun addToQueue(song: AudioItem) {
        val track = song.toQueueTrack()
        withController { controller ->
            if (controller.mediaItemCount == 0) {
                playAudioQueue(listOf(song), 0)
            } else {
                controller.addMediaItem(track.toMediaItem())
                _state.value = _state.value.copy(queue = _state.value.queue + track)
            }
        }
    }

    fun playNextInQueue(song: AudioItem) {
        val track = song.toQueueTrack()
        withController { controller ->
            if (controller.mediaItemCount == 0) {
                playAudioQueue(listOf(song), 0)
            } else {
                val insertIndex = (controller.currentMediaItemIndex + 1).coerceAtMost(controller.mediaItemCount)
                controller.addMediaItem(insertIndex, track.toMediaItem())
                val mutable = _state.value.queue.toMutableList()
                mutable.add(insertIndex.coerceIn(0, mutable.size), track)
                _state.value = _state.value.copy(queue = mutable)
            }
        }
    }

    fun togglePlayPause() {
        withController { controller ->
            if (controller.isPlaying) controller.pause() else controller.play()
        }
    }

    fun pauseIfPlaying() {
        mediaController?.let { if (it.isPlaying) it.pause() }
    }

    fun seekTo(positionMs: Long) {
        withController { it.seekTo(positionMs.coerceAtLeast(0L)) }
    }

    fun next() {
        withController { if (it.hasNextMediaItem()) it.seekToNextMediaItem() }
    }

    fun previous() {
        withController {
            if (it.currentPosition > 3000L) {
                it.seekTo(0L)
            } else if (it.hasPreviousMediaItem()) {
                it.seekToPreviousMediaItem()
            } else {
                it.seekTo(0L)
            }
        }
    }

    fun toggleShuffle() {
        withController { controller ->
            controller.shuffleModeEnabled = !controller.shuffleModeEnabled
        }
    }

    fun cycleRepeatMode() {
        withController { controller ->
            val nextMode = when (controller.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            controller.repeatMode = nextMode
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        withController { controller ->
            controller.setPlaybackSpeed(speed)
            _state.value = _state.value.copy(playbackSpeed = speed)
        }
    }

    fun jumpToQueueIndex(index: Int) {
        withController { controller ->
            if (index in 0 until controller.mediaItemCount) {
                controller.seekToDefaultPosition(index)
                controller.play()
            }
        }
    }

    fun removeFromQueue(index: Int) {
        withController { controller ->
            if (index in 0 until controller.mediaItemCount) {
                controller.removeMediaItem(index)
                val mutable = _state.value.queue.toMutableList()
                if (index in mutable.indices) mutable.removeAt(index)
                _state.value = _state.value.copy(queue = mutable)
                syncFromController(controller)
            }
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerManager.startTimer(minutes) {
            pauseIfPlaying()
        }
    }

    fun cancelSleepTimer() {
        sleepTimerManager.cancelTimer()
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                mediaController?.let { controller ->
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.coerceAtLeast(0L)
                    _state.value = _state.value.copy(
                        positionMs = pos,
                        durationMs = if (dur > 0L) dur else (_state.value.currentTrack?.durationMs ?: 0L)
                    )
                }
                delay(500L)
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun syncFromController(controller: MediaController) {
        val currentIdx = controller.currentMediaItemIndex
        val currentItem = controller.currentMediaItem
        val currentTrack = _state.value.queue.getOrNull(currentIdx) ?: currentItem?.let { item ->
            QueueTrack(
                uri = item.mediaId,
                title = item.mediaMetadata.title?.toString() ?: "Unknown Track",
                artist = item.mediaMetadata.artist?.toString() ?: "Unknown Artist",
                album = item.mediaMetadata.albumTitle?.toString() ?: "",
                durationMs = controller.duration.coerceAtLeast(0L),
                sizeBytes = 0L,
                artworkUri = item.mediaMetadata.artworkUri?.toString()
            )
        }
        val dur = controller.duration.coerceAtLeast(0L)
        _state.value = _state.value.copy(
            currentTrack = currentTrack,
            currentIndex = currentIdx,
            isPlaying = controller.isPlaying,
            positionMs = controller.currentPosition.coerceAtLeast(0L),
            durationMs = if (dur > 0L) dur else (currentTrack?.durationMs ?: 0L),
            shuffleEnabled = controller.shuffleModeEnabled,
            repeatMode = controller.repeatMode
        )
    }

    fun release() {
        stopProgressLoop()
        audioEnhancementManager.releaseEffects()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun AudioItem.toQueueTrack(): QueueTrack = QueueTrack(
        uri = uri,
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        artworkUri = artworkUri
    )

    private fun QueueTrack.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .apply {
                artworkUri?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(uri)
            .setUri(Uri.parse(uri))
            .setMediaMetadata(metadata)
            .build()
    }
}
