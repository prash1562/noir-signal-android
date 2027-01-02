package com.aioutofbox.radar.presentation.theme

import androidx.compose.ui.unit.dp

/**
 * Centralized NOIR SIGNAL 2.0 spatial, shape, border, and responsive layout tokens.
 * Every screen and component must consume these tokens instead of ad-hoc values.
 */
object NoirSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val section = 28.dp
    val pageHorizontal = 16.dp
    val minimalHorizontal = 22.dp
    val minimalItemGap = 24.dp
    val dockBottomClearance = 104.dp
    val miniPlayerClearance = 182.dp
    val minTouchTarget = 48.dp
}

object NoirRadius {
    val none = 0.dp
    val sharp = 4.dp
    val control = 8.dp
    val card = 14.dp
    val surface = 16.dp
    val modal = 20.dp
    val editorialMedia = 20.dp
    val editorialCard = 26.dp
    val editorialInset = 6.dp
    val pill = 999.dp
}

object NoirStroke {
    val hairline = 0.75.dp
    val thin = 1.dp
    val active = 1.5.dp
}

object NoirLayout {
    val headerHeight = 56.dp
    val dockHeight = 56.dp
    val maxFeedWidth = 840.dp
    val maxReadingWidth = 680.dp
}

object NoirMotion {
    const val fastMs = 150
    const val standardMs = 240
    const val emphasisMs = 320
}
