<div align="center">

# OrviTube Changelog

OrviTube release history.<br>
✨ New &nbsp;·&nbsp; 🛠️ Changed &nbsp;·&nbsp; 🐛 Fixed

</div>

## 4.3.0

> **Feature Update** · `versionCode 40300`

### What's New
- **Classic Incognito Experience:** New classic hat-and-glasses Incognito icon, a circular Incognito badge on the **You** tab while active, a persistent **"You're incognito"** bottom status bar (tap to exit cleanly), and a dedicated **Search history is paused while you're incognito** screen with incognito keyboard mode enabled.
- **Channel Header Redesign:** Clean centered hero layout with overlapping avatar, centered name/handle/stats, centered 2-line bio (tap to open About), centered Subscribe pill, no duplicate top-bar title, and a cleaner full-screen Channel page with the bottom navigation bar hidden.
- **Quality Badge Style Switch:** Choose between numeric resolution labels (**`1080p`**, `720p`, `2160p`) and short badges (**`FHD`**, `HD`, `QHD`, `4K`, `8K`) in **Settings → Video quality → Quality badge style**.
- **Save Video Frame:** Capture the current video frame directly to `Pictures/OrviTube` from the player gear (**⚙**) menu.
- **Enhanced Share Sheet:** Tapping **Share** (on both the watch dock and fullscreen overlay) opens a clean bottom sheet with a live URL preview, **Start at MM:SS** toggle, and one-tap **Copy link** button (long-press keeps instant timestamp sharing).
- **Save Comments Offline:** Bookmark useful comments from any comment's `⋮` menu and view or copy them anytime inside the comment search dialog.
- **Queue & Merge Playlists:** Long-press the queue header or open the player menu (also shown on single videos once 2+ playlists exist) to save your current video queue as a local playlist or merge 2+ playlists without duplicates.
- **Channel Filters:** New **Filter** pill next to Sort on channel pages to show **All**, **Unwatched only**, or **Watched only** videos, plus a **Hide members-only** toggle.
- **History "Unfinished" Chip:** Quickly filter watch history to videos you started but have not finished yet.
- **Shorts "Play Once" Mode:** Optional toggle in **Settings → Playback → Shorts** to pause at the end of a Short instead of looping automatically.
- **Rewind on Resume:** Optional toggle in **Settings → Playback → Resume** to jump back 2–5 seconds after a pause of 1 minute or longer.
- **Cap Video at 30 fps:** Optional toggle in **Settings → Video quality** to limit Auto video quality to 30 fps for better battery and mobile data savings.
- **Invidious / Piped Fallback:** Configure an optional custom Invidious or Piped server in **Settings → Player → Advanced** as a fallback when direct playback fails on restricted networks.
- **Balanced You Tab Grids:** **Library** now displays a symmetrical **4 × 2 (8 tiles)** grid with **Notifications** included, and **Explore** shows a clean **3 × 2 (6 tiles)** dock (**Trending, Music, Gaming, News, Sports, Live**).
- **Full Features Guide, Gestures & FAQ:** Added comprehensive `FEATURES.md`, `docs/GESTURES.md`, and `FAQ.md` documentation linked from `README.md`.

## 4.2.5

> **Update** · `versionCode 40205`

### What's New
- **Watch Page Liquid Glass Redesign:** Unified 6-button Liquid Glass action dock (`Like`, `Dislike`, `Save`/`Saved`, `Share`, `DL`/`Done`, `Pin`/`Pinned`), frosted comments card with count badge and circular arrow button, refreshed geometric action icons, and a curved duotone glass Share icon. Adapts smoothly to both Dark and Light themes.
- **You Section Redesign:** New centered profile header with a frosted avatar, unified 3-button glass dock (`Switch · Private · Settings`), 4-column **Library** glass grid, compact 3-column **Explore** dock, redesigned **Shield** Private/Incognito icon, and a live bottom version badge (`OrviTube 4.2.5`).
- **Two-line You Tile Labels:** Longer labels on You tab tiles now wrap neatly across two lines instead of getting cut off.

