# Pre-Release AndroidManifest & Security Checklist

- [ ] Confirm `android.permission.INTERNET` is **NOT** present in the merged manifest.
- [ ] Confirm no analytics/ad/crash SDKs exist in `app/build.gradle.kts`.
- [ ] Confirm `DenoiseNotificationListener` declares `android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"`.
- [ ] Confirm `android:allowBackup="false"` (prevents raw notification history from auto-syncing to cloud backups unless user chooses local export).
- [ ] Verify excluded messaging packages are absent from exported JSON during manual test.
- [ ] Test channel deep-link on Samsung One UI with "Manage notification categories for each app" toggled ON.
