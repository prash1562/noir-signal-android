# NOIR SIGNAL — Feature Parity Report & Known Limitations

## Feature Parity Matrix (v2.15 WebView → v3.0.0 Genuine Native Android)

| Capability | Legacy v2.15 | Native v3.0.0 | Status |
|---|---|---|---|
| Rendering Engine | WebView + HTML/CSS/JS | Kotlin + Jetpack Compose + Material 3 | Native ✅ |
| 6 Themes (incl. JOYRIDE) | CSS custom properties | Native `NoirPalette` + `Canvas` animated aurora + smooth color transitions | Full Parity ✅ |
| Typography | Bundled TTF via `@font-face` | Exact same 11 TTFs in `res/font/` (`DM Serif Display`, `Manrope`, `IBM Plex Mono`) | Full Parity ✅ |
| Floating Dock | HTML/CSS icon-only dock | Native Compose icon-only glass dock, gold/JOYRIDE active bubble, haptic feedback, safe inset padding | Full Parity ✅ |
| Horizontal Swipe Nav | Custom JS touch engine | Native Compose `HorizontalPager` (respects nested vertical scroll & carousels) | Full Parity ✅ |
| Control Panel Drawer | HTML aside drawer | Native `ModalNavigationDrawer` | Full Parity ✅ |
| Home Screen | Hero, filters, Signal, Model Watch, Repos, Papers, Rankings strip, Briefing card | Native `LazyColumn` + `LazyRow` + Coil images | Full Parity ✅ |
| Live Intelligence Wire | 6 APIs + PTR + health strip | Retrofit/OkHttp concurrent sync + `PullToRefreshBox` + Room cache | Full Parity ✅ |
| 4-Level Dedup & Clustering | JS `ingestIncomingStory` | Pure Kotlin `StoryDeduplicator` (unit tested) | Full Parity ✅ |
| Dedicated Article Reader | HTML overlay + enrichment | Native Compose screen + Original Source CTA + live GitHub/HF/arXiv enrichment + expandable specs/sources | Full Parity ✅ |
| Rankings (AI Power Index) | JS vertical bar chart + 5 tabs | Native `Canvas` bar chart + Compare + Trends sparklines + Benchmarks + Alerts + USD/INR + Modal Profile | Full Parity ✅ |
| Saved Archive | `localStorage` bookmarks + notes | Room persistent bookmarks + collections + offline notes | Full Parity ✅ |
| Briefing & Audio | WebView → TTS bridge | Warm Ivory cover + 2/5/10m + **Media3 ExoPlayer + MediaSessionService** (seek, speed, background, lock screen) | Upgraded ✅ |
| Video Idea Studio | Hinglish/English 60s & 6m + Kanban | Native Compose blueprint generator + Room-persisted pipeline + `ACTION_SEND` share receiver | Upgraded ✅ |
| Topics & 9 Agents | JS list | Room-persisted topics + 9 newsroom reporter agents roster | Full Parity ✅ |
| Alerts & Ops Health | JS ledger + ops panel | Clickable deep-link ledger + prefs + source health + dedup audit log | Full Parity ✅ |
| Search | JS filter | Offline-ready Room SQL `LIKE` search overlay | Full Parity ✅ |
| Settings | 7 sections | All 7 native sections + cache size/clear + system notification settings | Full Parity ✅ |
| Notifications & Deep Links | Channel + `noirsignal://story/{id}` | Same channel/group + cold-start & foreground deep-link routing + grouping + API 33+ runtime permission | Full Parity ✅ |
| Background Sync | `JobService` | Hilt `WorkManager` (30m periodic, network-connected + battery-not-low constraints) | Upgraded ✅ |
| Home Screen Widget | `NoirWidgetProvider` | Native `NoirWidgetProvider` preserved with NEXT/PREV/REFRESH + deep links | Full Parity ✅ |
| App Shortcuts | None | Static shortcuts (`Live`, `Briefing`, `Rankings`, `Saved`) | Upgraded ✅ |

## Known Limitations & Honest Notes
1. **Physical Device Testing:** This build was created and verified inside a headless Linux VM without a connected physical Android device or emulator. Automated JUnit + Robolectric unit tests cover domain logic, deduplication, theme resolution, deep-link parsing, Room persistence, and notification tracking; physical-device validation (frame pacing, audio focus transitions, gesture navigation, battery drain, cold-start timing) must still be executed on real hardware before Play Store submission.
2. **Firebase Cloud Messaging (FCM):** The existing NOIR SIGNAL product has no backend server or `google-services.json`. Rather than bundling fake credentials, a clean `PushNotificationBridge` contract is implemented in `NoirNotificationManager.kt`, ready to attach to a real `FirebaseMessagingService` once backend push infrastructure exists.
3. **WebView `localStorage` Migration:** Legacy `SharedPreferences` (`noir_ui_prefs`, `noir_newsroom_bg`, `noir_widget_repo`) are migrated automatically. Data that lived solely inside the old WebView's `localStorage`/`IndexedDB` (e.g., personal bookmarks saved only in the v2.15 browser sandbox) cannot be read natively without a one-time legacy export step; see `docs/AUDIT_AND_ARCHITECTURE.md` for details.
4. **Release Signing:** No production keystore was supplied. Debug APKs use standard debug signing; release APK/AAB are compiled with R8 minification & resource shrinking enabled and accept `NOIR_KEYSTORE_PATH` / `NOIR_KEYSTORE_PASSWORD` / `NOIR_KEY_ALIAS` / `NOIR_KEY_PASSWORD` environment variables for production signing.
5. **External Rate Limits:** GitHub, Hugging Face, DEV.to, and Reddit public endpoints are unauthenticated and subject to upstream rate limits. Cached Room/OkHttp responses keep the app functional offline or during throttling.
