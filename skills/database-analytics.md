# Skill: Database Schema & Analytics Queries (Room SQLite)

## Core Entities
1. **`NotificationEntity`** (`notifications` table)
   - `id`: `Long` (autoGenerate = true, PrimaryKey)
   - `sbnKey`: `String` (Android `StatusBarNotification.key`, used to match `onNotificationRemoved`)
   - `packageName`: `String`
   - `appName`: `String`
   - `channelId`: `String?`
   - `channelName`: `String?`
   - `title`: `String?` (stored locally ONLY; never exported)
   - `text`: `String?` (stored locally ONLY; never exported)
   - `timestamp`: `Long` (epoch millis)
   - `hourOfDay`: `Int` (0–23, indexed for fast heatmaps)
   - `dayOfWeek`: `Int` (1–7)
   - `category`: `String` (enum name from `NotificationCategory`)
   - `isProtected`: `Boolean` (OTPs, banks, calls, alarms)
   - `isExcludedFromReport`: `Boolean` (user-excluded messaging/personal apps)
   - `wasOpened`: `Boolean` (default `false`; flipped `true` on `REASON_CLICK`)
   - `wasDismissed`: `Boolean` (default `false`; flipped `true` on `REASON_CANCEL`)
   - `wokeScreen`: `Boolean` (captured via `PowerManager.isInteractive == false` when posted)

2. **`ChannelSnapshotEntity`** (`channel_snapshots` table — for Channel Audit Diff)
   - `packageName`: `String`
   - `channelId`: `String`
   - `channelName`: `String?`
   - `firstSeenAt`: `Long`
   - `lastSeenAt`: `Long`
   - `isMutedByUser`: `Boolean`

## Query Rules
- **Always exclude** `isProtected = 1` AND `isExcludedFromReport = 1` rows from ALL noise audit queries (`Daily`/`Weekly` totals, Peak Noise Heatmap, Top Offenders, Usefulness Score).
- Write aggregations using SQL `GROUP BY` in the DAO—never pull thousands of raw rows into Kotlin memory just to count them.
- Return `Flow<List<...>>` so Compose UI updates automatically as notifications arrive.
- Add database indexes on `timestamp`, `packageName`, `hourOfDay`, and `category`.

## Usefulness Score Formula (0–100, per app/channel)
```text
openRatio = openedCount / max(1, totalCount)
dismissPenalty = dismissedCount / max(1, totalCount)
frequencyFactor = min(1.0, totalCount / 20.0) // penalizes high-volume spammy channels
usefulnessScore = clamp(round((openRatio * 100) - (dismissPenalty * frequencyFactor * 40)), 0, 100)
```
- Score `< 25` with `totalCount >= 5` → Flag as **"Suggested: Turn Off"**.
