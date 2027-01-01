package com.aioutofbox.radar.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class NoirThemeId(
    val id: String,
    val displayName: String,
    val badge: String,
    val description: String,
    val isChromatic: Boolean = false,
) {
    NOIR_OBSIDIAN(
        id = "noir-obsidian",
        displayName = "NOIR SIGNAL",
        badge = "Signature",
        description = "Obsidian & antique gold (Dark) · Ivory editorial paper (Light).",
    ),
    MIDNIGHT_BLUE(
        id = "midnight-blue",
        displayName = "MIDNIGHT BLUE",
        badge = "Editorial",
        description = "Midnight terminal (Dark) · Crisp ice editorial (Light).",
    ),
    JOYRIDE(
        id = "joyride",
        displayName = "JOYRIDE",
        badge = "Night Drive",
        description = "Indigo violet, aqua & magenta (Dark) · Pastel day drive (Light).",
        isChromatic = true,
    ),
    VS_CODE_MODERN(
        id = "vscode-modern",
        displayName = "VS MODERN",
        badge = "VS Code",
        description = "Dark+ Modern (#1E1E1E) · Light+ Modern (#FFFFFF).",
    ),
    VS_CODE_GITHUB(
        id = "vscode-github",
        displayName = "GITHUB",
        badge = "VS Code",
        description = "GitHub Dark (#0D1117) · GitHub Light (#FFFFFF).",
    ),
    VS_CODE_ONE(
        id = "vscode-one",
        displayName = "ONE PRO",
        badge = "VS Code",
        description = "One Dark Pro (#282C34) · One Light (#FAFAFA).",
    );

    companion object {
        fun fromId(id: String?): NoirThemeId = when (id) {
            "ivory-editorial", "oxblood-noir" -> NOIR_OBSIDIAN
            "graphite-silver" -> VS_CODE_MODERN
            else -> entries.firstOrNull { it.id == id } ?: NOIR_OBSIDIAN
        }
    }
}

enum class AppearanceMode(val id: String, val label: String) {
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "System");

    companion object {
        fun fromId(id: String?): AppearanceMode =
            entries.firstOrNull { it.id == id } ?: DARK
    }
}

enum class DensityMode(val id: String, val label: String) {
    EDITORIAL("editorial", "Editorial"),
    MINIMAL("minimal", "Minimal"),
    COMPACT("compact", "Compact");

    companion object {
        fun fromId(id: String?): DensityMode =
            entries.firstOrNull { it.id == id } ?: EDITORIAL
    }
}

enum class DockStyle(val id: String, val label: String) {
    LIQUID_GLASS("liquid-glass", "Liquid Glass"),
    CLASSIC("classic", "Classic");

    companion object {
        fun fromId(id: String?): DockStyle =
            entries.firstOrNull { it.id == id } ?: LIQUID_GLASS
    }
}

