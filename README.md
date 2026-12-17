# Rahabi YT Downloader (Android)

Native Android app built with **Kotlin + Jetpack Compose** and powered by [`youtubedl-android`](https://github.com/yausername/youtubedl-android) (`yt-dlp` + `FFmpeg`) by **Moaath Rahabi**.

## Features (v1.1.0)

- **Official Rahabi Brand Icon** matching the Windows edition
- **Video Preview & Per-Resolution File Size Picker**: Inspect thumbnail, title, channel, duration, and estimated MB/GB size for each resolution (`2160p`, `1080p`, `720p`, `480p`, `MP3`) before downloading
- **Pause, Resume & Retry Queue**: Persistent multi-item download queue keeping `.part` progress (`--continue`) so paused or interrupted downloads resume seamlessly
- **Live Speed, Downloaded Size & ETA** in both the Queue tab and Foreground Notification
- **3 Modes**: Single Video, Playlist, and Audio MP3 (with `--embed-thumbnail --add-metadata`)
- **Bilingual UI**: Instant **Arabic (RTL) / English (LTR)** switch + Dark & Light themes
- **Share from YouTube**: Share any video directly to **Rahabi YT Downloader** to auto-preview sizes
- **Public Output**: Saves completed media into `Downloads/RahabiYT` via `MediaStore`
- **Slim ABI Split APKs**: Dedicated `arm64-v8a` APK alongside `universal`

## Build Locally

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\gradlew.bat testDebugUnitTest assembleDebug
```

APK outputs:
- `app/build/outputs/apk/debug/app-arm64-v8a-debug.apk`
- `app/build/outputs/apk/debug/app-universal-debug.apk`
