# AGENTS.md — NOIR SIGNAL (`com.aioutofbox.radar`)

Authoritative context and engineering rules for **OpenCode** (and Codex, Cursor, Cline, etc.) working in this repository. Read this file fully before editing code.

---

## 1. Project Snapshot (as of `v4.11.0`)
- **App:** NOIR SIGNAL — genuine native Android AI & tech intelligence publication.
- **Package / Version:** `com.aioutofbox.radar` · **`v4.11.0`** (`versionCode = 65`) in `app/build.gradle.kts`.
- **SDKs & Toolchain:** `minSdk = 24`, `targetSdk = 35`, `compileSdk = 35`, JVM `17`, Gradle `8.8` (system `gradle`; no `./gradlew` committed yet).
- **Stack:** Kotlin `2.0.21`, Jetpack Compose (BOM `2024.10.01`), Material 3, Navigation Compose `2.8.3`, Hilt `2.52`, KSP `2.0.21-1.0.28`, Room `2.6.1`, DataStore Preferences `1.1.1`, Retrofit `2.11.0`, OkHttp `4.12.0`, WorkManager `2.9.1`, Coil `2.7.0`, Media3 (`exoplayer`, `session`, `common`) `1.4.1`, AndroidX Browser `1.8.0`, `kotlinx.serialization` `1.7.3`.
- **Tests:** **69 unit tests across 16 suites** under `app/src/test/java/com/aioutofbox/radar/` (JUnit 4 + Robolectric `4.13` + MockK `1.13.13` + Turbine `1.1.0` + Room Testing + Coroutines Test).
- **Scope (`main` branch):** Ships **10 native destinations** (Home, Live, Rankings, Saved, Briefing, Topics, Search, Alerts, Settings, Article Detail). The private creator Studio section is intentionally excluded from GitHub `main` (and `ACTION_SEND` routes to Search).
- **Remote Policy:** GitHub repo is **private** (`prash1562/noir-signal-android`) and publishes **only `refs/heads/main`**. Never push private/local branches, `.aab` bundles, debug APKs, unsigned APKs, or keystores to GitHub.

---

## 2. Non-Negotiable Architecture & Design Rules

1. **100% Native Kotlin + Jetpack Compose.**
   - Do **not** add WebView, HTML/JS UI, Capacitor, or TWA shells. Open external articles via Chrome Custom Tabs (`PlatformUtils.openExternalUrl`).
2. **Custom Icon System (`NoirIcons` only).**
   - Use **only** [`NoirIcons`](app/src/main/java/com/aioutofbox/radar/presentation/theme/NoirIcons.kt) (58 bespoke vector icons).
   - Never introduce stock Material `Icons.Rounded.*`, `Icons.Outlined.*`, `Icons.Filled.*`, `Icons.Sharp.*`, `Icons.TwoTone.*`, or `Icons.AutoMirrored.*` (R8 strips `material-icons-extended` to keep the release APK ~4.7 MB).
3. **Design Tokens & Dual Light/Dark Themes (12 palettes).**
   - Read all colors, typography, spacing, and radii from `NoirTheme` / `NoirDesignSystem` / `NoirPalettes` / `NoirType`. Do **not** hardcode hex colors inside screens/components.
   - Core brand palette: Obsidian `#101114`, Graphite `#24262A`, Card Surface `#1B1D21`, Bone White `#EAE5DA`, Ivory `#F3F0E9`, Antique Gold `#C6A15B`, Oxblood `#651F32`, Platinum `#B9BEC4`.
   - Typography: **DM Serif Display** (editorial headlines), **Manrope** (UI/body), **IBM Plex Mono** (technical metadata).
   - Every theme provides **both Light and Dark variants** via `paletteForTheme(themeId, isLight)`:
     - `NOIR SIGNAL` (Obsidian / Ivory)
     - `MIDNIGHT BLUE` (Midnight / Ice)
     - `JOYRIDE` (*Night Drive* / *Day Drive* — chromatic ambient theme)
     - `VS MODERN` (Dark+ / Light+)
     - `GITHUB` (Dark / Light)
     - `ONE PRO` (One Dark Pro / One Light)
4. **Layout Density Modes.**
   - Preserve `DensityMode.EDITORIAL` (default), `DensityMode.MINIMAL` (calm alternate hairline layout across core & secondary screens), and `DensityMode.COMPACT`.