@Immutable
data class NoirPalette(
    val themeId: NoirThemeId,
    val bgApp: Color,
    val bgSurface: Color,
    val bgSurface2: Color,
    val bgElevated: Color,
    val bgSidebar: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val accentFg: Color,
    val semanticCyan: Color,
    val semanticCrimson: Color,
    val semanticGold: Color,
    val semanticGreen: Color,
    val semanticSilver: Color,
    val borderSubtle: Color,
    val divider: Color,
    val hoverBg: Color,
    val activeBg: Color,
    val focusRing: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val notifUnread: Color,
    val notifUnreadFg: Color,
    val notifBreaking: Color,
    val notifBreakingFg: Color,
    val notifUpdated: Color,
    val notifUpdatedFg: Color,
    val chart1: Color,
    val chart2: Color,
    val chart3: Color,
    val dockBg: Color,
    val dockBorder: Color,
    val isLight: Boolean,
    val isChromatic: Boolean,
    val joyrideViolet: Color = Color(0xFF6B5CE7),
    val joyrideCoral: Color = Color(0xFFD94A82),
    val joyrideAmber: Color = Color(0xFFE58F4B),
    val joyrideCyan: Color = Color(0xFF1BB8B8),
) {
    val activeAccentBrush: Brush
        get() = if (isChromatic) {
            Brush.linearGradient(listOf(joyrideViolet.copy(alpha = 0.92f), joyrideCoral.copy(alpha = 0.88f)))
        } else {
            Brush.linearGradient(listOf(accentPrimary, accentPrimary))
        }

    val ctaBrush: Brush
        get() = if (isChromatic) {
            Brush.linearGradient(listOf(joyrideViolet, joyrideCyan.copy(alpha = 0.92f)))
        } else {
            Brush.linearGradient(listOf(accentPrimary, accentPrimary))
        }

    val activeAccentContentColor: Color
        get() = if (isChromatic) Color(0xFFF6F4FB) else accentFg

    /**
     * Universal 4-circle glass dock tokens adapted cleanly for both Light and Dark variants.
     * Bottom box shadows stay strictly transparent per user design direction.
     */
    val dockTokens: NoirDockTokens
        get() = when {
            themeId == NoirThemeId.NOIR_OBSIDIAN && isLight -> NoirDockTokens(
                shellBg = Color(0xEAF6F5F8),
                shellBorder = Color(0xF0FFFFFF),
                shellShadow = Color.Transparent,
                wellBg = Color(0xC2FFFFFF),
                wellBorder = Color(0xD9FFFFFF),
                dropletColors = listOf(Color(0x9979A2F5), Color(0x9E9E7DF5), Color(0x96DF84CE)),
                dropletRim = Color(0xE6FFFFFF),
                dropletGlowLeft = Color.Transparent,
                dropletGlowRight = Color.Transparent,
                activeFg = Color(0xFF1D1928),
                inactiveFg = Color(0xFF6B6975),
                isLightStyle = true,
            )
            themeId == NoirThemeId.NOIR_OBSIDIAN -> NoirDockTokens(
                shellBg = Color(0xE6141519),
                shellBorder = Color(0x28FFFFFF),
                shellShadow = Color.Transparent,
                wellBg = Color(0x10FFFFFF),
                wellBorder = Color(0x20FFFFFF),
                dropletColors = listOf(Color(0x995B4828), Color(0xB894743B), Color(0xA6C6A15B)),
                dropletRim = Color(0x88F0D8A6),
                dropletGlowLeft = Color.Transparent,
                dropletGlowRight = Color.Transparent,
                activeFg = Color(0xFFF6F2E9),
                inactiveFg = Color(0xFF9C9DA6),
                isLightStyle = false,
            )
            themeId == NoirThemeId.MIDNIGHT_BLUE && isLight -> NoirDockTokens(
                shellBg = Color(0xECF3F6FC),
                shellBorder = Color(0xE6D3DFEF),
                shellShadow = Color.Transparent,
                wellBg = Color(0xC4FFFFFF),
                wellBorder = Color(0xDCE2EBF7),
                dropletColors = listOf(Color(0x8C5C8FD6), Color(0x993572C4), Color(0x8C43A4BA)),
                dropletRim = Color(0xE6FFFFFF),
                dropletGlowLeft = Color.Transparent,
                dropletGlowRight = Color.Transparent,
                activeFg = Color(0xFF102038),
                inactiveFg = Color(0xFF5D7088),
                isLightStyle = true,
            )
            themeId == NoirThemeId.MIDNIGHT_BLUE -> NoirDockTokens(
                shellBg = Color(0xE60D1420),
                shellBorder = Color(0x2A92C0F5),
                shellShadow = Color.Transparent,
                wellBg = Color(0x10FFFFFF),
                wellBorder = Color(0x22B4D4FA),
                dropletColors = listOf(Color(0xA623488C), Color(0xBD3874C8), Color(0xAD40A6BE)),
                dropletRim = Color(0x8CC0E6FF),
                dropletGlowLeft = Color.Transparent,
                dropletGlowRight = Color.Transparent,
                activeFg = Color(0xFFF5F8FC),
                inactiveFg = Color(0xFFA2B2C6),
                isLightStyle = false,
            )
            themeId == NoirThemeId.JOYRIDE && isLight -> NoirDockTokens(
                shellBg = Color(0xECF6F2FD),
                shellBorder = Color(0x557C5CFA),
                shellShadow = Color.Transparent,
                wellBg = Color(0xC8FFFFFF),
                wellBorder = Color(0x50A78BFA),
                dropletColors = listOf(Color(0xAA7C5CFA), Color(0xB0EC4899), Color(0xAA0D9488)),
                dropletRim = Color(0xF0FFFFFF),
                dropletGlowLeft = Color.Transparent,
                dropletGlowRight = Color.Transparent,
                activeFg = Color(0xFFFFFFFF),
                inactiveFg = Color(0xFF6B5E86),
                isLightStyle = true,
            )
            themeId == NoirThemeId.JOYRIDE -> NoirDockTokens(
                shellBg = Color(0xEC120E24),
                shellBorder = Color(0x4DB89BFF),
                shellShadow = Color.Transparent,
                wellBg = Color(0x148B6BFF),
                wellBorder = Color(0x30CBB5FF),
                dropletColors = listOf(Color(0xD45A48FF), Color(0xDC9C38F0), Color(0xD4EC3DA0)),
                dropletRim = Color(0xCC6EF2EE),
                dropletGlowLeft = Color.Transparent,
                dropletGlowRight = Color.Transparent,
                activeFg = Color(0xFFFFFFFF),
                inactiveFg = Color(0xFFC4BBE0),
                isLightStyle = false,
            )
            themeId == NoirThemeId.VS_CODE_MODERN && isLight -> NoirDockTokens(
                shellBg = Color(0xEEF5F5F5),
                shellBorder = Color(0xFFD6D6D6),
                shellShadow = Color.Transparent,
                wellBg = Color(0xD4FFFFFF),
                wellBorder = Color(0xFFE0E0E0),
                dropletColors = listOf(Color(0x993B8EEA), Color(0xAD005FB8), Color(0x9916825D)),
                dropletRim = Color(0xE6FFFFFF),
                dropletGlowLeft = Color.Transparent,
                dropletGlowRight = Color.Transparent,
                activeFg = Color(0xFFFFFFFF),
                inactiveFg = Color(0xFF616161),
                isLightStyle = true,
            )
            themeId == NoirThemeId.VS_CODE_MODERN -> NoirDockTokens(
                shellBg = Color(0xEC252526),
                shellBorder = Color(0x333C3C3C),
                shellShadow = Color.Transparent,
                wellBg = Color(0x12FFFFFF),
                wellBorder = Color(0x24FFFFFF),
                dropletColors = listOf(Color(0xAD005A9E), Color(0xBD007ACC), Color(0xAD3794FF)),
                dropletRim = Color(0x8C75BEFF),
                dropletGlowLeft = Color.Transparent,
                dropletGlowRight = Color.Transparent,
                activeFg = Color(0xFFFFFFFF),
                inactiveFg = Color(0xFF9E9E9E),
                isLightStyle = false,
            )
            themeId == NoirThemeId.VS_CODE_GITHUB && isLight -> NoirDockTokens(
                shellBg = Color(0xEEF6F8FA),
                shellBorder = Color(0xFFD0D7DE),
                shellShadow = Color.Transparent,
                wellBg = Color(0xD8FFFFFF),
                wellBorder = Color(0xFFD8DEE4),
                dropletColors = listOf(Color(0x99218BFF), Color(0xB00969DA), Color(0x991A7F37)),
                dropletRim = Color(0xE6FFFFFF),
                dropletGlowLeft = Color.Transparent,
                dropletGlowRight = Color.Transparent,
                activeFg = Color(0xFFFFFFFF),
                inactiveFg = Color(0xFF57606A),
                isLightStyle = true,
            )
            themeId == NoirThemeId.VS_CODE_GITHUB -> NoirDockTokens(
                shellBg = Color(0xEC161B22),
                shellBorder = Color(0xFF30363D),
                shellShadow = Color.Transparent,
                wellBg = Color(0x12FFFFFF),
                wellBorder = Color(0x268B949E),
                dropletColors = listOf(Color(0xAD1F6FEB), Color(0xC258A6FF), Color(0xAD3FB950)),
                dropletRim = Color(0x8CA5D6FF),
                dropletGlowLeft = Color.Transparent,
                dropletGlowRight = Color.Transparent,
                activeFg = Color(0xFFFFFFFF),
                inactiveFg = Color(0xFF8B949E),
                isLightStyle = false,
            )
            themeId == NoirThemeId.VS_CODE_ONE && isLight -> NoirDockTokens(
                shellBg = Color(0xEEF0F0F2),
                shellBorder = Color(0xFFD9DADF),
                shellShadow = Color.Transparent,
                wellBg = Color(0xD8FFFFFF),
                wellBorder = Color(0xFFE0E0E5),
                dropletColors = listOf(Color(0x994078F2), Color(0xAD6C63FF), Color(0x99A626A4)),
                dropletRim = Color(0xE6FFFFFF),
                dropletGlowLeft = Color.Transparent,
                dropletGlowRight = Color.Transparent,
                activeFg = Color(0xFFFFFFFF),
                inactiveFg = Color(0xFF696C77),
                isLightStyle = true,
            )
            else -> NoirDockTokens(
                shellBg = Color(0xEC21252B),
                shellBorder = Color(0x33ABB2BF),
                shellShadow = Color.Transparent,
                wellBg = Color(0x12FFFFFF),
                wellBorder = Color(0x24ABB2BF),
                dropletColors = listOf(Color(0xB0528BFF), Color(0xC261AFEF), Color(0xB0C678DD)),
                dropletRim = Color(0x8C98C379),
                dropletGlowLeft = Color.Transparent,
                dropletGlowRight = Color.Transparent,
                activeFg = Color(0xFFFFFFFF),
                inactiveFg = Color(0xFFABB2BF),
                isLightStyle = false,
            )
        }

    val refreshTokens: NoirRefreshTokens
        get() = NoirRefreshTokens(
            emblemColor = textPrimary,
            accentColor = accentPrimary,
            ringTrackColor = if (isLight) borderSubtle else bgSurface2,
            orbitColors = if (isChromatic) {
                listOf(joyrideViolet, joyrideCyan, joyrideCoral)
            } else {
                listOf(accentPrimary, accentSecondary.copy(alpha = 0.78f), textMuted.copy(alpha = 0.48f))
            },
            glowColor = accentPrimary.copy(alpha = if (isLight) 0.16f else 0.24f),
            surfaceColor = if (isLight) bgElevated else bgSurface,
        )
}

