# YooTube changes

What each release brings, in a line or two per change, written for the people using the app.
`scripts/publish-apk.sh` posts a version's section as its GitHub release notes, and the app's
What's new sheet shows them before installing.

Add every change someone would notice under **Unreleased**, under `### New`, `### Improved` or
`### Fixed`. Publishing renames Unreleased to the version.

## Unreleased

## 1.0.0

### New
- **YooTube branding**: rebranded to **YooTube** (`com.hiaashuu.yootube`) by **Hiaashuu** with official YouTube-shaped red badge icons (4 switchable launcher icons), a bold **YooTube** header with subtle **HIAASHUU** credit, and a matching TV banner and README banner.
- **Personalized & safe feed**: learns locally from your likes, subscriptions, saved playlists, and watch history, with a family-safe filter hiding explicit/18+ content by default.
- **Hold & lock playback speed**: choose hold speed (`1.5×`–`3×`), slide down to lock hands-free, and unlock anytime from the compact chip left of the Captions icon.
- **Continuous volume & brightness bars**: smooth frosted vertical bars with safe/loud color feedback.
- **Inline description pills & tags**: links render inline as theme-adaptive pill chips and `#hashtags` as tag chips while keeping text tap-and-hold selectable.
- **Marquee channel names**: long channel names scroll smoothly in the player, mini-player, Shorts, and channel headers.

### Improved
- **Captions hidden by default**: captions stay off until toggled on via the CC button.
- **Smaller release builds**: enabled ARM ABI filtering (`arm64-v8a`, `armeabi-v7a`) and resource shrinking.
- **Cleaner layout**: Settings icon moved to the far-right corner of headers; duplicate search icon removed from Settings; problem/crash reports branded as YooTube.

### Fixed
- **Stream refusal recovery**: automatic multi-attempt recovery with stale connection eviction, shorter stream URL cache TTL, IPC race fix, and position-preserving manual retry.
- **Playback & sign-in**: fixed stuck thumbnail/spinner when playback begins, hardened sign-in fallback, and fixed comment like/unlike errors.

*Based on upstream open-source [Skipjack](https://github.com/arnauluengo/Skipjack) (GPL-3.0).*
