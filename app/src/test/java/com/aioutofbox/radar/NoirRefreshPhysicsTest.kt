package com.aioutofbox.radar

import com.aioutofbox.radar.presentation.components.NoirRefreshPhysics
import com.aioutofbox.radar.presentation.components.RefreshPhase
import com.aioutofbox.radar.presentation.theme.NoirThemeId
import com.aioutofbox.radar.presentation.theme.paletteForTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoirRefreshPhysicsTest {

    private val threshold = 200f

    @Test
    fun `short pull tracks progress proportionally and does not trigger`() {
        val offset = NoirRefreshPhysics.applyPullDelta(0f, 120f, threshold)
        assertEquals(60f, offset, 0.01f)
        assertEquals(0.30f, NoirRefreshPhysics.progress(offset, threshold), 0.01f)
        assertEquals(RefreshPhase.PULLING, NoirRefreshPhysics.dragPhase(offset, threshold))
        assertFalse(NoirRefreshPhysics.shouldTriggerOnRelease(offset, threshold, alreadyRefreshing = false))
    }

    @Test
    fun `long pull crosses threshold, clamps safely, and triggers once`() {
        val offset = NoirRefreshPhysics.applyPullDelta(0f, 900f, threshold)
        assertEquals(threshold * NoirRefreshPhysics.MAX_PULL_MULTIPLIER, offset, 0.01f)
        assertEquals(1.0f, NoirRefreshPhysics.progress(offset, threshold), 0.001f)
        assertEquals(RefreshPhase.READY, NoirRefreshPhysics.dragPhase(offset, threshold))
        assertTrue(NoirRefreshPhysics.shouldTriggerOnRelease(offset, threshold, alreadyRefreshing = false))
    }

    @Test
    fun `duplicate refresh is blocked while already refreshing`() {
        assertFalse(NoirRefreshPhysics.shouldTriggerOnRelease(250f, threshold, alreadyRefreshing = true))
    }

    @Test
    fun `interrupted pull collapsing upward resets cleanly to IDLE`() {
        val pulled = NoirRefreshPhysics.applyPullDelta(0f, 500f, threshold)
        assertEquals(RefreshPhase.READY, NoirRefreshPhysics.dragPhase(pulled, threshold))

        val collapsed = NoirRefreshPhysics.applyPullDelta(pulled, -600f, threshold)
        assertEquals(0f, collapsed, 0.001f)
        assertEquals(RefreshPhase.IDLE, NoirRefreshPhysics.dragPhase(collapsed, threshold))
        assertFalse(NoirRefreshPhysics.shouldTriggerOnRelease(collapsed, threshold, alreadyRefreshing = false))
    }

    @Test
    fun `all 6 dual themes provide distinct non-empty semantic refresh tokens`() {
        for (themeId in NoirThemeId.entries) {
            val dark = paletteForTheme(themeId, isLight = false).refreshTokens
            val light = paletteForTheme(themeId, isLight = true).refreshTokens
            assertTrue("Theme $themeId dark needs >= 2 orbital colors", dark.orbitColors.size >= 2)
            assertTrue("Theme $themeId light needs >= 2 orbital colors", light.orbitColors.size >= 2)
            assertTrue("Theme $themeId emblem must differ between dark and light", dark.emblemColor != light.emblemColor)
        }
        val joyride = paletteForTheme(NoirThemeId.JOYRIDE, isLight = false).refreshTokens
        assertEquals(3, joyride.orbitColors.size)
    }
}
