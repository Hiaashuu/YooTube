<div align="center">

<img src="assets/yootube-banner.svg" alt="YooTube — by Hiaashuu" width="100%" />

<h1>YooTube</h1>

<p><strong>A fast, private, ad-free Android video client built for real daily watching — not bloat.</strong><br />
Designed and maintained by <a href="https://github.com/Hiaashuu"><strong>Hiaashuu</strong></a></p>

<p>
  <a href="https://github.com/Hiaashuu/YooTube/releases/tag/nightly"><img src="https://img.shields.io/badge/Version-1.0.0%20(100)-FF0033?style=for-the-badge" alt="Version 1.0.0" /></a>
  <a href="https://github.com/Hiaashuu/YooTube/releases/tag/nightly"><img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026–36)-1F2328?style=for-the-badge&logo=android&logoColor=3DDC84" alt="Android 8.0+" /></a>
  <img src="https://img.shields.io/badge/Kotlin-2.2.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.2.21" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-2024.09.03-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <a href="https://github.com/Hiaashuu/YooTube/actions/workflows/publish-apk.yml"><img src="https://img.shields.io/github/actions/workflow/status/Hiaashuu/YooTube/publish-apk.yml?branch=main&label=CI%20Build&style=for-the-badge" alt="CI Build" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-6E7681?style=for-the-badge" alt="License GPL-3.0" /></a>
</p>

<p>
  <a href="#why-yootube">Why YooTube</a> ·
  <a href="#feature-deep-dive">Features</a> ·
  <a href="#themes--adaptive-icons">Themes &amp; Icons</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="#project-layout">Project Layout</a> ·
  <a href="#installation">Install</a> ·
  <a href="#build--release">Build</a> ·
  <a href="#faq--troubleshooting">FAQ</a>
</p>

</div>

---

## Why YooTube

Most video apps either drown you in ads and clutter, require invasive tracking, or stutter on older Android phones. **YooTube** (`com.hiaashuu.yootube`) takes a different path:

<table>
  <tr>
    <td width="33%" valign="top">
      <h3>⚡ Built for Smooth Playback</h3>
      <p>Powered by <strong>Media3 ExoPlayer 1.10.1</strong> with silent multi-attempt HTTP 403/410 recovery, stale connection reset, position-preserving retries, SponsorBlock skipping, background audio, and Picture-in-Picture.</p>
    </td>
    <td width="33%" valign="top">
      <h3>🛡️ Family-Safe &amp; Personal</h3>
      <p>Recommendations learn <strong>locally on your device</strong> from likes, subscriptions, saved playlists, and watch history — paired with a built-in <strong>Safe Feed</strong> filter that blocks explicit/18+ content by default.</p>
    </td>
    <td width="33%" valign="top">
      <h3>🎯 Clean, Native &amp; Light</h3>
      <p>Written 100% in <strong>Kotlin + Jetpack Compose</strong>. Static dark/light surfaces, theme-adaptive cards and chips, ARM-only minified release builds, and careful animation guards for Android 9 and lower-end phones.</p>
    </td>
  </tr>
</table>

---

## Feature Deep Dive

### 🎬 Playback Engine & Smart Controls

| Capability | Details |
| --- | --- |
| **Ad-free playback** | Native ExoPlayer DASH/HLS streaming without in-player ad interruptions. |
| **SponsorBlock** | Automatically skips or offers one-tap skip pills for supported sponsor segments. |
| **Direct on-screen CC & Quality** | **Captions (CC)** and **Quality** buttons sit directly on the player toolbar in both portrait and fullscreen — no digging inside the overflow menu. |
| **Hold & Lock Playback Speed** | Long-press the video to fast-forward at your chosen speed (`1.5×`, `2×`, `2.5×`, or `3×`). Slide down to lock hands-free — the floating pill clears after release and a compact **🔒 `2×` chip** appears immediately left of the Captions icon. Tap it to unlock and disappear. |
| **Continuous Volume & Brightness Bars** | Smooth frosted vertical slider bars (`46×166dp`) instead of stepped packets. Volume shifts color from grey (muted) → safe green → amber → loud red (`#FF0033`) with an 80% safe marker; Brightness adapts smoothly from cool slate to sunlit amber. |
| **Captions Off by Default** | Captions stay hidden (`Show.Never`) on both ExoPlayer and the WebView fallback until you toggle them on with the CC button. Supports on-device **ML Kit** caption translation when you need it. |
| **Background Audio & PiP** | Keep listening while multitasking or with the screen off, switch to Audio-only mode, or pop into Picture-in-Picture. |
| **Automatic Stream Recovery** | Recovers silently from expired or refused signed stream URLs (HTTP 403/410) after long pauses, rewinds, or network shifts: up to **3 attempts** with backoff (`0ms` / `800ms` / `1.8s`), connection-pool eviction, IPC error-race protection, a **45-minute** stream cache TTL, and position-preserving manual retry. |
| **Silent Bot-Check Fallback** | If YouTube flags an anonymous InnerTube request on a shared carrier IP, YooTube attempts a silent two-stage in-app WebView fallback (`youtube-nocookie` IFrame API with proper origin header, then `m.youtube.com/watch?v=`). If a video genuinely requires login, it shows a clean **Sign in** prompt instead of broken error codes. |
| **Instant Video Transition** | Clears stale frames and spinners promptly once playback draws real frames (`onRenderedFirstFrame` + `onSurfaceTextureUpdated` fallback). |
| **Shorts & Live Streams** | Full vertical Shorts feed, live streaming, live chat/replay overlay, and "Notify me" reminders for upcoming streams. |

