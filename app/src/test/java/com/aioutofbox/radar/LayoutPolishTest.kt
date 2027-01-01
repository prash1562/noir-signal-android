package com.aioutofbox.radar

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aioutofbox.radar.presentation.components.formatAudioTimeMs
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutPolishTest {

    @Test
    fun typographyMeetsMinimumReadabilityFloor() {
        assertTrue(NoirTypography.labelSmall.fontSize >= 10.5.sp)
        assertTrue(NoirTypography.labelMedium.fontSize >= 11.5.sp)
        assertTrue(NoirTypography.labelLarge.fontSize >= 12.sp)
        assertTrue(NoirTypography.bodyLarge.lineHeight >= 25.sp)
    }

    @Test
    fun audioTimeFormatterOutputsCleanMmSs() {
        assertEquals("0:00", formatAudioTimeMs(-500L))
        assertEquals("0:00", formatAudioTimeMs(0L))
        assertEquals("0:09", formatAudioTimeMs(9_200L))
        assertEquals("1:05", formatAudioTimeMs(65_000L))
        assertEquals("12:34", formatAudioTimeMs(754_000L))
    }

    @Test
    fun unifiedRadiusAndClearanceTokensAreConsistent() {
        assertTrue(NoirRadius.control < NoirRadius.card)
        assertTrue(NoirRadius.card < NoirRadius.surface)
        assertTrue(NoirRadius.surface < NoirRadius.modal)
        assertTrue(NoirSpacing.miniPlayerClearance > NoirSpacing.dockBottomClearance)
        assertEquals(22.dp, NoirSpacing.minimalHorizontal)
    }
}