@Immutable
data class NoirDockTokens(
    val shellBg: Color,
    val shellBorder: Color,
    val shellShadow: Color,
    val wellBg: Color,
    val wellBorder: Color,
    val dropletColors: List<Color>,
    val dropletRim: Color,
    val dropletGlowLeft: Color,
    val dropletGlowRight: Color,
    val activeFg: Color,
    val inactiveFg: Color,
    val isLightStyle: Boolean,
)

@Immutable
data class NoirRefreshTokens(
    val emblemColor: Color,
    val accentColor: Color,
    val ringTrackColor: Color,
    val orbitColors: List<Color>,
    val glowColor: Color,
    val surfaceColor: Color,
)

// ==================== 1. NOIR SIGNAL (Obsidian Dark / Ivory Light) ====================

val NoirObsidianPalette = NoirPalette(
    themeId = NoirThemeId.NOIR_OBSIDIAN,
    bgApp = Color(0xFF101114),
    bgSurface = Color(0xFF1B1D21),
    bgSurface2 = Color(0xFF24262A),
    bgElevated = Color(0xFF292B30),
    bgSidebar = Color(0xFF14161A),
    textPrimary = Color(0xFFEAE5DA),
    textSecondary = Color(0xFF8C8D93),
    textMuted = Color(0xFFB9BEC4),
    accentPrimary = Color(0xFFC6A15B),
    accentSecondary = Color(0xFF997451),
    accentFg = Color(0xFF101114),
    semanticCyan = Color(0xFF56BAC6),
    semanticCrimson = Color(0xFFC94A5E),
    semanticGold = Color(0xFFC6A15B),
    semanticGreen = Color(0xFF58A57B),
    semanticSilver = Color(0xFF9BA1A8),
    borderSubtle = Color(0x1FB9BEC4),
    divider = Color(0x17B9BEC4),
    hoverBg = Color(0x0DFFFFFF),
    activeBg = Color(0x1EC6A15B),
    focusRing = Color(0x73C6A15B),
    success = Color(0xFF58A57B),
    warning = Color(0xFFD6A548),
    error = Color(0xFFC94A5E),
    notifUnread = Color(0xFFC6A15B),
    notifUnreadFg = Color(0xFF101114),
    notifBreaking = Color(0xFF651F32),
    notifBreakingFg = Color(0xFFF3F0E9),
    notifUpdated = Color(0xFF997451),
    notifUpdatedFg = Color(0xFFF3F0E9),
    chart1 = Color(0xFFC6A15B),
    chart2 = Color(0xFFB9BEC4),
    chart3 = Color(0xFF56BAC6),
    dockBg = Color(0xE817191D),
    dockBorder = Color(0x24B9BEC4),
    isLight = false,
    isChromatic = false,
)

