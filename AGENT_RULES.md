# Denoise — Agent Rules & Architecture Constraints

## 1. Project Identity & Mission
- **App Name:** Denoise
- **Repository Status:** Currently **Private / Closed Source**, architected cleanly to be **Open Sourced on GitHub** later without refactoring.
- **Core Purpose:** A minimal, privacy-first, offline Android utility that logs incoming notifications locally, categorizes noise vs. protected alerts, generates **Daily & Weekly Audit Reports** (peak hours, frequency, engagement/open ratio, usefulness score), and deep-links users directly to Android's native **Notification Channel Settings** to turn off noisy channels.
- **Monetization:** None. No ads, no paywalls, no tracking. Built purely to help users reclaim focus and reduce clutter.

---

## 2. Hard Privacy & Permission Rules (NEVER VIOLATE)
1. **NO `INTERNET` permission:**
   - NEVER add `<uses-permission android:name="android.permission.INTERNET" />` to `AndroidManifest.xml`.
   - All logging, classification, analytics, and reporting must run 100% offline on-device.
2. **NO third-party telemetry, ads, or analytics SDKs:**
   - Do not add Firebase, AdMob, Sentry, Mixpanel, or any remote logging libraries.
3. **Protected Categories (Always Excluded from Noise Stats):**
   - OTPs & 2FA (`CATEGORY_OTP` on Android 16+, or redacted sensitive alerts on Android 15+)
   - Bank / UPI / Financial Transaction alerts
   - Incoming Calls (`CATEGORY_CALL`), Alarms, and critical System alerts
   - Protected notifications MUST NOT count toward daily/weekly noise totals, peak-time heatmaps, or "Turn Off" suggestions.
4. **Messaging / Personal App Exclusion List:**
   - Pre-seed common messaging apps (`com.whatsapp`, `org.telegram.messenger`, `com.instagram.android`, `com.google.android.apps.messaging`, etc.) plus auto-detect any notification flagged with `CATEGORY_MESSAGE` or `CATEGORY_CALL`.
   - Excluded apps MUST be **hard-stripped** before generating any opt-in anonymized JSON export. Not even their package name, channel ID, or timestamp may appear in the exported file.
5. **Anonymized Dataset Export Only:**
   - NEVER include notification `title`, `text`, personal names, phone numbers, OTP codes, or message body in exported data.
   - Export metadata only (`device_brand`, `android_version`, `package_name`, `channel_id`, `hour_of_day`, `day_of_week`, `category`, `was_opened`, `woke_screen`).
   - Always show the user a live preview of the exact JSON before they choose to copy or save it.

---

## 3. Technical Stack & Standards
- **Language:** Kotlin (strict null safety, Coroutines + `Flow` for async work).
- **UI Framework:** Jetpack Compose + Material 3.
- **Persistence:** Room (SQLite) for local history, channel snapshots, and analytics aggregations.
- **Preferences:** Jetpack DataStore (Preferences) for user toggles, exclusion lists, and theme settings.
- **Min SDK:** 26 (Android 8.0 Oreo — required for Notification Channels).
- **Target / Compile SDK:** Latest stable (35 or 36).
- **Architecture Pattern:** Unidirectional Data Flow (MVVM with `StateFlow` in ViewModels), clean 4-layer package structure:
  ```text
  app/src/main/java/com/am17/denoise/
  ├── data/          # Room entities, DAOs, AppDatabase, DataStore preferences, repositories
  ├── service/       # DenoiseNotificationListener, channel metadata reader, wake-up check
  ├── classifier/    # Pure, deterministic offline keyword & frequency rules (no LLM, no network)
  └── ui/            # Flexible theme tokens, Compose screens (Audit, Vault, Data/Privacy, Onboarding)
  ```
- **Minimal Dependencies Rule:** Do not introduce heavy third-party libraries (e.g., Dagger/Hilt, Retrofit, OkHttp, ML kits) unless explicitly approved by the project owner. Manual DI or a simple `AppContainer` is preferred for v1.

---

## 4. OS & UX Rules
- **Prefer Native OS Blocking:** In v1, do NOT silently intercept/cancel notifications in the background as the primary mechanism. Always guide users to the native Android toggle via `Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS` (with fallback to `Settings.ACTION_APP_NOTIFICATION_SETTINGS`).
- **Samsung One UI Tip:** During onboarding, include a clear, concise hint telling Samsung users to enable **"Manage notification categories for each app"** in *Settings → Notifications → Advanced settings* so channel deep-links open directly to individual switches.
- **Zero Nagging:** Denoise MUST NOT spam the user with daily reminder notifications. All reports are pulled on demand when the user opens the app (an optional weekly summary may be added later, OFF by default).

---

## 5. Flexible Design Mandate
- Never hardcode hex colors, font sizes, corner radii, or spacing directly inside Compose screen files.
- Always read from `DenoiseTheme` / `MaterialTheme.colorScheme` / `MaterialTheme.typography` / `DenoiseSpacing` defined in `ui/theme/` (see `DESIGN_SYSTEM_FLEX.md`).
- This ensures the entire visual identity can be updated, re-themed, or restyled later without refactoring screen logic.

---

## 6. Milestone Workflow (Build Strictly in Order)
- **v0.1 — Silent Logger:** `NotificationEntity`, `NotificationDao`, `DenoiseNotificationListener`, and a basic Vault list + permission prompt.
- **v0.2 — Classifier & Exclusions:** Pure Kotlin `classifier/`, Protected categories (OTP/Bank/Calls), Messaging app exclusions, `was_opened` & `woke_screen` tracking.
- **v0.3 — Audit Reports & Channel Jumps:** Daily & Weekly Audit screens, hourly Peak Noise heatmap, Usefulness Score, and one-tap jump to Android Notification Channel Settings.
- **v0.4 — Anonymized JSON Exporter:** Privacy preview screen, hard-stripping of excluded apps & text, copy/save JSON.
- **v0.5 (Optional Polish):** Before/After "Calm Score", Channel Audit Diff (detecting new channels added by app updates), and Quick Recover filter.

## 7. Agent Communication & Safety Rules
- Ask before modifying `AndroidManifest.xml` permissions or adding new Gradle dependencies.
- Keep commits and generated files clean, commented, and ready for future open-source contributors.
- Never write placeholder/fake analytics data into production repositories; isolate mock previews strictly inside `@Preview` functions.
- **Minimal-Edit & Low-Token Rule:** Only read, create, or modify files strictly required for the user's explicit request. Do not refactor, touch, or alter unrelated files, code, or design elements unless explicitly asked. Keep responses and token/credit usage as low as possible.
