# NOIR SIGNAL — Full Setup & OpenCode Switching Guide (`v4.10.0`)

Complete guide for building, running, signing, and switching development of **NOIR SIGNAL (`com.aioutofbox.radar`, `v4.10.0` / `versionCode = 64`)** to **OpenCode** (or Cline, Cursor, Codex, etc.).

---

## 1. Prerequisites

| Tool | Required Version | Notes |
| --- | --- | --- |
| **JDK** | **17** (or 21 targeting JVM 17) | `compileOptions` and `kotlinOptions.jvmTarget` are set to `17`. |
| **Android Studio** | Ladybug / Meerkat or newer | Includes SDK Manager, Emulator, and Logcat. |
| **Android SDK Platform** | **API 35** (`android-35`) | Matches `compileSdk = 35` & `targetSdk = 35`. |
| **Android SDK Build-Tools** | `33.0.2+` (or `35.0.0`) | Provides `zipalign` and `apksigner`. |
| **Gradle** | **8.8** (if building without wrapper) | Recommended: generate `./gradlew` once (Step 3). |
| **OpenCode CLI** | Latest | `npm install -g opencode-ai` (or official installer from opencode.ai). |
| **Git** | Latest | Private GitHub repo: `prash1562/noir-signal-android`. |

> **Tip:** `gradle.properties` already sets `android.suppressUnsupportedCompileSdk=35` for AGP `8.5.2` compatibility and allocates `-Xmx3072m` for Gradle/KSP/R8.

---

## 2. Clone & Configure Android SDK (`local.properties`)

```bash
git clone https://github.com/prash1562/noir-signal-android.git
cd noir-signal-android
```

Create a `local.properties` file in the project root (git-ignored):

- **macOS:** `sdk.dir=/Users/<you>/Library/Android/sdk`
- **Linux:** `sdk.dir=/home/<you>/Android/Sdk`
- **Windows:** `sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk`

*(Android Studio generates `local.properties` automatically when you open the project.)*

---

## 3. Generate the Gradle Wrapper (Optional, Recommended)

The repository currently uses system **Gradle 8.8** without a checked-in `gradlew`:

```bash
gradle wrapper --gradle-version 8.8
chmod +x gradlew
```

After that, use `./gradlew` everywhere instead of `gradle`.

---

## 4. Open & Start Working in OpenCode

OpenCode **automatically reads [`AGENTS.md`](../AGENTS.md)** in the repository root.

```bash
cd noir-signal-android
opencode
```

### Recommended First Prompt to Paste into OpenCode
> *"Read `AGENTS.md` and `docs/SETUP_GUIDE.md` first. Confirm our current branch (`main`), version (`4.10.0` / `versionCode = 64`), and run `gradle --no-daemon :app:testDebugUnitTest` (expected: 65/65 tests across 15 suites) plus verify zero stock Material `Icons.*` references before we make any edits."*

### What Changed Since the Old Guide (`v4.3.0` → `v4.10.0`)

