package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.data.LibraryRepository
import com.example.database.AbkDatabase
import com.example.media.MediaStoreRepository
import com.example.media.VideoThumbnailFetcher
import com.example.playback.AudioEnhancementManager
import com.example.playback.PlaybackController
import com.example.playback.SleepTimerManager
import com.example.playback.VideoPlayerController
import com.example.settings.SettingsRepository

class AppContainer(application: Application) {
    val database: AbkDatabase by lazy { AbkDatabase.getInstance(application) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(application) }
    val mediaStoreRepository: MediaStoreRepository by lazy { MediaStoreRepository(application) }
    val libraryRepository: LibraryRepository by lazy {
        LibraryRepository(mediaStoreRepository, database, settingsRepository)
    }
    val audioEnhancementManager: AudioEnhancementManager by lazy {
        AudioEnhancementManager(application)
    }
    val sleepTimerManager: SleepTimerManager by lazy { SleepTimerManager() }
    val playbackController: PlaybackController by lazy {
        PlaybackController(
            context = application,
            libraryRepository = libraryRepository,
            mediaStoreRepository = mediaStoreRepository,
            audioEnhancementManager = audioEnhancementManager,
            sleepTimerManager = sleepTimerManager
        )
    }
    val videoPlayerController: VideoPlayerController by lazy {
        VideoPlayerController(
            context = application,
            libraryRepository = libraryRepository,
            mediaStoreRepository = mediaStoreRepository,
            settingsRepository = settingsRepository,
            musicPlaybackController = playbackController
        )
    }
}

class AbkApplication : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoThumbnailFetcher.Factory(this@AbkApplication))
            }
            .crossfade(true)
            .build()
    }
}
