package com.example

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.navigation.AbkAppRoot
import com.example.service.PlaybackService
import com.example.ui.theme.AbkPlayerTheme
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.PlaybackViewModel
import com.example.ui.viewmodel.PlaylistViewModel
import com.example.ui.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { (application as AbkApplication).container }

    private val libraryViewModel: LibraryViewModel by viewModels {
        LibraryViewModel.Factory(
            appContainer.mediaStoreRepository,
            appContainer.libraryRepository
        )
    }
    private val playbackViewModel: PlaybackViewModel by viewModels {
        PlaybackViewModel.Factory(
            appContainer.playbackController,
            appContainer.videoPlayerController
        )
    }
    private val playlistViewModel: PlaylistViewModel by viewModels {
        PlaylistViewModel.Factory(appContainer.libraryRepository)
    }
    private val settingsViewModel: SettingsViewModel by viewModels {
        SettingsViewModel.Factory(appContainer.settingsRepository)
    }

    private var isInPipModeState by mutableStateOf(false)
    private var incomingMediaUriState by mutableStateOf<Uri?>(null)
    private var openMusicPlayerSignalState by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()

            AbkPlayerTheme(
                themeMode = settings.themeMode,
                accentOption = settings.accentOption
            ) {
                AbkAppRoot(
                    libraryViewModel = libraryViewModel,
                    playbackViewModel = playbackViewModel,
                    playlistViewModel = playlistViewModel,
                    settingsViewModel = settingsViewModel,
                    isInPipMode = isInPipModeState,
                    incomingMediaUri = incomingMediaUriState,
                    openMusicPlayerSignal = openMusicPlayerSignalState,
                    onConsumeIncomingUri = { incomingMediaUriState = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        libraryViewModel.refreshPermissionAndScan()
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipModeState = isInPictureInPictureMode
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_VIEW && intent.data != null) {
            incomingMediaUriState = intent.data
        }
        if (intent.getBooleanExtra(PlaybackService.EXTRA_OPEN_MUSIC_PLAYER, false)) {
            openMusicPlayerSignalState++
            intent.removeExtra(PlaybackService.EXTRA_OPEN_MUSIC_PLAYER)
        }
    }
}
