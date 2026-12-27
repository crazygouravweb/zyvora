<div align="center">

<img src="icons/gourav_brand_512.png" alt="ZYVORA Logo" width="132" style="border-radius: 28px;" />

# ZYVORA

**Open-source Liquid Glass music & podcast streaming app for Android & Web — featuring real 8D spatial audio, an interactive Audio Lab & Signal Path, live synced lyrics, and seamless cross-device sync.**

[![Live Page](https://img.shields.io/badge/Official%20Page-github.io-d90b0b?style=for-the-badge&logo=githubpages&logoColor=white)](https://crazygouravweb.github.io/zyvora/)
[![Latest APK](https://img.shields.io/badge/Android%20APK-v13.0.0-d90b0b?style=for-the-badge&logo=android&logoColor=white)](https://zyvora.crazygouravdata.workers.dev/download/ZYVORA.apk)
[![Live UI](https://img.shields.io/badge/Live%20UI-v13.0-f7ecce?style=for-the-badge&labelColor=18070a&color=d90b0b)](https://zyvora.crazygouravdata.workers.dev)
[![License: MIT](https://img.shields.io/badge/License-MIT-10e58b?style=for-the-badge&labelColor=18070a)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20%7C%20Web%20%7C%20PWA-9b5cff?style=for-the-badge&labelColor=18070a)](https://zyvora.crazygouravdata.workers.dev)
[![Telegram](https://img.shields.io/badge/Owner%20Telegram-%40zeviarosev-0088cc?style=for-the-badge&logo=telegram&logoColor=white)](https://t.me/zeviarosev)

<p align="center">
  <a href="https://crazygouravweb.github.io/zyvora/"><strong>✨ Official Landing Page</strong></a> ·
  <a href="https://zyvora.crazygouravdata.workers.dev"><strong>🌐 Open Live Web App</strong></a> ·
  <a href="https://zyvora.crazygouravdata.workers.dev/download/ZYVORA.apk"><strong>📲 Download APK v13.0.0</strong></a> ·
  <a href="https://t.me/zeviarosev"><strong>💬 Contact Owner on Telegram</strong></a> ·
  <a href="https://github.com/crazygouravweb/zyvora/issues"><strong>🐞 Report Bug</strong></a> ·
  <a href="CONTRIBUTING.md"><strong>🤝 Contribute</strong></a>
</p>

</div>

---

## ✨ Screenshots

### Desktop Experience (Liquid Glass UI v13.0)

| Home & Spotify-Style Live Search | Audio Lab & 6-Node Signal Path |
| :---: | :---: |
| ![Home & Search](screenshots/home_desktop_search.png) | ![Audio Lab & Signal Path](screenshots/audio_lab_desktop.png) |

| Podcasts Hub (Trending & Categories) | Recognize Music Radar |
| :---: | :---: |
| ![Podcasts Hub](screenshots/podcasts_desktop.png) | ![Recognize Music](screenshots/recognize_music.png) |

### Mobile App Experience (`ZYVORA.apk`)

| Liquid Glass Home | Now Playing & Visualizer | Native Bottom Sheet Options |
| :---: | :---: | :---: |
| <img src="screenshots/home_mobile.png" alt="Mobile Home" width="240" /> | <img src="screenshots/now_playing_mobile.png" alt="Now Playing Stage" width="240" /> | <img src="screenshots/song_options_sheet.png" alt="Song Options Bottom Sheet" width="240" /> |

---

## 🚀 Features

### 🎨 Liquid Glass Design & Themes
- **Liquid Glass Crimson Noir** aesthetic with animated ambient orbs, frosted translucent surfaces, specular rim highlights, and floating pill navigation.
- **5 Live Accent Themes** (`Settings → Liquid Glass Accent Theme`): **Crimson**, **Violet**, **Ocean**, **Emerald**, and **Amber** — instantly updates orbs, glows, controls, visualizers, and lyrics highlights.
- **Native App Feel** on Android: animated splash screen, crisp haptic feedback, swipe gestures (mini-player swipe left/right to skip, swipe up to expand, stage swipe down to dismiss), and rounded mobile bottom sheets.
- **Smart Back Stack** (`moveTaskToBack`): pressing Back closes modals → search dropdown → Now Playing stage → album/playlist → previous tab → Home, and then moves the app cleanly to background instead of killing it.

### 🎧 Studio Audio, 8D Spatial & Audio Lab
- **Audio Lab & Live Signal Path:** visual 6-node routing pipeline (`01 INPUT › 02 DSP EQ › 03 STEREO › 04 SPATIAL (8D HRTF) › 05 MASTER LIMITER › 06 OUTPUT`) with live FFT spectrum canvas.
- **5-Band Parametric Equalizer** + presets (`Flat`, `Bass Boost`, `Vocal Clear`, `Electronic`, `Rock`, `Lo-Fi`) + Android hardware `Equalizer` & `BassBoost` DSP.
- **Real 8D Spatial Audio** mode (default OFF in Settings) with adjustable **8D Orbit Speed** and **Width**, **Stereo Balance (`L ↔ R`)**, **Master Limiter**, **Bass Warmth**, and **Vocal Clarity**.
- **Focus & Ambience Sound Mixer:** pure Web Audio synthesized **Rain**, **Ocean**, **Fireplace**, and **Deep Focus** layers (zero extra bandwidth or audio files needed).
- **Interactive Test Signal Generator:** *Warm Chord*, *Sub Bass 60Hz*, and *8D Orbit Sweep*.

### 🎵 Discovery, Lyrics & Playback Tools
- **Spotify-Style Live Search Dropdown** (`430px` wide desktop panel) with cover thumbnails, artist/album metadata, durations, quick `+` Add to Playlist, instant click-to-play, and **Recent Searches**.
- **Personalized Home & Mood Radio Stations:** tailored feed based on your likes & history plus 1-tap mixes (**Late Night Lo-Fi**, **Gym Beast Mode**, **90s Bollywood**, **Road Trip Punjabi**).
- **Live Synced & Floating Lyrics:** multi-timestamp LRC parser, duration-matched scoring, always-live updates across tabs, auto-scroll, `±0.5s` sync offset, tap-to-seek, **Lyric Story Card PNG** generator, native Android **Floating Lyrics Overlay** (`SYSTEM_ALERT_WINDOW`), and PC **Always-on-Top Document PiP**.
- **Podcasts Hub:** Trending India, Motivation, Horror & Stories, Tech & AI, Comedy, Business, and Spiritual categories with live search, episodes list, and `−15s / +30s` skip controls.
- **Recognize Music Radar:** voice/lyrics matcher with **Hinglish / IN**, **Hindi**, and **English** language modes, quick example lyric chips, live radar/waveform UI, and ranked multi-source matching (Deezer + YouTube + LRCLIB). *(Raw instrumental-only audio fingerprinting requires an external ACRCloud API key.)*
- **Pro Controls:** **A-B Loop** section repeater, **Queue Manager** (`↑`/`↓`/remove/`+ Smart Fill`), **Smart Radio**, **Universal `⋮` Song Options Sheet**, **Sleep Timer** (including *End of Current Song*), **Playback Speed** (`0.5×–2.0×`), **Smooth Fade-In**, **16 customizable PC keyboard shortcuts**, and **Listener Achievement Badges**.

### 🔔 Background Playback, Notifications & Sync
- **Background & Screen-Off Playback** via foreground `MusicService` holding CPU & Wi-Fi wake locks.
- **`MediaSession` + `Notification.MediaStyle`:** lock-screen and shade controls with album art, `Previous`, `Play / Pause`, `Next`, `Close`, and Bluetooth/headphone support.
- **Background Admin Notifications:** persistent `NotifJobService` (`JobScheduler`) + `BootReceiver` delivers heads-up announcements even when the app is closed or after reboot.
- **Cross-Device Cloud Sync:** sign in once to sync **Liked Songs**, **History**, **Playlists**, and **exact paused song & timestamp** across every device (backed by Cloudflare D1).
- **PWA Installable:** full support for **Android APK**, **iPhone / Safari Add to Home Screen**, and **Chrome / Edge PC** install.

---

## 📦 Latest Android APK Release

| Property | Value |
| :--- | :--- |
| **File** | [`ZYVORA.apk`](ZYVORA.apk) |
| **Version** | `v13.0.0` (`versionCode=12`) |
| **Size** | `440 KB` (`449,239` bytes) |
| **SHA-256** | `a1c60adfd47f14d8a4b583a921b4912efc93f3cabc3bb67ea9c5d017460a2dc6` |
| **Min Android** | Android 7.0 (API 24) · Target SDK 35 (Android 15) |
| **Direct Download** | [Download ZYVORA.apk](https://zyvora.crazygouravdata.workers.dev/download/ZYVORA.apk) |

> **Upgrade Note:** Only the latest APK is stored in this repository. Installing a newer APK over an older build preserves your login, likes, history, and playlists automatically.

### Installation Steps
1. Tap **[Download ZYVORA.apk](https://zyvora.crazygouravdata.workers.dev/download/ZYVORA.apk)** or open the Download modal on the website.
2. Open the downloaded file and allow **Install unknown apps** if prompted.
3. Launch **ZYVORA** and grant Notification (and optional Microphone / Overlay) permissions for lock-screen controls, Recognize Music, and Floating Lyrics.

---

## 🏗️ Architecture

```mermaid
flowchart LR
    A["Android APK (v13.0.0)<br/>WebView + Native Services"] --> W["Cloudflare Workers<br/>API & Liquid Glass UI (v13.0)"]
    B["Web / PWA / PC<br/>Chrome, Edge & Safari"] --> W
    W --> D1[("Cloudflare D1<br/>Users, Sync, Playlists, State")]
    W --> CAT["Music & Lyrics Sources<br/>YouTube, Deezer, LRCLIB, iTunes"]
    A --> NS["MusicService (MediaStyle)<br/>& NotifJobService (Background)"]
    A --> FL["FloatingLyricsService<br/>(SYSTEM_ALERT_WINDOW)"]
```

---

## 📁 Repository Structure

```text
zyvora/
├── ZYVORA.apk                 # Latest signed Android APK (v13.0.0)
├── android/                        # Open-source Android app source (no signing keys)
│   ├── AndroidManifest.xml
│   ├── res/                        # Flame launcher icons, splash & Crimson Noir theme
│   └── src/com/gauravmusic/app/
│       ├── MainActivity.java       # WebView shell, smart Back stack, haptics, mic & bridges
│       ├── BackgroundWebView.java  # Keeps audio playing on Home press & screen lock
│       ├── MusicService.java       # MediaSession + MediaStyle shade/lock-screen controls
│       ├── FloatingLyricsService.java # System-wide draggable floating lyrics overlay
│       ├── NotifJobService.java    # Background periodic Admin notification fetcher
│       ├── BootReceiver.java       # Re-schedules background job after reboot/update
│       └── MediaActionReceiver.java # Handles notification button clicks
├── icons/                          # Official brand logo & assets
├── screenshots/                    # Latest verified desktop & mobile screenshots
├── .github/ISSUE_TEMPLATE/         # Bug report & feature request templates
├── CHANGELOG.md
├── CONTRIBUTING.md
├── SECURITY.md
└── LICENSE                         # MIT License
```

> **Security:** Signing keystores (`.jks`, `.keystore`), passwords, and secrets are intentionally excluded via [`.gitignore`](.gitignore). Never commit credentials when contributing.

---

## 🤝 Open Source & Contributing

**ZYVORA** is open source under the **[MIT License](LICENSE)**!
- Found a bug? Open an issue using our [Bug Report template](.github/ISSUE_TEMPLATE/bug_report.yml).
- Have an idea? Share it using the [Feature Request template](.github/ISSUE_TEMPLATE/feature_request.yml).
- Want to improve the app? Check out [CONTRIBUTING.md](CONTRIBUTING.md) and submit a Pull Request.
- Security issue? Please review [SECURITY.md](SECURITY.md) before disclosing.

---

## 👤 Project Owner & Contact

- **Owner:** Gourav (`@crazygouravweb`)
- **Telegram:** [**@zeviarosev**](https://t.me/zeviarosev) *(updates, community, feedback & support)*
- **Live Website:** [zyvora.crazygouravdata.workers.dev](https://zyvora.crazygouravdata.workers.dev)
- **GitHub:** [github.com/crazygouravweb/zyvora](https://github.com/crazygouravweb/zyvora)

<div align="center">

If you enjoy **ZYVORA**, please consider giving this repository a ⭐ **Star**!

</div>