### Improvements
- **Faster Video Opening:** Returning from the background and opening your first video is noticeably faster.
- **Smoother Feed Scrolling:** Eliminated flickering, blinking, and jumping while scrolling Home/feed rows and loading thumbnails.
- **Steadier Ambient Mode:** Smoother, flicker-free ambient glow behind the video player.
- **Better Buffering Recovery:** Automatically tries a fresh stream link when a video gets stuck buffering.
- **Add-on Status Visibility:** Shows when an add-on is unreachable directly on its row in Settings.

### Fixes
- **Continue Watching Popup:** Fixed missing thumbnails, stopped it from appearing too early behind startup/profile/permission screens, prevented overlap with the mini player or Cast, rounded the progress bar corners, and made the close button easier to tap.
- **Search History:** Deleted or cleared search queries stay hidden and no longer come back when typing, refreshing, or reopening search. Also properly respects the "Don't keep search history" toggle.
- **Shorts Clear Mode:** Buttons are now completely hidden in clear mode (no invisible taps or stray visuals).
- **Fullscreen Video Colors:** Tapping the video closes the fullscreen color panel cleanly.
- **Slowed + Reverb:** Turning Slowed + reverb **Off** now disables all related audio effects, and fixed the pale bottom line beneath the reverb pill.
- **Cancelled Downloads:** Cancelling a download now cleans up all leftover partial video, audio, thumbnail, and subtitle files.

## 4.2.1

> **Hotfix** · `versionCode 40201`

### Fixes
- **Stuck 2x Hold Pill:** Fixed the compact `2x ▸▸` pill staying stuck on screen after releasing a press-and-hold without sliding (`endHoldSpeed()` now clears the top pill and resets slide state; `cancelHoldSpeed()` also guards `mSpeedModeHeld`).
- **Continue Watching Popup:** Now appears **only once per cold app start/restart** when nothing is playing (skipped whenever the mini player, PiP, or background playback is active, and no longer reappears randomly while using the app).

## 4.2.0

> **Major Update** · `versionCode 40200`

### What's New
- **Profiles:** Add `Normal`, `Kids`, `Student`, and `Incognito` profiles on one Google account, each with its own settings, history, limits, and optional PIN. Long-press the **You** tab or open **Settings → Profiles** to switch (aligned with the top-bar **Incognito** toggle).
- **OrviTune Lock Screen:** Full-screen music lock screen with customizable layout, live preview (`OrviTuneLockSettings`), biometric/PIN unlock, optional auto-open when the screen turns off, and close on unlock.
- **Built-in Discord Status:** Optional Discord Rich Presence compiled directly into OrviTube (no external dex download) with Keystore-encrypted token storage, `Watching` / `Listening to` toggles, and backup exclusion (`discord.xml`).
- **Home Redesign & Top Bar:** Bottom navigation (`Home · Shorts · Subs · Downloads · You`), top bar (`Search · Cast · Bell · Incognito`), subscribed community posts on Home, and a Home-only 6-second floating **Continue watching** popup.
- **Video Colours:** 16 presets (such as Vivid and Cinema) plus sliders for brightness, contrast, saturation, and more, with ambient glow tinting to match.
- **Speed Mode & Gestures:** Improved hold `2x` pill with slide-to-open `0.25x–5x` speed panel, optional hold speed mode setting, swipe-up/down fullscreen toggle, and portrait fullscreen volume/brightness swipes.
- **Customizable Player Menu:** Choose **Main menu**, **More**, or **Hidden** per row for videos and Shorts.
- **Enhance Sound & Audio Upgrades:** OrviTune **Enhance sound** toggle, **Skip silence**, cleaner **Karaoke**, spatial moving visuals, offline song lyrics, and **Keep playing when closed** (songs play on after recents swipe; videos stop).
- **Caption Upgrades:** Always-on captions in your language, caption lines limit (`Auto` or `1–4` in **Settings → Captions**), and two-language **CC** toggle.
- **Downloads & Playlists:** Keep both or replace prompt on re-download, auto-resume for large playlist downloads, download action on channel playlists, YouTube playlist creation, and full saved playlists list.
- **Android Auto & Artist Controls:** Playlists-first option in Android Auto, OrviTune artist **Subscribe**, and Android PiP transport controls.
- **Translations:** Expanded Ukrainian (`uk`), Bulgarian (`bg`), and Polish (`pl`) translations across the app.