val IvoryEditorialPalette = NoirPalette(
    themeId = NoirThemeId.NOIR_OBSIDIAN,
    bgApp = Color(0xFFF3F0E9),
    bgSurface = Color(0xFFFAF8F3),
    bgSurface2 = Color(0xFFEAE5DA),
    bgElevated = Color(0xFFFFFFFF),
    bgSidebar = Color(0xFFF7F4EE),
    textPrimary = Color(0xFF171719),
    textSecondary = Color(0xFF68676A),
    textMuted = Color(0xFF4A494C),
    accentPrimary = Color(0xFF9E7B38),
    accentSecondary = Color(0xFF651F32),
    accentFg = Color(0xFFFFFFFF),
    semanticCyan = Color(0xFF1D7884),
    semanticCrimson = Color(0xFF8E2438),
    semanticGold = Color(0xFF9E7B38),
    semanticGreen = Color(0xFF2B7A50),
    semanticSilver = Color(0xFF6E6D70),
    borderSubtle = Color(0xFFD7D1C5),
    divider = Color(0xFFE2DDD1),
    hoverBg = Color(0x0A171719),
    activeBg = Color(0x1C9E7B38),
    focusRing = Color(0x6B9E7B38),
    success = Color(0xFF2B7A50),
    warning = Color(0xFF9C6F1C),
    error = Color(0xFF8E2438),
    notifUnread = Color(0xFF9E7B38),
    notifUnreadFg = Color(0xFFFFFFFF),
    notifBreaking = Color(0xFF651F32),
    notifBreakingFg = Color(0xFFFFFFFF),
    notifUpdated = Color(0xFF7A6340),
    notifUpdatedFg = Color(0xFFFFFFFF),
    chart1 = Color(0xFF9E7B38),
    chart2 = Color(0xFF4A494C),
    chart3 = Color(0xFF651F32),
    dockBg = Color(0xF2F7F4EE),
    dockBorder = Color(0xFFD7D1C5),
    isLight = true,
    isChromatic = false,
)

// ==================== 2. MIDNIGHT BLUE (Dark / Ice Light) ====================

val MidnightBluePalette = NoirPalette(
    themeId = NoirThemeId.MIDNIGHT_BLUE,
    bgApp = Color(0xFF0B1018),
    bgSurface = Color(0xFF131D2A),
    bgSurface2 = Color(0xFF1C2A3B),
    bgElevated = Color(0xFF223347),
    bgSidebar = Color(0xFF0F1722),
    textPrimary = Color(0xFFE4EAF2),
    textSecondary = Color(0xFF8798AC),
    textMuted = Color(0xFFB4C2D3),
    accentPrimary = Color(0xFF8AAED5),
    accentSecondary = Color(0xFF6E8FC0),
    accentFg = Color(0xFF0B1018),
    semanticCyan = Color(0xFF5DC4D4),
    semanticCrimson = Color(0xFFD06072),
    semanticGold = Color(0xFFC9AE6E),
    semanticGreen = Color(0xFF5DA793),
    semanticSilver = Color(0xFF97A9BE),
    borderSubtle = Color(0x248AAED5),
    divider = Color(0x1B8AAED5),
    hoverBg = Color(0x148AAED5),
    activeBg = Color(0x248AAED5),
    focusRing = Color(0x738AAED5),
    success = Color(0xFF5DA793),
    warning = Color(0xFFC9AE6E),
    error = Color(0xFFD06072),
    notifUnread = Color(0xFF8AAED5),
    notifUnreadFg = Color(0xFF0B1018),
    notifBreaking = Color(0xFF8C3449),
    notifBreakingFg = Color(0xFFF4F7FB),
    notifUpdated = Color(0xFF6E8FC0),
    notifUpdatedFg = Color(0xFF0B1018),
    chart1 = Color(0xFF8AAED5),
    chart2 = Color(0xFFB4C2D3),
    chart3 = Color(0xFF5DC4D4),
    dockBg = Color(0xEC0F1722),
    dockBorder = Color(0x2B8AAED5),
    isLight = false,
    isChromatic = false,
)

