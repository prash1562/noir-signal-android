package com.aioutofbox.radar

import com.aioutofbox.radar.presentation.components.computeDockCircleX
import com.aioutofbox.radar.presentation.navigation.DockDestination
import com.aioutofbox.radar.presentation.theme.IvoryEditorialPalette
import com.aioutofbox.radar.presentation.theme.JoyridePalette
import com.aioutofbox.radar.presentation.theme.MidnightBluePalette
import com.aioutofbox.radar.presentation.theme.NoirObsidianPalette
import com.aioutofbox.radar.presentation.theme.NoirThemeId
import com.aioutofbox.radar.presentation.theme.paletteForTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingDockTest {

    @Test
    fun dockCirclePositionsLinearlyAndClampsToBounds() {
        assertEquals(34f, computeDockCircleX(34f, 74f, -2f), 0.01f)
        assertEquals(34f, computeDockCircleX(34f, 74f, 0f), 0.01f)
        assertEquals(108f, computeDockCircleX(34f, 74f, 1f), 0.01f)
        assertEquals(145f, computeDockCircleX(34f, 74f, 1.5f), 0.01f)
        assertEquals(256f, computeDockCircleX(34f, 74f, 3f), 0.01f)
        assertEquals(256f, computeDockCircleX(34f, 74f, 10f), 0.01f)
    }

    @Test
    fun allSixThemesExposeDistinctRestrainedDropletPalettesInLightAndDark() {
        assertTrue(IvoryEditorialPalette.dockTokens.isLightStyle)
        assertFalse(NoirObsidianPalette.dockTokens.isLightStyle)
        assertFalse(JoyridePalette.dockTokens.isLightStyle)
        assertFalse(MidnightBluePalette.dockTokens.isLightStyle)

        val darkPalettes = NoirThemeId.entries.map { paletteForTheme(it, isLight = false).dockTokens.dropletColors }.toSet()
        val lightPalettes = NoirThemeId.entries.map { paletteForTheme(it, isLight = true).dockTokens.dropletColors }.toSet()
        assertEquals("Every dark theme should carry its own distinct droplet colors", 6, darkPalettes.size)
        assertEquals("Every light theme should carry its own distinct droplet colors", 6, lightPalettes.size)
        assertNotEquals(IvoryEditorialPalette.dockTokens.shellBg, NoirObsidianPalette.dockTokens.shellBg)
        NoirThemeId.entries.forEach { id ->
            assertTrue(paletteForTheme(id, isLight = true).dockTokens.isLightStyle)
            assertFalse(paletteForTheme(id, isLight = false).dockTokens.isLightStyle)
            assertEquals(3, paletteForTheme(id, isLight = false).dockTokens.dropletColors.size)
            assertEquals(3, paletteForTheme(id, isLight = true).dockTokens.dropletColors.size)
        }
    }

    @Test
    fun dockRemainsExactlyFourDestinations() {
        assertEquals(4, DockDestination.entries.size)
    }

    @Test
    fun allTwelveThemeVariantsRemoveBottomBoxShadow() {
        NoirThemeId.entries.forEach { id ->
            listOf(false, true).forEach { isLight ->
                val dock = paletteForTheme(id, isLight = isLight).dockTokens
                assertEquals("Dock shadow must be transparent for $id light=$isLight", 0f, dock.shellShadow.alpha, 0.001f)
                assertEquals("Dock left glow spill must be transparent for $id light=$isLight", 0f, dock.dropletGlowLeft.alpha, 0.001f)
                assertEquals("Dock right glow spill must be transparent for $id light=$isLight", 0f, dock.dropletGlowRight.alpha, 0.001f)
            }
        }
    }

    @Test
    fun densityModeSupportsMinimalAlternateVariant() {
        assertEquals(com.aioutofbox.radar.presentation.theme.DensityMode.EDITORIAL, com.aioutofbox.radar.presentation.theme.DensityMode.fromId("editorial"))
        assertEquals(com.aioutofbox.radar.presentation.theme.DensityMode.MINIMAL, com.aioutofbox.radar.presentation.theme.DensityMode.fromId("minimal"))
        assertEquals(com.aioutofbox.radar.presentation.theme.DensityMode.COMPACT, com.aioutofbox.radar.presentation.theme.DensityMode.fromId("compact"))
        assertEquals(3, com.aioutofbox.radar.presentation.theme.DensityMode.entries.size)
    }

    @Test
    fun dockStyleSupportsReversibleLiquidGlassAndClassicModes() {
        assertEquals(com.aioutofbox.radar.presentation.theme.DockStyle.LIQUID_GLASS, com.aioutofbox.radar.presentation.theme.DockStyle.fromId("liquid-glass"))
        assertEquals(com.aioutofbox.radar.presentation.theme.DockStyle.CLASSIC, com.aioutofbox.radar.presentation.theme.DockStyle.fromId("classic"))
        assertEquals(com.aioutofbox.radar.presentation.theme.DockStyle.LIQUID_GLASS, com.aioutofbox.radar.presentation.theme.DockStyle.fromId("unknown"))
        assertEquals(2, com.aioutofbox.radar.presentation.theme.DockStyle.entries.size)
    }
}
