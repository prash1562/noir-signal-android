# NOIR SIGNAL — Architecture & Technical Audit

## 1. Audit of Existing NOIR SIGNAL v2.15 Product

> **Note:** The uploaded binaries are **v2.15.0** (`versionCode=35`, package `com.aioutofbox.radar`), newer than the v2.14 reference in the migration brief.

### 1.1 Existing Frontend & Shell
- **APK Structure:** Thin Android `WebView` wrapper (`classes.dex` = 41 KB) loading `assets/index.html` (481 KB, 7,235 lines), `assets/js/lucide.min.js` (356 KB), and 11 bundled TTF fonts (`DM Serif Display`, `Manrope`, `IBM Plex Mono`).
- **JS Bridge (`window.AndroidBridge`):** Exposed 23 native helper methods for OS notifications, story deep links, TTS speech, immersive mode, keep-screen-awake, light system bars, widget sync, cache size/clearing, and sharing.
- **Native Components Preserved:**
  - Adaptive launcher icon vector (`ic_launcher_fg.xml` — geometric antique gold frame + 4-point star).
  - Notification icon vector (`ic_noir_signal_notif.xml`).
  - Home screen widget (`NoirWidgetProvider`, actions `WIDGET_NEXT`, `WIDGET_PREV`, `WIDGET_REFRESH`, `widget_noir_wire.xml`).
  - Notification channel ID (`noir_signal_alerts`) and group (`noir_signal_intelligence`).
  - Deep-link scheme (`noirsignal://story/{storyId}` and `?story={storyId}`).

### 1.2 Backend, APIs & Auth Audit
- **Custom Backend / Authentication:** **None.** The existing product has **no custom backend server, no user login/OAuth, no cookies, and no API secrets.**
- **Direct Public HTTPS APIs Preserved (7 ingestion + 3 enrichment endpoints):**
  1. GitHub Search: `https://api.github.com/search/repositories?q=ai+OR+llm+OR+agent+OR+mcp+stars:>150&sort=updated&order=desc&per_page=10`
  2. GitHub Repo Enrichment: `https://api.github.com/repos/{owner}/{repo}` & `/releases/latest`
  3. Hugging Face Trending Models: `https://huggingface.co/api/models?sort=likes7d&direction=-1&limit=10`
  4. Hugging Face Model Enrichment: `https://huggingface.co/api/models/{modelId}`
  5. Hugging Face Daily Papers: `https://huggingface.co/api/daily_papers?limit=8`
  6. Hugging Face Paper Enrichment: `https://huggingface.co/api/papers/{paperId}`
  7. Hacker News (Algolia): `https://hn.algolia.com/api/v1/search_by_date?query=AI%20OR%20LLM%20OR%20OpenAI%20OR%20Anthropic%20OR%20Gemini&tags=story&hitsPerPage=8`
  8. DEV.to: `https://dev.to/api/articles?tag=ai&top=3&per_page=8`
  9. Reddit `r/LocalLLaMA`: `https://www.reddit.com/r/LocalLLaMA/hot.json?limit=6`
  10. OpenRouter Catalog Pulse: `https://openrouter.ai/api/v1/models`
- **Notification Infrastructure:** Local notification generation with cooldowns, quiet hours (23:00–07:00), daily cap, and grouping. **No FCM sender or `google-services.json` exists.** A clean `PushNotificationBridge` interface is included in `NoirNotificationManager.kt` for drop-in FCM integration once a backend exists.

### 1.3 Existing Local Storage & Migration Strategy
| Legacy v2.15 Store | Contents | Native v3.0.0 Destination | Migration |
|---|---|---|---|
| `SharedPreferences("noir_ui_prefs")` | `immersive_enabled` | DataStore (`immersive_mode`) | Automatic one-time migration on first launch |
| `SharedPreferences("noir_newsroom_bg")` | `last_sync_ms` | DataStore (`last_sync_ms`) | Automatic one-time migration on first launch |
| `SharedPreferences("noir_widget_repo")` | Widget story cache & index | Same prefs file (seamless widget upgrade) | Preserved in-place |
| WebView `localStorage` & `IndexedDB` | Cached feed, saved stories, prefs, rankings alerts | Room (`noir_signal.db`) + DataStore | Pre-seeded with exact extracted v2.15 datasets (`seeded_stories.json`, `power_index_models.json`, `benchmark_registry.json`, `default_topics.json`, etc.); note WebView `localStorage` cannot be directly read without running a headless WebView or adding a one-time export hook |

---

## 2. Genuine Native Android Architecture

```mermaid
flowchart TD
    UI["Presentation Layer\n(Jetpack Compose + Material 3 + 6 Themes + JOYRIDE)"]
    VM["ViewModels (StateFlow + Hilt)\nMainViewModel · ArticleViewModel · RankingsViewModel"]
    DOM["Domain Layer\nModels · StoryDeduplicator · EditorialEngines"]
    DATA["Data Layer\nIntelligenceRepo · EnrichmentRepo · RankingsRepo"]
    NET["Retrofit + OkHttp (16 MB Disk Cache, HTTPS-only)"]
    DB["Room DB (noir_signal.db) + DataStore Prefs"]
    PLAT["Android Platform Layer\nMedia3 ExoPlayer · NotificationManager · WorkManager · NoirWidgetProvider"]

    UI --> VM
    VM --> DOM
    VM --> DATA
    VM --> PLAT
    DATA --> NET
    DATA --> DB
    DATA --> PLAT
```

### Zero WebView Guarantee
- **No `android.webkit.WebView`**, no Capacitor, no Trusted Web Activity, no HTML rendering anywhere in the application.
- External source links open via **AndroidX Custom Tabs** (`androidx.browser:browser`) with strict HTTPS scheme validation.
- Charts in Rankings are drawn natively with **Jetpack Compose `Canvas`**.
- Audio briefings synthesize WAV audio locally via `TextToSpeech.synthesizeToFile` and play back through **Android Media3 (`ExoPlayer` + `MediaSessionService`)** with real seek, speed, background playback, audio focus, lock-screen controls, and headphone button support.