5. **Brand & Launcher Icon Assets.**
   - Launcher icon uses **Concept B × Original NOIR SIGNAL star × Golden Glow** (`ic_launcher_bg.xml`, `ic_launcher_fg.xml`, `ic_launcher_monochrome.xml`, `mipmap-*/ic_launcher*.png`).
   - App **status-bar notification small icon** (`ic_noir_signal_notif.xml`) MUST stay monochrome white-on-transparent.
   - **Launcher long-press shortcut icons** (`shortcuts.xml`) MUST use dedicated high-contrast full-bleed obsidian+gold icons (`ic_shortcut_live.xml`, `ic_shortcut_briefing.xml`, `ic_shortcut_rankings.xml`, `ic_shortcut_saved.xml`). Never reuse `ic_noir_signal_notif.xml` in `shortcuts.xml` (launchers render white-on-white invisible circles).
6. **Floating Dock Invariants (`NoirFloatingDock` in `NoirChrome.kt`).**
   - Exactly **4 icon-only destinations** (`Home`, `Live`, `Rankings`, `Saved`) — zero `+` button, zero permanent text labels.
   - Preserve reversible **`DockStyle`** (persisted in DataStore, toggled in **Settings → Dock Style**):
     - **`LIQUID_GLASS`** (default): `68.dp` tall × `max 260.dp` wide, `6.dp` pad, `28.dp` button radius (`56.dp` button), `~8.dp` tight gaps, `24.dp` icons, borderless translucent capsule, **bright theme-adaptive gradient active button**, **no white glow ball**, **no solid 1px golden border**, **no low shadow/halo**, automatic luminance-based icon contrast. Bottom clearance adds `+4.dp`.
     - **`CLASSIC`** (reversible): original `64.dp` × `max 304.dp` capsule with 4 recessed wells (`22.dp` icons).
   - Keep `shellShadow`, `dropletGlowLeft`, and `dropletGlowRight` alpha = `0f` (`Color.Transparent`) across all 12 palettes (enforced by `FloatingDockTest.allTwelveThemeVariantsRemoveBottomBoxShadow`).
   - Keep instant `scrollToPage`, `drawWithCache` + GPU `translate(...)`, `onReselect` scroll-to-top, and zero idle `rememberInfiniteTransition` loops on the dock or backdrop.
7. **Live Feed Freshness, Quality & Performance Invariants.**
   - **Quality Gate (`FeedQualityFilter.kt`):**
     - **Hugging Face:** `likes >= 15 || downloads >= 500` (verified frontier orgs: `likes >= 5 || downloads >= 100`), reject `test`/`untitled`/`checkpoint-`/`lora-test` names and bare empty repos.
     - **GitHub:** `stars >= 75 && forks >= 8` (or `stars >= 200` viral), description `>= 15 chars` (unless `500+ stars`), reject `tutorial`/`homework`/`awesome`/`study`/`notes`/`test-repo` names.
     - **Community & Papers:** HN (`points >= 15 || comments >= 8`), DEV.to (`reactions >= 10`, reject beginner fluff), Reddit (`ups >= 30 || numComments >= 15`, reject low-traction help posts), HF Papers (`upvotes >= 5 || hasGithubRepo`).
     - Saved stories (`story.isSaved`) are **never** filtered or purged.
   - **Latest-First Ordering:** Preserve real UTC publication timestamps in `Story.firstDetectedAt` (keeping `Story.date` as `yyyy-MM-dd`). Do **not** stamp seed items with `now - 1h`. Sort strictly by `StoryDeduplicator.effectivePublishedMs(story, now)` descending.
   - **Force Pull-to-Refresh:** Manual pull-to-refresh passes `forceRefresh = true` (bypasses ETag/`304` & backoff timers) and bumps `refreshScrollToken` so Home/Live scroll straight to index `0`.
   - **OkHttp `Accept` Header (`AppModules.kt`):** Only default `Accept` to `application/json` when `orig.header("Accept") == null` so RSS/Atom XML and HTML requests keep their real headers.
   - **Zero Feed Lag:** Always batch Room writes (`storyDao.upsertStories(...)` + `auditDao.insertAll(...)`) instead of calling `upsertStory` per item inside sync loops. Keep `StoryDeduplicator.parseStoryDateMs` memoized (`ConcurrentHashMap` + `ThreadLocal<SimpleDateFormat>`), run `stories` mapping/filtering/sorting on `Dispatchers.Default` (`flowOn`), and do **not** re-sort inside `LiveScreen`.