### Improvements
- **Theme Switch:** Top-level Light / Dark theme switch in Settings and streamlined first-run Setup (OG Mode removed).
- **Performance & UI Polish:** Downscaled frosted glass, docked frosted glass behind pinned Up next filters, smoother Shorts swiping, faster minimize frames, 4K SurfaceView routing, and search history menu icons.
- **Playback Reliability:** Stuck-loading recovery, `RouteRecovery` for Android Auto and Home previews, Home continuation resume, and deleted searches staying deleted.
- **Module Hygiene:** Documented `macrobenchmark` and `sabr-media3` modules and removed 407 unused `ExtraTranslation` keys to keep release `lintVital` green.

### Fixes
- **Featured Card Layout:** Fixed circular channel avatar clipping, meta text vertical alignment, and play button / duration badge spacing.
- **You Tab Top Bar:** Hidden the floating top bar (`OrviTube · Search · Cast · Bell · Incognito`) on the **You** tab so the account header sits cleanly below the status bar.
- **Cleaner You Section:** Removed the **Your channels** row from the **You** tab.
- **System PiP Controls:** Defaulted outside Android PiP controls to **Previous · Play/Pause · Next** (with **Audio** on 4+ slot devices) instead of 10s seek; optional time seek stays toggleable in Settings.
- **UI & Overlay Fixes:** Fixed mini player clearance over keyboard, search bar overlap, Play all / Save overlap, Download all loading state, greeting page insets, and OrviTune paused-state display.
- **Audit Fixes:** Fixed Discord presence clearing on player release, guarded `OrviTunePlayerSkin.stale()` while Lock Screen is open, eliminated 1-frame Home flash behind cold-start profile picker, removed duplicate `ACCESS_LOCAL_NETWORK` permission, cleared upstream Discord App IDs, and aligned `ProfilesTest` with `com.orvitube.guru_preferences`.

## 4.1.7

> **Bug Fixes** · `versionCode 40107`

### Fixes
- **Landscape cover art blend:** Restored soft 4-edge blending in landscape Immersive mode instead of forcing a rounded card box.
- **Pillarbox bar trim:** Automatically trims baked solid side bars on 16:9 YouTube thumbnails wrapping square album art.
- **Hidden drag handle:** Visually hides the top handle bar in OrviTune while keeping tap, swipe-down, and Back minimize gestures intact.

## 4.1.6

> **Orvi Core Update** · `versionCode 40106`

### What's New
- **Community Posts on Subscriptions:** Toggle your subscribed channels' latest posts right inside the Subscriptions feed (`Settings → Customization → Bars`), sorted by upload date via `NewUploads`.
- **OrviTune Opus Downloads:** Songs now download as `.ogg` Opus with embedded cover art and metadata tags (`artist`, `album`, `label`, `year`, with description fetch for direct downloads); Premium accounts keep 256 kbps AAC.
- **OrviTune Lyrics Upgrades:** Pick your lyrics provider, translate lyrics into 32 languages, toggle romanization (Android 10+), and tap fullscreen lyrics to return to controls.
- **First-run Setup Wizard:** New 6-step welcome setup for fresh installs that detects phone RAM/CPU/display refresh rate to recommend effects (`Light` / `Balanced` / `Full`), theme, watch preferences, OrviTune player preset, and optional sign-in. Reopen anytime in `Settings → General → Run setup again`.
- **Video Renderer & Open YouTube Links:** Pick `Automatic` / `TextureView` / `SurfaceView` in `Settings → Player → Video quality → Video renderer`, and open Android App Links settings from `Settings → General → Open YouTube links in OrviTube`.
- **Keep Search Glow On:** Optional switch to keep the Siri-style edge glow active until search results load (off by default, both OrviTube and OrviTune Search).

