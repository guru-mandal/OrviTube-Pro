# January 2027 integration (draft; not for release)

Base: OrviTube 4.1.7 (40107). No version bump, signing change, release workflow change, tag, or publication. Keep this branch unmerged until January release approval.

## Implemented in this draft
- Orvi Party: create/join, host/guest synchronized playback, chat, reactions, mentions, host handover, guest queue choices, invite links, and relay source. Access in Settings, and Add to party in video/song menus. Separate optional HTTPS relay origin; no other project's production relay is contacted.
- Guard guest autoplay / sponsor skipping and disable music crossfade while a room is active to avoid conflicting sync.
- Song downloads: do not reject an Opus-only song before resolving its song preset.
- Media session: track media identity and avoid saving the last song's position against the next song.
- Local settings searches: long-press the search field to reopen or clear five recent searches; respect disabled search history and the existing clear-search-history controls.
- Regression tests for sync math, song tags, captions, new uploads, media identity and recent settings searches, included in pull request CI.

## Relay setup (not deployed)
Deploy `party-relay/` to an authorized OrviTube-owned Cloudflare Workers account. Review the room protocol, permission checks, rate limits, privacy and retention before enabling production access. Its invite page uses `orvitube://party/CODE`. The Android build defaults to an empty relay origin (Party explains it isn't configured). After deployment and smoke tests, pass `-PorviPartyRelay=https://YOUR-ORVI-RELAY-HOST` to a debug build. Do not enter another project's relay or embed secrets. Run `node test.mjs http://localhost:8787` against a local Wrangler instance; use two test devices for pause/seek/host-handover/chat.

## Still open before release approval
- Device validation: signed-out/authorized download formats, Up Next, Smart Skip, PiP, Hype/minimize, automatic public update popup, video ratings/Undo, artwork and low-RAM stability.
- Last-session cold-start restore, optional OrviTune lock-screen protection, seek glow / keyboard ride, and deeper performance profiling require separate compatibility work; existing OrviTube UI should be retained.
- GIF comments (issue #11) depends on supported posting API; Android TV is separate. Discord presence and fullscreen clock remain optional, not silently enabled.
- Confirm full Android debug CI is green, then test installed builds. Do not merge or publish without approval.
