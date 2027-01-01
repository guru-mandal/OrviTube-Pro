<div align="center">

# OrviTube Features Guide

Complete map of **where to find every feature** inside OrviTube and **how it works**.

[Quick Gestures](docs/GESTURES.md) · [FAQ & Troubleshooting](FAQ.md) · [Changelog](CHANGELOG.md)

</div>

> **All features listed below are included in OrviTube `4.3.0`.**

---

## Table of Contents
1. [Home & Navigation](#1-home--navigation)
2. [Watch Page & Action Dock](#2-watch-page--action-dock)
3. [Video Player, Speed & Controls](#3-video-player-speed--controls)
4. [Video Quality, Colors, Captions & Blocking](#4-video-quality-colors-captions--blocking)
5. [Shorts](#5-shorts)
6. [Comments & Live Chat](#6-comments--live-chat)
7. [Search](#7-search)
8. [You Section, Library & Explore](#8-you-section-library--explore)
9. [Profiles & Private / Incognito Mode](#9-profiles--private--incognito-mode)
10. [OrviTune Music & Audio](#10-orvitune-music--audio)
11. [Downloads & Offline Playback](#11-downloads--offline-playback)
12. [Channels, Subscriptions, Playlists & History](#12-channels-subscriptions-playlists--history)
13. [Casting, PiP & Android Auto](#13-casting-pip--android-auto)
14. [Privacy, Backup, Battery, Discord & Updates](#14-privacy-backup-battery-discord--updates)

---

## 1. Home & Navigation

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Bottom Navigation Bar** | Bottom of Browse (`Home · Shorts · Subs · Downloads · You`) | Switch main tabs. Customize tabs and order in **Settings → Customization → Tabs**. |
| **Top Action Bar** | Top of Home / Subs (`Search · Cast · Bell · Private`) | Quick access to search, casting, notifications, and Private/Incognito mode. Hidden on the **You** tab so the hero profile header sits cleanly. |
| **Continue Watching Popup** | Home tab (floating 6-second card on cold start) | Shows once per cold app start when nothing is playing (skipped during mini player, PiP, Cast, or active playback). Uses thumbnail fallback (`cardImageUrl` → `mqdefault` → `hqdefault`). Tap to resume, or tap `×` (`40dp` target) to dismiss. |
| **Home Autoplay Previews** | **Settings → Previews** | Plays muted previews on the centered Home card (`Off`, `Wi-Fi only`, or `Always`) with configurable preview quality. |
| **Community Posts on Home & Subs** | **Settings → Customization → Bars** | Shows subscribed channels' community posts inline with videos, sorted by upload date. |
| **Smooth Feed Scrolling** | Home & carousels (automatic) | Uses diffed list updates and caches 404 sharp thumbnails so scrolling back never blinks or jumps. |
| **Trending & Country Charts** | **You → Explore → Trending** | Browse trending videos and regional charts. |
| **Hype Discovery** | Home / Watch page Hype badge | Surfaces rising community-hyped videos. |

---

## 2. Watch Page & Action Dock

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Liquid Glass Action Dock** | Watch page below channel row | Single unified 6-button glass dock: **Like**, **Dislike**, **Save/Saved**, **Share**, **DL/Done**, and **Pin/Pinned**. Dark & Light theme aware. |
| **Share Sheet with Start Time** | Watch dock → **Share** (long-press = instant `?t=`) | Opens a bottom sheet with a live URL preview, **Start at MM:SS** toggle (`?t=sec`), **Copy link**, and Android **Share** chooser. |
| **Frosted Comments Card** | Watch page below action dock | Displays top comment preview, comment count badge pill, and circular arrow button. Tap to open the sliding Comments panel without pausing the video. |
| **Ask Sheet** | Watch page → **Ask** button | Opens quick video Q&A/summary helper actions. |
| **Pin to Music / Shortcut** | Watch dock → **Pin / Pinned** | Pins eligible music videos for quick replay access. |
| **Up Next & Queue Card** | Watch page below comments | Expand to browse, shuffle, or reorder upcoming videos. |
| **Queue & Merge Playlists** | Long-press **Queue header** *or* Gear (**⚙**) → **Queue & merge playlists** | Save the current playback queue as a local playlist, or merge 2+ saved playlists with duplicate video IDs removed automatically. |
| **Chapters & Most Replayed** | Watch seek bar & player menu | Visual heatmap markers show popular parts; tap chapter title/sheet to jump directly. |
| **Description Sheet** | Tap video title | Full description with clickable links, timestamps, and metadata. |

---

## 3. Video Player, Speed & Controls

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Save Video Frame** | Video → Gear (**⚙**) → **Save frame** | Captures the current video frame (`TextureView.getBitmap()` or `PixelCopy` on `SurfaceView`, API 26+) and saves a JPEG under `Pictures/OrviTube`. |
| **Rewind on Resume** | **Settings → Playback → Resume → Rewind on resume** | Off by default. After a pause of 1–3m rewinds `2s`, 3–10m rewinds `4s`, and 10m+ rewinds `5s` so you never miss context. |
| **Hold `2x` Speed Pill & Speed Mode** | Press-and-hold video · Gear (**⚙**) → **Speed mode** | Hold for temporary `2x` playback or slide to open the `0.25x–5x` speed picker; releasing cleanly clears the pill. |
| **Fine Speed & Pitch Slider** | Gear (**⚙**) → **Speed** | Pick speed presets or fine-tune with a slider; pitch control (`0.5–2.0`) is available directly below speed when enabled. |
| **Seek Filmstrip Previews** | Drag seek bar / swipe horizontally | Shows preview thumbnails while scrubbing through a video. |
| **Ambient Glow** | Gear (**⚙**) → **Ambient mode** (long-press for speed) | Samples video edge colors behind the player with steady 50/50 Fast-mode blending to prevent flicker. |
| **Customizable Player Menu** | **Settings → Player menu** | Place each menu row in **Main menu**, **More**, or **Hidden** for videos and Shorts. |
| **Sleep Timer** | Gear (**⚙**) → **Sleep timer** | Countdown timer or "End of video" auto-pause. |
| **Background Play** | **Settings → Playback → Background play** | Continues audio playback when leaving the app or locking the screen. |
| **Mini Player (Pinch to Resize)** | Swipe down on watch page | Floats the active video over Browse. Pinch the Default mini card with two fingers to resize smoothly; size is remembered. |
| **Fresh-Link Buffering Recovery** | Automatic on stall | Reconnects with a fresh stream URL if a video stays stuck buffering. |

---

## 4. Video Quality, Colors, Captions & Blocking

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Default Quality (Wi-Fi / Mobile / Shorts)** | **Settings → Video quality** | Sets preferred Auto ceiling per network type; adapts automatically when switching Wi-Fi ↔ Mobile data. |
| **Force Quality** | **Settings → Video quality → Force quality** | Pins the highest bitrate track under the selected ceiling. |
| **Cap Video at 30 fps** | **Settings → Video quality → Cap video at 30 fps** | Limits Auto quality tracks to 30 fps to save battery and mobile data. |
| **Quality Badge Style (`1080p` vs `FHD`)** | **Settings → Video quality → Quality badge style** | Switch display labels between numeric (`1080p`, `720p`, `2160p`) and short badges (`SD`, `HD`, `FHD`, `QHD`, `4K`, `8K`) across the fullscreen pill, gear menu, and quality picker. |
| **Preferred Codec (Auto / AV1 / VP9 / H.264)** | **Settings → Video quality → Codec** | Soft codec preference for both playback and downloads (falls back if unsupported). |
| **Video Renderer** | **Settings → Video quality → Video renderer** | Choose `Automatic`, `TextureView`, or `SurfaceView` (use `SurfaceView` for HDR/4K smoothness). |
| **HDR Output** | **Settings → Video quality → HDR** | Shown on HDR-capable displays only. |
| **Video Colors** | Gear (**⚙**) → **Video colors** *or* **Settings → Video quality** | 16 presets (Vivid, Cinema, etc.) plus brightness, contrast, saturation sliders; tapping the video closes the fullscreen panel. |
| **Audio Track / Dubs & Dolby** | Gear (**⚙**) → **Audio track** · **Settings → Audio** | Switch multi-language dubs, choose original/app/system default, and prefer Dolby 5.1/Atmos on supported devices. |
| **Stable Volume & Volume Boost** | **Settings → Audio** · Gear (**⚙**) | **Stable volume** balances loud/quiet videos; **Volume boost** raises gain above recorded level. |
| **Equalizer & Spatial Audio** | Gear (**⚙**) → **Equalizer** · **Settings → Audio** | Preset/custom EQ bands, Bass boost, and Spatial audio level. |
| **Captions, Lines Limit & Dual CC** | CC button · **Settings → Captions** | Always-on captions in your language, `Auto` or `1–4` line cap, and two-language **Dual captions**. |
| **Transcripts** | Gear (**⚙**) → **Transcript** | Searchable, tappable time-synced video transcript. |
| **SponsorBlock** | **Settings → SponsorBlock** | Automatically skips sponsors, intros, outros, and filler segments. |
| **DeArrow** | **Settings → DeArrow** | Replaces clickbait titles/thumbnails with community alternatives. |
| **Invidious / Piped Fallback** | **Settings → Player → Advanced → Invidious / Piped fallback** | Configure an `http://` or `https://` Invidious or Piped server. If direct playback fails, OrviTube tries the fallback server once per video. |

---

## 5. Shorts

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Vertical Shorts Feed** | Bottom bar → **Shorts** | Fullscreen vertical swiping feed with edge-to-edge mode toggle. |
| **Play Shorts Once** | **Settings → Playback → Shorts → Play Shorts once** | Off by default. Pauses at the end of a Short so you can replay manually instead of looping infinitely. |
| **Shorts Clear Mode** | Press/toggle clear mode on Shorts | Completely hides all overlay buttons (no accidental taps or stray drawings). |
| **Shorts PiP & Background Play** | **Settings → Playback → Shorts** | Independent switches for allowing Shorts in PiP or background audio. |
| **Watch in Regular Player** | Shorts → Gear (**⚙**) → **Watch in regular player** | Opens the active Short inside the standard landscape/seekable player. |
| **Hide Shorts Filter** | **Settings → Feeds / Advanced** | Option to hide Shorts shelves across Home and Subscriptions. |

---

## 6. Comments & Live Chat

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Sliding Comments Panel** | Watch page → **Comments** card | Covers only the bottom half so the video keeps playing; timestamp links seek immediately. |
| **Sort (Top / Newest / Timed)** | Comments header sort chip | Switch sort order without reloading cached lists. |
| **Search & Keyword Filters** | Comments header → **🔍 Search** | Search loaded comments or usernames, and hide spam keywords/usernames (comma-separated). |
| **Save Comments Offline** | Comment `⋮` menu → **Save comment** | Bookmarks up to 250 comments locally. View and tap-to-copy saved comments for the current video via **🔍 Search → View saved comments (N)**. |
| **Comment Translation** | Inside comment menu/view | Translate foreign comments directly inline. |
| **Write, Reply, Edit, Delete & Report** | Comments bottom compose bar & `⋮` menu | Available when signed in; replies open in a smooth sliding thread view. |
| **Live Chat** | Watch page on live streams | Real-time live chat sheet during streams. |

---

## 7. Search

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Search & Filters** | Top bar → **🔍 Search** | Video, channel, and playlist search with sort/upload-date/duration filters. |
| **Reliable Delete & Clear History** | Search suggestions → delete / clear | Deleted and cleared search tags stay hidden even if remote sync lags, trims/deduplicates case-insensitively, and respects **Don't keep search history**. |
| **Search Edge Glow** | Settings → Search | Optional animated edge glow while results load (off by default). |

---

## 8. You Section, Library & Explore

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Hero Minimal Header** | Bottom bar → **You** | Centered frosted avatar disc, display name + **Recap** pill, email, and unified 3-button glass dock (**Switch · Private · Settings**). |
| **History Row** | **You** (top horizontal row) | Quick swipeable row of recent watch history; tap heading to open full History. |
| **Saved Playlists & Pinned Channels** | **You** (2-column glass cards) | Channels/playlists pinned from card menus appear cleanly above Library. |
| **Library Grid (`4 × 2 = 8`)** | **You → Library** | Symmetrical 4-column grid: **Subscriptions**, **Downloads**, **Watch Later**, **Liked Videos**, **Playlists**, **My Videos**, **Playback Queue**, and **Notifications**. |
| **Explore Dock (`3 × 2 = 6`)** | **You → Explore** | Compact 3-column horizontal glass dock: **Trending**, **Music**, **Gaming**, **News**, **Sports**, **Live**. |
| **Live Version Badge** | Bottom of **You** tab | Shows the installed version dynamically (e.g., `OrviTube 4.2.5`). |

---

## 9. Profiles & Private / Incognito Mode

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Multiple Profiles** | **You → Switch** · long-press **You** tab · **Settings → Profiles** | Create `Normal`, `Kids`, `Student`, and `Incognito` profiles on one account — each with separate settings, history, limits, and optional PIN. |
| **Private / Incognito Mode** | Top bar **Shield** icon · **You → Private** | Pauses local/remote history tracking while active and respects **Don't keep search history**. |
| **App Lock** | **Settings → Privacy** | Protect app launch with biometric or PIN unlock. |

---

## 10. OrviTune Music & Audio

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Dedicated Music Player** | **OrviTune** shortcut / eligible song pill | Fullscreen music player with album art, **Canvas** moving visuals, queue, sleep timer, and home-screen widgets. |
| **Synced Lyrics & Translation** | OrviTune → Lyrics | Choose lyrics provider, translate into 32 languages, romanize (Android 10+), or read offline cached lyrics. |
| **Karaoke Vocal Separation** | OrviTune → **Karaoke** chip | Separates vocals from backing track locally using the optional Karaoke pack. |
| **Slowed + Reverb & Spatial / HRTF** | OrviTune → Song menu | Turning **Slowed + reverb** to **Off** disables all related effects cleanly. Includes **Enhance sound**, **Skip silence**, **Bit-perfect mode**, and **Crossfade**. |
| **Headphone EQ & Bass Boost** | **Settings → Audio** / OrviTune | Device-tuned headphone EQ profiles, custom multi-band EQ, and bass boost. |
| **Keep Playing When Closed** | OrviTune settings | Songs keep playing when swiping away from Recents; videos stop cleanly. |
| **Music Lock Screen** | **Settings → OrviTune Lock Screen** | Customizable fullscreen lock-screen music player with live preview and biometric/PIN unlock. |
| **Unreachable Add-on Status** | **Settings → OrviTune Add-ons** | Displays reachability status directly on each add-on row. |

---

## 11. Downloads & Offline Playback

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Parallel Video & Audio Downloads** | Watch dock → **DL** · Bottom bar → **Downloads** | Fast parallel downloads with clip-range selection, subtitles, keep-both/replace prompt, and **partial-download playback**. |
| **Opus `.ogg` Audio with Tags** | Download → Audio only | Embeds cover art, artist, album, label, and year metadata (Premium keeps 256 kbps AAC). |
| **Playlist & Channel Downloads** | Playlist page → **Download all** | Auto-resumes large playlist queues cleanly. |
| **Auto-download New Uploads** | **Settings → Downloads** | Automatically downloads new uploads from chosen channels and playlists (including Watch Later) on Wi-Fi only (or any network if disabled). |
| **Default Quality & Wi-Fi Only** | **Settings → Downloads** | Pick `Ask each time`, a resolution cap, `Best`, or `Audio only`. |
| **Clean Cancel Cleanup** | Downloads → Cancel | Cancelling a download removes partial video, audio, thumbnail, and subtitle files automatically. |

---

## 12. Channels, Subscriptions, Playlists & History

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Channel Page & Sort** | Tap any channel avatar/name | Centered hero header with overlapping avatar, 2-line bio (tap for About), centered Subscribe pill, no duplicate top-bar title, and bottom navigation hidden. Sort by **Latest / Popular / Oldest** or search inside the channel. |
| **Channel Filters** | Channel page → **Filter** pill next to Sort | Filter grid to **All**, **Unwatched only**, or **Watched only**, plus **Hide members-only** toggle. Dot indicator (`Filter •`) shows when active. |
| **Subscriptions Feed** | Bottom bar → **Subs** | Shows latest uploads, per-channel unwatched counters, Shorts shelf, and optional community posts. |
| **History Chips & Search** | **You → History** | Search watch history inline and filter by **All**, **Videos**, **Shorts**, **Music**, and **Unfinished** (`0% < progress < 90%`). Swipe cards sideways to remove from history. |
| **Notification Inbox** | Top bar **Bell** · **You → Library → Notifications** | Shows new upload notifications and history. |

---

## 13. Casting, PiP & Android Auto

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Casting (Cast v2 / DIAL)** | Top bar / player **Cast** icon | Discovers smart TVs/receivers and streams via built-in proxy with live timeline & volume overlay. |
| **Picture-in-Picture (PiP)** | Gear (**⚙**) → **PiP** · Home gesture while playing | Defaults to **Previous · Play/Pause · Next** (plus **Audio** on 4+ slot devices); switch to rewind/forward time seek in **Settings → Playback**. |
| **Android Auto** | Connect phone to car display | Browse playlists/music, view car lyrics, and control playback safely from the car screen. |

---

## 14. Privacy, Backup, Battery, Discord & Updates

| Feature | Where to find it | How it works |
| :--- | :--- | :--- |
| **Built-in Discord Status** | **Settings → Discord status** | Optional Rich Presence (`Watching` / `Listening to`) with Keystore-encrypted token storage (excluded from backups). |
| **Backup & Transfer** | **Settings → Backup** | Export/import settings safely with confirmation prompts; invalid zip files never overwrite existing backups. |
| **Storage Manager** | **Settings → Storage** | Inspect and clear cache/temporary storage. |
| **Battery Saver Dashboard** | **Settings → Battery** | Daily/7-day watch stats, **Effects tier** (`Light` / `Balanced` / `Full`), and lazy-loaded UI panels. |
| **Metered Data Buffer Cap** | Automatic | Caps forward buffer when Android reports **both** a metered network **and** Data Saver enabled for OrviTube. |
| **First-run Setup Wizard** | **Settings → General → Run setup again** | 6-step setup detecting RAM/CPU/refresh rate to pick recommended effects, theme, and player preset. |
| **Themes, Fonts & Accents** | **Settings → Customization** | Light / Dark theme toggle, glass surfaces, accent colors, fonts, and progress bar colors. |
| **Open YouTube Links** | **Settings → General → Open YouTube links in OrviTube** | Shortcut to Android App Links settings so links open straight in OrviTube. |
| **Signed In-App Updates** | **Settings → About → Check for updates** | Verifies signed releases from GitHub Releases directly inside the app. |
| **Bug & Idea Reporting** | **Settings → About** · shake report | Submit issues/ideas with diagnostic details. |