### Improvements
- **Orvi Core Launch Splash:** Replaced all 5 `LaunchSplash` animations with the official **Orvi Core** open-orbit and play logo.
- **OrviTune Landscape Polish:** Restored the audio quality badge in landscape, moved the **Best part** pill neatly centered below the cover art, collapsed empty lyrics spacing, and tightened right-column proportions.
- **Cleaner OrviTune Controls:** Removed the redundant outer **Back to Video** pill (`Convert to video` remains available inside the 3-dot menu).
- **Backup Import Safety:** Importing a backup now asks for confirmation first, and corrupt or invalid zip files no longer overwrite the existing backup.
- **Swipe-down to Minimize:** Swipe down anywhere on the OrviTune player to minimize while scrolled lyrics, queue, and games continue scrolling normally.

### Fixes
- **Home & Channel Avatars:** Home alternates topics and loads fresh pages instead of repeating one topic; missing channel avatars load across screens via `BrowseServiceGates.avatarSink`.
- **Saved Mixes:** Saved Mixes now open and play from the first video instead of showing a blank page.
- **Subscriptions No-Reload Switch:** Picking another channel swaps only the video list without reloading the entire page.
- **Video-Song HDR Black Screen:** Fixed video-song SurfaceView transitions and restored `videoBack()` to `mHdrSurface` when active.
- **Crash & Freeze Fixes:** Fixed Subscriptions → Home crash in Rows mode with community posts on, Home Rows loading animation debug crash, and Settings freeze when opening Playlists or Channels.
- **OrviTune Cover Alignment:** With **Best part** disabled, wide album covers center properly instead of dropping over the song title.

## 4.1.5

> **January 2027 Patch** · `versionCode 40105`

### What's New
- **Home Pinned Videos:** Pin any video to a persistent local **Pinned Videos** shelf right on Home.
- **PiP transport controls:** System PiP now includes **Previous, Play/Pause, and Next** by default on 3-action devices (all four controls including Audio-only on 4-action devices). Swap Previous for the Audio-only shortcut anytime in **Settings → Playback → PiP audio shortcut**.
- **SponsorBlock auto-skip countdown:** Foreground videos show a cancellable countdown warning (`2–5s`) before auto-skipping, while **PiP, screen-off, and embedded** playback continue auto-skipping seamlessly. Music playback keeps manual tap-to-skip only.
- **More comment actions & reply thread lines:** Dislike comments, open a commenter's channel, copy comment text, report comments (via Web Sign-In), and follow conversations with optional **thread lines** on replies.
- **Long playlists & gliding Play All pill:** Playlists with over 100 videos now load completely, paired with a compact header and a gliding **Play all** pill as you scroll.
- **Orvi Core branding & Matte default:** Matching Orvi Core launcher and notification icons (alternate icons retained) and **Matte** styling as the default for fresh installs while preserving existing Liquid Glass opt-in preferences.
- **Kinetic download cards:** Updated download progress overlays with segmented progress indicators and improved fallback resolution selection (progressive MP4 & SDR VP9).

