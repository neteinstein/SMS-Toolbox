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
    fun `the two builds differ only in SMS access without the role`() {
        assertEquals(AppFeatures.GITHUB, AppFeatures.PLAY.copy(smsPermissionsWithoutRole = true))
    }

    @Test
    fun `the Play build never asks for SMS permissions without offering the role`() {
        assertFalse(AppFeatures.PLAY.smsPermissionsWithoutRole)
        assertTrue(AppFeatures.GITHUB.smsPermissionsWithoutRole)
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
    fun `Perfsentient sharing is off in every build`() {
        assertFalse(AppFeatures.PLAY.scamSignalSharing)
        assertFalse(AppFeatures.GITHUB.scamSignalSharing)
        assertFalse(AppFeatures.ALL.scamSignalSharing)
    }
}
