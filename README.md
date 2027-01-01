<div align="center">
  <img src="app/src/main/res/drawable/brand_logo.png" alt="Rahabi Downloader Logo" width="112" height="112" />
  <h1>Rahabi Downloader</h1>
  <p><strong>Free, Open-Source, Ad-Free Multi-Platform Video &amp; Audio Downloader for Android</strong></p>

  <p>
    <a href="https://github.com/moaath-rahabi/Rahabi-YT-Downloader/releases/latest">
      <img src="https://img.shields.io/github/v/release/moaath-rahabi/Rahabi-YT-Downloader?style=for-the-badge&color=06d6a0&labelColor=0a0f1e" alt="Latest Release" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-GPL--3.0-3b82f6?style=for-the-badge&labelColor=0a0f1e" alt="License: GPL-3.0" />
    </a>
    <img src="https://img.shields.io/badge/Android-8.0%2B-06d6a0?style=for-the-badge&logo=android&logoColor=white&labelColor=0a0f1e" alt="Android 8.0+" />
    <a href="https://github.com/moaath-rahabi/Rahabi-YT-Downloader/releases">
      <img src="https://img.shields.io/github/downloads/moaath-rahabi/Rahabi-YT-Downloader/total?style=for-the-badge&color=10b981&labelColor=0a0f1e" alt="GitHub Downloads" />
    </a>
  </p>

  <p>
    <a href="https://moaath-rahabi.github.io/rahabi-downloader.html">
      <img src="https://img.shields.io/badge/Official_Download_Page-QR_%26_SHA--256-06d6a0?style=for-the-badge&logo=googlechrome&logoColor=0a0f1e" alt="Official Download Page" />
    </a>
    <a href="https://github.com/moaath-rahabi/Rahabi-YT-Downloader/releases/latest">
      <img src="https://img.shields.io/badge/Download_APK-GitHub_Releases-181717?style=for-the-badge&logo=github&logoColor=white" alt="Download from GitHub Releases" />
    </a>
    <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.rahabi.ytdownloader%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fmoaath-rahabi%2FRahabi-YT-Downloader%22%2C%22author%22%3A%22moaath-rahabi%22%2C%22name%22%3A%22Rahabi%20Downloader%22%2C%22preferredApkIndex%22%3A0%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Afalse%2C%5C%22fallbackToOlderReleases%5C%22%3Atrue%2C%5C%22apkFilterRegEx%5C%22%3A%5C%22arm64%5C%22%7D%22%7D">
      <img src="https://img.shields.io/badge/Get_it_on-Obtainium-7E57C2?style=for-the-badge&logo=android&logoColor=white" alt="Get it on Obtainium" />
    </a>
    <a href="https://moaath-rahabi.github.io/rahabi-downloader.html#ios">
      <img src="https://img.shields.io/badge/iPhone_%2F_iOS-Shortcut_Guide-0a0f1e?style=for-the-badge&logo=apple&logoColor=white" alt="iPhone / iOS Shortcut Guide" />
    </a>
    <a href="https://www.icloud.com/shortcuts/4f728e34a9284caaa70bed24b4575559">
      <img src="https://img.shields.io/badge/Add_iPhone_Shortcut-iCloud-3b82f6?style=for-the-badge&logo=icloud&logoColor=white" alt="Add iPhone Shortcut on iCloud" />
    </a>
  </p>
</div>

---