### Improvements
- **OrviTune floating album badge:** Single circular badge with live progress ring — tap to play/pause, long-press to open OrviTune, and drag to dismiss.
- **OrviTune audio quality badge:** Centered between the seek bar and transport controls; auto-alternates between format and output device every `5s`, **tap anytime to toggle immediately**, and improved **BLE Audio** detection.
- **Artwork, lyrics & transitions:** Sharper album covers with no redundant retries after fallback loads, upcoming cover prefetch, duration-aware synced lyrics with immediate seek highlight and concurrent request sharing, and earlier next-song audio preparation.
- **Radio & performance:** Personalized automatic radio based on recent history (preserving manual queues/playlists), reduced queue lookups, off-main-thread cache warm-up, and fewer speculative Shorts thumbnail decodes on low-RAM / Battery Saver devices.
- **Shared theme polish:** OrviTune glass controls and standard player circles follow the selected dock tint and theme; dock automatically hides on Settings screens while music keeps playing.
- **Cleaner controls:** Removed **Ask AI** and its Gemini API key setting from the watch page, fullscreen, player menu, and Settings. Independent **Pitch** slider stays in OrviTune songs only.
- **Live & audio upgrades:** Improved live stream source selection (including made-for-kids and church streams via `IOS_PRODUCER` HLS fallback), press-and-hold `2×` playback when rewound behind live edge, and cross-device **Stable Volume** processing (including Android 8 and older) with unused audio effects kept off the playback path.
- **Auto-refresh:** Home and Subscriptions automatically refresh new content when returning after a while.

### Fixes
- Fixed **SponsorBlock auto-skip** silently pausing in PiP, screen-off, and embedded playback.
- Fixed **Search** falsely hiding small/watched legitimate result batches as history shelves.
- Fixed **Comment vote sync** to roll back optimistic like/dislike states on network failure, guarded against empty comment menus, and fixed reporting comments with long IDs (`>= 128` bytes).
- Fixed **Comment composer** in landscape (instant keyboard, side-card alignment, portrait rotation reset, and safer `250ms` keyboard-switch debounce).
- Fixed **Play Next + Shuffle (`#639`)** preserving playlist order/shuffle and full loading, plus long **OrviTune playlist memory usage (`#699`)** and **mini-pill like sync**.
- Fixed **black watch page** after exiting landscape or upright fullscreen, **high-pitched audio** on video/short start with saved pitch, **HDR codec detection (`#641`)**, and **ended live stream card previews**.
- Fixed **OrviTune session continuity** (tapping the active song card or returning via the app icon `#724` keeps/returns to OrviTune without reloading audio).
- Fixed **Shorts** personal picks returning to the Shorts tab, stuck-small sizing when swiping during closing comments (`#686`), and initial bottom spacing on Android 10 and older.
- Fixed **verification recovery dialog** to work in Release builds with clean non-debug copy, **Arabic startup crash**, **brand channel switching (`#668`)**, **Shorts-only / empty channels**, duplicate Hype cards on cached charts, and update prompt delivery on focus.

## 4.1.0

### What's New
- **Faster feedback & bug reporting:** Report bugs or share feature ideas directly from **Settings → About**, with automatic device details included for faster troubleshooting.
- **OrviTune AI Karaoke downloads:** Improved reliability for downloading AI Karaoke vocal-removal packs inside OrviTune.
- **Spotify integration:** More reliable syncing for Spotify Canvas and playlist imports in OrviTune.

### Bug Fixes
- **Watch history accuracy:** Fixed an issue where History showed an earlier timestamp than where you actually watched. Progress now saves on seek, syncs every minute during playback, saves immediately on pause, and flushes when minimizing or closing the player.
- **Resume protection:** Prevented video metadata loading or unknown durations from overwriting saved progress or falsely marking videos as fully watched.
- **Missing history entries:** Added automatic retry for temporary sync failures, prevented duplicate entries, and improved fallback display in both the History tab and the You section.

### Improvements
- **Lighter, cleaner app:** Removed unused add-ons and legacy components for a smaller APK and cleaner Settings experience.
- **Consistent OrviTube & OrviTune experience:** Unified branding and labels across the app interface and translations.

> **Upgrade note:** Due to internal cleanup in this release, updating from an older version may reset your saved preferences, home-screen widgets, and local OrviTune library once.

## 4.0.11

