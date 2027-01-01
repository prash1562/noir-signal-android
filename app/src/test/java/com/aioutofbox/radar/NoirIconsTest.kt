package com.aioutofbox.radar

import androidx.compose.ui.unit.dp
import com.aioutofbox.radar.presentation.navigation.DockDestination
import com.aioutofbox.radar.presentation.navigation.DrawerDestination
import com.aioutofbox.radar.presentation.theme.NoirIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoirIconsTest {

    @Test
    fun allIconsUseUniform24dpGridAndUniqueNames() {
        val icons = NoirIcons.allIcons
        assertEquals(53, icons.size)

        val names = icons.map { it.name }
        assertEquals("Every NoirIcon must have a unique name", icons.size, names.toSet().size)

        icons.forEach { icon ->
            assertTrue("Icon name must use Noir. prefix: ${icon.name}", icon.name.startsWith("Noir."))
            assertEquals("Viewport width mismatch for ${icon.name}", 24f, icon.viewportWidth, 0.001f)
            assertEquals("Viewport height mismatch for ${icon.name}", 24f, icon.viewportHeight, 0.001f)
            assertEquals("Default width mismatch for ${icon.name}", 24.dp, icon.defaultWidth)
            assertEquals("Default height mismatch for ${icon.name}", 24.dp, icon.defaultHeight)
            assertTrue("Icon root must contain at least one path for ${icon.name}", icon.root.size > 0)
        }
    }

    @Test
    fun dockAndDrawerDestinationsUseNoirIcons() {
        DockDestination.entries.forEach { dest ->
            assertTrue(
                "Dock activeIcon must be a NoirIcon for $dest: ${dest.activeIcon.name}",
                dest.activeIcon.name.startsWith("Noir."),
            )
            assertTrue(
                "Dock inactiveIcon must be a NoirIcon for $dest: ${dest.inactiveIcon.name}",
                dest.inactiveIcon.name.startsWith("Noir."),
            )
        }
        DrawerDestination.entries.forEach { dest ->
            assertTrue(
                "Drawer icon must be a NoirIcon for $dest: ${dest.icon.name}",
                dest.icon.name.startsWith("Noir."),
            )
        }
    }
}