---

### 🧠 Personalized & Family-Safe Feed

Unlike apps that dump random trending or inappropriate videos onto the Home screen, YooTube builds a **device-local taste profile** (`PersonalFeed.kt`):

- **Learns from real signals:** Liked videos, subscribed channels, saved local playlists, and watch history.
- **Multilingual tokenization:** Unicode-aware keyword extraction (including Hindi / Devanagari scripts and English) seeds both Home discovery and Shorts recommendations.
- **Safe Feed filter (ON by default):** Uses word-boundary regexes to filter explicit `18+` / `21+`, NSFW, adult, and gambling clickbait across Home, Explore, Related videos, and Shorts — without false-blocking wholesome titles.
- **Full user control:** Inspect your live **Top feed interests**, toggle **Personalize feed from my activity** or **Safe feed (hide 18+)**, or hit **Reset** inside **Settings › Your feed**.
- **Respects Guest Mode:** When Guest Mode is enabled, personal activity and account cookies are kept isolated.
- **Country Experience:** Select a browsing country (`gl`) for supported regional discovery feeds **independently** from app language (`hl`) — no VPN, no GPS permission, no Google account changes.

---

### ✨ Interface, Descriptions & Quality of Life

- **Signature Top Bar:** Official YouTube-shaped red badge (`BrandMark`), heavy faux-bold **YooTube** wordmark, subtle thin `HIAASHUU` credit aligned beneath, static header while content scrolls below, quick Search (auto-opens keyboard), Profile (clean back-stack to Home), and **Settings** pinned in the **far-right corner** on every screen.
- **Rich Interactive Descriptions:**
  - **Tap-and-hold selectable text** wrapped in `SelectionContainer` — copy anything effortlessly.
  - **Inline pill-shaped links** (`CircleShape`, link icon, `primaryContainer` fill, `primary` border) rendered **right at their original position** inside the paragraph. Long URLs trim neatly while copying keeps the full target URL.
  - **Inline tag-shaped `#hashtags`** (`RoundedCornerShape(6.dp)`, `secondaryContainer` fill) rendered right in place — tap any tag to search it.
  - **Safety cap (`60` inline chips)** keeps hashtag-heavy descriptions silky smooth on low-end hardware.
- **Marquee Channel Names:** Long channel names scroll smoothly via `basicMarquee()` across the **main player**, **mini-player**, **Shorts overlay**, and **channel header** — static when they fit, zero animation on scrolling feed cards, and disabled automatically when **Reduced Motion** is enabled.
- **Clean Video Metadata:** Every feed card clearly shows **Title**, **Channel**, **Views**, and **Upload time**.
- **Reliable Comments:** Fixed nested `engagementToolbarSurfaceEntityPayload` parsing so liking and unliking comments across Top, Newest, and replies works reliably without spurious errors.
- **Static Player Surface:** Playing a video keeps the app background calm and static instead of distracting blurred video tints.
- **YooTube-Branded Diagnostics:** In-app problem reports, crash logs, updater notifications, and all 14 translated string sets are branded as **YooTube** (with zero account credentials included in reports).

---

### 📚 Learning, Library & Offline Tools

