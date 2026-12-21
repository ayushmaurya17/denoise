package com.am17.denoise.classifier

/**
 * Pre-seeded default messaging/social packages excluded from Noise Reports
 * and hard-stripped from Anonymized JSON exports.
 *
 * Mirrors `templates/excluded_packages.json`. Kept in pure Kotlin so the classifier
 * remains Context-free and unit-testable with JUnit.
 */
object ExcludedPackages {
    val DEFAULT_EXCLUDED_MESSAGING_PACKAGES: Set<String> = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "com.instagram.android",
        "com.instagram.barcelona",       // Threads
        "com.twitter.android",           // X (Twitter)
        "com.facebook.katana",           // Facebook
        "com.facebook.orca",             // Messenger
        "com.linkedin.android",          // LinkedIn
        "io.peerlist.app",               // Peerlist
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.snapchat.android",
        "com.discord",
        "org.thoughtcrime.securesms"     // Signal
    )

    fun isExcluded(
        packageName: String,
        excludedPackages: Set<String> = DEFAULT_EXCLUDED_MESSAGING_PACKAGES
    ): Boolean = packageName in excludedPackages
}