### Features & upstream compatibility update
- **Hum to search:** Hum, whistle, or sing a tune from the search bar to identify songs in OrviTube and OrviTune.
- **OrviTune add-ons & Minimal player:** Support for link-based music add-ons (BitChord-compatible), a new Minimal player style, Player appearance options (Immersive, Card, Vinyl, Vinyl Legacy), and live music-reactive equalizer bars.
- **Audio & downloads:** Volume boost toggle (Settings > Audio and quick player/Shorts/song menu switches, off by default), improved self-leveling Stable volume, Equalizer audio-session fix, and MP3 audio downloads (128/192/320 kbps).
- **Shorts & playback:** Edge-to-edge Shorts option, Smoother scrolling mode, card drop-down close animation, Dim screen when paused, Smart Offline night/charger schedule, manual quality persistence, exact view count, DeArrow in Up next, and inline switches in player menus.
- **Fixes & stability:** Home feed pagination & account-switch separation, Android 7 Shorts swipe crash, Shorts tab spin fix, released video-texture resume crash, watch history queueing, Android Auto picked app icon, full Turkish translation, and `androidx.transition:1.5.1`.

Preserves existing OrviTube branding, Hype discovery, Home feed API, OrviTune transport animations, v4.0.10 bitmap/download fixes, PR #4 file renames, `com.orvitube.guru`, and permanent signing identity. Adapted GPL-3.0 upstream improvements; original copyright and third-party notices are preserved in `THIRD_PARTY_NOTICES.md`.

## 4.0.10

### Bug fixes & stability
- Fixed recycled-bitmap crash paths in playback notifications, MediaSession metadata, Ambient Glow, and home-screen widgets (`NowPlayingWidget` and `OrviTuneWidget`), reloading artwork cleanly if a cached bitmap becomes invalid.
- Fixed a native bitmap memory leak when embedding cover art into audio-only downloads (`DownloadJob`) and guarded against zero-dimension cover bitmaps.
- Fixed OrviTune transport slide-direction reset races and cleaned up pending play/skip callbacks when hiding the player.
- Added `NotificationArtworkTest` to both Android APK and Release CI test runs.

Preserves the existing application ID (`com.orvitube.guru`), permanent signing identity, and styling.

## 4.0.9

### OrviTune
- Advanced next and previous animations: transport controls gather in the center, the selected icon moves in its direction, and all three controls reappear together with a soft bounce.
- Play and pause morph with a subtle ripple and spring-like return. Playback commands remain immediate and system animation settings are respected.

- Removed obsolete localized resource entries that blocked signed release lint verification.

Includes the 4.0.8 improvements; preserves the existing application ID, permanent signing identity and styling.

## 4.0.8

### Playback and Shorts
- Optional voice translation through Yandex (disabled by default), audio-track controls, pitch adjustment, volume improvements and software video decoder fallback.
- Improved Shorts paging, seek previews, thumbnails, and back navigation; refined mini-player positioning without replacing the existing styles.

### Feeds, downloads and customization
- Local channel subscriptions, notification counter, configurable Home feed, partial download playback, download persistence, metadata and cover art.
- Additional fonts, transparency and progress color options, plus tablet and older Android improvements.

Preserves existing OrviTube branding, Hype, OrviTune, application ID and signed update identity. Adapted GPL-3.0 upstream improvements from upstream version 3.8.2; upstream attribution and notices retained.

## 4.0.7

### Battery & playback
- Added a Battery Saver dashboard with today and seven-day watch statistics, estimated battery use per hour, daily charts and one-tap power-saving suggestions. Battery use describes the whole phone while playing, not the app alone.
- Improved video startup by inflating description, lyrics, transcript, chapters and Ask panels only when first opened.

### Subscriptions
- Added per-channel recent unwatched upload counters from the already-loaded Subscriptions feed. Opening a channel clears its counter; no additional network requests or media dependency upgrades are required.

Existing Home feed API, player UI, application ID and signed update identity are unchanged.
Includes selected GPL-3.0 upstream improvements and a subscription-counter regression test.

## 4.0.6

