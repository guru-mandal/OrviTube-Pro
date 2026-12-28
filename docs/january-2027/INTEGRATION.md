# January 2027 integration (draft; not for release)

Base: OrviTube 4.1.7 (40107). No version bump, signing change, release workflow change, tag, or publication. Keep this branch unmerged until January release approval.

## Implemented in this draft
- Orvi Party: create/join, host/guest synchronized playback, chat, reactions, mentions, host handover, guest queue choices, invite links, and relay source. Access in Settings, and Add to party in video/song menus. Separate optional HTTPS relay origin; no other project's production relay is contacted.
- Guard guest autoplay / sponsor skipping and disable music crossfade while a room is active to avoid conflicting sync.
- Song downloads: do not reject an Opus-only song before resolving its song preset.
- Media session: track media identity and avoid saving the last song's position against the next song.
- Local settings searches: long-press the search field to reopen or clear five recent searches; respect disabled search history and the existing clear-search-history controls.
- Opt-in launcher navigation restore for the last Tube/Tune tab, excluding search and Shorts. Navigation itself saves no media or query. Separate opt-in video resume stores only a matched public video ID and timestamp, offers explicit Continue, and clears on disabling/history clear/account changes. Existing music resume pill is retained.
- OrviTune seek glow choices: off, cover accent, Orvi blue (straight, wave and capsule bars; existing waveform stays intact).
- In-app music touch lock with play/pause, progress and optional Android device credential unlock; not a replacement for Android security.
- Keyboard-inset animation for settings search results, with battery-saver fallback.
- Optional local clock when video fullscreen controls are hidden (not music, Shorts or PiP).
- Reduced repeated seek-glow shader and colour allocations while the progress pixel is unchanged.
- Party relay local route/host authorization tests and owner-controlled deployment guide in `party-relay/README.md`.
- Regression tests for session opt-in, clear and excluded tabs, sync math, song tags, captions, new uploads, media identity and recent settings searches, included in pull request CI.

## Relay setup (not deployed)
Deploy `party-relay/` to an authorized OrviTube-owned Cloudflare Workers account. Review the room protocol, permission checks, rate limits, privacy and retention before enabling production access. Its invite page uses `orvitube://party/CODE`. The Android build defaults to an empty relay origin (Party explains it isn't configured). After deployment and smoke tests, pass `-PorviPartyRelay=https://YOUR-ORVI-RELAY-HOST` to a debug build. Do not enter another project's relay or embed secrets. Run `node party-relay/test-local.mjs` for mock-binding route/permission tests (also in CI). For actual Worker/WebSocket integration, run `node test.mjs http://localhost:8787` against a local Wrangler instance; use two test devices for pause/seek/host-handover/chat.

## Still open before release approval
- Device validation: signed-out/authorized download formats, Up Next, Smart Skip, PiP, Hype/minimize, automatic public update popup, video ratings/Undo, artwork and low-RAM stability.
- Device validation of new session navigation, music touch lock (credential/no credential, cancellation), and seek glow styles. Validate video resume confirmation, history off/incognito/account changes, keyboard show/hide and fullscreen clock. Full performance profiling still requires a physical test device.
- GIF comments (issue #11) remains blocked: the documented YouTube comment API accepts text, not GIF attachments; do not ship a fake attachment control. Android TV is separate. Discord Rich Presence is not integrated: the upstream add-on obtains user session tokens and is not acceptable for an official integration; an authorized Discord SDK/application and supported presence method are required.
- Confirm full Android debug CI is green, then test installed builds. Do not merge or publish without approval.
