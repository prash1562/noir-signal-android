package com.aioutofbox.radar

import com.aioutofbox.radar.platform.util.DisplayModeCandidate
import com.aioutofbox.radar.platform.util.DisplayRefreshController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayRefreshControllerTest {

    private val fhdModes = listOf(
        DisplayModeCandidate(modeId = 1, width = 1080, height = 2400, refreshRate = 60f),
        DisplayModeCandidate(modeId = 2, width = 1080, height = 2400, refreshRate = 90f),
        DisplayModeCandidate(modeId = 3, width = 1080, height = 2400, refreshRate = 120f),
        // Different resolution mode should never be selected
        DisplayModeCandidate(modeId = 4, width = 1440, height = 3200, refreshRate = 120f),
    )

    @Test
    fun normalModeSelects120HzAtCurrentResolution() {
        val target = DisplayRefreshController.selectRefreshTarget(
            modes = fhdModes,
            currentWidth = 1080,
            currentHeight = 2400,
            isPowerSaveMode = false,
        )
        assertEquals(3, target?.modeId)
        assertEquals(120f, target?.refreshRate)
        assertFalse(target!!.isPowerSaveLocked)
        assertTrue(target.hardwareSupportsHighRefresh)
        assertEquals("120 HZ · SMOOTH", target.statusBadge)
    }

    @Test
    fun batterySaverLocksStrictlyTo60Hz() {
        val target = DisplayRefreshController.selectRefreshTarget(
            modes = fhdModes,
            currentWidth = 1080,
            currentHeight = 2400,
            isPowerSaveMode = true,
        )
        assertEquals(1, target?.modeId)
        assertEquals(60f, target?.refreshRate)
        assertTrue(target!!.isPowerSaveLocked)
        assertEquals("60 HZ · SAVER", target.statusBadge)
    }

    @Test
    fun sixtyHzOnlyPanelReportsPanelMaxAndHandlesEmptyList() {
        val panel60 = listOf(DisplayModeCandidate(1, 1080, 2400, 60f))
        val target = DisplayRefreshController.selectRefreshTarget(panel60, 1080, 2400, isPowerSaveMode = false)
        assertEquals(60f, target?.refreshRate)
        assertFalse(target!!.hardwareSupportsHighRefresh)
        assertEquals("60 HZ · PANEL MAX", target.statusBadge)

        assertNull(DisplayRefreshController.selectRefreshTarget(emptyList(), 1080, 2400, false))
    }

    @Test
    fun panelWith144HzStillPrefers120HzWhenAvailable() {
        val modes = listOf(
            DisplayModeCandidate(1, 1080, 2400, 60f),
            DisplayModeCandidate(2, 1080, 2400, 120f),
            DisplayModeCandidate(3, 1080, 2400, 144f),
        )
        val target = DisplayRefreshController.selectRefreshTarget(modes, 1080, 2400, isPowerSaveMode = false)
        assertEquals(2, target?.modeId)
        assertEquals(120f, target?.refreshRate)
    }
}
