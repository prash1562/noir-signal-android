package com.aioutofbox.radar.presentation.navigation

import android.net.Uri
import androidx.compose.ui.graphics.vector.ImageVector
import com.aioutofbox.radar.presentation.theme.NoirIcons

enum class DockDestination(
    val route: String,
    val label: String,
    val shortLabel: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
) {
    HOME("home", "Home", "Home", NoirIcons.Home, NoirIcons.Home),
    LIVE("live", "Live", "Live", NoirIcons.Live, NoirIcons.Live),
    RANKINGS("rankings", "Ranking", "Ranking", NoirIcons.Ranking, NoirIcons.Ranking),
    SAVED("saved", "Saved", "Saved", NoirIcons.BookmarkFilled, NoirIcons.Bookmark),
}

enum class DrawerDestination(
    val route: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    BRIEFING("briefing", "Briefing", "2 / 5 / 10-min audio edition", NoirIcons.AudioWave),
    TOPICS("topics", "Topics", "Interests & 9 reporter agents", NoirIcons.Tag),
    ALERTS("alerts", "Alerts", "Breaking wire & ops health", NoirIcons.Bell),
    SETTINGS("settings", "Settings", "6 themes, JOYRIDE & cache", NoirIcons.Settings),
}

object NoirRoutes {
    const val MAIN_HUB = "hub"
    const val BRIEFING = "briefing"
    const val TOPICS = "topics"
    const val ALERTS = "alerts"
    const val SETTINGS = "settings"
    const val SEARCH = "search"
    const val ARTICLE = "article/{storyId}"

    fun articleRoute(storyId: String): String = "article/${Uri.encode(storyId)}"

    fun parseDeepLinkStoryId(uri: Uri?): String? {
        if (uri == null) return null
        if (uri.scheme == "noirsignal" && uri.host == "story") {
            return uri.lastPathSegment?.takeIf { it.isNotBlank() }
        }
        return uri.getQueryParameter("story")?.takeIf { it.isNotBlank() }
    }

    fun parseDeepLinkSection(uri: Uri?): String? {
        if (uri == null) return null
        if (uri.scheme == "noirsignal" && uri.host == "section") {
            return uri.lastPathSegment?.lowercase()?.takeIf { it.isNotBlank() }
        }
        return null
    }
}
