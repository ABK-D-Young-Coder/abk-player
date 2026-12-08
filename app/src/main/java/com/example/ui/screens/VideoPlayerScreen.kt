package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Rational
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.common.Formatters
import com.example.playback.TrackOption
import com.example.playback.VideoPlaybackState
import com.example.settings.AspectRatioMode
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    player: ExoPlayer,
    state: VideoPlaybackState,
    isInPipMode: Boolean,
    hasNext: Boolean,
    hasPrevious: Boolean,
    onTogglePlayPause: () -> Unit,
    onPauseOnExit: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onAspectRatioChange: (AspectRatioMode) -> Unit,
    onSelectAudioTrack: (TrackOption) -> Unit,
    onSelectSubtitleTrack: (TrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    onAttachExternalSubtitle: (Uri, String) -> Unit,
    onClearError: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var showControls by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var controlsTick by remember { mutableIntStateOf(0) }

    var hudText by remember { mutableStateOf<String?>(null) }
    var hudIconType by remember { mutableStateOf("none") } // "brightness", "volume", "seek"
    var brightnessLevel by remember {
        mutableFloatStateOf(
            activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f
        )
    }

    var showSpeedSheet by remember { mutableStateOf(false) }
    var showAspectSheet by remember { mutableStateOf(false) }
    var showTracksSheet by remember { mutableStateOf(false) }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var name = "Subtitle.srt"
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = c.getString(idx) ?: name
                }
            }
            onAttachExternalSubtitle(uri, name)
        }
    }

    // Immersive fullscreen bars management
    DisposableEffect(Unit) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if (activity?.isInPictureInPictureMode != true) {
                onPauseOnExit()
            }
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(showControls, state.isPlaying, controlsTick, isLocked) {
        if (showControls && state.isPlaying && !isLocked) {
            delay(3500L)
            showControls = false
        }
    }

    // Auto-clear gesture HUD
    LaunchedEffect(hudText) {
        if (hudText != null) {
            delay(1100L)
            hudText = null
        }
    }

    BackHandler {
        if (isLocked) {
            showControls = true
            controlsTick++
        } else {
            onBack()
        }
    }

    val resizeMode = when (state.aspectRatioMode) {
        AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
        AspectRatioMode.CROP -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        AspectRatioMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("video_player_screen")
    ) {
        // ExoPlayer Video Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    setEnableComposeSurfaceSyncWorkaround(true)
                    this.player = player
                    this.resizeMode = resizeMode
                }
            },
            update = { pv ->
                if (pv.player !== player) pv.player = player
                pv.resizeMode = resizeMode
            },
            modifier = Modifier.fillMaxSize()
        )

        // Gesture Layer (Tap, Double-Tap Seek, Brightness/Volume/Seek Drag)
        if (!isInPipMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(isLocked) {
                        detectTapGestures(
                            onTap = {
                                showControls = !showControls
                                if (showControls) controlsTick++
                            },
                            onDoubleTap = { offset ->
                                if (!isLocked) {
                                    if (offset.x < size.width / 2f) {
                                        onSeekBy(-10_000L)
                                        hudIconType = "seek"
                                        hudText = "-10s"
                                    } else {
                                        onSeekBy(10_000L)
                                        hudIconType = "seek"
                                        hudText = "+10s"
                                    }
                                }
                            }
                        )
                    }
                    .pointerInput(isLocked) {
                        if (isLocked) return@pointerInput
                        var dragMode = ""
                        detectDragGestures(
                            onDragStart = { dragMode = "" },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (dragMode.isEmpty()) {
                                    dragMode = if (abs(dragAmount.x) > abs(dragAmount.y)) {
                                        "seek"
                                    } else if (change.position.x < size.width / 2f) {
                                        "brightness"
                                    } else {
                                        "volume"
                                    }
                                }
                                when (dragMode) {
                                    "brightness" -> {
                                        val delta = -dragAmount.y / size.height.coerceAtLeast(1)
                                        brightnessLevel = (brightnessLevel + delta * 1.3f).coerceIn(0.05f, 1.0f)
                                        activity?.window?.let { w ->
                                            val lp = w.attributes
                                            lp.screenBrightness = brightnessLevel
                                            w.attributes = lp
                                        }
                                        hudIconType = "brightness"
                                        hudText = "Brightness ${(brightnessLevel * 100).roundToInt()}%"
                                    }
                                    "volume" -> {
                                        val delta = -dragAmount.y / size.height.coerceAtLeast(1)
                                        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                        val step = (delta * maxVolume * 1.4f).roundToInt()
                                        if (step != 0) {
                                            val nextVol = (curVol + step).coerceIn(0, maxVolume)
                                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                            hudIconType = "volume"
                                            hudText = "Volume ${(nextVol * 100 / maxVolume)}%"
                                        }
                                    }
                                    "seek" -> {
                                        val seekDeltaMs = (dragAmount.x / size.width.coerceAtLeast(1) * 90_000L).toLong()
                                        if (abs(seekDeltaMs) >= 500L) {
                                            onSeekBy(seekDeltaMs)
                                            hudIconType = "seek"
                                            val sec = seekDeltaMs / 1000L
                                            hudText = if (sec >= 0) "+${sec}s" else "${sec}s"
                                        }
                                    }
                                }
                            }
                        )
                    }
            )
        }

        // Buffering Indicator
        if (state.isBuffering) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Gesture HUD Pill
        if (hudText != null && !isInPipMode) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (hudIconType) {
                        "brightness" -> Icon(Icons.Rounded.BrightnessHigh, contentDescription = null, tint = Color.White)
                        "volume" -> Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = Color.White)
                    }
                    if (hudIconType == "brightness" || hudIconType == "volume") {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(hudText.orEmpty(), color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Error Overlay
        if (state.errorMessage != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Playback Issue",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.padding(4.dp))
                    Text(state.errorMessage, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.padding(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            onClearError()
                            onBack()
                        }) {
                            Text("Back to Library")
                        }
                    }
                }
            }
        }

        // Locked Screen Unlock Pill
        if (isLocked && showControls && !isInPipMode) {
            Surface(
                color = Color.Black.copy(alpha = 0.75f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(24.dp)
            ) {
                IconButton(
                    onClick = {
                        isLocked = false
                        controlsTick++
                    },
                    modifier = Modifier.size(56.dp).testTag("video_unlock_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Unlock screen", tint = Color.White)
                }
            }
        }

        // Full Controls Overlay
        AnimatedVisibility(
            visible = showControls && !isLocked && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.75f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .safeDrawingPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("video_player_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.currentVideo?.title ?: "Video",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.playbackSpeed}x • ${state.aspectRatioMode.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                    IconButton(
                        onClick = { showTracksSheet = true; controlsTick++ },
                        modifier = Modifier.size(48.dp).testTag("video_tracks_button")
                    ) {
                        Icon(Icons.Rounded.Subtitles, contentDescription = "Subtitles & Audio Tracks", tint = Color.White)
                    }
                    IconButton(
                        onClick = { showSpeedSheet = true; controlsTick++ },
                        modifier = Modifier.size(48.dp).testTag("video_speed_button")
                    ) {
                        Icon(Icons.Rounded.Speed, contentDescription = "Playback Speed", tint = Color.White)
                    }
                    if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
                        IconButton(
                            onClick = {
                                val params = PictureInPictureParams.Builder()
                                    .setAspectRatio(Rational(16, 9))
                                    .build()
                                activity?.enterPictureInPictureMode(params)
                            },
                            modifier = Modifier.size(48.dp).testTag("video_pip_button")
                        ) {
                            Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = Color.White)
                        }
                    }
                }

                // Center Transport Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onPrevious(); controlsTick++ },
                        enabled = hasPrevious,
                        modifier = Modifier.size(48.dp).testTag("video_prev_button")
                    ) {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous Video",
                            tint = if (hasPrevious) Color.White else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    IconButton(
                        onClick = { onSeekBy(-10_000L); controlsTick++ },
                        modifier = Modifier.size(52.dp).testTag("video_rewind_button")
                    ) {
                        Icon(Icons.Rounded.Replay10, contentDescription = "Rewind 10 seconds", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                        modifier = Modifier.size(66.dp)
                    ) {
                        IconButton(
                            onClick = { onTogglePlayPause(); controlsTick++ },
                            modifier = Modifier.fillMaxSize().testTag("video_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { onSeekBy(10_000L); controlsTick++ },
                        modifier = Modifier.size(52.dp).testTag("video_forward_button")
                    ) {
                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds", tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                    IconButton(
                        onClick = { onNext(); controlsTick++ },
                        enabled = hasNext,
                        modifier = Modifier.size(48.dp).testTag("video_next_button")
                    ) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = "Next Video",
                            tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                // Bottom Bar (Seek + Aspect + Rotation + Lock)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    val safeDuration = state.durationMs.coerceAtLeast(1L)
                    var scrubbingPos by remember { mutableFloatStateOf(-1f) }
                    val sliderValue = if (scrubbingPos >= 0f) scrubbingPos else {
                        state.positionMs.toFloat().coerceIn(0f, safeDuration.toFloat())
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = Formatters.formatDuration(sliderValue.toLong()),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Slider(
                            value = sliderValue,
                            onValueChange = {
                                scrubbingPos = it
                                controlsTick++
                            },
                            onValueChangeFinished = {
                                if (scrubbingPos >= 0f) {
                                    onSeekTo(scrubbingPos.toLong())
                                    scrubbingPos = -1f
                                }
                            },
                            valueRange = 0f..safeDuration.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                                .testTag("video_seek_slider")
                        )
                        Text(
                            text = Formatters.formatDuration(state.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { isLocked = true; controlsTick++ },
                            modifier = Modifier.size(48.dp).testTag("video_lock_button")
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = "Lock Screen", tint = Color.White)
                        }
                        Row {
                            IconButton(
                                onClick = { showAspectSheet = true; controlsTick++ },
                                modifier = Modifier.size(48.dp).testTag("video_aspect_button")
                            ) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = "Aspect Ratio", tint = Color.White)
                            }
                            IconButton(
                                onClick = {
                                    isLandscape = !isLandscape
                                    activity?.requestedOrientation = if (isLandscape) {
                                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                    } else {
                                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                                    }
                                    controlsTick++
                                },
                                modifier = Modifier.size(48.dp).testTag("video_rotate_button")
                            ) {
                                Icon(Icons.Rounded.ScreenRotation, contentDescription = "Rotate Screen", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpeedSheet) {
        VideoSpeedSheet(
            currentSpeed = state.playbackSpeed,
            onSelectSpeed = onSpeedChange,
            onDismiss = { showSpeedSheet = false }
        )
    }

    if (showAspectSheet) {
        VideoAspectRatioSheet(
            currentMode = state.aspectRatioMode,
            onSelectMode = onAspectRatioChange,
            onDismiss = { showAspectSheet = false }
        )
    }

    if (showTracksSheet) {
        VideoTracksSheet(
            audioTracks = state.audioTracks,
            subtitleTracks = state.subtitleTracks,
            externalSubtitleLabel = state.externalSubtitleLabel,
            onSelectAudio = onSelectAudioTrack,
            onSelectSubtitle = onSelectSubtitleTrack,
            onDisableSubtitles = onDisableSubtitles,
            onPickExternalSubtitle = {
                subtitlePicker.launch(arrayOf("*/*"))
            },
            onDismiss = { showTracksSheet = false }
        )
    }
}
