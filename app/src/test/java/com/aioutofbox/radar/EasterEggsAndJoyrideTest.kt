package com.aioutofbox.radar

import com.aioutofbox.radar.presentation.components.DockCipherTracker
import com.aioutofbox.radar.presentation.components.isNightOwlHour
import com.aioutofbox.radar.presentation.theme.JoyridePalette
import com.aioutofbox.radar.presentation.theme.NoirObsidianPalette
import com.aioutofbox.radar.presentation.theme.NoirThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EasterEggsAndJoyrideTest {

    @Test
    fun dockCipherUnlocksOnExactSequenceWithinWindow() {
        val tracker = DockCipherTracker(windowMs = 4_000L)
        assertFalse(tracker.onTabTap(3, 1_000L)) // Saved
        assertFalse(tracker.onTabTap(1, 1_800L)) // Live
        assertFalse(tracker.onTabTap(2, 2_500L)) // Rankings
        assertTrue(tracker.onTabTap(0, 3_200L))  // Home -> unlocked!

        // Resets cleanly after unlock
        assertFalse(tracker.onTabTap(0, 3_500L))
    }

    @Test
    fun dockCipherRejectsWrongOrderAndExpiredWindow() {
        val tracker = DockCipherTracker(windowMs = 4_000L)
        assertFalse(tracker.onTabTap(3, 1_000L))
        assertFalse(tracker.onTabTap(2, 1_500L)) // wrong step resets
        assertFalse(tracker.onTabTap(3, 2_000L)) // restarting with Saved works
        assertFalse(tracker.onTabTap(1, 2_600L))
        assertFalse(tracker.onTabTap(2, 3_100L))
        // Window expired (>4000ms after first tap at 2000ms)
        assertFalse(tracker.onTabTap(0, 6_500L))
    }

    @Test
    fun nightOwlMatchesOnlyMidnightThrough359AM() {
        assertTrue(isNightOwlHour(0))
        assertTrue(isNightOwlHour(1))
        assertTrue(isNightOwlHour(2))
        assertTrue(isNightOwlHour(3))
        for (h in 4..23) {
            assertFalse("Hour $h should not be Night Owl hour", isNightOwlHour(h))
        }
    }

    @Test
    fun joyrideNightDrivePaletteHasDistinctCharacter() {
        assertTrue(JoyridePalette.isChromatic)
        assertEquals("Night Drive", NoirThemeId.JOYRIDE.badge)
        assertNotEquals(NoirObsidianPalette.bgApp, JoyridePalette.bgApp)
        assertNotEquals(NoirObsidianPalette.accentPrimary, JoyridePalette.accentPrimary)
        assertEquals(0f, JoyridePalette.dockTokens.shellShadow.alpha, 0.001f)
    }
}