8. **Source Authenticity (`SourceAuthenticityEngine.kt`).**
   - Verified ticks belong **on the source name only** (via `NoirSourceAttribution`), never on article titles. Sponsored/promotional stories get a circular `i` badge with interactive `"Sponsored article"` tooltip (overrides allowlisted domains).
9. **Search History (`SearchHistoryHelper.kt`).**
   - Stored in `NoirPreferencesDataStore` (`search_history_json`), **capped at `7`** unique entries (newest first, case-insensitive dedup, ignores blank/`< 2`-char queries).
   - UI uses **Option A editorial hairline rows** (`RECENT` + `Clear`, `NoirIcons.Clock`, per-row `×` delete) shown when search field is empty.
   - Save on keyboard **`ImeAction.Search`**, tapping a **result card** (`onOpenStory`), or tapping a **history item** — never partial keystrokes.
   - **`IntelligenceRepository.clearCache()` MUST leave search history intact.**
10. **Adaptive Display Refresh, Audio & Easter Eggs.**
    - Keep `DisplayRefreshController` (120 Hz normal browsing, locked to 60 Hz when Android Battery Saver is on).
    - Keep Media3 `BriefingAudioController` using the unmodified default system TTS voice (`1.0×` pitch / `1.0×` rate) and preserve `NoirMiniAudioBar` `bottomClearance`.
    - Do not remove Easter Egg #5 (`DockCipherTracker`: `Saved 3 → Live 1 → Rankings 2 → Home 0` within 4s + `SignalKeeperBadge`) or Easter Egg #6 (`CuteOwlReadingIllustration` / `NightOwlGreetingCard`: `00:00–03:59` local time or 3 rapid taps on the Home date masthead).
11. **Honest Backend / FCM Status.**
    - There is no `google-services.json` or live FCM push server yet. Local notifications, channels, deep links, actions, and WorkManager work out of the box; true server push requires [`docs/FCM_BACKEND_SETUP.md`](docs/FCM_BACKEND_SETUP.md). Never fake push notifications with foreground timers.
12. **Compose & Security Hygiene.**
    - Scope `collectAsState()` to leaf/tab composables, keep `HorizontalPager(beyondViewportPageCount = 0)`, always supply `key` and `contentType` on `LazyColumn` items, and precompile regexes.
    - Never commit `*.jks`, `*.keystore`, `local.properties`, `google-services.json`, `*.apk`, `*.aab`, `*.idsig`, or secrets. Release signing reads `NOIR_KEYSTORE_PATH`, `NOIR_KEYSTORE_PASSWORD`, `NOIR_KEY_ALIAS`, `NOIR_KEY_PASSWORD`.

---

## 3. Exact Build & Test Commands

System `gradle` (`8.8`) is used in this workspace (no `./gradlew` committed yet). Replace `gradle` with `./gradlew` after running `gradle wrapper --gradle-version 8.8`.

```bash
# Run all 65 unit tests across 15 suites (must stay green before finishing any change)
gradle --no-daemon :app:testDebugUnitTest

# Debug APK
gradle --no-daemon :app:assembleDebug

# Release APK (R8 minified & resource-shrunk)
gradle --no-daemon :app:assembleRelease
```

In offline/rate-limited environments:
```bash
gradle --no-daemon :app:testDebugUnitTest :app:assembleRelease \
  --offline -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease
```
`settings.gradle.kts` and `app/build.gradle.kts` configure the Google Maven Central mirror (`https://maven-central.storage-download.googleapis.com/maven2/`) to avoid HTTP 429s.

---

## 4. Key File Map
- `app/src/main/java/com/aioutofbox/radar/MainActivity.kt` — `NavHost`, `HorizontalPager(beyondViewportPageCount = 0)`, hoisted list states, `NoirFloatingDock`, `NoirMiniAudioBar`, deep links, `SearchScreen` & `SettingsScreen` wiring.
- `app/src/main/java/com/aioutofbox/radar/di/AppModules.kt` — Hilt bindings (OkHttp preserving explicit `Accept` headers, Retrofit APIs, Room, DataStore).
- `app/src/main/java/com/aioutofbox/radar/domain/engine/`:
  - `EditorialEngines.kt` — Briefing builder & TTS script generator.
  - `StoryDeduplicator.kt` — 4-level dedup, memoized `ThreadLocal` UTC date parsing, `effectivePublishedMs`, `computeFreshFeedScore`, `diversifyFeedOrder`.
  - `FeedQualityFilter.kt` — Strict HF/GitHub/HN/DEV/Reddit/Paper signal-quality gate & retroactive junk filter.
  - `FeedTier2Engine.kt` — Unread/seen/read tiering, major AI highlight boosts, GitHub/HF slot quotas, persistent seen tracking.
  - `SourceAuthenticityEngine.kt` — HTTPS domain verification & sponsored-article detection.
  - `SearchHistoryHelper.kt` — Pure-Kotlin 7-item recent search history manager.