### Music and lyrics
- Added optional romanized lyrics in OrviTune and the video lyrics sheet on Android 10 and later, with original-script lyrics retained.
- Improved lyric readability by wrapping long lines within the player and restoring chronological order for out-of-order Lastwave lyrics while preserving word timing.

### Playback, downloads and notifications
- Improved recovery when a downloaded video file has been deleted externally: remove its stale download entry and play the video online when available.
- Improved notification ordering and grouping for supported non-English languages.
- Existing player controls, Hype, navigation, application ID and signed in-app update channel remain unchanged.

Includes GPL-3.0 upstream improvements and regression test coverage.

## 4.0.5

- New matching Neon Orbit launcher/OrviTune shortcut artwork.
- Home channel shortcuts now use the most recently watched distinct channels and refresh on return, manual refresh and account changes. Topic filters stay first.
- Updated Hype layout with coral category pills, clearer ranked cards, actual Hype counts when available, and no introductory paragraph.
- Removed the Hype shortcut from You; Home remains the entry point.
- Static OrviTube • By Guru Mandal credit without embedded social links.
- Same application ID, signing certificate and update feed.

## 4.0.4

- Removed automatically inserted watch-history channel shortcuts from the Home topic strip; regular categories and subscriptions remain available.
- Added a fire emoji to the Hype shortcut and screen title.
- No changes to playback, ranking data, signing identity or update destination.

## 4.0.3

- Migrated public OrviTube releases to the OrviTube-Pro repository.
- Restored the OrviTube app name and original com.orvitube.guru application ID.
- Restored the original permanent signing certificate verification and public in-app update feed.
- Existing OrviTube users need to install this migration release once; future updates use the new release feed.

## 4.0.2

- Renamed OrviXTune to OrviTune, including settings, library exports and Android Auto.
- Updated Cast display labels; existing third-party receiver discovery and pairing protocols remain unchanged.
- Removed unused legacy donation/payment details and links from the updated settings resources and release notes. Original credits and license remain.
- No redesign of the music player controls.

## 4.0.1

- Hype subtitle and category chips now scroll away with the ranked list; only the top toolbar stays fixed.
- Hype hosts the same live floating mini-player used by Search and Channel. Minimizing a video returns to the Hype activity instead of switching to Home, retaining the selected category, search and list position.
- Hype keeps the final video rows reachable above the docked card, and restores category, query and scroll state after Activity recreation.

## 4.0.0

- Added optional Home keyword mute in Settings → Feeds → Hidden videos. Hide titles or channel names containing your saved words or phrases, including individual Home Shorts shelf clips. Matches are case-insensitive, local, reversible, and included in the existing settings backup.
- Existing Hype, player gestures, OrviXTune video hand-off, equalizer, bass boost, sleep timer, search filters, download retry/resume, customization, backup and signed updater are retained without redesign.

## 3.9.6

- Frosted Aurora's violet capsule tracks the finger continuously during horizontal navigation drags. The nearest tab is highlighted; releasing selects it and cancelling restores the original tab.
- Keep the lightweight resting capsule: no bar stretch, spring bounce, live blur or repeated glow drawing on Aurora. Applies to both OrviTube and OrviXTune.

## 3.9.5

- Removed country-specific music charts, playlists and country selection. Home and You now open the native Hype feed directly, with category filters, search and playback.
- Retained lightweight navigation and the existing signed update workflow.

## 3.9.4

- Chart cards now resolve native playlists using the chart provider's search metadata; the existing native playlist player/list opens when a match is available. Native chart entries or retry replace the automatic browser fallback.
- Frosted Aurora uses a static lightweight violet selection and a flat tint, avoiding live blur, wobble and per-frame glow rendering.

## 3.9.3

- Redesigned Charts with dark music carousels, country selection, daily and weekly charts, and a dedicated Hype tab with provider-category filtering and ranked video cards.
- Chart thumbnails/counts use returned entries; unavailable charts retain the in-app official page fallback. Language shortcuts open country charts, not language-only rankings.
- Search and overflow actions, real video durations when supplied, and playback within OrviTube.

