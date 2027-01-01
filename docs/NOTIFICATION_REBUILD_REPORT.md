# NOIR SIGNAL — Native Android Notification System Rebuild (v3.2.0)

## 1. Root-Cause Audit Report
Inspection of the legacy v2.15 APK and v3.0/v3.1 native build identified these concrete defects:
1. **Wrong Status-Bar Icon:** `ic_noir_signal_notif.xml` contained a generic split-circle/dot radar glyph instead of the actual **NOIR SIGNAL emblem** (square frame + 4-point star).
2. **Missing Expanded Branding:** Notifications did not attach a full-colour NOIR SIGNAL large icon (`noir_notif_brand_large.png`).
3. **Insufficient Notification Channels:** Only 2 channels existed (`noir_signal_alerts`, `noir_briefing_media`), missing dedicated user-manageable channels for **Breaking Intelligence**, **AI & Technology Updates**, **Daily Briefing**, and **System Updates**.
4. **No Actionable Notification Buttons:** Alerts carried no `Open`, `Save`, or `Mark Read` actions, and had no `BroadcastReceiver` to persist actions while the app UI was closed.
5. **Cold-Start Deep-Link Race & Infinite Spinner:** `ArticleViewModel` did not await `repo.ensureSeeded()` before looking up a notification's `storyId`, and `ArticleDetailScreen` spun forever if a story was expired or missing instead of presenting a fallback screen.
6. **No Back-Stack Synthesis or Duplicate-Intent Guard:** Tapping a notification used a plain `PendingIntent.getActivity` without `TaskStackBuilder` and `MainActivity` did not deduplicate repeated intents carrying the same notification key.
7. **Generic In-App Unread Dot:** `NoirTopBar` rendered a plain crimson circle instead of a miniature **NOIR SIGNAL emblem**.
8. **Incomplete Inbox & Preferences:** `AlertsScreen` lacked category filters, per-item mark-read/delete controls, source/thumbnail metadata, and sound/vibration/preview/daily-briefing toggles plus direct Android channel settings shortcuts.

## 2. Rebuilt Native Architecture
- **Icon Assets:**
  - `res/drawable/ic_noir_signal_notif.xml`: Dedicated monochrome white-on-transparent NOIR SIGNAL geometric emblem (outer frame + 4-point star, simplified for 24dp status-bar clarity, zero gradients/shadows).
  - `res/drawable-nodpi/noir_notif_brand_large.png`: 256×256 supersampled anti-aliased full-colour Obsidian (`#101114`) + Antique Gold (`#C6A15B`) brand mark for expanded notifications.
- **4 Purpose-Built Channels:**
  - `noir_breaking_intelligence` (`IMPORTANCE_HIGH`)
  - `noir_ai_tech_updates` (`IMPORTANCE_DEFAULT`)
  - `noir_daily_briefing` (`IMPORTANCE_DEFAULT`)
  - `noir_system_updates` (`IMPORTANCE_LOW`)
- **Action Receiver:** `NoirNotificationActionReceiver` (`BroadcastReceiver` using Hilt `EntryPoint`) executes `Save` and `Mark Read` directly against Room DB even when the app is closed, then cancels the OS notification cleanly.
- **Payload & Validation:** `NotificationPayloadParser` validates `notification_id`, `story_id`, `story_type`, `title`, `summary`, `source`, `published_at`, `category`, `deep_link`, `image_url`, strips insecure `http://` links/images, rejects expired items, and routes to the right channel.
- **Room v1 → v2 Non-Destructive Migration:** Added `source`, `storyType`, `publishedAt`, `deepLink`, `imageUrl`, and `expiresAt` columns via `ALTER TABLE` preserving all existing stories, notes, topics, and alerts.
- **FCM Integration Status:** The existing NOIR SIGNAL product has **no backend push server or `google-services.json`**. `PushNotificationBridge.onRemoteDataMessage(data)` provides a zero-friction drop-in hook for `FirebaseMessagingService` once a backend sender is configured.

## 3. Verification & Honest Device Testing Note
- **Automated Tests:** 17/17 JUnit + Robolectric tests passing (including `NotificationSystemTest` validating payload parsing, security sanitization, expiry rejection, and 4-channel routing).
- **Physical Device Notice:** This environment is a headless Linux VM without an attached Android device or emulator; status-bar rendering across dark/light OEM notification shades, cold-start/process-death taps, and vibration/sound behavior should be verified directly on your Android phone after installing `v3.2.0`.