val MidnightBlueLightPalette = NoirPalette(
    themeId = NoirThemeId.MIDNIGHT_BLUE,
    bgApp = Color(0xFFF0F4FA),
    bgSurface = Color(0xFFF8FAFE),
    bgSurface2 = Color(0xFFE3EBF6),
    bgElevated = Color(0xFFFFFFFF),
    bgSidebar = Color(0xFFEAF0F8),
    textPrimary = Color(0xFF101F33),
    textSecondary = Color(0xFF526680),
    textMuted = Color(0xFF334863),
    accentPrimary = Color(0xFF285C9E),
    accentSecondary = Color(0xFF1D7884),
    accentFg = Color(0xFFFFFFFF),
    semanticCyan = Color(0xFF167B8E),
    semanticCrimson = Color(0xFFA62F48),
    semanticGold = Color(0xFF9E7524),
    semanticGreen = Color(0xFF1F7A61),
    semanticSilver = Color(0xFF5B6E84),
    borderSubtle = Color(0xFFCFD9E8),
    divider = Color(0xFFDCE4F0),
    hoverBg = Color(0x0D285C9E),
    activeBg = Color(0x1C285C9E),
    focusRing = Color(0x66285C9E),
    success = Color(0xFF1F7A61),
    warning = Color(0xFF9E7524),
    error = Color(0xFFA62F48),
    notifUnread = Color(0xFF285C9E),
    notifUnreadFg = Color(0xFFFFFFFF),
    notifBreaking = Color(0xFFA62F48),
    notifBreakingFg = Color(0xFFFFFFFF),
    notifUpdated = Color(0xFF1D7884),
    notifUpdatedFg = Color(0xFFFFFFFF),
    chart1 = Color(0xFF285C9E),
    chart2 = Color(0xFF1D7884),
    chart3 = Color(0xFF526680),
    dockBg = Color(0xF0F4F7FC),
    dockBorder = Color(0xFFCFD9E8),
    isLight = true,
    isChromatic = false,
)

// ==================== 3. JOYRIDE (Night Drive Dark / Day Drive Light) ====================

val JoyridePalette = NoirPalette(
    themeId = NoirThemeId.JOYRIDE,
    bgApp = Color(0xFF0B0916),
    bgSurface = Color(0xFF151227),
    bgSurface2 = Color(0xFF1F1A38),
    bgElevated = Color(0xFF282148),
    bgSidebar = Color(0xFF0F0C1E),
    textPrimary = Color(0xFFF7F3FF),
    textSecondary = Color(0xFFAEA3CA),
    textMuted = Color(0xFFDCD3F2),
    accentPrimary = Color(0xFF2EE2DE),
    accentSecondary = Color(0xFFFF56A5),
    accentFg = Color(0xFF0B0916),
    semanticCyan = Color(0xFF2EE2DE),
    semanticCrimson = Color(0xFFFF56A5),
    semanticGold = Color(0xFFFFA15C),
    semanticGreen = Color(0xFF39E6B2),
    semanticSilver = Color(0xFFC5BCE0),
    borderSubtle = Color(0x3F8B6BFF),
    divider = Color(0x28A18BFF),
    hoverBg = Color(0x268B6BFF),
    activeBg = Color(0x2E2EE2DE),
    focusRing = Color(0x882EE2DE),
    success = Color(0xFF39E6B2),
    warning = Color(0xFFFFA15C),
    error = Color(0xFFFF56A5),
    notifUnread = Color(0xFF2EE2DE),
    notifUnreadFg = Color(0xFF0B0916),
    notifBreaking = Color(0xFFB5226A),
    notifBreakingFg = Color(0xFFFFFFFF),
    notifUpdated = Color(0xFFFFA15C),
    notifUpdatedFg = Color(0xFF0B0916),
    chart1 = Color(0xFF8B6BFF),
    chart2 = Color(0xFF2EE2DE),
    chart3 = Color(0xFFFF56A5),
    dockBg = Color(0xEC120E24),
    dockBorder = Color(0x4DB89BFF),
    isLight = false,
    isChromatic = true,
    joyrideViolet = Color(0xFF8B6BFF),
    joyrideCoral = Color(0xFFFF56A5),
    joyrideAmber = Color(0xFFFFA15C),
    joyrideCyan = Color(0xFF2EE2DE),
)

