<p align="center">
  <img src="docs/assets/noir_signal_logo.png" alt="NOIR SIGNAL Logo" width="112" />
</p>

# NOIR SIGNAL — Native Android App (`v4.15.0`)

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.0.21" />
  <img src="https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Android-7.0%2B_(API_24--35)-3DDC84?style=flat-square&logo=android&logoColor=101114" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/License-MIT-C6A15B?style=flat-square" alt="MIT License" />
</p>

A genuine, dedicated Android AI & technology intelligence publication built with **Kotlin 2.0.21**, **Jetpack Compose**, and **Material 3** — zero WebView, zero HTML/JS shell, zero Capacitor, zero TWA.

> **New coding agent or IDE?** Start with [`AGENTS.md`](AGENTS.md) (or [`.clinerules`](.clinerules) for Cline) and the full environment walkthrough in [`docs/SETUP_GUIDE.md`](docs/SETUP_GUIDE.md).

---

## Download (`v4.15.0`)

[![Download Release APK](https://img.shields.io/badge/Download_Release_APK-v4.15.0-C6A15B?style=for-the-badge&logo=android&logoColor=101114)](https://github.com/prash1562/noir-signal-android/blob/main/releases/NOIR_SIGNAL_latest_release.apk?raw=true)

- **Direct install:** Only the signed **`NOIR_SIGNAL_latest_release.apk`** (`v4.15.0`, Android 7.0+, R8-minified, resource-shrunk, `34.8 MB`) is published.
  - *Note:* Includes ONNX Runtime Android CPU libraries (`arm64-v8a` + `armeabi-v7a`). The **Kitten TTS 2 Pico (`Eleanor`)** voice weights (`~13.5 MB`) are **never bundled or auto-downloaded** — you opt in inside the app.
- **SHA-256:** `8763867f0331fee864a4895f4cfb5eb6bc8b684c6719fe1a1adcfd9715e45da6`
- No `.aab` App Bundle, debug APK, or unsigned APK is distributed on GitHub.
- [View Release Notes → `v4.15.0`](https://github.com/prash1562/noir-signal-android/releases/tag/v4.15.0)

---

## Highlights

- **Package & Version:** `com.aioutofbox.radar` · `v4.15.0` (`versionCode = 72`) · `minSdk 24` / `targetSdk 35` / `compileSdk 35`
- **Briefing Overhaul, Streaming Chunked TTS & System Media Redesign:**
  - **NOIR Briefing 2.0:** Strictly deduplicates stories across all 7 sections, replaces lowest-scored Watchlist filler with active *Developing / Updated* stories, displays real story/duration/unread counts, adds an **`Unread Only`** toggle, explicit **`Play Edition`** + per-section **Play** buttons, `READ`/`PLAYING`/`PREPARING` row badges, and share output with source links.
  - **Gapless Chunked Whole-Article TTS:** Reads the full extended card (`EnrichedIntel` intro, highlights, latest update). Starts fast on a ~12–15s sentence-aligned first chunk while synthesizing ~22–26s follow-up chunks in the background and appending them seamlessly to Media3 ExoPlayer.
  - **Android Quick-Settings Media Card Redesign:** Custom monochrome NOIR SIGNAL icon, embedded `512×512` article poster (or branded obsidian-gold/chromatic emblem card), non-truncated `NOIR SIGNAL · Eleanor` artist line, and dynamic **-10s / +10s** (single article) vs **Prev / Next** (Briefing queue) buttons.
  - **Thumbnail-Free Card Summaries:** Cards without thumbnails now display **4–5 lines** of meaningful summary (and non-lead `MinimalStoryRow` cards no longer hide summaries), while thumbnail cards stay crisp at `2` lines.
- **MiniBar Floating Audio Player & Animated Listen Button:** Compact `16dp` rounded floating overlay with `52dp` rounded-square article artwork (or dusk/theme gradient fallback), real story title + live `Preparing · Eleanor` / `Source · Part X/Y · 0:14 / 0:26` subtitle, bare minimal `Prev / Play-Pause / Next` controls + subtle dismiss, and an inset `4dp` rounded progress bar that shimmers smoothly while synthesizing. Inside articles, **`NoirListenButton`** animates across 4 states (`Listen` → `Preparing…` with rotating orbital arc → `Pause` with live 4-bar equalizer → `Resume`) and shows the MiniBar immediately with a `10dp` breathing gap above the dock.
- **Extended Card Brief 2.0 (Articles · Repos · Model Cards · Papers):** Both the **inline expanded card on Live** and the **full extended article reader** now pull brief-to-moderate, source-specific context instead of short 1-line teasers — including **GitHub `README.md` overviews & feature bullets**, **Hugging Face model card prose + YAML metadata** (`base_model`, `datasets`, `license`), **full research paper abstracts** (up to 1,800 chars + authors), **DEV.to multi-paragraph excerpts**, **Hacker News linked article briefs + top 5 community takes**, and **3–6 readable web article paragraphs** (`384 KB` cap). Deduplicates against the headline teaser so content never repeats.
- **On-Device AI Briefing Reporter — Kitten TTS 2 Pico (`Eleanor`):** Genuine on-device **7.2M-parameter ONNX** neural voice (`KittenML/kitten-tts-2-pico`, Apache 2.0, `24 kHz` mono) with a **pure Kotlin Misaki English G2P** frontend (zero PyTorch, zero GPL eSpeak-NG). Model weights (`~13.5 MB`) download strictly **on demand** from **Briefing**, **Settings → Briefing Voice**, or the gentle opt-in sheet shown after **2 Briefing/Listen uses** (at most 1 reminder on use #5). Includes **Eleanor** (*Somber historian · female*, default) plus 3 bonus voices inside the same pack (**Edith**, **Otis**, **Frank**) and seamless fallback to Android System Default TTS.
- **Rankings 2.0 — Model Intelligence Overhaul:** **132 unique models** (`65` Commercial · `67` Open-Weights) with `10–28` models in every child category (`LLM`, `Coding`, `Agents`, `Image`, `Video`, `Reasoning`, `Multimodal`, `Speech`, `OCR`, `Embeddings`, `Rerank`, `3D`, `Small/Edge`, `Robotics`), **Commercial vs Open-Weights** parent nodes, offline vector company/model logos (`ProviderLogoBadge`), interactive **vertical bar & smooth spline trend graphs** (`RankingsCharts`), and detailed dual-currency **USD / INR** pricing breakdown sheets.
- **Live Wire Chronological Spine:** Continuous vertical timeline rail showing compact relative age (`NOW`, `14m`, `5h`, `3d`), read vs unread node distinction (filled semantic dot / crimson halo / hollow read ring), and tap-to-expand inline briefs.
- **Rich Notification Thumbnails (`NotificationThumbnailHelper`):** Downsampled `RGB_565` HTTPS story thumbnails (`800×450`, `<= 5 MB`) rendered in collapsed `largeIcon` and expanded `BigPictureStyle`, privacy-aware with automatic brand-icon fallback.
- **Tier 2 Feed System & Google AI Highlights (`FeedTier2Engine`):**
  - Adds **10 new HTTPS AI highlight & breaking news feeds** (`MarkTechPost`, `TestingCatalog`, `The Decoder`, `VentureBeat AI`, `The Verge AI`, `MIT Technology Review`, `Google AI Blog`, `NVIDIA AI Blog` + **2 Google News AI `when:2d` feeds** with real `<source>` publisher extraction).
  - **Unread-first & seen-rotation:** Tracks viewed/scrolled stories in DataStore (rotates on refresh/reopen with zero mid-scroll jumping) and pushes already-read stories cleanly below fresh unread intelligence, plus a new **`Unread`** filter pill on Home.
  - **Strict slot quotas & GitHub launch dates:** GitHub repos now stamp by `createdAt` (not `pushedAt` README commits), never hijack slot `#1`, and never appear consecutively (max `1` per `4` slots).
- **Recent Search History (`SearchHistoryHelper`):** Stores your **7 most recent** unique searches locally in DataStore (case-insensitive dedup, newest first), displayed as calm **editorial hairline rows** with per-row remove and `Clear` button. Saves on keyboard **Search** or tapping a result (never partial keystrokes) and stays intact when clearing cache.
- **Signal Quality Filter & Lag-Free Feed (`FeedQualityFilter`):** Strictly filters out amateur, test, empty, and low-traction uploads (blocks 0-like/low-download HF models, `<75` star / `<8` fork GitHub repos, and low-traction HN/DEV.to/Reddit/Paper noise), purges cached unsaved junk automatically, batches Room writes into a single emission per sync, memoizes date parsing with `ThreadLocal` formatters, and sorts off the main thread (`flowOn(Dispatchers.Default)`).
- **Reversible Compact Liquid Glass Dock (`DockStyle`):** Tight-spaced floating glass capsule (`68dp` × `max 260dp`, `56dp` buttons, `~8dp` gaps, `24dp` icons, zero solid golden border, zero low shadow halo) with a crisp bright theme-adaptive gradient active button and **1-tap reversal** to **`Classic`** (`64dp`) anytime in **Settings → Dock Style**.
- **Strict Latest-First Live Feed & Force Pull-to-Refresh:** Real UTC publication timestamps across all RSS/Atom feeds, Hugging Face (`lastModified` + `likes7d`, quality-gated), GitHub (`created:>14d stars:>75 forks:>8`), papers, HN, DEV.to, and Reddit. Manual pull-to-refresh bypasses `304`/ETag cache & backoff timers and scrolls straight to the newest stories at index `0`.
- **High-Contrast Launcher Shortcut Icons:** Dedicated obsidian-and-gold vector icons (`Live Wire`, `Briefing`, `Rankings`, `Saved`) so long-press home screen shortcuts are razor-sharp on every launcher.
- **Source Authenticity & Sponsorship Engine (`SourceAuthenticityEngine`):** Verifies the **source domain over HTTPS** (never placing ticks on article headlines), blocks lookalike/insecure hosts, and flags sponsored/promotional articles with a circular **`i`** badge + interactive **`"Sponsored article"`** tooltip (overriding even allowlisted domains).
- **Load More Incoming Wave Indicator:** Custom 3-diamond horizontal typing/wave animation in the Signal feed Load More footer (reduced-motion aware).
- **Tier 1 On-Device Core 2.0:**
  - **Primary AI Lab RSS/Atom Engine (`RssFeedEngine`):** Native XML ingestion for 8 curated HTTPS feeds (`OpenAI Blog`, `Google DeepMind`, `Hugging Face Blog`, `Simon Willison`, `Ars Technica`, `TechCrunch AI`, `arXiv cs.AI`, `arXiv cs.CL`) with CDATA/entity decoding, RFC-822/ISO-8601 date normalization, and stable SHA-256 IDs.
  - **Conditional Sync & Exponential Backoff (`ConditionalFetchClient`):** Per-source `ETag` / `If-Modified-Since` (`304 Not Modified`) plus automatic backoff on `429`/`403`/`5xx` and network errors.
  - **Real Article & Community Enrichment (`ArticleExtractor` + `EnrichmentRepository`):** Extracts OG metadata and lead paragraphs for web articles, markdown excerpts for DEV.to, and top 4 Hacker News comments + linked article excerpts.
  - **Rising-Velocity GitHub Query:** Prioritizes high-signal recent AI repos (`created:>14d stars:>75 forks:>8`, `sort=stars`) with updated quality fallback.
  - **Live OpenRouter Pricing Sync (`OpenRouterPricingSync`):** Parses `/api/v1/models` token pricing into USD per 1M tokens (ignoring `:free`/`:nitro` aliases) and updates `RankingsViewModel` reactively via `StateFlow`.
- **Adaptive 120 Hz / 60 Hz Display Surfing:** Requests **120 Hz** at native resolution during normal browsing and automatically locks to **60 Hz** when Android system **Battery Saver** is enabled (`DisplayRefreshController` + live readout badge in **Settings**).
- **Fresh-First Live Feed:** OkHttp `FORCE_NETWORK` bypass for stale API responses, DEV.to `state=fresh`, dynamic recency-weighted scoring (`computeFreshFeedScore`), and source interleaving (`diversifyFeedOrder`).
- **Media3 Audio Briefing:** Clean, unmodified system default TTS voice (`1.0×` pitch, `1.0×` rate) with background Media3 playback, speed selector, progress scrubbing, and persistent `NoirMiniAudioBar`.
- **Theme System 3.0 (6 Dual Light & Dark Themes = 12 Palettes):** Clean **`Dark` / `Light` / `System` dropdown** where **every theme includes both a Light and Dark palette** — `NOIR SIGNAL` (Obsidian / Ivory), `MIDNIGHT BLUE` (Midnight / Ice), `JOYRIDE` (Night Drive / Day Drive), plus 3 **VS Code** themes: **`VS MODERN`** (Dark+ / Light+), **`GITHUB`** (Dark / Light), and **`ONE PRO`** (One Dark Pro / One Light).
- **Neo-Noir × Editorial Intelligence 2.0 Design System**
  - Typography: **DM Serif Display** (editorial headlines), **Manrope** (UI & body), **IBM Plex Mono** (metadata & metrics).
  - **Layout Density Modes:** Switch between **`Editorial`** (original), **`Minimal`** (wider gutters, calm hairline rows across core & secondary screens), and **`Compact`**.
  - **Custom Icon System (`NoirIcons`):** 53 bespoke Untitled UI-inspired vector icons (`24×24dp`, `2dp` rounded strokes, duotone active states) with zero stock Material Icon references.
- **10 Native Compose Destinations:** Home, Live, Rankings, Saved, Briefing, Topics, Search, Alerts, Settings, and full-screen Article Detail reader (`noirsignal://story/{storyId}`). *(Creator Studio is intentionally excluded from the GitHub edition.)*
- **Optimized Floating Dock (`NoirFloatingDock`):** 4-destination centered capsule (`Home`, `Live`, `Rankings`, `Saved`), default **Liquid Glass** (`68dp` × `max 260dp`, bright gradient active button) or reversible **Classic** (`64dp`), instant `scrollToPage`, GPU-translated active button (`drawWithCache`), zero heavy bottom box shadow, and tap-active-tab scroll-to-top (`onReselect`).
- **Editorial Feed & Reader:** 20-story paginated Signal feed with Load More, 6 story card families, adaptive thumbnail framing, 2dp scroll-driven reading progress hairline, `Aa`/`A+` font-size cycler (`0.94×`–`1.24×`), and source-aware intelligence sections.
- **Audio Briefing & Persistent Mini-Player:** Android **Media3** (`ExoPlayer` + `MediaSessionService`) with background playback, speed controls, `M:SS` timestamps, and persistent `NoirMiniAudioBar` docked above navigation.
- **Custom Pull-to-Refresh:** Orbital NOIR SIGNAL emblem animation driven by native Compose physics and theme tokens.
- **Native Notification Infrastructure:** 4 notification channels, monochrome status-bar emblem (`ic_noir_signal_notif.xml`), branded `BigTextStyle` expanded alerts with **Open / Save / Mark Read** actions, cold-start exact-story deep linking, `SwipeToDismissBox` inbox grouped into `TODAY` / `EARLIER`, and live push diagnostics. *(See [FCM status note](#firebase--push-notifications).)*
- **Easter Eggs:**
  - *Signal Keeper* dock cipher (`Saved → Live → Rankings → Home` within 4 seconds) with one-shot dock pulse sweep and persistent drawer badge.
  - *"Hello Nightowl"* custom vector owl illustration with reading glasses (auto-appears `00:00–03:59` local time or via 3 rapid taps on the Home date masthead).

---

## Tech Stack

| Layer | Libraries |
| --- | --- |
| Language & Build | Kotlin `2.0.21`, AGP `8.5.2`, Gradle `8.8`, KSP `2.0.21-1.0.28`, JVM 17 |
| UI & Navigation | Jetpack Compose (BOM `2024.10.01`), Material 3, Navigation Compose `2.8.3`, Coil `2.7.0` |
| DI & Async | Hilt `2.52`, Kotlin Coroutines `1.9.0`, `kotlinx.serialization` `1.7.3` |
| Data & Networking | Room `2.6.1`, DataStore Preferences `1.1.1`, Retrofit `2.11.0`, OkHttp `4.12.0` |
| Background & Media | WorkManager `2.9.1`, Media3 (`exoplayer`, `session`, `common`) `1.4.1`, ONNX Runtime Android `1.20.0`, AndroidX Browser `1.8.0` |
| Testing | JUnit 4, Robolectric `4.13`, MockK `1.13.13`, Turbine `1.1.0`, Room Testing, Coroutines Test |

---

## Architecture Overview

```text
app/src/main/java/com/aioutofbox/radar/
├── MainActivity.kt                  # App shell, NavHost, pager, dock, mini-player, deep links
├── NoirSignalApp.kt                 # HiltApplication & notification channel setup
├── di/AppModules.kt                 # Hilt bindings (Retrofit, OkHttp, Room, DataStore, repos)
├── domain/
│   ├── engine/                      # EditorialEngines.kt, StoryDeduplicator.kt
│   └── model/                       # DomainModels.kt, RankingModels.kt
├── data/
│   ├── local/                       # Room database, DAOs, entities, DataStore prefs
│   ├── mapper/EntityMappers.kt      # Entity <-> domain mapping
│   ├── remote/NoirApiServices.kt    # Retrofit API definitions
│   ├── repository/                  # Intelligence, Enrichment, Rankings repositories
│   └── seed/SeedDataLoader.kt       # Bundled JSON seed loader (offline-first)
├── platform/
│   ├── audio/                       # BriefingAudioController, BriefingMediaSessionService,
│   │                                # KittenVoiceManager, KittenOnnxSynthesizer, KittenTextFrontend, NpyZipReader
│   ├── notification/                # NotificationManager, ActionReceiver, PayloadParser
│   ├── widget/NoirWidgetProvider.kt # Home-screen wire widget
│   ├── worker/NewsroomSyncWorker.kt # WorkManager periodic background sync
│   └── util/PlatformUtils.kt        # Share intents, custom tabs, helpers
└── presentation/
    ├── theme/                       # NoirDesignSystem, NoirPalettes, NoirTheme, NoirType, NoirIcons
    ├── navigation/                  # NoirDestinations.kt
    ├── viewmodel/                   # NoirViewModels.kt
    ├── components/                  # NoirChrome, NoirEditorialCards, NoirPullToRefresh, NoirEasterEggs, KittenVoiceUi
    └── screens/                     # Home, Live, Rankings, Saved, Briefing,
                                     # Topics, Search, Alerts, Settings, ArticleDetail
```

---

## Quick Start Commands

> Full step-by-step setup (JDK, Android SDK, generating `gradlew`, Android Studio, signing, and switching AI IDEs) is in [`docs/SETUP_GUIDE.md`](docs/SETUP_GUIDE.md).

```bash
# Run all 90 unit tests across 21 suites (JUnit + Robolectric + Room)
gradle :app:testDebugUnitTest

# Build Debug APK
gradle :app:assembleDebug

# Build Release APK (R8 minified & resource-shrunk)
gradle :app:assembleRelease
```

*(If you generate a Gradle wrapper with `gradle wrapper --gradle-version 8.8`, replace `gradle` with `./gradlew`.)*

### Signed Release Build

Set these environment variables before running `assembleRelease` (never commit keystores):

```bash
export NOIR_KEYSTORE_PATH=/path/to/noir-release.jks
export NOIR_KEYSTORE_PASSWORD=your_store_password
export NOIR_KEY_ALIAS=your_key_alias
export NOIR_KEY_PASSWORD=your_key_password
```

---

## Firebase & Push Notifications

This repository **does not** include a Firebase project, `google-services.json`, or backend push server. Local native notifications, channels, deep-link routing, actions, and WorkManager background sync work out of the box; true server-to-device push delivery requires completing [`docs/FCM_BACKEND_SETUP.md`](docs/FCM_BACKEND_SETUP.md).

---

## Documentation Index

| Document | Purpose |
| --- | --- |
| [`AGENTS.md`](AGENTS.md) | Concise instructions & invariants for coding agents (OpenCode, Codex, Cursor, Cline) |
| [`.clinerules`](.clinerules) | Cline-ready workspace rules |
| [`docs/SETUP_GUIDE.md`](docs/SETUP_GUIDE.md) | Complete local environment, Android Studio, signing & AI IDE switching guide |
| [`docs/FCM_BACKEND_SETUP.md`](docs/FCM_BACKEND_SETUP.md) | Firebase Cloud Messaging v1 setup & backend payload contract |
| [`docs/AUDIT_AND_ARCHITECTURE.md`](docs/AUDIT_AND_ARCHITECTURE.md) | Original v2.15 → native Android audit & architecture |
| [`docs/FEATURE_PARITY_REPORT.md`](docs/FEATURE_PARITY_REPORT.md) | Feature parity checklist & known limitations |
| [`docs/NOTIFICATION_REBUILD_REPORT.md`](docs/NOTIFICATION_REBUILD_REPORT.md) | Native Android notification system rebuild notes |
| [`docs/UI_UX_2_0_QA_REPORT.md`](docs/UI_UX_2_0_QA_REPORT.md) | Editorial Intelligence 2.0 QA notes |

---

## License

Released under the [MIT License](LICENSE). Copyright © 2026-2027 Prashant Kumar.
