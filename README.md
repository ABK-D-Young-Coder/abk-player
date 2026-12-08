# ABK Player

**Your Media. Your Control.**

ABK Player is a native, offline-first Android Video & Music Player built with **Kotlin**, **Jetpack Compose**, **Material 3**, **AndroidX Media3 (ExoPlayer & MediaSessionService)**, **Room**, and **DataStore Preferences**.

## Key Features

- **Home Dashboard**: Now Playing spotlight, Continue Watching progress, Recently Added Videos, Recently Played Music, Favorite Tracks, Quick Access tiles, and live Library Statistics.
- **Video Player (Media3 ExoPlayer)**:
  - Fullscreen immersive playback with landscape/portrait rotation support.
  - Vertical swipe gestures for screen brightness (left) and media volume (right), plus horizontal swipe & double-tap ±10s seeking.
  - Playback speed control (`0.5x` to `2.0x`), aspect ratio modes (`Fit`, `Fill`, `Crop`, `Stretch`), screen touch lock, and Picture-in-Picture (PiP).
  - Audio track selection, embedded subtitle selection, and external `.SRT` / `.VTT` / `.ASS` / `.TTML` subtitle loading.
  - Automatic resume-position persistence.
- **Music Player (Media3 MediaSessionService)**:
  - Reliable background audio playback with system notification controls, lock-screen controls, Bluetooth/headset disconnection handling, and audio focus management.
  - Shuffle, Repeat (`Off`, `All`, `One`), queue management (Play Next, Add to Queue, Jump, Remove), and playback speed.
- **Audio Enhancements & Sleep Timer**:
  - Hardware capability check before showing Equalizer bands/presets, Bass Boost, Spatial Virtualizer, and active Audio Output device routing.
  - Coroutine-managed Sleep Timer with presets and custom countdown duration.
- **Device Media Library & Playlists**:
  - Live `MediaStore` scanning with `ContentObserver` auto-refresh for Videos, Video Folders, Music, Artists, Albums, and Genres, plus a zero-permission Storage Access Framework file opener.
  - Persistent custom Playlists (create, rename, delete, add songs/videos, remove, reorder tracks), Favorites, Playback History, and Global Search.
- **Theme & Settings**:
  - Dark-first design (`#0B0F1A`, `#0084FF`, `#7861FF`) with Montserrat typography, plus optional Light and Follow System themes, accent color presets, sorting preferences, and folder visibility controls.

## Requirements

- Android Studio Ladybug / Meerkat or newer (JDK 11+)
- Android 8.0 (API 26) or higher target device/emulator

## Build & Installation Instructions

### Debug APK
```bash
./gradlew :app:assembleDebug
```
Output location: `app/build/outputs/apk/debug/app-debug.apk`

### Release APK
Configure signing environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run:
```bash
./gradlew :app:assembleRelease
```
Output location: `app/build/outputs/apk/release/app-release.apk`

### Android App Bundle (AAB)
```bash
./gradlew :app:bundleRelease
```
Output location: `app/build/outputs/bundle/release/app-release.aab`

### Run Local Unit & Robolectric Tests
```bash
./gradlew :app:testDebugUnitTest
```
