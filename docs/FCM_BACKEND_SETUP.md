# NOIR SIGNAL — FCM v1 Server Push Setup Guide

## Current Honest Status (v3.3.0)

NOIR SIGNAL **does NOT currently have a Firebase project, `google-services.json`, or backend push server**.

- **What works locally today:**
  - All 4 native Android notification channels (`noir_breaking_intelligence`, `noir_ai_tech_updates`, `noir_daily_briefing`, `noir_system_updates`).
  - Monochrome white-on-transparent status-bar emblem (`ic_noir_signal_notif.xml`) and 256×256 Obsidian/Gold expanded icon (`noir_notif_brand_large.png`).
  - `BigTextStyle` expanded alerts with **Open / Save / Mark Read** native actions (`NoirNotificationActionReceiver`).
  - Exact-story cold-start / background / foreground deep-link routing (`noirsignal://story/{storyId}`) via `TaskStackBuilder` with duplicate-intent guard and `Story Unavailable` fallback.
  - Periodic background HTTPS polling via `WorkManager` (`NewsroomSyncWorker`, every 30 min when enabled and unconstrained by Doze/OEM battery savers).
  - Live **Push & System Diagnostics** panel + **Send Test Alert** button inside **Alerts**.
- **What is NOT active until Firebase is connected:**
  - True server-to-device push delivery when the app is killed, backgrounded, or Doze-idle.

Never embed Firebase service-account JSON keys or private server credentials inside the Android APK.

---

## Step 1 — Create Firebase Project & Add `google-services.json`

1. Open the Firebase Console and create/select a project.
2. Register Android app with package name **`com.aioutofbox.radar`**.
3. Download **`google-services.json`** and place it at:
   `app/google-services.json` (git-ignored).
4. Add the Google Services Gradle plugin and Firebase Messaging BoM to `gradle/libs.versions.toml` and `app/build.gradle.kts`:

```kotlin
// root build.gradle.kts
alias(libs.plugins.google.services) apply false

// app/build.gradle.kts
plugins {
    id("com.google.gms.google-services")
}
dependencies {
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-messaging-ktx")
}
```

---

## Step 2 — Wire `FirebaseMessagingService` to Existing `PushNotificationBridge`

NOIR SIGNAL already exposes `PushNotificationBridge.onRemoteDataMessage(data: Map<String, String>)` inside `NoirNotificationManager.kt`. Add:

```kotlin
@AndroidEntryPoint
class NoirFirebaseMessagingService : FirebaseMessagingService() {

    @Inject lateinit var pushBridge: PushNotificationBridge

    override fun onNewToken(token: String) {
        // Send token securely over HTTPS to your backend device registry
        // (never log full FCM tokens in production builds)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        if (message.data.isNotEmpty()) {
            pushBridge.onRemoteDataMessage(message.data)
        }
    }
}
```

Register inside `AndroidManifest.xml`:

```xml
<service
    android:name=".platform.notification.NoirFirebaseMessagingService"
    android:exported="false">
    <intent-filter>
        <action android:name="com.google.firebase.MESSAGING_EVENT" />
    </intent-filter>
</service>
```

---

## Step 3 — Send Data-Only Payloads via FCM HTTP v1 API (Backend)

Always send **data-only** messages so Android invokes `onMessageReceived()` in foreground, background, and killed states and NOIR SIGNAL renders its custom branded layout & exact-story deep link:

```js
// Node.js backend (firebase-admin) — NEVER ship inside APK
import admin from "firebase-admin";

admin.initializeApp({
  credential: admin.credential.applicationDefault(), // GOOGLE_APPLICATION_CREDENTIALS
});

export async function pushStoryAlert(fcmToken, story) {
  return admin.messaging().send({
    token: fcmToken,
    android: {
      priority: story.breaking ? "high" : "normal",
      ttl: 6 * 3600 * 1000,
    },
    data: {
      notification_id: `ntf-${story.id}-${Date.now()}`,
      story_id: String(story.id),
      story_type: story.source === "papers" ? "paper"
        : story.source === "github" ? "repository"
        : story.source === "huggingface" ? "model" : "article",
      title: String(story.title).slice(0, 120),
      summary: String(story.summary || "").slice(0, 220),
      source: String(story.publisher || "NOIR SIGNAL"),
      published_at: String(story.date || ""),
      category: story.breaking ? "breaking" : story.source,
      deep_link: `noirsignal://story/${encodeURIComponent(story.id)}`,
      image_url: String(story.poster || ""),
    },
  });
}
```

---

## Step 4 — Security & Device-Specific Restrictions

- Validate payload fields (already enforced by `NotificationPayloadParser`).
- Prune expired/unregistered tokens when FCM returns `UNREGISTERED` / `INVALID_ARGUMENT`.
- Do **not** include secrets, API keys, or user PII in push payloads.
- Document OEM battery savers (Xiaomi MIUI/HyperOS, Oppo/Realme ColorOS, Vivo FuntouchOS, OnePlus OxygenOS, Samsung Deep Sleeping Apps) — even valid high-priority FCM messages can be delayed if the user enables aggressive vendor battery killing or denies `POST_NOTIFICATIONS`.

---

## Step 5 — Device Verification Checklist

1. Foreground app open → alert arrives, opens exact story.
2. App backgrounded → alert arrives, opens exact story, back returns to Home.
3. App force-stopped/swiped away → cold-start alert opens exact story.
4. Device locked → lockscreen visibility respects user preview preference.
5. Permission denied → diagnostics shows `BLOCKED_PERMISSION`.
6. Token rotation (`onNewToken`) → backend updates token without duplicate registration.
7. Duplicate payload → same `notification_id` / `story_id` suppressed cleanly.
