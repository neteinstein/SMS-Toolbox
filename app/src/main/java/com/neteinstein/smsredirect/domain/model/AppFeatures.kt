package com.neteinstein.smsredirect.domain.model

/**
 * Which features this build ships. The two distributions share one codebase, one
 * `applicationId` and one signing key, and differ only in how the tools get SMS access:
 *
 * - **play** (Google Play): every feature. SMS permissions come after the default SMS role is
 *   offered (Play's "Default SMS handler" policy).
 * - **github** (APK attached to each GitHub release, also uploadable to Play's internal track for
 *   testers): every feature. Automate, Schedule and Backup ask for their SMS permissions directly,
 *   without offering the role first.
 *
 * Neither build self-updates. [selfUpdate] and the update code in `main` remain for a build that
 * might want it again; no flavor turns it on.
 *
 * Messages, Backup and Restore are in every build. The instance comes from the flavor's
 * `DistributionModule`; nothing else should read `BuildConfig.FLAVOR` to decide behaviour.
 */
data class AppFeatures(
    val forwarding: Boolean,
    val scheduling: Boolean,
    val selfUpdate: Boolean,
    /**
     * Whether Automate, Schedule and Backup ask for their SMS permissions directly, without
     * offering the default SMS role first. Never in the Play build: an app declaring the
     * "Default SMS handler" use case must hold the role before asking for SMS permissions.
     */
    val smsPermissionsWithoutRole: Boolean,
    /**
     * Opt-in sharing of scam-warning metadata with Perfsentient (see `ScamSignalsContract`).
     * Off in every build for now: no consent dialog, no Settings switch, nothing recorded, and the
     * `ScamSignalsProvider` is disabled in the manifest. Turn both back on together.
     */
    val scamSignalSharing: Boolean = false,
) {
    /** Whether Redirect or Schedule exist, i.e. whether their settings are shown. */
    val sendsSms: Boolean get() = forwarding || scheduling

    /** The landing screen to actually open, falling back to Messages when [requested] is not shipped. */
    fun resolveLandingScreen(requested: LandingScreen): LandingScreen =
        when (requested) {
            LandingScreen.MESSAGES, LandingScreen.BACKUP, LandingScreen.RESTORE -> requested
            LandingScreen.REDIRECT -> if (forwarding) requested else LandingScreen.MESSAGES
            LandingScreen.SCHEDULE -> if (scheduling) requested else LandingScreen.MESSAGES
        }

    /** The landing screens a user can pick from, in tab order. */
    val availableLandingScreens: List<LandingScreen>
        get() = LandingScreen.entries.filter { resolveLandingScreen(it) == it }

    companion object {
        val ALL = AppFeatures(forwarding = true, scheduling = true, selfUpdate = true, smsPermissionsWithoutRole = true)
        val GITHUB = ALL.copy(selfUpdate = false)
        val PLAY = GITHUB.copy(smsPermissionsWithoutRole = false)
    }
}