- `app/src/main/java/com/aioutofbox/radar/data/remote/` — `NoirApiServices.kt` (incl. HF `getLatestModels`), `RssFeedEngine.kt` (8 primary + 8 highlight + 2 Google News AI `when:2d` HTTPS feeds), `ConditionalFetchClient.kt` (ETag/304 + exponential backoff), `ArticleExtractor.kt`.
- `app/src/main/java/com/aioutofbox/radar/data/repository/` — `IntelligenceRepository.kt` (batched Room writes, `forceRefresh`, `observeTier2Stories`, `flowOn(Dispatchers.Default)`), `EnrichmentRepository.kt`, `RankingsRepository.kt` (`OpenRouterPricingSync`).
- `app/src/main/java/com/aioutofbox/radar/data/local/` — `NoirDatabase.kt`, `NoirDaos.kt` (incl. `deleteUnsavedByIds`, `AuditDao.insertAll`), `NoirEntities.kt`, `NoirPreferencesDataStore.kt` (themes, density, `dockStyle`, `searchHistory`, `seenStoryIds`).
- `app/src/main/java/com/aioutofbox/radar/platform/` — `audio/` (Media3), `notification/` (4 channels, exact-story deep links, actions), `util/DisplayRefreshController.kt` (120Hz/60Hz), `util/PlatformUtils.kt`, `widget/NoirWidgetProvider.kt`, `worker/NewsroomSyncWorker.kt`.
- `app/src/main/java/com/aioutofbox/radar/presentation/theme/` — `NoirIcons.kt` (58 custom icons), `NoirPalettes.kt` (12 palettes, `DockStyle`, `DensityMode`, `AppearanceMode`), `NoirDesignSystem.kt`, `NoirType.kt`, `NoirTheme.kt`.
- `app/src/main/java/com/aioutofbox/radar/presentation/components/` — `NoirChrome.kt` (`NoirFloatingDock`, `NoirTopBar`, `NoirMiniAudioBar`), `NoirEditorialCards.kt` (`NoirSourceAttribution`, 6 card families, `MinimalStoryRow`), `NoirPullToRefresh.kt`, `NoirEasterEggs.kt`.
- `app/src/main/java/com/aioutofbox/radar/presentation/screens/` — `Home`, `Live`, `Rankings`, `Saved`, `Briefing`, `Topics`, `Search` (editorial recent rows), `Alerts`, `Settings` (Theme/Appearance/Density/Dock Style/120Hz badge), `ArticleDetail`.
- `app/src/main/res/xml/shortcuts.xml` + `res/drawable/ic_shortcut_*.xml` — 4 high-contrast obsidian+gold launcher shortcut icons.
- `app/src/test/java/com/aioutofbox/radar/` — 16 unit test suites (69 tests).

---

## 5. Verification Checklist Before Finishing Any Task
- [ ] `gradle --no-daemon :app:testDebugUnitTest` passes with `0` failures/errors.
- [ ] `rg -n 'Icons\.(Rounded|Outlined|Filled|Sharp|TwoTone|AutoMirrored)' app/src` returns empty.
- [ ] `git status` shows zero secrets, keystores, `local.properties`, `google-services.json`, `.apk`, `.aab`, or `.idsig`.
- [ ] `git ls-remote --heads origin` confirms **only `refs/heads/main`** is pushed.
- [ ] Release builds verify `v2 + v3` signature via `apksigner verify --verbose`.
- [ ] Keep changes minimal, focused, and faithful to NOIR SIGNAL's neo-noir editorial craft.

---

## 6. Known Parked Ideas (Do Not Implement Unless Requested)
- **Live Web Lookup on Search (no WebView):** Native Compose cards via key-free HTTPS APIs (Wikipedia REST summary, GitHub Search, HN Algolia, Hugging Face) when local Room search returns empty.
- **Extra Search History Triggers:** Optional save on bookmark-tap (`onToggleSave`) or leaving/clearing Search after viewing matching results.
- **Live FCM Push Backend:** Requires user Firebase project + `google-services.json` (see `docs/FCM_BACKEND_SETUP.md`).
