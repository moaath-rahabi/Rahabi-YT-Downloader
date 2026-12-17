# Rahabi YT Downloader (Android)

Native Android app built with **Kotlin + Jetpack Compose** and powered by [`youtubedl-android`](https://github.com/yausername/youtubedl-android) (`yt-dlp` + `FFmpeg`) by **Moaath Rahabi**.

## Features

- **Bilingual UI (Arabic RTL / English LTR)** with instant in-app switching
- **3 Download Modes**: Single Video, Playlist, and Audio MP3
- **Quality Presets**: Compatible 1080p, Best Quality, and 720p Data Saver
- **Optional Subtitles**: Download & embed Arabic/English subtitles
- **Share from YouTube**: Appears in Android Share sheet (`ACTION_SEND`)
- **Background Foreground Service**: Persistent progress notification with live ETA and Cancel button
- **Public Downloads Output**: Saves completed media directly to `Downloads/RahabiYT` via `MediaStore`
- **In-App `yt-dlp` Updater** & **Collapsible Live Console Logs**
- **Download History**: Open or share finished files directly

## Build Locally

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\gradlew.bat testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`