val JoyrideLightPalette = NoirPalette(
    themeId = NoirThemeId.JOYRIDE,
    bgApp = Color(0xFFF5F1FC),
    bgSurface = Color(0xFFFCF9FF),
    bgSurface2 = Color(0xFFECE4FA),
    bgElevated = Color(0xFFFFFFFF),
    bgSidebar = Color(0xFFF1EBF9),
    textPrimary = Color(0xFF1F1633),
    textSecondary = Color(0xFF665885),
    textMuted = Color(0xFF473A66),
    accentPrimary = Color(0xFF6246EA),
    accentSecondary = Color(0xFFD93B85),
    accentFg = Color(0xFFFFFFFF),
    semanticCyan = Color(0xFF0D9488),
    semanticCrimson = Color(0xFFD93B85),
    semanticGold = Color(0xFFD97724),
    semanticGreen = Color(0xFF0E8E68),
    semanticSilver = Color(0xFF6E6287),
    borderSubtle = Color(0xFFD8CDF2),
    divider = Color(0xFFE4DCF7),
    hoverBg = Color(0x146246EA),
    activeBg = Color(0x1E6246EA),
    focusRing = Color(0x666246EA),
    success = Color(0xFF0E8E68),
    warning = Color(0xFFD97724),
    error = Color(0xFFD93B85),
    notifUnread = Color(0xFF6246EA),
    notifUnreadFg = Color(0xFFFFFFFF),
    notifBreaking = Color(0xFFD93B85),
    notifBreakingFg = Color(0xFFFFFFFF),
    notifUpdated = Color(0xFFD97724),
    notifUpdatedFg = Color(0xFFFFFFFF),
    chart1 = Color(0xFF6246EA),
    chart2 = Color(0xFF0D9488),
    chart3 = Color(0xFFD93B85),
    dockBg = Color(0xF0F5F0FC),
    dockBorder = Color(0xFFD8CDF2),
    isLight = true,
    isChromatic = true,
    joyrideViolet = Color(0xFF7C5CFA),
    joyrideCoral = Color(0xFFEC4899),
    joyrideAmber = Color(0xFFEA8A3C),
    joyrideCyan = Color(0xFF0D9488),
)

// ==================== 4. VS CODE MODERN (Dark+ / Light+) ====================

val VsCodeModernDarkPalette = NoirPalette(
    themeId = NoirThemeId.VS_CODE_MODERN,
    bgApp = Color(0xFF1E1E1E),
    bgSurface = Color(0xFF252526),
    bgSurface2 = Color(0xFF2D2D30),
    bgElevated = Color(0xFF333337),
    bgSidebar = Color(0xFF181818),
    textPrimary = Color(0xFFD4D4D4),
    textSecondary = Color(0xFF858585),
    textMuted = Color(0xFFAEAEAE),
    accentPrimary = Color(0xFF3794FF),
    accentSecondary = Color(0xFF4EC9B0),
    accentFg = Color(0xFF0A0F14),
    semanticCyan = Color(0xFF4EC9B0),
    semanticCrimson = Color(0xFFF48771),
    semanticGold = Color(0xFFDCDCAA),
    semanticGreen = Color(0xFF89D185),
    semanticSilver = Color(0xFF9D9D9D),
    borderSubtle = Color(0xFF3C3C3C),
    divider = Color(0xFF2F2F2F),
    hoverBg = Color(0x18FFFFFF),
    activeBg = Color(0x28007ACC),
    focusRing = Color(0x993794FF),
    success = Color(0xFF89D185),
    warning = Color(0xFFCCA700),
    error = Color(0xFFF48771),
    notifUnread = Color(0xFF007ACC),
    notifUnreadFg = Color(0xFFFFFFFF),
    notifBreaking = Color(0xFFC72E0F),
    notifBreakingFg = Color(0xFFFFFFFF),
    notifUpdated = Color(0xFF4EC9B0),
    notifUpdatedFg = Color(0xFF1E1E1E),
    chart1 = Color(0xFF3794FF),
    chart2 = Color(0xFF4EC9B0),
    chart3 = Color(0xFFDCDCAA),
    dockBg = Color(0xEC252526),
    dockBorder = Color(0xFF3C3C3C),
    isLight = false,
    isChromatic = false,
)

val VsCodeModernLightPalette = NoirPalette(
    themeId = NoirThemeId.VS_CODE_MODERN,
    bgApp = Color(0xFFFFFFFF),
    bgSurface = Color(0xFFF3F3F3),
    bgSurface2 = Color(0xFFE8E8E8),
    bgElevated = Color(0xFFFFFFFF),
    bgSidebar = Color(0xFFF8F8F8),
    textPrimary = Color(0xFF1F1F1F),
    textSecondary = Color(0xFF616161),
    textMuted = Color(0xFF424242),
    accentPrimary = Color(0xFF005FB8),
    accentSecondary = Color(0xFF0070C1),
    accentFg = Color(0xFFFFFFFF),
    semanticCyan = Color(0xFF0070C1),
    semanticCrimson = Color(0xFFCD3131),
    semanticGold = Color(0xFF946200),
    semanticGreen = Color(0xFF16825D),
    semanticSilver = Color(0xFF6E7681),
    borderSubtle = Color(0xFFE5E5E5),
    divider = Color(0xFFEBEBEB),
    hoverBg = Color(0x0D000000),
    activeBg = Color(0x18005FB8),
    focusRing = Color(0x66005FB8),
    success = Color(0xFF16825D),
    warning = Color(0xFF946200),
    error = Color(0xFFCD3131),
    notifUnread = Color(0xFF005FB8),
    notifUnreadFg = Color(0xFFFFFFFF),
    notifBreaking = Color(0xFFCD3131),
    notifBreakingFg = Color(0xFFFFFFFF),
    notifUpdated = Color(0xFF0070C1),
    notifUpdatedFg = Color(0xFFFFFFFF),
    chart1 = Color(0xFF005FB8),
    chart2 = Color(0xFF16825D),
    chart3 = Color(0xFF795E26),
    dockBg = Color(0xF0F3F3F3),
    dockBorder = Color(0xFFD6D6D6),
    isLight = true,
    isChromatic = false,
)