## 3.9.2

- Frosted Aurora floating navigation: violet glass, softly glowing rounded selection, smooth sliding transitions and readable icons in light and dark themes.
- Existing navigation tabs, customization, OG mode and automatic update system remain available.

## 3.9.1

- Country Charts now automatically opens the official public chart inside OrviTube when the native chart request is unavailable. No external browser transfer.
- Added the original native Hyped/Trending feed as a quick option; it uses the app's Location setting, independently of the official chart country selector.
- Supported video links from the in-app chart open in the OrviTube player.

## 3.9.0

- Added a dedicated Country charts screen, accessible from Home and You.
- Select a supported country and fetch the provider's latest Top Songs, Daily Music Videos, Trending Music or Movie Trailers chart.
- Use the explicit returned chart position, not view-count estimates; preserve original ranks when an item is unavailable. Country chart badges use the most recently loaded selection.
- Added manual refresh, a clear unavailable state and a link to the official chart for fallback. Chart freshness follows the source's own daily/weekly schedule.

## 3.8.9

- Added optional launch lock using the Android device screen lock. Unlock once per app process; minimizing and returning does not prompt again.
- Added a 30-day statistics view for OrviTube and OrviXTune, including app time, playback/listening time, and videos/songs started. All statistics stay on the device.

## 3.8.8

- Show the actual chart rank for chart-listed videos below video cards and on the watch page. Hide the label when no matching chart entry is available.

## 3.8.7

- Removed Issue reporters, Source code and License rows from About. Source and license notices are accessible separately under Settings → Legal notices.
- Display the numeric app version without the Orvi suffix.

## 3.8.6 Orvi

- Restored the original floating video player controls: Play/Pause at top-left, Close at top-right and audio at bottom-left.
- Removed Previous and Next buttons from the floating player. The improved automatic update detection remains unchanged.

## 3.8.5 Orvi

- **Immediate update detection:** App launch and Home resume check for new releases, even if a recent background check found no update.
- Preserve the animated update popup, background notifications, and permanent APK signing. Check the public latest manifest after publishing.

## 3.8.4 Orvi

- **Floating video controls:** Music, Previous, Play/Pause and Next in one bottom row. Tap the video to expand, as before.
- Preserve existing resize and auto-hide animations, close control, and compact mini-player modes.

## 3.8.3 Orvi

- Simplified About by removing the in-app Contributors list. Original credits and license notices remain available in the source repository.
- Removed the outdated donation prompt from update notes.

## 3.8.2 Orvi

- **Public in-app updates:** detect new signed OrviTube releases automatically, without GitHub access tokens.
- Retain the original animated update sheet, release notes, download progress and Android installation flow.

## 3.8.1 Orvi

- Simplified About and profile branding with Instagram and Telegram links; original creator attribution remains in Contributors.
- Removed the About TV promotion and profile donation entry.
- Check private GitHub releases more frequently for update notifications, subject to Android scheduling.

## 3.8.0 Orvi

- Maintenance release to test authenticated in-app updates with permanent APK signing.
- APK certificate verification supports the newer Android build-tools output format.

## 3.7.9 Orvi

- **Back to Video:** return from OrvixTune to the exact source video at the current playback position.
- **Private in-app updates:** the original animated updater can read this private repository with a device-local, encrypted, read-only GitHub token.
- **Permanent APK signing:** releases and main-branch builds use the same independent OrviTube signing certificate; downloaded updates require the matching package, version and signature.

## OrviTube — 2026-12-13

- Renamed the in-app music experience to **OrvixTune**, including settings, widgets, shortcuts and Android Auto.
- Updated the profile support pill to **OrvixTube by Guru Mandal**. Original developer credits and donation recipients remain unchanged.
- Retained the original app behavior, data and package ID.

---

Earlier upstream release history remains available in the original project; see [third-party notices](THIRD_PARTY_NOTICES.md) for attribution.
