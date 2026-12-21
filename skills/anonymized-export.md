# Skill: Opt-In Anonymized Dataset Exporter

## Purpose
Allows users who explicitly opt in to export an anonymized JSON file of notification metadata to help build an open-source research dataset of app notification patterns—without ever breaking Denoise's 100% offline guarantee.

## Mandatory Sanitization Pipeline
1. **Filter out excluded packages:** Drop ANY row where `isExcludedFromReport == true`, `isProtected == true`, or `packageName` is in the Excluded Messaging Apps list.
2. **Strip all human text:** Never read or serialize `title`, `text`, `subText`, or `sbnKey`.
3. **Output Schema (JSON Array):**
```json
[
  {
    "device_brand": "samsung",
    "android_sdk": 35,
    "package_name": "in.swiggy.android",
    "channel_id": "promos_offers",
    "hour_of_day": 19,
    "day_of_week": 5,
    "category": "DEAL_OFFER",
    "was_opened": false,
    "woke_screen": true
  }
]
```
4. **Preview Before Share:** Always render the generated JSON string in a scrollable read-only preview before offering **Copy to Clipboard** or **Save File (Storage Access Framework `ACTION_CREATE_DOCUMENT`)**.