// ==================== 5. GITHUB (GitHub Dark / GitHub Light) ====================

val VsCodeGitHubDarkPalette = NoirPalette(
    themeId = NoirThemeId.VS_CODE_GITHUB,
    bgApp = Color(0xFF0D1117),
    bgSurface = Color(0xFF161B22),
    bgSurface2 = Color(0xFF21262D),
    bgElevated = Color(0xFF282E37),
    bgSidebar = Color(0xFF090D12),
    textPrimary = Color(0xFFE6EDF3),
    textSecondary = Color(0xFF8B949E),
    textMuted = Color(0xFFC9D1D9),
    accentPrimary = Color(0xFF58A6FF),
    accentSecondary = Color(0xFF3FB950),
    accentFg = Color(0xFF0D1117),
    semanticCyan = Color(0xFF79C0FF),
    semanticCrimson = Color(0xFFF85149),
    semanticGold = Color(0xFFD29922),
    semanticGreen = Color(0xFF3FB950),
    semanticSilver = Color(0xFF8B949E),
    borderSubtle = Color(0xFF30363D),
    divider = Color(0xFF21262D),
    hoverBg = Color(0x1AB1BAC4),
    activeBg = Color(0x2858A6FF),
    focusRing = Color(0x8858A6FF),
    success = Color(0xFF3FB950),
    warning = Color(0xFFD29922),
    error = Color(0xFFF85149),
    notifUnread = Color(0xFF58A6FF),
    notifUnreadFg = Color(0xFF0D1117),
    notifBreaking = Color(0xFFDA3633),
    notifBreakingFg = Color(0xFFFFFFFF),
    notifUpdated = Color(0xFF3FB950),
    notifUpdatedFg = Color(0xFF0D1117),
    chart1 = Color(0xFF58A6FF),
    chart2 = Color(0xFF3FB950),
    chart3 = Color(0xFFD29922),
    dockBg = Color(0xEC161B22),
    dockBorder = Color(0xFF30363D),
    isLight = false,
    isChromatic = false,
)

val VsCodeGitHubLightPalette = NoirPalette(
    themeId = NoirThemeId.VS_CODE_GITHUB,
    bgApp = Color(0xFFFFFFFF),
    bgSurface = Color(0xFFF6F8FA),
    bgSurface2 = Color(0xFFEAEEF2),
    bgElevated = Color(0xFFFFFFFF),
    bgSidebar = Color(0xFFF6F8FA),
    textPrimary = Color(0xFF1F2328),
    textSecondary = Color(0xFF656D76),
    textMuted = Color(0xFF424A53),
    accentPrimary = Color(0xFF0969DA),
    accentSecondary = Color(0xFF1A7F37),
    accentFg = Color(0xFFFFFFFF),
    semanticCyan = Color(0xFF0550AE),
    semanticCrimson = Color(0xFFCF222E),
    semanticGold = Color(0xFF9A6700),
    semanticGreen = Color(0xFF1A7F37),
    semanticSilver = Color(0xFF656D76),
    borderSubtle = Color(0xFFD0D7DE),
    divider = Color(0xFFD8DEE4),
    hoverBg = Color(0x0D1F2328),
    activeBg = Color(0x160969DA),
    focusRing = Color(0x660969DA),
    success = Color(0xFF1A7F37),
    warning = Color(0xFF9A6700),
    error = Color(0xFFCF222E),
    notifUnread = Color(0xFF0969DA),
    notifUnreadFg = Color(0xFFFFFFFF),
    notifBreaking = Color(0xFFCF222E),
    notifBreakingFg = Color(0xFFFFFFFF),
    notifUpdated = Color(0xFF1A7F37),
    notifUpdatedFg = Color(0xFFFFFFFF),
    chart1 = Color(0xFF0969DA),
    chart2 = Color(0xFF1A7F37),
    chart3 = Color(0xFF8250DF),
    dockBg = Color(0xF0F6F8FA),
    dockBorder = Color(0xFFD0D7DE),
    isLight = true,
    isChromatic = false,
)

// ==================== 6. ONE PRO (One Dark Pro / One Light) ====================