Native Android application built with **Kotlin + Jetpack Compose** and powered locally on-device by [`youtubedl-android`](https://github.com/junkfood02/youtubedl-android) (`yt-dlp` + `FFmpeg`) by **[Moaath Rahabi](https://moaath-rahabi.github.io/)**.

## Download & Automatic Updates

- **Official Download Page (EN / عربي + QR Code + SHA-256):** [moaath-rahabi.github.io/rahabi-downloader.html](https://moaath-rahabi.github.io/rahabi-downloader.html)
- **GitHub Releases (`arm64-v8a` Signed Release APK):** [Latest Release](https://github.com/moaath-rahabi/Rahabi-YT-Downloader/releases/latest)
- **Built-in Auto-Updater (Background & Resumable):** Install once from the official release, then update seamlessly from inside the app (**Settings ⚙️ → Check App Update**) with Foreground Service + WakeLock + HTTP `Range` resume even when the screen is locked.
- **Obtainium Support:** Click **Get it on Obtainium** above (or paste `https://github.com/moaath-rahabi/Rahabi-YT-Downloader` into [Obtainium](https://obtainium.imranr.dev/)) for store-like automatic updates directly from GitHub Releases.

## Supported Platforms

YouTube · Facebook · Instagram (Reels, Videos, Photos & Carousels) · TikTok · X (Twitter) · Threads · Dailymotion · Reddit · Vimeo · SoundCloud (and 1,000+ extractors supported by the download engine).

## Key Features (`v1.9.1`)

- **Threads & Resilient X / Twitter Support:** Built-in pure-Kotlin Threads extractor (`/share/` redirects, videos, carousels, photos & optional local Threads login in Settings) plus X / Twitter `syndication` + `FxTwitter` / `VxTwitter` fallback, `ct0` + `auth_token` cookie validation, and clear Arabic/English errors.
- **Resilient Thumbnails & In-App Queue Playback:** Instant YouTube thumbnails and background `oEmbed` / extractor metadata backfill for Quick Share & batch tasks, automatic local video frame & embedded audio cover art fallback, Chrome mobile `User-Agent` caching, and direct in-app video/audio playback by tapping any completed Queue card or its Play button.

- **Quick Share Popup & Quick Settings Tile:** Sharing any link opens a sleek translucent overlay (`QuickShareActivity`) to pick `1080p` / `720p` / `4K` / `Audio`, subtitles, chapters, or `.srt` only — plus a **Quick Download** Quick Settings tile that reads your clipboard directly.
- **Built-in In-App Video & Mini Audio Players:** Play downloaded videos directly inside the app with `-10s` / `+10s`, Next/Previous playlist navigation, seek bar, mute toggle, and external-app fallback; play Library audio tracks in the docked Mini Audio Player with artwork, track counter, auto-advance, and Previous/Next controls.
- **Offline Local Video Tools (Zero Extra Size):** Convert any video on your phone to `MP3`, `M4A`, `Opus`, or `FLAC`, or compress to `720p` / `480p` (with optional trim & custom name) offline using the bundled `libffmpeg.so`.
- **Smart Download Controls & Auto-Retry:** Automatic retry on network reconnect (up to 3×) and Wi-Fi wait resume, **Split by Chapters**, **Subtitles-Only (`.srt`)** with language picker (`AR+EN` / `AR` / `EN` / `All`), **Speed Limit** (`∞` / `1M` / `2M` / `5M` / `10M`), **Filename Templates**, and **Custom Save Folder** (SAF / SD Card).
- **Organized 3-Tab Settings, System Theme & Backup:** Clean Settings screen split into **Settings** (4 collapsible groups), **Accounts & Tools**, and **About**, defaulting to **Follow System Theme** (`Dark` / `Light` / `System`), with portable **JSON Backup & Restore** (cookies excluded) and cleaner Queue without console logs.
- **In-App WhatsApp Video Preview & Auto-Save:** Watch WhatsApp status videos directly inside the preview screen using responsive full-window insets (`safeDrawingPadding()`), plus an optional **Auto-Save Watched Statuses** toggle.
- **Queue & Library Polish:** Direct single-tap remove button on every Queue card (completed, paused, failed, or active), **Clear All** with confirmation (in-app list only — downloaded files stay safely on your phone), Library sorting (**Newest / Largest / Name**), **Copy Source Link**, and **Open / Share** action buttons directly on download-complete notifications.
- **Smart Download Tools:** **Trim / Clip** exact time ranges (`MM:SS` / `HH:MM:SS`), **Custom Filename** before downloading, **Batch Multi-Link** paste (one URL per line), **Duplicate Link Detection**, one-tap **Save Cover / Thumbnail**, and optional YouTube **SponsorBlock** skipping in Settings.
- **WhatsApp Status Multi-Select & Repost:** Long-press any status to multi-select, save, or share multiple statuses at once, plus one-tap **Repost** to WhatsApp / WhatsApp Business from preview.
- **Instagram Videos, Stories, Photos & Carousels:** Uses Instagram's mobile API with local cookies plus `--ignore-no-formats-error` extraction so single photos and multi-slide carousels download directly to `Pictures/RahabiDownloader` and appear under the **Photos** filter in the Library.
- **Background & Screen-Lock Resumable Updates:** Both in-app APK upgrades and Download Engine updates run inside a Foreground Service with `WakeLock` + `WifiLock` and HTTP `Range` resume (**Continue in Background / Pause / Resume / Cancel** + tap-to-install notification).
- **App Settings & Controls (`⚙️`):** Switch Download Engine channel (**Fast** / **Stable**), toggle automatic app & engine updates, enforce **Wi-Fi Only Downloads**, toggle **Clipboard Auto-Detect** & **SponsorBlock**, and clear temporary cache in one tap.
- **WhatsApp & WhatsApp Business Status Saver:** Read-only access to `.Statuses` via Android's official Storage Access Framework (`ACTION_OPEN_DOCUMENT_TREE`), with Photo/Video filters, real video frame thumbnails, one-tap Save / Save All & Share, and automatic saving into `Pictures/RahabiStatus`, `Movies/RahabiStatus`, and the in-app Library.
- **Obsidian & Emerald Tech UI:** Responsive Jetpack Compose design with 4-tab floating glass navigation (`Download`, `Status`, `Queue`, `Library`), Dark & Light themes, and instant **Arabic (RTL) / English (LTR)** switching.
- **Instant Preview & Resolution Size Picker:** Inspect video thumbnail, title, channel, duration, and estimated file sizes (`4K / 2160p`, `1080p`, `720p`, `480p`, or `MP3` at `320 / 192 / 128 kbps`) before downloading.
- **Playlists with Progressive Saving:** Pick specific videos from a playlist, track per-video progress, and open completed files immediately without waiting for the entire playlist.
- **Pause, Resume & Retry Queue:** Persistent download queue with `--continue` (`.part`) resume support plus live speed, downloaded size, and ETA in both the Queue tab and foreground notification.
- **Optional On-Device Account Linking (Stories & Private Clips):** Sign in locally inside an isolated `WebView` for Instagram, Facebook, X, or TikTok. Passwords are never read or stored; only session cookies and sanitized browser headers are kept inside the app's private sandbox.
- **Share Sheet Integration & Compact Signed APK:** Share any link directly to **Rahabi Downloader**, optimized with R8 code & resource shrinking.
- **Clean Public Storage:** Saves videos & audio to `Downloads/RahabiDownloader` and photos to `Pictures/RahabiDownloader` via Android `MediaStore`, with searchable in-app Library playback (`All · Videos · Audio · Photos`).

## Security, Privacy & Verification

- **Why isn't it on Google Play?** Google Play policies prohibit apps that download media from YouTube (`yt-dlp`) or update themselves outside Play Store. Like other open-source downloaders (*Seal*, *YTDLnis*), Rahabi Downloader is distributed directly via signed GitHub Releases.
- **Why does Android / Chrome show a warning when downloading the APK?** Android shows a standard *"File might be harmful / Unknown sources"* notice for **any** `.apk` installed outside Google Play.
- **100% Auditable & Signed:** Every official release is signed with a permanent release keystore and published with its `SHA-256` checksum on GitHub Releases and the [Official Download Page](https://moaath-rahabi.github.io/rahabi-downloader.html).
- **Zero Ads, Zero Tracking, Zero External Servers:** All video extraction, FFmpeg merging, and optional cookies remain strictly on your device.

## iPhone / iOS Edition (Apple Shortcuts + a-Shell mini)

Since Apple App Store Guideline 5.2.3 prohibits third-party video downloaders, Rahabi Downloader supports iPhone and iPad using **Apple Shortcuts** paired with the free App Store app **`a-Shell mini`** (`Python 3` + `FFmpeg` running locally on-device — zero server cost, zero `$99/year` developer fee):

- **1-Tap Official iCloud Shortcut:** [Add Rahabi Downloader on iCloud](https://www.icloud.com/shortcuts/4f728e34a9284caaa70bed24b4575559)
- **Required Free Companion App (App Store):** [Install `a-Shell mini`](https://apps.apple.com/app/a-shell-mini/id1543537943)
- **Official iPhone Download & Setup Page (EN / عربي + QR):** [moaath-rahabi.github.io/rahabi-downloader.html#ios](https://moaath-rahabi.github.io/rahabi-downloader.html#ios)
- **Auto-Built Apple Shortcut (Unsigned Binary Plist):** [`Rahabi-Downloader-unsigned.shortcut`](https://github.com/moaath-rahabi/Rahabi-YT-Downloader/releases/download/ios-shortcut/Rahabi-Downloader-unsigned.shortcut) — built and tested in CI (`.github/workflows/sign-ios-shortcut.yml`, published as prerelease `ios-shortcut` so Android `/releases/latest` stays unchanged). Apple's `shortcuts sign --mode anyone` requires an iCloud-signed macOS session (or optional `ROUTINEHUB_API_KEY` secret):
  ```bash
  shortcuts sign --mode anyone --input Rahabi-Downloader-unsigned.shortcut --output Rahabi-Downloader.shortcut
  ```
- **Shortcut Generator:** [`ios/build_shortcut.py`](ios/build_shortcut.py)
- **Backend Script:** [`ios/rahabi_ios.py`](ios/rahabi_ios.py) (H.264/AAC MP4 compatibility for iOS Photos, MP3/M4A extraction, automatic `yt-dlp` setup, `shortcuts://` callback, and one-tap self-update from GitHub).
- **Setup & Usage Guide (Arabic):** [`ios/SHORTCUT_SETUP_GUIDE.md`](ios/SHORTCUT_SETUP_GUIDE.md)
- **Version Metadata:** [`ios/version.json`](ios/version.json)

## Build Locally

### Debug Build
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\gradlew.bat testDebugUnitTest assembleDebug
```

### Signed Release Build
Create a local `keystore.properties` (ignored by Git) in the project root:
```properties
storeFile=path/to/your-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_KEY_PASSWORD
```
Then run:
```powershell
.\gradlew.bat testReleaseUnitTest assembleRelease
```

APK outputs:
- `app/build/outputs/apk/release/app-arm64-v8a-release.apk` (recommended for modern Android phones)
- `app/build/outputs/apk/release/app-armeabi-v7a-release.apk`
- `app/build/outputs/apk/release/app-x86_64-release.apk`
- `app/build/outputs/apk/release/app-universal-release.apk`

## Open-Source Credits

- [`youtubedl-android`](https://github.com/junkfood02/youtubedl-android) (GPL-3.0)
- [`yt-dlp`](https://github.com/yt-dlp/yt-dlp) (Unlicense)
- [`FFmpeg`](https://ffmpeg.org/) (GPL/LGPL)

## License & Attribution

Copyright © 2026 **Moaath Rahabi**.  
This project is licensed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE) and [NOTICE](NOTICE) for full details.

> **Branding & Trademark Notice (GPL-3.0 Section 7):** The source code is free software under GPL-3.0, while the **Rahabi Downloader** name, custom brand artwork (`brand_logo` / launcher icons), and official package ID (`com.rahabi.ytdownloader`) remain reserved to Moaath Rahabi. Unofficial forks must retain copyright attribution and use a distinct name, package ID, and icon.