| Version | Key Changes |
| --- | --- |
| **`v4.4.0–v4.4.2`** | Layout Density (`Editorial` / `Minimal` / `Compact`), Easter eggs (#5 Dock Cipher, #6 Night Owl), adaptive **120 Hz / 60 Hz** display surfing (`DisplayRefreshController`). |
| **`v4.5.0`** | **Theme System 3.0**: 6 dual Light/Dark themes = **12 palettes** (Noir, Midnight, Joyride, VS Modern, GitHub, One Pro) + clean Light/Dark/System dropdown. |
| **`v4.6.0`** | **Tier 1 On-Device Core 2.0**: 8 primary AI lab RSS/Atom feeds (`RssFeedEngine`), `ETag`/`If-Modified-Since` conditional sync & exponential backoff (`ConditionalFetchClient`), `ArticleExtractor` + HN/DEV.to enrichment, live `OpenRouterPricingSync`. |
| **`v4.7.0`** | `SourceAuthenticityEngine` (verified tick strictly on **source domain**, sponsored `i` badge + tooltip) + Load More 3-diamond incoming wave indicator. GitHub `main` separated from private creator Studio edition. |
| **`v4.7.1`** | **Golden Concept B × Original NOIR SIGNAL Star** rolled out across adaptive/round/legacy launcher icons, notification large icon, in-app emblem, pull-to-refresh, and README header. |
| **`v4.8.0`** | Reversible `DockStyle` (`LIQUID_GLASS` default vs `CLASSIC`) in **Settings → Dock Style**. |
| **`v4.9.0`** | Compact Liquid Glass dock (`68×260dp`, `~8dp` gaps, bright theme-adaptive gradient active button, zero low shadow halo), strict latest-first UTC publication ordering, force pull-to-refresh + scroll-to-top, OkHttp `Accept` header fix, and 4 high-contrast obsidian+gold launcher shortcut icons (`ic_shortcut_*.xml`). |
| **`v4.9.1`** | Strict **`FeedQualityFilter`** (blocks 0-like/low-download HF models, `<75` star / `<8` fork GitHub repos, amateur/test noise, and purges cached unsaved junk) + batched Room writes + memoized `ThreadLocal` date parsing + off-main-thread sorting (`flowOn(Dispatchers.Default)`). |
| **`v4.10.0`** | **Recent Search History** (`SearchHistoryHelper` + DataStore): limit **7**, Option A editorial hairline rows, saves on keyboard **Search** or tapping a result card, leaves history intact on **Clear Cache**. |

### Important Branch Note
- **GitHub `main`** (`7185155`): Public/clean edition with **10 native destinations** (`65/65` tests across `15` suites). Only `refs/heads/main` should ever be pushed to `origin`.
- If you keep a separate local-only branch with private creator tools (e.g., Studio), **never push it to GitHub** and cherry-pick shared fixes carefully.

---

## 5. Command-Line Tests & Builds

```bash
# Run all 65 unit tests across 15 suites (JUnit + Robolectric + Room)
gradle --no-daemon :app:testDebugUnitTest

# Build Debug APK
# Output: app/build/outputs/apk/debug/app-debug.apk
gradle --no-daemon :app:assembleDebug

# Build Release APK (R8 minified & resource-shrunk)
# Output: app/build/outputs/apk/release/app-release.apk (or app-release-unsigned.apk)
gradle --no-daemon :app:assembleRelease
```

### Offline / Fast Verification
```bash
gradle --no-daemon :app:testDebugUnitTest :app:assembleRelease \
  --offline -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease
```

---

## 6. Signing Release Builds (APK)

`app/build.gradle.kts` automatically configures release signing when `NOIR_KEYSTORE_PATH` points to an existing keystore file.

### Generate a Release Keystore (Once — Store Outside Repo!)
```bash
keytool -genkeypair -v \
  -keystore ~/keys/noir-release.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias noir-release
```

### Export Environment Variables & Build
- **macOS / Linux:**
  ```bash
  export NOIR_KEYSTORE_PATH="$HOME/keys/noir-release.jks"
  export NOIR_KEYSTORE_PASSWORD="your-store-password"
  export NOIR_KEY_ALIAS="noir-release"
  export NOIR_KEY_PASSWORD="your-key-password"

  gradle --no-daemon :app:assembleRelease
  ```
- **Windows (PowerShell):**
  ```powershell
  $env:NOIR_KEYSTORE_PATH = "$HOME\keys\noir-release.jks"
  $env:NOIR_KEYSTORE_PASSWORD = "your-store-password"
  $env:NOIR_KEY_ALIAS = "noir-release"
  $env:NOIR_KEY_PASSWORD = "your-key-password"

  .\gradlew.bat --no-daemon :app:assembleRelease
  ```

### Verify & Install via `adb`
```bash
$ANDROID_HOME/build-tools/35.0.0/apksigner verify --verbose \
  app/build/outputs/apk/release/app-release.apk

adb install -r app/build/outputs/apk/release/app-release.apk
```

> **Note:** Earlier builds shared for testing were signed with the local debug keystore. When switching to your own release keystore, uninstall the old APK once (`adb uninstall com.aioutofbox.radar`) before installing the newly signed release APK.

---

## 7. Other AI IDEs (Cline / Cursor / Codex)
- **Cline (VS Code):** Automatically loads [`.clinerules`](../.clinerules).
- **Cursor / Windsurf / Codex CLI:** Open the repo root and reference `@AGENTS.md` and `@docs/SETUP_GUIDE.md`.

---

## 8. Firebase Cloud Messaging (Optional — Live Server Push)
NOIR SIGNAL currently ships with **no `google-services.json` and no push server**.
- Local notifications, 4 channels, custom icons, cold-start deep links, actions, and WorkManager work out of the box.
- To enable real server-to-device push notifications, follow [`docs/FCM_BACKEND_SETUP.md`](FCM_BACKEND_SETUP.md).

---

## 9. Common Troubleshooting

| Symptom | Fix |
| --- | --- |
| `SDK location not found` | Create `local.properties` with `sdk.dir=...` (Step 2). |
| `Unsupported compileSdk=35` warning | Already suppressed in `gradle.properties`. |
| `HTTP 429` downloading from Maven Central | Keep the Google Maven Central mirror in `settings.gradle.kts` & `app/build.gradle.kts`. |
| `./gradlew: No such file or directory` | Run `gradle wrapper --gradle-version 8.8` or use `gradle`. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | Uninstall previous APK signed with a different key, then reinstall. |
| Release APK missing signature | Export all four `NOIR_KEYSTORE_*` env vars before running `assembleRelease`. |
| Old white shortcut dots persist after update | Restart/force-stop your launcher or reinstall once to clear cached launcher shortcut icons. |

---

## 10. Pre-Push Safety Checklist
- [ ] `git status` shows **no** `.jks`, `.keystore`, `local.properties`, `google-services.json`, `.apk`, `.aab`, or `.idsig`.
- [ ] `gradle --no-daemon :app:testDebugUnitTest` passes (**65/65** across 15 suites).
- [ ] `rg -n 'Icons\.(Rounded|Outlined|Filled|Sharp|TwoTone|AutoMirrored)' app/src` returns empty.
- [ ] Only `refs/heads/main` is pushed to GitHub (`git ls-remote --heads origin`).
- [ ] On GitHub Releases, publish only the single signed **`NOIR_SIGNAL_vX.Y.Z_release.apk`** (no `.aab`, debug, or unsigned APK).