val VsCodeOneDarkPalette = NoirPalette(
    themeId = NoirThemeId.VS_CODE_ONE,
    bgApp = Color(0xFF282C34),
    bgSurface = Color(0xFF21252B),
    bgSurface2 = Color(0xFF2C313A),
    bgElevated = Color(0xFF333842),
    bgSidebar = Color(0xFF1E2227),
    textPrimary = Color(0xFFECEFF4),
    textSecondary = Color(0xFF7F848E),
    textMuted = Color(0xFFABB2BF),
    accentPrimary = Color(0xFF61AFEF),
    accentSecondary = Color(0xFFC678DD),
    accentFg = Color(0xFF1E2227),
    semanticCyan = Color(0xFF56B6C2),
    semanticCrimson = Color(0xFFE06C75),
    semanticGold = Color(0xFFE5C07B),
    semanticGreen = Color(0xFF98C379),
    semanticSilver = Color(0xFFABB2BF),
    borderSubtle = Color(0xFF3E4451),
    divider = Color(0xFF323842),
    hoverBg = Color(0x16ABB2BF),
    activeBg = Color(0x2861AFEF),
    focusRing = Color(0x8861AFEF),
    success = Color(0xFF98C379),
    warning = Color(0xFFE5C07B),
    error = Color(0xFFE06C75),
    notifUnread = Color(0xFF61AFEF),
    notifUnreadFg = Color(0xFF1E2227),
    notifBreaking = Color(0xFFBE5046),
    notifBreakingFg = Color(0xFFFFFFFF),
    notifUpdated = Color(0xFFC678DD),
    notifUpdatedFg = Color(0xFF1E2227),
    chart1 = Color(0xFF61AFEF),
    chart2 = Color(0xFFC678DD),
    chart3 = Color(0xFF98C379),
    dockBg = Color(0xEC21252B),
    dockBorder = Color(0xFF3E4451),
    isLight = false,
    isChromatic = false,
)

val VsCodeOneLightPalette = NoirPalette(
    themeId = NoirThemeId.VS_CODE_ONE,
    bgApp = Color(0xFFFAFAFA),
    bgSurface = Color(0xFFF0F0F2),
    bgSurface2 = Color(0xFFE5E5E6),
    bgElevated = Color(0xFFFFFFFF),
    bgSidebar = Color(0xFFF2F2F4),
    textPrimary = Color(0xFF383A42),
    textSecondary = Color(0xFF696C77),
    textMuted = Color(0xFF4F525E),
    accentPrimary = Color(0xFF4078F2),
    accentSecondary = Color(0xFFA626A4),
    accentFg = Color(0xFFFFFFFF),
    semanticCyan = Color(0xFF0184BC),
    semanticCrimson = Color(0xFFE45649),
    semanticGold = Color(0xFFC18401),
    semanticGreen = Color(0xFF50A14F),
    semanticSilver = Color(0xFF696C77),
    borderSubtle = Color(0xFFDADADD),
    divider = Color(0xFFE5E5E8),
    hoverBg = Color(0x0D383A42),
    activeBg = Color(0x184078F2),
    focusRing = Color(0x664078F2),
    success = Color(0xFF50A14F),
    warning = Color(0xFFC18401),
    error = Color(0xFFE45649),
    notifUnread = Color(0xFF4078F2),
    notifUnreadFg = Color(0xFFFFFFFF),
    notifBreaking = Color(0xFFE45649),
    notifBreakingFg = Color(0xFFFFFFFF),
    notifUpdated = Color(0xFFA626A4),
    notifUpdatedFg = Color(0xFFFFFFFF),
    chart1 = Color(0xFF4078F2),
    chart2 = Color(0xFFA626A4),
    chart3 = Color(0xFF50A14F),
    dockBg = Color(0xF0F0F0F2),
    dockBorder = Color(0xFFDADADD),
    isLight = true,
    isChromatic = false,
)

fun paletteForTheme(themeId: NoirThemeId, isLight: Boolean = false): NoirPalette = when (themeId) {
    NoirThemeId.NOIR_OBSIDIAN -> if (isLight) IvoryEditorialPalette else NoirObsidianPalette
    NoirThemeId.MIDNIGHT_BLUE -> if (isLight) MidnightBlueLightPalette else MidnightBluePalette
    NoirThemeId.JOYRIDE -> if (isLight) JoyrideLightPalette else JoyridePalette
    NoirThemeId.VS_CODE_MODERN -> if (isLight) VsCodeModernLightPalette else VsCodeModernDarkPalette
    NoirThemeId.VS_CODE_GITHUB -> if (isLight) VsCodeGitHubLightPalette else VsCodeGitHubDarkPalette
    NoirThemeId.VS_CODE_ONE -> if (isLight) VsCodeOneLightPalette else VsCodeOneDarkPalette
}

fun resolveIsLightMode(mode: AppearanceMode, isSystemDark: Boolean): Boolean = when (mode) {
    AppearanceMode.LIGHT -> true
    AppearanceMode.DARK -> false
    AppearanceMode.SYSTEM -> !isSystemDark
}

/**
 * Every theme now carries a dedicated Light and Dark palette, so switching Light/Dark
 * never overrides the user's selected theme, and picking any theme always honors the mode.
 */
fun resolveActiveTheme(
    mode: AppearanceMode,
    customTheme: NoirThemeId,
    isSystemDark: Boolean,
): NoirThemeId = customTheme
