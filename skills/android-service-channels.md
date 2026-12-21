# Skill: NotificationListenerService & Native Channel Deep-Links

## 1. Service Lifecycle (`DenoiseNotificationListener`)
- Extend `NotificationListenerService`.
- In `onNotificationPosted(sbn)`:
  - Skip ongoing persistent notifications (`sbn.isOngoing`) unless explicitly requested (prevents logging music progress bars/charging icons every second).
  - Read `sbn.notification.channelId`, `sbn.notification.category`, `EXTRA_TITLE`, `EXTRA_TEXT`.
  - Detect screen wake state: `val pm = getSystemService(PowerManager::class.java); val wokeScreen = !pm.isInteractive`.
  - Run classifier off the main thread (`CoroutineScope(Dispatchers.IO)`) and insert into Room DB.
- In `onNotificationRemoved(sbn, rankingMap, reason)`:
  - If `reason == REASON_CLICK` → update matching DB row `wasOpened = true`.
  - If `reason == REASON_CANCEL` or `REASON_CANCEL_ALL` → update matching DB row `wasDismissed = true`.

## 2. Permission Helper
- Check enabled status using `NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)`.
- Open permission screen with `Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)`.

## 3. Native Notification Channel Deep-Link
```kotlin
fun openChannelSettings(context: Context, packageName: String, channelId: String?) {
    val intent = if (!channelId.isNullOrBlank()) {
        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
        }
    } else {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
    }
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
```
