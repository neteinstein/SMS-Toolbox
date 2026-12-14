package com.neteinstein.smsredirect.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFeaturesTest {
    @Test
    fun `every build opens on Messages and ships all five tabs in order`() {
        val expected =
            listOf(LandingScreen.MESSAGES, LandingScreen.REDIRECT, LandingScreen.SCHEDULE, LandingScreen.BACKUP, LandingScreen.RESTORE)

        assertEquals(expected, AppFeatures.GITHUB.availableLandingScreens)
        assertEquals(expected, AppFeatures.PLAY.availableLandingScreens)
        assertEquals(LandingScreen.MESSAGES, LandingScreen.entries.first())
    }

    @Test
    fun `neither build self-updates`() {
        assertFalse(AppFeatures.PLAY.selfUpdate)
        assertFalse(AppFeatures.GITHUB.selfUpdate)
    }

    @Test
    fun `the two builds ship the same features`() {
        assertEquals(AppFeatures.PLAY, AppFeatures.GITHUB)
    }

    @Test
    fun `a build without a tool falls back to Messages`() {
        val features = AppFeatures.PLAY.copy(forwarding = false, scheduling = false)

        assertEquals(LandingScreen.MESSAGES, features.resolveLandingScreen(LandingScreen.REDIRECT))
        assertEquals(LandingScreen.MESSAGES, features.resolveLandingScreen(LandingScreen.SCHEDULE))
        assertEquals(LandingScreen.RESTORE, features.resolveLandingScreen(LandingScreen.RESTORE))
        assertFalse(features.sendsSms)
    }

    @Test
    fun `either tool shows the messaging settings`() {
        assertTrue(AppFeatures.PLAY.copy(forwarding = false).sendsSms)
        assertTrue(AppFeatures.PLAY.copy(scheduling = false).sendsSms)
    }

    @Test
    fun `Perfsentient sharing is available in every build`() {
        assertTrue(AppFeatures.PLAY.scamSignalSharing)
        assertTrue(AppFeatures.GITHUB.scamSignalSharing)
        assertTrue(AppFeatures.ALL.scamSignalSharing)
    }
}