- **Scene Search:** Locally search available captions/transcripts and jump directly to matching timestamps.
- **Video Memory:** Save timestamped moments with your own personal notes.
- **Focus Trails:** Organize videos into structured step-by-step learning paths and track progress.
- **Knowledge Vault:** Unified local workspace for saved moments, trails, playlists, and notes with export (`# YooTube Knowledge Vault`).
- **Downloads & Playlists:** Save supported videos/audio offline and manage local playlists with zero cloud lock-in.
- **Return YouTube Dislike:** Optional dislike counts directly beneath videos.
- **New-Video Bell:** Local WorkManager checks every 15 minutes for new uploads from channels you ring.

---

## Themes & Adaptive Icons

Every surface, card, chip, link pill, tag, slider, and toolbar icon adapts dynamically to your selected theme.

| Icon Alias | Label | Visual Style |
| --- | --- | --- |
| `MainActivityRed` *(default)* | **YooTube** | Official red YouTube-shaped badge with white play triangle on crisp white background |
| `MainActivityBlack` | **YooTube Dark** | Official red YouTube-shaped badge on deep `#0F0F0F` dark background |
| `MainActivityDarkPill` | **YooTube Solid** | Solid `#FF0033` red canvas with bold white play triangle |
| `MainActivityPill` | **YooTube Crimson** | Crimson gradient backdrop with white YouTube badge and `#D1002A` play triangle |

Switch themes (**YouTube Red**, **Midnight**, **Lagoon**, and Material You palettes) and launcher icons anytime from **Settings** — includes monochrome themed-icon support for Android 13+.

---

## Architecture

```mermaid
flowchart TD
    UI["Jetpack Compose UI<br/>(Screens, PlayerUi, VideoView, Shorts, Description, Settings)"]
    PS["PlayerState<br/>(Queue, Speed Lock, Captions, Errors, Retry)"]
    SVC["PlaybackService<br/>(Media3 ExoPlayer 1.10.1 + MediaSession)"]
    REC["StreamRecoverer<br/>(3× Retries, Backoff, Pool Eviction)"]
    FB["Fallback WebView Player<br/>(youtube-nocookie IFrame → m.youtube.com)"]
    NET["Data & Extraction<br/>(NewPipeExtractor v0.26.5 + InnerTube + OkHttp 4.12)"]
    FEED["Local Intelligence<br/>(PersonalFeed + SafeFeedFilter + CountryPref)"]
    STORE["Local Storage<br/>(SharedPreferences + Downloads + Vault + Notes)"]

    UI --> PS
    UI --> FEED
    PS --> SVC
    PS --> FB
    SVC --> REC
    REC --> NET
    PS --> NET
    FEED --> NET
    FEED --> STORE
    PS --> STORE
```

### Verified Tech Stack

| Layer | Technology / Version |
| --- | --- |
| **Language** | Kotlin `2.2.21` |
| **Build System** | Gradle `9.0.0` · Android Gradle Plugin `8.13.0` |
| **SDK Targets** | `minSdk 26` (Android 8.0 Oreo) · `compileSdk 36` · `targetSdk 36` |
| **UI Framework** | Jetpack Compose BOM `2024.09.03` · Material 3 · Coil `2.7.0` |
| **Media Engine** | AndroidX Media3 ExoPlayer / DASH / HLS / OkHttp / Session `1.10.1` |
| **Extraction & HTTP** | NewPipeExtractor `v0.26.5` · OkHttp `4.12.0` |
| **On-Device ML** | Google ML Kit Translate `17.0.3` · Language ID `17.0.6` |
| **Background & Window** | WorkManager `2.10.0` · AndroidX Window `1.3.0` |
| **Testing** | JUnit `4.13.2` · `org.json:json:20240303` |

---

## Project Layout

