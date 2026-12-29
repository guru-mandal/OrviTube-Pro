# January 2027 integration (draft; not for release)

Base: OrviTube 4.1.7 (40107). No version bump, signing change, release workflow change, tag, or publication. Keep this branch unmerged until January release approval.

## Implemented in this draft
- Song downloads: do not reject an Opus-only song before resolving its song preset.
- Media session: track media identity and avoid saving the last song's position against the next song.
- Local settings searches: long-press the search field to reopen or clear five recent searches; respect disabled search history and the existing clear-search-history controls.
- Opt-in launcher navigation restore for the last Tube/Tune tab, excluding search and Shorts. Navigation itself saves no media or query. Separate opt-in video resume stores only a matched public video ID and timestamp, offers explicit Continue, and clears on disabling/history clear/account changes. Existing music resume pill is retained.
- OrviTune seek glow choices: off, cover accent, Orvi blue (straight, wave and capsule bars; existing waveform stays intact).
- In-app music touch lock styled with the bundled Fraunces typeface, ambient cover-art gradient, animated waveform progress bar, squircle play/pause button, and slide-to-unlock gesture with optional Android device credential unlock; not a replacement for Android security.
- Keyboard-inset animation for settings search results, with battery-saver fallback.
- Optional local clock when video fullscreen controls are hidden (not music, Shorts or PiP).
- Reduced repeated seek-glow shader and colour allocations while the progress pixel is unchanged.
- Regression tests for session opt-in, clear and excluded tabs, song tags, captions, new uploads, media identity, recent settings searches, and music touch lock, included in pull request CI.

## Removed
- Orvi Party (client UI, `party-relay/`, hooks, and CI relay jobs) was removed from this branch per owner request.

## Still open before release approval
- Device validation: signed-out/authorized download formats, Up Next, Smart Skip, PiP, Hype/minimize, automatic public update popup, video ratings/Undo, artwork and low-RAM stability.
- Device validation of new session navigation, redesigned music touch lock (portrait/landscape, slide-to-unlock, credential/no credential, cancellation), and seek glow styles. Validate video resume confirmation, history off/incognito/account changes, keyboard show/hide and fullscreen clock. Full performance profiling still requires a physical test device.
- GIF comments (issue #11) remains blocked: the documented YouTube comment API accepts text, not GIF attachments, and the public Tenor API v2 was shut down in June 2026; do not ship a fake attachment control. Android TV is separate. Discord Rich Presence is not integrated: the upstream add-on obtains user session tokens and is not acceptable for an official integration; an authorized Discord SDK/application and supported presence method are required.
- Confirm full Android debug CI is green, then test installed builds. Do not merge or publish without approval.
