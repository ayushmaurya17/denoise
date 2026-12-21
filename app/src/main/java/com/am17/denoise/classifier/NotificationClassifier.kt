package com.am17.denoise.classifier

/**
 * Immutable output produced by [NotificationClassifier.classify].
 */
data class ClassificationResult(
    val category: NotificationCategory,
    val isProtected: Boolean,
    val isExcludedFromReport: Boolean
)

/**
 * Pure, deterministic offline notification classifier.
 *
 * Zero Android Context dependency, zero network calls, zero LLM calls.
 * Evaluation follows the strict priority order defined in `skills/classifier-engine.md`:
 *  1. Excluded messaging package list
 *  2. OS notification category (and redacted OTP content)
 *  3. OTP / Finance / UPI keywords
 *  4. Deal / Offer keywords
 *  5. Repetitive channel burst (>= 3 in 24h)
 *  6. Promo channel fallback / System info / OTHER
 */
object NotificationClassifier {

    // Android Notification.CATEGORY_* string values kept as constants
    // so this file stays 100% pure Kotlin and JUnit-testable.
    private const val OS_CATEGORY_OTP = "otp"
    private const val OS_CATEGORY_CALL = "call"
    private const val OS_CATEGORY_ALARM = "alarm"
    private const val OS_CATEGORY_MESSAGE = "msg"
    private const val OS_CATEGORY_SYS = "sys"
    private const val OS_CATEGORY_STATUS = "status"

    private const val REDACTED_OTP_TEXT = "sensitive notification content hidden"
    private const val REPETITIVE_THRESHOLD = 3

    private val otpKeywordRegex = Regex(
        pattern = """\b(otp|verification code|one[- ]?time password|2fa|auth(?:entication)? code)\b""",
        option = RegexOption.IGNORE_CASE
    )

    private val financeKeywordRegex = Regex(
        pattern = """\b(debited|credited|upi|transaction|txn|a/c)\b""",
        option = RegexOption.IGNORE_CASE
    )

    private val dealWordRegex = Regex(
        pattern = """\b(off|sale|deal|flat|loot)\b""",
        option = RegexOption.IGNORE_CASE
    )

    private val dealSubstrings = listOf(
        "cashback",
        "coupon",
        "discount",
        "%",
        "voucher",
        "free delivery"
    )

    private val promoChannelKeywords = listOf(
        "promo",
        "marketing",
        "offer",
        "newsletter",
        "campaign"
    )

    fun classify(
        packageName: String,
        osCategory: String?,
        channelId: String?,
        channelName: String?,
        title: String?,
        text: String?,
        recentSameChannelCount: Int = 0,
        excludedPackages: Set<String> = ExcludedPackages.DEFAULT_EXCLUDED_MESSAGING_PACKAGES
    ): ClassificationResult {
        // 1. Excluded Package Check FIRST
        if (ExcludedPackages.isExcluded(packageName, excludedPackages)) {
            return ClassificationResult(
                category = NotificationCategory.PROTECTED_MESSAGE,
                isProtected = true,
                isExcludedFromReport = true
            )
        }

        val combinedText = buildString {
            if (!title.isNullOrBlank()) append(title).append(' ')
            if (!text.isNullOrBlank()) append(text)
        }.trim()
        val combinedLower = combinedText.lowercase()
        val normalizedOsCategory = osCategory?.lowercase()

        // 2. OS Category Check (plus Android 15+ redacted OTP detection)
        if (normalizedOsCategory == OS_CATEGORY_OTP || combinedLower.contains(REDACTED_OTP_TEXT)) {
            return ClassificationResult(
                category = NotificationCategory.PROTECTED_OTP,
                isProtected = true,
                isExcludedFromReport = false
            )
        }

        if (normalizedOsCategory == OS_CATEGORY_CALL || normalizedOsCategory == OS_CATEGORY_ALARM) {
            return ClassificationResult(
                category = NotificationCategory.PROTECTED_CALL_ALARM,
                isProtected = true,
                isExcludedFromReport = false
            )
        }

        if (normalizedOsCategory == OS_CATEGORY_MESSAGE) {
            return ClassificationResult(
                category = NotificationCategory.PROTECTED_MESSAGE,
                isProtected = true,
                isExcludedFromReport = true
            )
        }

        // 3. OTP / Finance / UPI Keyword Check
        if (combinedText.isNotEmpty()) {
            if (otpKeywordRegex.containsMatchIn(combinedText)) {
                return ClassificationResult(
                    category = NotificationCategory.PROTECTED_OTP,
                    isProtected = true,
                    isExcludedFromReport = false
                )
            }
            if (financeKeywordRegex.containsMatchIn(combinedText)) {
                return ClassificationResult(
                    category = NotificationCategory.PROTECTED_FINANCE,
                    isProtected = true,
                    isExcludedFromReport = false
                )
            }
        }

        // 4. Deal / Offer Keyword Check
        if (combinedText.isNotEmpty() && isDealOrOffer(combinedText, combinedLower)) {
            return ClassificationResult(
                category = NotificationCategory.DEAL_OFFER,
                isProtected = false,
                isExcludedFromReport = false
            )
        }

        // 5. Repetitive Check (same package + channel firing >= 3 times in 24h)
        if (recentSameChannelCount >= REPETITIVE_THRESHOLD) {
            return ClassificationResult(
                category = NotificationCategory.REPETITIVE,
                isProtected = false,
                isExcludedFromReport = false
            )
        }

        // 6. Fallback: promo channel keywords -> system info -> OTHER
        val channelMeta = "${channelId.orEmpty()} ${channelName.orEmpty()}".lowercase()
        if (promoChannelKeywords.any { channelMeta.contains(it) }) {
            return ClassificationResult(
                category = NotificationCategory.PROMO_SPAM,
                isProtected = false,
                isExcludedFromReport = false
            )
        }

        if (normalizedOsCategory == OS_CATEGORY_SYS || normalizedOsCategory == OS_CATEGORY_STATUS) {
            return ClassificationResult(
                category = NotificationCategory.SYSTEM_INFO,
                isProtected = false,
                isExcludedFromReport = false
            )
        }

        return ClassificationResult(
            category = NotificationCategory.OTHER,
            isProtected = false,
            isExcludedFromReport = false
        )
    }

    private fun isDealOrOffer(combinedText: String, combinedLower: String): Boolean {
        return dealWordRegex.containsMatchIn(combinedText) ||
            dealSubstrings.any { combinedLower.contains(it) }
    }
}