```text
YooTube/
├── app/
│   ├── build.gradle.kts              # Versioning, signing, ABI/locale filters, R8 & deps
│   ├── proguard-rules.pro            # Keep rules for NewPipeExtractor, Rhino, jsoup, nanojson
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml   # Permissions, shortcuts, TV banner & 4 icon aliases
│       │   ├── java/com/hiaashuu/yootube/
│       │   │   ├── VideoView.kt      # Player overlay, toolbar, LockedSpeedTile, WebView fallback
│       │   │   ├── PlayerState.kt    # State management, error recovery, retry & speed lock
│       │   │   ├── PlaybackService.kt# ExoPlayer service & time-windowed StreamRecoverer
│       │   │   ├── Description.kt    # Selectable text + inline pill links & hashtag tags
│       │   │   ├── Captions.kt       # Caption settings (default: Never) & ML Kit translation
│       │   │   ├── FullscreenSliders.kt # Continuous color-adaptive volume/brightness bars
│       │   │   ├── PersonalFeed.kt   # Local taste engine & SafeFeedFilter
│       │   │   ├── UiKit.kt          # YooTube/HIAASHUU header, BrandMark, channelMarquee()
│       │   │   ├── Screens.kt        # Home, Subscriptions, Library & Guest screens
│       │   │   ├── Channel.kt        # Channel pages with marquee header
│       │   │   ├── Shorts.kt         # Vertical Shorts player & overlays
│       │   │   ├── Settings.kt       # Searchable settings hub
│       │   │   ├── Diagnostics.kt    # YooTube problem report builder & sender
│       │   │   └── ...               # Account, Comments, Downloads, Live, Vault, Updater
│       │   └── res/
│       │       ├── drawable/         # Official YouTube-shaped icons, marks & vector assets
│       │       ├── drawable-xhdpi/   # Crisp YooTube TV banner (tv_banner.png)
│       │       └── values*/          # 14 localized string sets (strings_yootube.xml, etc.)
│       └── test/                     # JVM unit tests & real InnerTube JSON fixtures
├── assets/
│   └── yootube-banner.svg            # Repository README hero banner
├── .github/
│   ├── workflows/                    # build.yml & publish-apk.yml CI pipelines
│   └── ISSUE_TEMPLATE/               # Bug & feature templates
├── scripts/
│   ├── check-strings.sh              # Validates keys & placeholders across all 14 locales
│   └── publish-apk.sh                # Signed GitHub release publisher
├── CHANGELOG.md                      # Release notes consumed by publish-apk.sh
├── LICENSE                           # GNU GPL-3.0
├── build.gradle.kts
├── settings.gradle.kts               # rootProject.name = "YooTube"
└── README.md
```

---

## Default Configuration Matrix

| Setting | Default | Where to change |
| --- | --- | --- |
| **App Name / Package** | `YooTube` / `com.hiaashuu.yootube` | `app/build.gradle.kts` & `strings*.xml` |
| **Version** | `1.0.0` (`versionCode = 100`) | `app/build.gradle.kts` |
| **Default Launcher Icon** | Red (official YouTube badge on white) | Settings › Appearance › App icon |
| **Captions** | **Hidden** (`Show.Never`) | CC button or Settings › Captions |
| **Safe Feed (hide 18+)** | **ON** | Settings › Your feed |
| **Personalized Feed** | **ON** (local-only) | Settings › Your feed |
| **Hold & Lock Speed** | `2×` (choices: `1.5×`, `2×`, `2.5×`, `3×`) | Speed sheet or Settings › Playback |
| **Stream Cache TTL** | `45 min` (live: `30 min`) | `YouTube.kt` (`StreamCache`) |
| **Release ABIs** | `arm64-v8a`, `armeabi-v7a` | `app/build.gradle.kts` |
| **Included Locales** | `en`, `ar`, `de`, `es`, `fr`, `hi`, `in`, `it`, `ja`, `pl`, `pt`, `ru`, `tr`, `vi` | `app/build.gradle.kts` |

---

## Installation

