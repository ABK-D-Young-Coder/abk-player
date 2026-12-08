package com.example.settings

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("Follow System")
}

enum class AccentOption(val label: String) {
    ELECTRIC_BLUE("Electric Blue"),
    ROYAL_PURPLE("Royal Purple"),
    CYAN_WAVE("Cyan Wave"),
    EMERALD("Emerald Pulse")
}

enum class SortBy(val label: String) {
    NAME("Name"),
    DATE("Date Added"),
    DURATION("Duration"),
    SIZE("File Size")
}

enum class SortOrder(val label: String) {
    ASC("Ascending"),
    DESC("Descending")
}

enum class AspectRatioMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    CROP("Crop"),
    STRETCH("Stretch")
}

enum class AudioFocusBehavior(val label: String) {
    PAUSE_AND_RESUME("Pause & resume automatically"),
    DUCK_VOLUME("Lower volume during alerts")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentOption: AccentOption = AccentOption.ELECTRIC_BLUE,
    val defaultPlaybackSpeed: Float = 1.0f,
    val resumeVideoPosition: Boolean = true,
    val autoPlayNextVideo: Boolean = true,
    val defaultAspectRatio: AspectRatioMode = AspectRatioMode.FIT,
    val audioFocusBehavior: AudioFocusBehavior = AudioFocusBehavior.PAUSE_AND_RESUME,
    val sortBy: SortBy = SortBy.DATE,
    val sortOrder: SortOrder = SortOrder.DESC,
    val hiddenFolderBuckets: Set<String> = emptySet()
)
