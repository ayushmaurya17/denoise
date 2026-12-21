package com.am17.denoise.classifier

/**
 * Deterministic notification categories stored in [com.am17.denoise.data.NotificationEntity.category].
 *
 * Mirrors `skills/classifier-engine.md` and has zero Android framework dependencies.
 */
enum class NotificationCategory {
    PROTECTED_OTP,
    PROTECTED_FINANCE,
    PROTECTED_CALL_ALARM,
    PROTECTED_MESSAGE,
    DEAL_OFFER,
    PROMO_SPAM,
    REPETITIVE,
    SYSTEM_INFO,
    OTHER
}
