package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.common.Formatters
import com.example.media.MediaFolder
import com.example.playback.SleepTimerState
import com.example.settings.AccentOption
import com.example.settings.AppSettings
import com.example.settings.AspectRatioMode
import com.example.settings.AudioFocusBehavior
import com.example.settings.SortBy
import com.example.settings.SortOrder
import com.example.settings.ThemeMode
import com.example.ui.components.GlassCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    discoveredFolders: List<MediaFolder>,
    sleepTimerState: SleepTimerState,
    appVersion: String,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentOption: (AccentOption) -> Unit,
    onSetDefaultSpeed: (Float) -> Unit,
    onSetResumeVideoPosition: (Boolean) -> Unit,
    onSetAutoPlayNextVideo: (Boolean) -> Unit,
    onSetDefaultAspectRatio: (AspectRatioMode) -> Unit,
    onSetAudioFocusBehavior: (AudioFocusBehavior) -> Unit,
    onSetSortBy: (SortBy) -> Unit,
    onSetSortOrder: (SortOrder) -> Unit,
    onToggleFolderVisibility: (String) -> Unit,
    onRefreshLibrary: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFolderVisibilityDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }

        // Appearance
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Theme Mode", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Accent Color", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentOption.entries.forEach { accent ->
                        FilterChip(
                            selected = settings.accentOption == accent,
                            onClick = { onSetAccentOption(accent) },
                            label = { Text(accent.label) }
                        )
                    }
                }
            }
        }

        // Playback
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Playback", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Default Video Speed", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    speeds.forEach { speed ->
                        FilterChip(
                            selected = settings.defaultPlaybackSpeed == speed,
                            onClick = { onSetDefaultSpeed(speed) },
                            label = { Text("${speed}x") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Default Aspect Ratio", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AspectRatioMode.entries.forEach { ratio ->
                        FilterChip(
                            selected = settings.defaultAspectRatio == ratio,
                            onClick = { onSetDefaultAspectRatio(ratio) },
                            label = { Text(ratio.label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Resume Video Position", style = MaterialTheme.typography.titleSmall)
                        Text("Continue from where you stopped", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.resumeVideoPosition,
                        onCheckedChange = onSetResumeVideoPosition,
                        modifier = Modifier.testTag("setting_resume_video_switch")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Play Next Video", style = MaterialTheme.typography.titleSmall)
                        Text("Automatically advance in folder/list", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = settings.autoPlayNextVideo,
                        onCheckedChange = onSetAutoPlayNextVideo,
                        modifier = Modifier.testTag("setting_autoplay_next_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Audio Focus Behavior", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioFocusBehavior.entries.forEach { behavior ->
                        FilterChip(
                            selected = settings.audioFocusBehavior == behavior,
                            onClick = { onSetAudioFocusBehavior(behavior) },
                            label = { Text(behavior.label) }
                        )
                    }
                }
            }
        }

        // Library
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp)) {
                Text(
                    "Library",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                ListItem(
                    headlineContent = { Text("Refresh Media Library") },
                    supportingContent = { Text("Rescan device storage via MediaStore") },
                    leadingContent = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onRefreshLibrary).testTag("setting_refresh_library")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text("Default Sorting", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SortBy.entries.forEach { sb ->
                            FilterChip(
                                selected = settings.sortBy == sb,
                                onClick = { onSetSortBy(sb) },
                                label = { Text(sb.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SortOrder.entries.forEach { so ->
                            FilterChip(
                                selected = settings.sortOrder == so,
                                onClick = { onSetSortOrder(so) },
                                label = { Text(so.label) }
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    headlineContent = { Text("Folder Visibility") },
                    supportingContent = {
                        val hiddenCount = settings.hiddenFolderBuckets.size
                        Text(if (hiddenCount == 0) "All ${discoveredFolders.size} folders visible" else "$hiddenCount folder(s) hidden")
                    },
                    leadingContent = { Icon(Icons.Rounded.FolderOff, contentDescription = null) },
                    modifier = Modifier.clickable { showFolderVisibilityDialog = true }.testTag("setting_folder_visibility")
                )
            }
        }

        // Audio & Tools + Other
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp)) {
                Text(
                    "Audio & Tools",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                ListItem(
                    headlineContent = { Text("Sleep Timer") },
                    supportingContent = {
                        Text(
                            if (sleepTimerState.isActive) "Active: ${Formatters.formatCountdown(sleepTimerState.remainingMs)} remaining"
                            else "Stop playback automatically after a countdown"
                        )
                    },
                    leadingContent = { Icon(Icons.Rounded.Bedtime, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenSleepTimer).testTag("setting_sleep_timer")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    headlineContent = { Text("Equalizer & Audio Output") },
                    supportingContent = { Text("Device EQ bands, bass boost, and output routing") },
                    leadingContent = { Icon(Icons.Rounded.Equalizer, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenEqualizer).testTag("setting_equalizer")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    headlineContent = { Text("Clear Playback History") },
                    supportingContent = { Text("Remove recently played items and resume positions") },
                    leadingContent = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) },
                    modifier = Modifier.clickable { showClearHistoryDialog = true }.testTag("setting_clear_history")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    headlineContent = { Text("Privacy Information") },
                    supportingContent = { Text("100% offline playback • No tracking or uploads") },
                    leadingContent = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null) },
                    modifier = Modifier.clickable { showPrivacyDialog = true }.testTag("setting_privacy")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    headlineContent = { Text("About ABK Player") },
                    supportingContent = { Text("Version $appVersion • Your Media. Your Control.") },
                    leadingContent = { Icon(Icons.Rounded.Info, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenAbout).testTag("setting_about")
                )
            }
        }
    }

    if (showFolderVisibilityDialog) {
        AlertDialog(
            onDismissRequest = { showFolderVisibilityDialog = false },
            title = { Text("Folder Visibility") },
            text = {
                if (discoveredFolders.isEmpty()) {
                    Text("No media folders discovered yet.")
                } else {
                    LazyColumn(modifier = Modifier.height(280.dp)) {
                        items(discoveredFolders, key = { it.bucketId }) { folder ->
                            val isVisible = !settings.hiddenFolderBuckets.contains(folder.bucketId)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleFolderVisibility(folder.bucketId) }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isVisible,
                                    onCheckedChange = { onToggleFolderVisibility(folder.bucketId) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(folder.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${folder.videoCount} videos • ${folder.audioCount} songs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFolderVisibilityDialog = false }) { Text("Done") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy First") },
            text = {
                Text(
                    "ABK Player operates completely offline on your device. " +
                        "Your videos, audio files, playlists, favorites, and playback history stay strictly on your device. " +
                        "No media files are copied or uploaded, no account is required, and no analytics or ad trackers are included."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("OK") }
            }
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear Playback History?") },
            text = { Text("This removes your recently played history and saved video resume positions.") },
            confirmButton = {
                Button(onClick = {
                    onClearHistory()
                    showClearHistoryDialog = false
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) { Text("Cancel") }
            }
        )
    }
}