1. Open **[Latest Releases](https://github.com/Hiaashuu/YooTube/releases/tag/nightly)**.
2. Download **`yootube.apk`**.
3. Open the file on your Android device (**Android 8.0+**) and allow install from your browser/file manager if prompted.
4. Launch **YooTube** — sign in optionally, or browse straight away in Guest Mode.

> [!NOTE]
> Upgrading from an earlier test build that had a higher `versionCode` (such as `183`)? Uninstall the older copy once before installing **`1.0.0` (`versionCode = 100`)**.

---

## Build & Release

### Prerequisites
- **JDK 21**
- **Android SDK** (Platform `36`)
- Works with **Android Studio**, command-line Gradle, or **Android Code Studio** on-device.

### Debug Build & Checks

```bash
git clone https://github.com/Hiaashuu/YooTube.git
cd YooTube

# Validate translations across all 14 locales
./scripts/check-strings.sh

# Run JVM unit tests
./gradlew testDebugUnitTest --console=plain

# Build debug APK
./gradlew assembleDebug --console=plain
```

Output: `app/build/outputs/apk/debug/app-debug.apk`

### Signed Release Build

Release builds enable `isMinifyEnabled = true`, `isShrinkResources = true`, `proguard-android-optimize.txt`, and ARM ABI filtering (`arm64-v8a`, `armeabi-v7a`) to keep APK size lean without breaking extractor reflection or playback features.

Supply your own keystore **outside the repository** (never commit keystores or passwords) using **either** environment variables / Gradle properties:

```bash
export YOOTUBE_RELEASE_STORE_FILE="/path/to/release.jks"
export YOOTUBE_RELEASE_STORE_PASSWORD="***"
export YOOTUBE_RELEASE_KEY_ALIAS="***"
export YOOTUBE_RELEASE_KEY_PASSWORD="***"

./gradlew assembleRelease --no-daemon
```

**Or** put the four local keys in your ignored `local.properties` file:

```properties
STORE_FILE=/path/to/release.jks
STORE_PASSWORD=***
KEY_ALIAS=***
KEY_PASSWORD=***
```

Output: `app/build/outputs/apk/release/app-release.apk`

For **GitHub Actions** (`publish-apk.yml`), add these encrypted repository secrets:

- `YOOTUBE_RELEASE_KEYSTORE_BASE64` — base64-encoded keystore (`base64 -w0 release.jks`)
- `YOOTUBE_RELEASE_STORE_PASSWORD`
- `YOOTUBE_RELEASE_KEY_ALIAS`
- `YOOTUBE_RELEASE_KEY_PASSWORD`

When all four secrets exist, CI builds, verifies with `apksigner`, and publishes the signed `yootube.apk`. Without them, it publishes a clearly labeled debug test build.

---

## FAQ & Troubleshooting

<details>
<summary><strong>Why did a video say "YouTube refused the stream" after pausing or watching for a while?</strong></summary>
<p>Signed YouTube stream URLs expire or get bound to your carrier IP after a break. YooTube now proactively expires cached links after 45 minutes, retries silently up to 3 times with connection-pool eviction, prevents IPC race flashes, and keeps your timestamp if you tap <strong>Try again</strong>.</p>
</details>

<details>
<summary><strong>Some videos ask me to sign in — is that normal?</strong></summary>
<p>Some mobile carrier IPs are temporarily flagged by YouTube's bot check on anonymous requests. YooTube first tries an in-app WebView fallback silently; if the video still requires authentication on your IP, you'll see a clean <strong>Sign in</strong> button and the video retries automatically after login.</p>
</details>

<details>
<summary><strong>Will YooTube run smoothly on Android 9 or a lower-end phone?</strong></summary>
<p>Yes — <code>minSdk</code> is <code>26</code> (Android 8.0), so Android 9+ is supported. Inline description chips are capped at 60 per description, channel marquee only runs on active headers (not scrolling feed lists), Reduced Motion is respected, and release builds strip unused emulator ABIs and resources.</p>
</details>

<details>
<summary><strong>Where are captions turned on?</strong></summary>
<p>Captions default to hidden (<code>Show.Never</code>). Tap the <strong>CC</strong> icon directly on the player toolbar anytime to enable them, or change your default under <strong>Settings › Captions</strong>.</p>
</details>

<details>
<summary><strong>How do I lock fast-forward speed (2× / 3×)?</strong></summary>
<p>Pick your preferred hold speed in the Speed sheet or <strong>Settings › Playback</strong>. Tap and hold on the video, then slide your finger down to lock hands-free. A compact <strong>🔒 speed chip</strong> appears left of the CC icon — tap it whenever you want to return to normal speed.</p>
</details>

---

## Contributing

Bug reports, translations, accessibility improvements, and PRs are welcome!

- Before submitting string edits, run `./scripts/check-strings.sh`.
- When filing a bug report, attach the output from **Settings › About › Problem report** (it omits credentials and helps diagnose playback or device-specific issues quickly).

---

## License & Attribution

- **License:** [GNU General Public License v3.0 (GPL-3.0)](LICENSE)
- **Maintainer:** [Hiaashuu](https://github.com/Hiaashuu)
- **Upstream Attribution:** YooTube is an open-source fork/evolution building upon [Skipjack](https://github.com/arnauluengo/Skipjack) and its GPL-3.0 lineage (including NBtube), alongside [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor), [AndroidX Media3](https://developer.android.com/media/media3), [OkHttp](https://square.github.io/okhttp/), [Coil](https://coil-kt.github.io/coil/), and [Google ML Kit](https://developers.google.com/ml-kit).
- **Disclaimer:** YooTube is an independent open-source project and is not affiliated with, sponsored by, or endorsed by YouTube or Google.

---

<div align="center">
  <p><strong>YooTube</strong> · v1.0.0</p>
  <p><sub>Crafted by <a href="https://github.com/Hiaashuu">Hiaashuu</a> · Open Source under GPL-3.0</sub></p>
</div>
