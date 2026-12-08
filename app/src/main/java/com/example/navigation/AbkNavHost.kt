package com.example.navigation

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.BuildConfig
import com.example.media.AudioItem
import com.example.media.MediaKind
import com.example.media.VideoItem
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.AudioEnhancerSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.SleepTimerSheet
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AlbumsScreen
import com.example.ui.screens.ArtistsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MusicPlayerScreen
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VideoFoldersScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.PlaybackViewModel
import com.example.ui.viewmodel.PlaylistViewModel
import com.example.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

private data class BottomNavTab(
    val label: String,
    val icon: ImageVector,
    val route: AbkRoute,
    val tag: String
)

private sealed interface PendingPlaylistAdd {
    data class Audio(val item: AudioItem) : PendingPlaylistAdd
    data class Video(val item: VideoItem) : PendingPlaylistAdd
}

@Composable
fun AbkAppRoot(
    libraryViewModel: LibraryViewModel,
    playbackViewModel: PlaybackViewModel,
    playlistViewModel: PlaylistViewModel,
    settingsViewModel: SettingsViewModel,
    isInPipMode: Boolean,
    incomingMediaUri: Uri?,
    openMusicPlayerSignal: Int,
    onConsumeIncomingUri: () -> Unit
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val permissionState by libraryViewModel.permissionState.collectAsStateWithLifecycle()
    val isScanning by libraryViewModel.isScanning.collectAsStateWithLifecycle()
    val scanError by libraryViewModel.scanError.collectAsStateWithLifecycle()
    val videos by libraryViewModel.videos.collectAsStateWithLifecycle()
    val songs by libraryViewModel.songs.collectAsStateWithLifecycle()
    val visibleFolders by libraryViewModel.visibleFolders.collectAsStateWithLifecycle()
    val discoveredFolders by libraryViewModel.allDiscoveredFolders.collectAsStateWithLifecycle()
    val artists by libraryViewModel.artists.collectAsStateWithLifecycle()
    val albums by libraryViewModel.albums.collectAsStateWithLifecycle()
    val genres by libraryViewModel.genres.collectAsStateWithLifecycle()
    val stats by libraryViewModel.libraryStats.collectAsStateWithLifecycle()
    val favorites by libraryViewModel.favorites.collectAsStateWithLifecycle()
    val favoriteUris by libraryViewModel.favoriteUris.collectAsStateWithLifecycle()
    val allHistory by libraryViewModel.allHistory.collectAsStateWithLifecycle()
    val recentMusic by libraryViewModel.recentMusic.collectAsStateWithLifecycle()
    val continueWatching by libraryViewModel.continueWatching.collectAsStateWithLifecycle()
    val searchQuery by libraryViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by libraryViewModel.searchResults.collectAsStateWithLifecycle()

    val musicState by playbackViewModel.musicState.collectAsStateWithLifecycle()
    val videoState by playbackViewModel.videoState.collectAsStateWithLifecycle()
    val sleepTimerState by playbackViewModel.sleepTimerState.collectAsStateWithLifecycle()
    val audioEnhancementState by playbackViewModel.audioEnhancementState.collectAsStateWithLifecycle()

    val playlists by playlistViewModel.playlists.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()

    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showAudioEnhancerSheet by remember { mutableStateOf(false) }
    var pendingPlaylistAdd by remember { mutableStateOf<PendingPlaylistAdd?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        libraryViewModel.refreshPermissionAndScan()
    }

    val requestMediaPermissions: () -> Unit = {
        val perms = libraryViewModel.getRequiredPermissions().toMutableList()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    val openMediaFile: (Uri) -> Unit = { uri ->
        scope.launch {
            val resolved = libraryViewModel.resolvePickedMedia(uri)
            if (resolved == null) {
                snackbarHostState.showSnackbar("Unable to open selected media file.")
            } else {
                when (resolved.first) {
                    MediaKind.VIDEO -> {
                        val video = resolved.second as VideoItem
                        playbackViewModel.playVideos(listOf(video), 0)
                        navController.navigate(AbkRoute.VideoPlayer)
                    }
                    MediaKind.AUDIO -> {
                        val audio = resolved.second as AudioItem
                        playbackViewModel.playSongs(listOf(audio), 0)
                        navController.navigate(AbkRoute.MusicPlayer)
                    }
                }
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            openMediaFile(uri)
        }
    }

    val launchFilePicker: () -> Unit = {
        filePickerLauncher.launch(arrayOf("video/*", "audio/*"))
    }

    // Handle external VIEW intent
    LaunchedEffect(incomingMediaUri) {
        if (incomingMediaUri != null) {
            openMediaFile(incomingMediaUri)
            onConsumeIncomingUri()
        }
    }

    // Handle notification click to open MusicPlayer
    LaunchedEffect(openMusicPlayerSignal) {
        if (openMusicPlayerSignal > 0) {
            navController.navigate(AbkRoute.MusicPlayer)
        }
    }

    // Surface music / scan errors via Snackbar
    LaunchedEffect(musicState.errorMessage) {
        musicState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            playbackViewModel.clearMusicError()
        }
    }
    LaunchedEffect(scanError) {
        scanError?.let { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val isFullScreenPlayer = currentDest?.hasRoute<AbkRoute.Splash>() == true ||
        currentDest?.hasRoute<AbkRoute.VideoPlayer>() == true ||
        currentDest?.hasRoute<AbkRoute.MusicPlayer>() == true

    val bottomTabs = remember {
        listOf(
            BottomNavTab("Home", Icons.Rounded.Home, AbkRoute.Home, "nav_home"),
            BottomNavTab("Videos", Icons.Rounded.Movie, AbkRoute.Videos, "nav_videos"),
            BottomNavTab("Music", Icons.Rounded.MusicNote, AbkRoute.Music, "nav_music"),
            BottomNavTab("Playlists", Icons.Rounded.QueueMusic, AbkRoute.Playlists, "nav_playlists"),
            BottomNavTab("Settings", Icons.Rounded.Settings, AbkRoute.Settings, "nav_settings")
        )
    }

    val navigateToTab: (AbkRoute) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp && !isFullScreenPlayer

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = when (tab.route) {
                            AbkRoute.Home -> currentDest?.hasRoute<AbkRoute.Home>() == true
                            AbkRoute.Videos -> currentDest?.hasRoute<AbkRoute.Videos>() == true ||
                                currentDest?.hasRoute<AbkRoute.VideoFolders>() == true
                            AbkRoute.Music -> currentDest?.hasRoute<AbkRoute.Music>() == true ||
                                currentDest?.hasRoute<AbkRoute.Artists>() == true ||
                                currentDest?.hasRoute<AbkRoute.Albums>() == true
                            AbkRoute.Playlists -> currentDest?.hasRoute<AbkRoute.Playlists>() == true ||
                                currentDest?.hasRoute<AbkRoute.PlaylistDetail>() == true
                            AbkRoute.Settings -> currentDest?.hasRoute<AbkRoute.Settings>() == true ||
                                currentDest?.hasRoute<AbkRoute.About>() == true
                            else -> false
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = if (isFullScreenPlayer) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
                bottomBar = {
                    if (!isFullScreenPlayer) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            MiniPlayerBar(
                                musicState = musicState,
                                onOpenPlayer = { navController.navigate(AbkRoute.MusicPlayer) },
                                onTogglePlayPause = playbackViewModel::toggleMusicPlayPause,
                                onNext = playbackViewModel::nextSong
                            )
                            if (!useNavRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    bottomTabs.forEach { tab ->
                                        val selected = when (tab.route) {
                                            AbkRoute.Home -> currentDest?.hasRoute<AbkRoute.Home>() == true
                                            AbkRoute.Videos -> currentDest?.hasRoute<AbkRoute.Videos>() == true ||
                                                currentDest?.hasRoute<AbkRoute.VideoFolders>() == true
                                            AbkRoute.Music -> currentDest?.hasRoute<AbkRoute.Music>() == true ||
                                                currentDest?.hasRoute<AbkRoute.Artists>() == true ||
                                                currentDest?.hasRoute<AbkRoute.Albums>() == true
                                            AbkRoute.Playlists -> currentDest?.hasRoute<AbkRoute.Playlists>() == true ||
                                                currentDest?.hasRoute<AbkRoute.PlaylistDetail>() == true
                                            AbkRoute.Settings -> currentDest?.hasRoute<AbkRoute.Settings>() == true ||
                                                currentDest?.hasRoute<AbkRoute.About>() == true
                                            else -> false
                                        }
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(tab.route) },
                                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                                            label = { Text(tab.label, maxLines = 1) },
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AbkRoute.Splash
                    ) {
                        // 1. Splash
                        composable<AbkRoute.Splash> {
                            SplashScreen(
                                onSplashFinished = {
                                    navController.navigate(AbkRoute.Home) {
                                        popUpTo<AbkRoute.Splash> { inclusive = true }
                                    }
                                }
                            )
                        }

                        // 2. Home Dashboard
                        composable<AbkRoute.Home> {
                            HomeScreen(
                                permissionState = permissionState,
                                isScanning = isScanning,
                                stats = stats,
                                musicState = musicState,
                                continueWatching = continueWatching,
                                recentVideos = videos.sortedByDescending { it.dateAddedSec },
                                recentMusicHistory = recentMusic,
                                allSongs = songs,
                                allVideos = videos,
                                favorites = favorites,
                                onRequestPermissions = requestMediaPermissions,
                                onOpenFilePicker = launchFilePicker,
                                onRefreshLibrary = {
                                    libraryViewModel.refreshLibrary()
                                    Toast.makeText(context, "Refreshing media library…", Toast.LENGTH_SHORT).show()
                                },
                                onOpenSearch = { navController.navigate(AbkRoute.Search) },
                                onOpenVideos = { navigateToTab(AbkRoute.Videos) },
                                onOpenMusic = { navigateToTab(AbkRoute.Music) },
                                onOpenFolders = { navController.navigate(AbkRoute.VideoFolders) },
                                onOpenFavorites = { navController.navigate(AbkRoute.Favorites) },
                                onOpenHistory = { navController.navigate(AbkRoute.History) },
                                onOpenMusicPlayer = { navController.navigate(AbkRoute.MusicPlayer) },
                                onToggleMusicPlayPause = playbackViewModel::toggleMusicPlayPause,
                                onPlayVideo = { video, startPos ->
                                    val idx = videos.indexOfFirst { it.uri == video.uri }.coerceAtLeast(0)
                                    val list = if (idx >= 0 && videos.any { it.uri == video.uri }) videos else listOf(video)
                                    playbackViewModel.playVideos(list, idx, startPos)
                                    navController.navigate(AbkRoute.VideoPlayer)
                                },
                                onPlaySongs = { list, idx ->
                                    playbackViewModel.playSongs(list, idx)
                                },
                                onPlayHistoryItem = { hist ->
                                    if (hist.mediaType == MediaKind.VIDEO.name) {
                                        val match = videos.firstOrNull { it.uri == hist.mediaUri }
                                            ?: VideoItem(
                                                id = hist.mediaUri.hashCode().toLong(),
                                                uri = hist.mediaUri,
                                                title = hist.title,
                                                fileName = hist.title,
                                                durationMs = hist.durationMs,
                                                sizeBytes = hist.sizeBytes,
                                                dateAddedSec = 0L,
                                                width = 0,
                                                height = 0,
                                                mimeType = "video/*",
                                                bucketId = "",
                                                folderName = hist.subtitle
                                            )
                                        playbackViewModel.playVideos(listOf(match), 0, hist.lastPositionMs)
                                        navController.navigate(AbkRoute.VideoPlayer)
                                    } else {
                                        val idx = songs.indexOfFirst { it.uri == hist.mediaUri }
                                        if (idx >= 0) {
                                            playbackViewModel.playSongs(songs, idx)
                                        } else {
                                            playbackViewModel.playSongs(
                                                listOf(
                                                    AudioItem(
                                                        id = hist.mediaUri.hashCode().toLong(),
                                                        uri = hist.mediaUri,
                                                        title = hist.title,
                                                        fileName = hist.title,
                                                        artist = hist.subtitle,
                                                        album = "",
                                                        albumId = 0L,
                                                        genre = "",
                                                        durationMs = hist.durationMs,
                                                        sizeBytes = hist.sizeBytes,
                                                        dateAddedSec = 0L,
                                                        mimeType = "audio/*",
                                                        bucketId = "",
                                                        folderName = "",
                                                        artworkUri = hist.artworkUri
                                                    )
                                                ),
                                                0
                                            )
                                        }
                                    }
                                },
                                onPlayFavoriteItem = { fav ->
                                    if (fav.mediaType == MediaKind.VIDEO.name) {
                                        val match = videos.firstOrNull { it.uri == fav.mediaUri }
                                        if (match != null) {
                                            playbackViewModel.playVideos(videos, videos.indexOf(match))
                                        } else {
                                            playbackViewModel.playVideos(
                                                listOf(
                                                    VideoItem(
                                                        id = fav.mediaUri.hashCode().toLong(),
                                                        uri = fav.mediaUri,
                                                        title = fav.title,
                                                        fileName = fav.title,
                                                        durationMs = fav.durationMs,
                                                        sizeBytes = fav.sizeBytes,
                                                        dateAddedSec = 0L,
                                                        width = 0,
                                                        height = 0,
                                                        mimeType = "video/*",
                                                        bucketId = "",
                                                        folderName = fav.subtitle
                                                    )
                                                ),
                                                0
                                            )
                                        }
                                        navController.navigate(AbkRoute.VideoPlayer)
                                    } else {
                                        val idx = songs.indexOfFirst { it.uri == fav.mediaUri }
                                        if (idx >= 0) {
                                            playbackViewModel.playSongs(songs, idx)
                                        }
                                    }
                                }
                            )
                        }

                        // 3. Video Library
                        composable<AbkRoute.Videos> {
                            VideosScreen(
                                permissionState = permissionState,
                                videos = videos,
                                recentHistory = allHistory.filter { it.mediaType == MediaKind.VIDEO.name },
                                favoriteUris = favoriteUris,
                                sortBy = settings.sortBy,
                                sortOrder = settings.sortOrder,
                                onSortByChange = settingsViewModel::setSortBy,
                                onToggleSortOrder = {
                                    val next = if (settings.sortOrder == com.example.settings.SortOrder.ASC)
                                        com.example.settings.SortOrder.DESC else com.example.settings.SortOrder.ASC
                                    settingsViewModel.setSortOrder(next)
                                },
                                onRequestPermission = requestMediaPermissions,
                                onOpenFilePicker = launchFilePicker,
                                onRefresh = libraryViewModel::refreshLibrary,
                                onOpenFolders = { navController.navigate(AbkRoute.VideoFolders) },
                                onOpenSearch = { navController.navigate(AbkRoute.Search) },
                                onPlayVideo = { list, idx ->
                                    playbackViewModel.playVideos(list, idx)
                                    navController.navigate(AbkRoute.VideoPlayer)
                                },
                                onToggleFavorite = libraryViewModel::toggleFavoriteVideo,
                                onAddToPlaylist = { video -> pendingPlaylistAdd = PendingPlaylistAdd.Video(video) }
                            )
                        }

                        // 4. Video Folder Browser
                        composable<AbkRoute.VideoFolders> {
                            VideoFoldersScreen(
                                folders = visibleFolders,
                                videos = videos,
                                favoriteUris = favoriteUris,
                                onBack = { navController.popBackStack() },
                                onPlayVideo = { list, idx ->
                                    playbackViewModel.playVideos(list, idx)
                                    navController.navigate(AbkRoute.VideoPlayer)
                                },
                                onToggleFavorite = libraryViewModel::toggleFavoriteVideo,
                                onAddToPlaylist = { video -> pendingPlaylistAdd = PendingPlaylistAdd.Video(video) }
                            )
                        }

                        // 5. Fullscreen Video Player
                        composable<AbkRoute.VideoPlayer> {
                            VideoPlayerScreen(
                                player = playbackViewModel.getVideoPlayer(),
                                state = videoState,
                                isInPipMode = isInPipMode,
                                hasNext = playbackViewModel.hasNextVideo(),
                                hasPrevious = playbackViewModel.hasPreviousVideo(),
                                onTogglePlayPause = playbackViewModel::toggleVideoPlayPause,
                                onPauseOnExit = playbackViewModel::pauseVideo,
                                onSeekTo = playbackViewModel::seekVideoTo,
                                onSeekBy = playbackViewModel::seekVideoBy,
                                onNext = playbackViewModel::nextVideo,
                                onPrevious = playbackViewModel::previousVideo,
                                onSpeedChange = playbackViewModel::setVideoSpeed,
                                onAspectRatioChange = playbackViewModel::setVideoAspectRatio,
                                onSelectAudioTrack = playbackViewModel::selectAudioTrack,
                                onSelectSubtitleTrack = playbackViewModel::selectSubtitleTrack,
                                onDisableSubtitles = playbackViewModel::disableSubtitles,
                                onAttachExternalSubtitle = playbackViewModel::attachExternalSubtitle,
                                onClearError = playbackViewModel::clearVideoError,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 6. Music Library
                        composable<AbkRoute.Music> {
                            MusicScreen(
                                permissionState = permissionState,
                                songs = songs,
                                genres = genres,
                                folders = visibleFolders,
                                recentMusicHistory = recentMusic,
                                favoriteUris = favoriteUris,
                                activePlayingUri = musicState.currentTrack?.uri,
                                sortBy = settings.sortBy,
                                sortOrder = settings.sortOrder,
                                onSortByChange = settingsViewModel::setSortBy,
                                onToggleSortOrder = {
                                    val next = if (settings.sortOrder == com.example.settings.SortOrder.ASC)
                                        com.example.settings.SortOrder.DESC else com.example.settings.SortOrder.ASC
                                    settingsViewModel.setSortOrder(next)
                                },
                                onRequestPermission = requestMediaPermissions,
                                onOpenFilePicker = launchFilePicker,
                                onRefresh = libraryViewModel::refreshLibrary,
                                onOpenSearch = { navController.navigate(AbkRoute.Search) },
                                onOpenArtists = { navController.navigate(AbkRoute.Artists) },
                                onOpenAlbums = { navController.navigate(AbkRoute.Albums) },
                                onOpenFavorites = { navController.navigate(AbkRoute.Favorites) },
                                onOpenHistory = { navController.navigate(AbkRoute.History) },
                                onPlaySongs = playbackViewModel::playSongs,
                                onShufflePlay = { list ->
                                    if (list.isNotEmpty()) {
                                        val shuffled = list.shuffled()
                                        playbackViewModel.playSongs(shuffled, 0)
                                    }
                                },
                                onPlayNext = { song ->
                                    playbackViewModel.playSongNext(song)
                                    Toast.makeText(context, "Playing next: ${song.title}", Toast.LENGTH_SHORT).show()
                                },
                                onAddToQueue = { song ->
                                    playbackViewModel.addSongToQueue(song)
                                    Toast.makeText(context, "Added to queue", Toast.LENGTH_SHORT).show()
                                },
                                onToggleFavorite = libraryViewModel::toggleFavoriteAudio,
                                onAddToPlaylist = { song -> pendingPlaylistAdd = PendingPlaylistAdd.Audio(song) }
                            )
                        }

                        // 7. Artists Screen
                        composable<AbkRoute.Artists> {
                            ArtistsScreen(
                                artists = artists,
                                favoriteUris = favoriteUris,
                                activePlayingUri = musicState.currentTrack?.uri,
                                onBack = { navController.popBackStack() },
                                onPlaySongs = playbackViewModel::playSongs,
                                onPlayNext = playbackViewModel::playSongNext,
                                onAddToQueue = playbackViewModel::addSongToQueue,
                                onToggleFavorite = libraryViewModel::toggleFavoriteAudio,
                                onAddToPlaylist = { song -> pendingPlaylistAdd = PendingPlaylistAdd.Audio(song) }
                            )
                        }

                        // 8. Albums Screen
                        composable<AbkRoute.Albums> {
                            AlbumsScreen(
                                albums = albums,
                                favoriteUris = favoriteUris,
                                activePlayingUri = musicState.currentTrack?.uri,
                                onBack = { navController.popBackStack() },
                                onPlaySongs = playbackViewModel::playSongs,
                                onPlayNext = playbackViewModel::playSongNext,
                                onAddToQueue = playbackViewModel::addSongToQueue,
                                onToggleFavorite = libraryViewModel::toggleFavoriteAudio,
                                onAddToPlaylist = { song -> pendingPlaylistAdd = PendingPlaylistAdd.Audio(song) }
                            )
                        }

                        // 9. Music Player Screen
                        composable<AbkRoute.MusicPlayer> {
                            val currentUri = musicState.currentTrack?.uri
                            MusicPlayerScreen(
                                state = musicState,
                                sleepTimerState = sleepTimerState,
                                isFavorite = currentUri != null && favoriteUris.contains(currentUri),
                                onBack = { navController.popBackStack() },
                                onTogglePlayPause = playbackViewModel::toggleMusicPlayPause,
                                onSeekTo = playbackViewModel::seekMusicTo,
                                onNext = playbackViewModel::nextSong,
                                onPrevious = playbackViewModel::previousSong,
                                onToggleShuffle = playbackViewModel::toggleShuffle,
                                onCycleRepeat = playbackViewModel::cycleRepeatMode,
                                onSetSpeed = playbackViewModel::setMusicSpeed,
                                onToggleFavorite = { track ->
                                    libraryViewModel.toggleFavoriteGeneric(
                                        uri = track.uri,
                                        kind = MediaKind.AUDIO,
                                        title = track.title,
                                        subtitle = "${track.artist} • ${track.album}",
                                        durationMs = track.durationMs,
                                        sizeBytes = track.sizeBytes,
                                        artworkUri = track.artworkUri
                                    )
                                },
                                onOpenSleepTimer = { showSleepTimerSheet = true },
                                onOpenEqualizer = {
                                    playbackViewModel.refreshAudioOutput()
                                    showAudioEnhancerSheet = true
                                },
                                onAddToPlaylist = { track ->
                                    val matchingSong = songs.firstOrNull { it.uri == track.uri } ?: AudioItem(
                                        id = track.uri.hashCode().toLong(),
                                        uri = track.uri,
                                        title = track.title,
                                        fileName = track.title,
                                        artist = track.artist,
                                        album = track.album,
                                        albumId = 0L,
                                        genre = "",
                                        durationMs = track.durationMs,
                                        sizeBytes = track.sizeBytes,
                                        dateAddedSec = 0L,
                                        mimeType = "audio/*",
                                        bucketId = "",
                                        folderName = "",
                                        artworkUri = track.artworkUri
                                    )
                                    pendingPlaylistAdd = PendingPlaylistAdd.Audio(matchingSong)
                                },
                                onJumpToQueueIndex = playbackViewModel::jumpToQueueIndex,
                                onRemoveFromQueue = playbackViewModel::removeFromQueue,
                                onOpenMusicLibrary = {
                                    navController.popBackStack()
                                    navigateToTab(AbkRoute.Music)
                                }
                            )
                        }

                        // 10. Playlist Library
                        composable<AbkRoute.Playlists> {
                            PlaylistsScreen(
                                playlists = playlists,
                                onOpenPlaylist = { id -> navController.navigate(AbkRoute.PlaylistDetail(id)) },
                                onPlayPlaylist = { entry ->
                                    val ordered = entry.items.sortedBy { it.positionIndex }
                                    val firstAudio = ordered.indexOfFirst { it.mediaType == MediaKind.AUDIO.name }
                                    if (firstAudio >= 0) {
                                        playbackViewModel.playPlaylistAudio(ordered, 0)
                                        navController.navigate(AbkRoute.MusicPlayer)
                                    } else if (ordered.isNotEmpty()) {
                                        val vids = ordered.map {
                                            VideoItem(
                                                id = it.id,
                                                uri = it.mediaUri,
                                                title = it.title,
                                                fileName = it.title,
                                                durationMs = it.durationMs,
                                                sizeBytes = it.sizeBytes,
                                                dateAddedSec = 0L,
                                                width = 0,
                                                height = 0,
                                                mimeType = "video/*",
                                                bucketId = "",
                                                folderName = it.subtitle
                                            )
                                        }
                                        playbackViewModel.playVideos(vids, 0)
                                        navController.navigate(AbkRoute.VideoPlayer)
                                    }
                                },
                                onCreatePlaylist = { name -> playlistViewModel.createPlaylist(name) },
                                onRenamePlaylist = playlistViewModel::renamePlaylist,
                                onDeletePlaylist = playlistViewModel::deletePlaylist
                            )
                        }

                        // 11. Playlist Details
                        composable<AbkRoute.PlaylistDetail> { entry ->
                            val route = entry.toRoute<AbkRoute.PlaylistDetail>()
                            val playlistWithItems by playlistViewModel.observePlaylist(route.playlistId)
                                .collectAsStateWithLifecycle(initialValue = null)

                            PlaylistDetailScreen(
                                playlistWithItems = playlistWithItems,
                                availableSongs = songs,
                                availableVideos = videos,
                                onBack = { navController.popBackStack() },
                                onPlayFromIndex = { items, idx ->
                                    val target = items.getOrNull(idx) ?: return@PlaylistDetailScreen
                                    if (target.mediaType == MediaKind.AUDIO.name) {
                                        val audioOnly = items.filter { it.mediaType == MediaKind.AUDIO.name }
                                        val audioIdx = audioOnly.indexOfFirst { it.id == target.id }.coerceAtLeast(0)
                                        playbackViewModel.playPlaylistAudio(audioOnly, audioIdx)
                                        navController.navigate(AbkRoute.MusicPlayer)
                                    } else {
                                        val videoOnly = items.filter { it.mediaType == MediaKind.VIDEO.name }.map {
                                            VideoItem(
                                                id = it.id,
                                                uri = it.mediaUri,
                                                title = it.title,
                                                fileName = it.title,
                                                durationMs = it.durationMs,
                                                sizeBytes = it.sizeBytes,
                                                dateAddedSec = 0L,
                                                width = 0,
                                                height = 0,
                                                mimeType = "video/*",
                                                bucketId = "",
                                                folderName = it.subtitle
                                            )
                                        }
                                        val vidIdx = videoOnly.indexOfFirst { it.uri == target.mediaUri }.coerceAtLeast(0)
                                        playbackViewModel.playVideos(videoOnly, vidIdx)
                                        navController.navigate(AbkRoute.VideoPlayer)
                                    }
                                },
                                onAddSongToPlaylist = { song ->
                                    playlistViewModel.addAudioToPlaylist(route.playlistId, song)
                                    Toast.makeText(context, "Added ${song.title}", Toast.LENGTH_SHORT).show()
                                },
                                onAddVideoToPlaylist = { video ->
                                    playlistViewModel.addVideoToPlaylist(route.playlistId, video)
                                    Toast.makeText(context, "Added ${video.title}", Toast.LENGTH_SHORT).show()
                                },
                                onAddSongToQueue = { item ->
                                    val parts = item.subtitle.split(" • ")
                                    playbackViewModel.addSongToQueue(
                                        AudioItem(
                                            id = item.id,
                                            uri = item.mediaUri,
                                            title = item.title,
                                            fileName = item.title,
                                            artist = parts.getOrNull(0) ?: "Unknown Artist",
                                            album = parts.getOrNull(1) ?: "",
                                            albumId = 0L,
                                            genre = "",
                                            durationMs = item.durationMs,
                                            sizeBytes = item.sizeBytes,
                                            dateAddedSec = 0L,
                                            mimeType = "audio/*",
                                            bucketId = "",
                                            folderName = "",
                                            artworkUri = item.artworkUri
                                        )
                                    )
                                    Toast.makeText(context, "Added to queue", Toast.LENGTH_SHORT).show()
                                },
                                onRemoveItem = playlistViewModel::removePlaylistItem,
                                onMoveItem = { items, from, to ->
                                    playlistViewModel.moveItem(route.playlistId, items, from, to)
                                }
                            )
                        }

                        // 12. Search Results
                        composable<AbkRoute.Search> {
                            SearchScreen(
                                query = searchQuery,
                                results = searchResults,
                                favoriteUris = favoriteUris,
                                activePlayingUri = musicState.currentTrack?.uri,
                                onQueryChange = libraryViewModel::updateSearchQuery,
                                onBack = { navController.popBackStack() },
                                onPlayVideo = { list, idx ->
                                    playbackViewModel.playVideos(list, idx)
                                    navController.navigate(AbkRoute.VideoPlayer)
                                },
                                onPlaySongs = playbackViewModel::playSongs,
                                onToggleFavoriteVideo = libraryViewModel::toggleFavoriteVideo,
                                onToggleFavoriteAudio = libraryViewModel::toggleFavoriteAudio,
                                onAddVideoToPlaylist = { video -> pendingPlaylistAdd = PendingPlaylistAdd.Video(video) },
                                onAddAudioToPlaylist = { song -> pendingPlaylistAdd = PendingPlaylistAdd.Audio(song) },
                                onAddToQueue = playbackViewModel::addSongToQueue,
                                onPlayNext = playbackViewModel::playSongNext,
                                onOpenFolders = { navController.navigate(AbkRoute.VideoFolders) },
                                onPlayArtist = { artist -> playbackViewModel.playSongs(artist.tracks, 0) },
                                onPlayAlbum = { album -> playbackViewModel.playSongs(album.tracks, 0) }
                            )
                        }

                        // 13. Favorites
                        composable<AbkRoute.Favorites> {
                            FavoritesScreen(
                                favorites = favorites,
                                onBack = { navController.popBackStack() },
                                onPlayFavorite = { fav ->
                                    if (fav.mediaType == MediaKind.VIDEO.name) {
                                        val match = videos.firstOrNull { it.uri == fav.mediaUri }
                                        val list = if (match != null) videos else listOf(
                                            VideoItem(
                                                id = fav.mediaUri.hashCode().toLong(),
                                                uri = fav.mediaUri,
                                                title = fav.title,
                                                fileName = fav.title,
                                                durationMs = fav.durationMs,
                                                sizeBytes = fav.sizeBytes,
                                                dateAddedSec = 0L,
                                                width = 0,
                                                height = 0,
                                                mimeType = "video/*",
                                                bucketId = "",
                                                folderName = fav.subtitle
                                            )
                                        )
                                        val idx = list.indexOfFirst { it.uri == fav.mediaUri }.coerceAtLeast(0)
                                        playbackViewModel.playVideos(list, idx)
                                        navController.navigate(AbkRoute.VideoPlayer)
                                    } else {
                                        val idx = songs.indexOfFirst { it.uri == fav.mediaUri }
                                        if (idx >= 0) {
                                            playbackViewModel.playSongs(songs, idx)
                                        }
                                    }
                                },
                                onRemoveFavorite = libraryViewModel::removeFavorite
                            )
                        }

                        // 14. Playback History
                        composable<AbkRoute.History> {
                            HistoryScreen(
                                history = allHistory,
                                onBack = { navController.popBackStack() },
                                onPlayHistoryItem = { hist ->
                                    if (hist.mediaType == MediaKind.VIDEO.name) {
                                        val match = videos.firstOrNull { it.uri == hist.mediaUri } ?: VideoItem(
                                            id = hist.mediaUri.hashCode().toLong(),
                                            uri = hist.mediaUri,
                                            title = hist.title,
                                            fileName = hist.title,
                                            durationMs = hist.durationMs,
                                            sizeBytes = hist.sizeBytes,
                                            dateAddedSec = 0L,
                                            width = 0,
                                            height = 0,
                                            mimeType = "video/*",
                                            bucketId = "",
                                            folderName = hist.subtitle
                                        )
                                        playbackViewModel.playVideos(listOf(match), 0, hist.lastPositionMs)
                                        navController.navigate(AbkRoute.VideoPlayer)
                                    } else {
                                        val idx = songs.indexOfFirst { it.uri == hist.mediaUri }
                                        if (idx >= 0) playbackViewModel.playSongs(songs, idx)
                                    }
                                },
                                onDeleteHistoryItem = libraryViewModel::deleteHistoryItem,
                                onClearHistory = libraryViewModel::clearHistory
                            )
                        }

                        // 15. Settings
                        composable<AbkRoute.Settings> {
                            SettingsScreen(
                                settings = settings,
                                discoveredFolders = discoveredFolders,
                                sleepTimerState = sleepTimerState,
                                appVersion = BuildConfig.VERSION_NAME,
                                onSetThemeMode = settingsViewModel::setThemeMode,
                                onSetAccentOption = settingsViewModel::setAccentOption,
                                onSetDefaultSpeed = settingsViewModel::setDefaultSpeed,
                                onSetResumeVideoPosition = settingsViewModel::setResumeVideoPosition,
                                onSetAutoPlayNextVideo = settingsViewModel::setAutoPlayNextVideo,
                                onSetDefaultAspectRatio = settingsViewModel::setDefaultAspectRatio,
                                onSetAudioFocusBehavior = settingsViewModel::setAudioFocusBehavior,
                                onSetSortBy = settingsViewModel::setSortBy,
                                onSetSortOrder = settingsViewModel::setSortOrder,
                                onToggleFolderVisibility = settingsViewModel::toggleFolderVisibility,
                                onRefreshLibrary = {
                                    libraryViewModel.refreshLibrary()
                                    Toast.makeText(context, "Refreshing media library…", Toast.LENGTH_SHORT).show()
                                },
                                onOpenSleepTimer = { showSleepTimerSheet = true },
                                onOpenEqualizer = {
                                    playbackViewModel.refreshAudioOutput()
                                    showAudioEnhancerSheet = true
                                },
                                onClearHistory = {
                                    libraryViewModel.clearHistory()
                                    Toast.makeText(context, "Playback history cleared", Toast.LENGTH_SHORT).show()
                                },
                                onOpenAbout = { navController.navigate(AbkRoute.About) }
                            )
                        }

                        // 16. About Page
                        composable<AbkRoute.About> {
                            AboutScreen(
                                appVersion = BuildConfig.VERSION_NAME,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    // Global Sleep Timer Sheet
    if (showSleepTimerSheet) {
        SleepTimerSheet(
            timerState = sleepTimerState,
            onStartTimer = { mins ->
                playbackViewModel.startSleepTimer(mins)
                Toast.makeText(context, "Sleep timer set for $mins min", Toast.LENGTH_SHORT).show()
            },
            onCancelTimer = playbackViewModel::cancelSleepTimer,
            onDismiss = { showSleepTimerSheet = false }
        )
    }

    // Global Audio Enhancer / Equalizer Sheet
    if (showAudioEnhancerSheet) {
        AudioEnhancerSheet(
            state = audioEnhancementState,
            onToggleEnabled = playbackViewModel::setEffectsEnabled,
            onSelectPreset = playbackViewModel::selectEqPreset,
            onBandChange = playbackViewModel::setEqBandLevel,
            onBassChange = playbackViewModel::setBassStrength,
            onVirtualizerChange = playbackViewModel::setVirtualizerStrength,
            onDismiss = { showAudioEnhancerSheet = false }
        )
    }

    // Global Add To Playlist Sheet
    pendingPlaylistAdd?.let { target ->
        AddToPlaylistSheet(
            playlists = playlists,
            onSelectPlaylist = { playlistId ->
                when (target) {
                    is PendingPlaylistAdd.Audio -> playlistViewModel.addAudioToPlaylist(playlistId, target.item)
                    is PendingPlaylistAdd.Video -> playlistViewModel.addVideoToPlaylist(playlistId, target.item)
                }
                Toast.makeText(context, "Added to playlist", Toast.LENGTH_SHORT).show()
            },
            onCreatePlaylistAndAdd = { name ->
                playlistViewModel.createPlaylist(name) { newId ->
                    when (target) {
                        is PendingPlaylistAdd.Audio -> playlistViewModel.addAudioToPlaylist(newId, target.item)
                        is PendingPlaylistAdd.Video -> playlistViewModel.addVideoToPlaylist(newId, target.item)
                    }
                }
                Toast.makeText(context, "Created \"$name\" and added item", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { pendingPlaylistAdd = null }
        )
    }
}
