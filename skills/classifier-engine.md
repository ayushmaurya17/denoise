# Skill: Offline Notification Classifier Engine

## Design Constraints
- Lives strictly inside `classifier/` as **pure Kotlin functions** (zero Android Context dependency where possible, zero network, zero LLM calls).
- 100% deterministic and unit-testable with JUnit.

## Categories (`enum class NotificationCategory`)
- `PROTECTED_OTP` — OTPs, 2FA codes, Android 15+ redacted sensitive content
- `PROTECTED_FINANCE` — Bank debits/credits, UPI alerts, transaction alerts
- `PROTECTED_CALL_ALARM` — Calls, alarms, timers
- `PROTECTED_MESSAGE` — Personal chat/messaging apps (`CATEGORY_MESSAGE` or excluded package list)
- `DEAL_OFFER` — Sales, discounts, coupons, cashback, limited-time offers
- `PROMO_SPAM` — Promotional/marketing nudges, re-engagement spam
- `REPETITIVE` — Same package + channel + similar title firing >= 3 times in 24h
- `SYSTEM_INFO` — OS updates, downloads, battery/utility statuses
- `OTHER` — Uncategorized

## Strict Evaluation Priority Order
1. **Excluded Package Check FIRST:** If `packageName` is in the user's excluded messaging list → `PROTECTED_MESSAGE` (`isProtected = true`, `isExcludedFromReport = true`).
2. **OS Category Check:**
   - `CATEGORY_OTP` (Android 16+) or redacted OTP text (`"sensitive notification content hidden"`) → `PROTECTED_OTP`.
   - `CATEGORY_CALL` / `CATEGORY_ALARM` → `PROTECTED_CALL_ALARM`.
   - `CATEGORY_MESSAGE` → `PROTECTED_MESSAGE`.
3. **Finance/UPI Check:** Match keywords like `debited`, `credited`, `upi`, `transaction`, `otp`, `verification code`, `a/c`, `txn`.
4. **Deal/Offer Check:** Match keywords like `off`, `sale`, `deal`, `cashback`, `coupon`, `flat`, `discount`, `%`, `voucher`, `loot`, `free delivery`.
5. **Repetitive Check:** Query/pass recent count from same `packageName` + `channelId` within 24h; if `>= 3` and not protected → `REPETITIVE`.
6. **Fallback:** `PROMO_SPAM` (if known promo channel keywords like `promo`, `marketing`, `offer`) or `OTHER`.
