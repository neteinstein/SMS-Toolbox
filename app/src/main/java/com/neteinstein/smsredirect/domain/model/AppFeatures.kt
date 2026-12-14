package com.neteinstein.smsredirect.domain.model

/**
 * Which features this build ships. The two distributions share one codebase, one
 * `applicationId` and one signing key, and ship the same features:
 *
 * - **play** (Google Play).
 * - **github** (APK attached to each GitHub release, also uploadable to Play's internal track for
 *   testers).
 *
 * In both, SMS permissions are only ever requested together with the default SMS role (Play's
 * "Default SMS handler" policy). Without the role the app never asks for them; Automate, Schedule
 * and Backup still run if the user grants them in the app's settings.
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
     * Opt-in sharing of scam-warning metadata with Perfsentient (see `ScamSignalsContract`).
     * On in every build; the user still has to opt in (off by default), from Settings or the
     * Perfsentient consent dialog. Turning it off here would hide the switch and the consent
     * dialog and record nothing; the `ScamSignalsProvider` must then be disabled in the manifest
     * too: change both together.
     */
    val scamSignalSharing: Boolean = true,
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
        val ALL = AppFeatures(forwarding = true, scheduling = true, selfUpdate = true)
        val GITHUB = ALL.copy(selfUpdate = false)
        val PLAY = GITHUB
    }
}
