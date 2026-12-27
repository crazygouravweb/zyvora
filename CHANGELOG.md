# Changelog

## [13.0.0] — 2026-12-27
- **Full Rebrand to ZYVORA** across Web, PWA, Android APK (`ZYVORA.apk`), Cloudflare Workers (`zyvora.crazygouravdata.workers.dev`), GitHub (`crazygouravweb/zyvora`), and GitHub Pages.
- **Dedicated iPhone / iPad Liquid Glass UI (`v14.1`)** with `100dvh` Dynamic Island & Home Indicator safe-area layout, compact 2-row mobile header, side-by-side Hero card, crisp mini-player spacing, and improved iOS Control Center audio sync.
- Same package ID & signing certificate — existing Android users upgrade cleanly with zero data loss.

## Web/App UI v13.0 (Latest Live)
- Fixed **Spotify-style live search dropdown** stacking (`z-index: 98`, wide `430px` desktop panel, zero scrollbars) and click-to-play handling + quick `+` Add to Playlist & Recent Searches.
- Fixed **Recognize Music** (eliminated Android WebView double-mic lock, added `Hinglish / IN`, `Hindi`, `English` language pills, quick lyric example chips, and parallel ranked matching across Deezer + YouTube + LRCLIB).
- Added **Liquid Glass Accent Theme Switcher** (`Crimson`, `Violet`, `Ocean`, `Emerald`, `Amber`).
- Added **A-B Loop Section Repeater**, **Focus & Ambience Sound Mixer** (synthesized Rain, Ocean, Fireplace, Deep Focus), **Share Lyric Story Card PNG**, **Mood Radio Stations**, and **Listener Achievement Badges**.

## APK v13.0.0 & UI v13.0
- Redesigned entire app & website with **Liquid Glass Crimson Noir** theme (ambient orbs, frosted translucent cards, floating pill 5-tab mobile bottom nav).
- Upgraded `MusicService` to real **`MediaSession` + `Notification.MediaStyle`** with Album Art, `Prev`, `Play/Pause`, `Next`, `Close`, and Bluetooth controls.
- Added **`NotifJobService`** (`JobScheduler`) + **`BootReceiver`** for background Admin heads-up notifications even when the app is closed or after reboot.
- Added **Recognize Music Studio** (`RECORD_AUDIO` WebView support), **Podcasts Hub** (`−15s / +30s` skip buttons), and **Audio Lab & Live 6-Node Signal Path** with FFT spectrum visualizer.

## APK v11.0.0 & UI v11.0 / v11.1
- Smart in-app **Back stack** (`__gmHandleBack`) with `moveTaskToBack(true)` at root Home so Back never kills the app from background.
- Real Android haptic feedback, animated splash screen, native WebView hardening, swipe gestures, and mobile bottom sheets.
- Fixed **Live Synced Lyrics** (always live across tabs & Floating Lyrics, multi-timestamp LRC, duration matching, `±0.5s` sync offset, auto-scroll).
- Added **Admin Password Recovery** (`Copy ID` + `Reset Pass` preserving 100% of user data), Universal `⋮` Song Options sheet, Queue Manager, Smart Radio, Library Listening Stats, and Smooth Fade-In.

## APK v10.0.0
- Exact paused playback resume (`localStorage` + native `SharedPreferences` + Cloudflare D1 `user_state`).
- Full cross-device account sync (`Likes`, `History`, `Playlists`, `lastTrack`, `lastPos`) and personalized Home feed.
