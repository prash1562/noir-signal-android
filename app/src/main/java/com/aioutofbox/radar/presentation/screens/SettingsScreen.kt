package com.aioutofbox.radar.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aioutofbox.radar.BuildConfig
import com.aioutofbox.radar.domain.model.Topic
import com.aioutofbox.radar.domain.model.UserPreferences
import com.aioutofbox.radar.platform.audio.KittenVoiceState
import com.aioutofbox.radar.platform.util.PlatformUtils
import com.aioutofbox.radar.presentation.components.KittenVoiceCard
import com.aioutofbox.radar.presentation.components.NoirSwitch
import com.aioutofbox.radar.presentation.components.SectionHeader
import com.aioutofbox.radar.presentation.components.StatusPill
import com.aioutofbox.radar.presentation.theme.AppearanceMode
import com.aioutofbox.radar.presentation.theme.DensityMode
import com.aioutofbox.radar.presentation.theme.DockStyle
import com.aioutofbox.radar.presentation.theme.NoirTheme
import com.aioutofbox.radar.presentation.theme.NoirThemeId
import com.aioutofbox.radar.presentation.theme.paletteForTheme
import com.aioutofbox.radar.presentation.theme.NoirIcons

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    topics: List<Topic>,
    storyCount: Int,
    cacheBytes: Long,
    isOnline: Boolean,
    notifEnabled: Boolean,
    isSyncing: Boolean,
    onSetAppearance: (String) -> Unit,
    onSetTheme: (String) -> Unit,
    onSetDensity: (String) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onSetImmersive: (Boolean) -> Unit,
    onSetKeepAwake: (Boolean) -> Unit,
    onSetAutoRefresh: (Boolean) -> Unit,
    onSetOfflineOnly: (Boolean) -> Unit,
    onSetDailyLimit: (Int) -> Unit,
    onToggleNotifPref: (String, Boolean) -> Unit,
    onToggleTopic: (Topic) -> Unit,
    onSyncNow: () -> Unit,
    onClearCache: () -> Unit,
    onOpenSystemNotifSettings: () -> Unit,
    onBack: () -> Unit,
    refreshRateBadge: String = "120 HZ · ADAPTIVE",
    isPowerSaveLocked: Boolean = false,
    onSetDockStyle: (String) -> Unit = {},
    voiceState: KittenVoiceState = KittenVoiceState(),
    onDownloadVoice: () -> Unit = {},
    onCancelVoiceDownload: () -> Unit = {},
    onDeleteVoice: () -> Unit = {},
    onSelectKittenVoice: (String) -> Unit = {},
    onSelectSystemVoice: () -> Unit = {},
) {
    val palette = NoirTheme.palette
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        com.aioutofbox.radar.presentation.components.NoirSubScreenTopBar(
            title = "SETTINGS",
            subtitle = "Themes, layout & storage cache",
            onBack = onBack,
        )

        val isMinimal = NoirTheme.isMinimal
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = com.aioutofbox.radar.presentation.theme.NoirLayout.maxFeedWidth),
            contentPadding = PaddingValues(
                start = if (isMinimal) com.aioutofbox.radar.presentation.theme.NoirSpacing.minimalHorizontal else 16.dp,
                end = if (isMinimal) com.aioutofbox.radar.presentation.theme.NoirSpacing.minimalHorizontal else 16.dp,
                top = 16.dp,
                bottom = 36.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 01 · Appearance Dropdown (Light / Dark / System) & 6 Dual-Mode Themes
            item {
                val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
                val activeMode = AppearanceMode.fromId(prefs.appearanceMode)
                val showLightPreview = com.aioutofbox.radar.presentation.theme.resolveIsLightMode(activeMode, systemDark)
                var modeMenuExpanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

                SettingsCard("01 · APPEARANCE & THEMES") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Appearance Mode", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                            Text(
                                "Every theme includes dedicated Light & Dark variants.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box {
                            Surface(
                                modifier = Modifier.clickable { modeMenuExpanded = true },
                                shape = RoundedCornerShape(com.aioutofbox.radar.presentation.theme.NoirRadius.control),
                                color = palette.bgSurface2,
                                border = BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.55f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        activeMode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.textPrimary,
                                    )
                                    Icon(
                                        NoirIcons.ChevronDown,
                                        contentDescription = "Select appearance mode",
                                        tint = palette.accentPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            androidx.compose.material3.DropdownMenu(
                                expanded = modeMenuExpanded,
                                onDismissRequest = { modeMenuExpanded = false },
                            ) {
                                AppearanceMode.entries.forEach { mode ->
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    mode.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (prefs.appearanceMode == mode.id) palette.accentPrimary else palette.textPrimary,
                                                )
                                                if (prefs.appearanceMode == mode.id) {
                                                    Icon(
                                                        NoirIcons.Check,
                                                        contentDescription = null,
                                                        tint = palette.accentPrimary,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            modeMenuExpanded = false
                                            onSetAppearance(mode.id)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    val activeThemeId = NoirThemeId.fromId(prefs.themeId)
                    NoirThemeId.entries.forEach { tid ->
                        val p = paletteForTheme(tid, isLight = showLightPreview)
                        val darkP = paletteForTheme(tid, isLight = false)
                        val lightP = paletteForTheme(tid, isLight = true)
                        val active = activeThemeId == tid
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetTheme(tid.id) },
                            shape = RoundedCornerShape(com.aioutofbox.radar.presentation.theme.NoirRadius.surface),
                            color = p.bgSurface,
                            border = BorderStroke(
                                if (active) 2.dp else 1.dp,
                                if (active) p.accentPrimary else p.borderSubtle,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (tid.isChromatic) {
                                                Brush.linearGradient(listOf(p.joyrideViolet, p.joyrideCoral, p.joyrideAmber))
                                            } else {
                                                Brush.linearGradient(listOf(p.accentPrimary, p.accentSecondary))
                                            },
                                        ),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(tid.displayName, style = MaterialTheme.typography.labelLarge, color = p.textPrimary)
                                        StatusPill(
                                            if (showLightPreview) "${tid.badge} · Light" else "${tid.badge} · Dark",
                                            p.activeBg,
                                            p.accentPrimary,
                                        )
                                    }
                                    Text(tid.description, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                                    Spacer(Modifier.height(4.dp))
                                    // Dual Light + Dark swatch preview dots
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(darkP.bgApp)
                                                .border(0.75.dp, darkP.accentPrimary, CircleShape),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(lightP.bgApp)
                                                .border(0.75.dp, lightP.accentPrimary, CircleShape),
                                        )
                                        Text(
                                            "Light & Dark",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = p.textSecondary,
                                        )
                                    }
                                }
                                if (active) {
                                    Icon(NoirIcons.CheckCircle, contentDescription = "Active theme", tint = p.accentPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // 02 · Display & Immersion
            item {
                SettingsCard("02 · DISPLAY & IMMERSION") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Display Refresh Rate", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                            Text(
                                "Up to 120 Hz normally; automatically locked to 60 Hz when system Battery Saver is on.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            refreshRateBadge,
                            if (isPowerSaveLocked) palette.warning.copy(alpha = 0.18f) else palette.activeBg,
                            if (isPowerSaveLocked) palette.warning else palette.accentPrimary,
                        )
                    }
                    HorizontalDivider(color = palette.divider)
                    SettingSwitch("Immersive Fullscreen", prefs.immersiveMode, onSetImmersive)
                    SettingSwitch("Reduced Motion", prefs.reducedMotion, onSetReducedMotion)
                    SettingSwitch("Keep Screen Awake", prefs.keepScreenAwake, onSetKeepAwake)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Layout Style", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        Text(
                            "Switch between the full Editorial view and the airy Minimal redesign.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DensityMode.entries.forEach { d ->
                                com.aioutofbox.radar.presentation.components.NoirFilterPill(
                                    label = d.label,
                                    selected = prefs.densityMode == d.id,
                                    onClick = { onSetDensity(d.id) },
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = palette.divider)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Dock Style", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        Text(
                            "Compact Liquid Glass bar with bright theme gradient button or revert anytime to Classic.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DockStyle.entries.forEach { style ->
                                com.aioutofbox.radar.presentation.components.NoirFilterPill(
                                    label = style.label,
                                    selected = DockStyle.fromId(prefs.dockStyle) == style,
                                    onClick = { onSetDockStyle(style.id) },
                                )
                            }
                        }
                    }
                }
            }

            // 03 · Notifications
            item {
                SettingsCard("03 · NOTIFICATIONS") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(
                            if (notifEnabled) "ALLOWED" else "DISABLED",
                            if (notifEnabled) palette.success.copy(alpha = 0.2f) else palette.error.copy(alpha = 0.2f),
                            if (notifEnabled) palette.success else palette.error,
                        )
                        TextButton(onClick = onOpenSystemNotifSettings) {
                            Text("System Settings", style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                        }
                    }
                    SettingSwitch("Breaking Alerts", prefs.notifPrefs.breaking) { onToggleNotifPref("breaking", it) }
                    SettingSwitch("Model Releases", prefs.notifPrefs.models) { onToggleNotifPref("models", it) }
                    SettingSwitch("Research Papers", prefs.notifPrefs.research) { onToggleNotifPref("research", it) }
                    SettingSwitch("Quiet Hours (23:00–07:00)", prefs.notifPrefs.quietHoursEnabled) { onToggleNotifPref("quietHours", it) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Daily Limit", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(4, 8, 16).forEach { lim ->
                                com.aioutofbox.radar.presentation.components.NoirFilterPill(
                                    label = "$lim",
                                    selected = prefs.notifPrefs.dailyLimit == lim,
                                    onClick = { onSetDailyLimit(lim) },
                                )
                            }
                        }
                    }
                }
            }

            // 04 · Intelligence & Sync / Storage Cache
            item {
                SettingsCard("04 · SYNC & STORAGE CACHE") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatBlock("SYNC", prefs.lastSyncLabel)
                        StatBlock("STORIES", storyCount.toString())
                        StatBlock("CACHE", PlatformUtils.formatBytes(cacheBytes))
                        StatBlock("NET", if (isOnline) "ONLINE" else "OFFLINE")
                    }
                    HorizontalDivider(color = palette.divider)
                    SettingSwitch("Background Auto-Refresh (30m)", prefs.autoRefresh, onSetAutoRefresh)
                    SettingSwitch("Offline-Only Mode", prefs.offlineOnlyMode, onSetOfflineOnly)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onSyncNow,
                            enabled = !isSyncing,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary, contentColor = palette.accentFg),
                        ) {
                            Icon(NoirIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSyncing) "Syncing..." else "Sync Now", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = onClearCache) {
                            Icon(NoirIcons.Trash, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clear Cache", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // 05 · Briefing Voice (Kitten TTS 2 Pico — Eleanor on-demand)
            item {
                SettingsCard("05 · BRIEFING VOICE") {
                    KittenVoiceCard(
                        voiceState = voiceState,
                        activeEngine = prefs.briefingVoiceEngine,
                        selectedVoiceKey = prefs.kittenVoiceKey,
                        onDownload = onDownloadVoice,
                        onCancelDownload = onCancelVoiceDownload,
                        onDelete = onDeleteVoice,
                        onSelectKittenVoice = onSelectKittenVoice,
                        onSelectSystemVoice = onSelectSystemVoice,
                        compact = false,
                    )
                }
            }

            // 06 · Personalization
            item {
                SettingsCard("06 · PERSONALIZATION") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        topics.forEach { t ->
                            FilterChip(
                                selected = t.isFollowed,
                                onClick = { onToggleTopic(t) },
                                label = { Text(t.name, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            }

            // 07 · Channel Identity
            item {
                SettingsCard("07 · ACCOUNT & IDENTITY") {
                    Text(prefs.channelHandle, style = MaterialTheme.typography.headlineMedium, color = palette.accentPrimary)
                    Text("Creator Intelligence Handle", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { PlatformUtils.copyToClipboard(context, "Handle", prefs.channelHandle) }) {
                            Icon(NoirIcons.Copy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { PlatformUtils.shareText(context, "NOIR SIGNAL", "Follow ${prefs.channelHandle}: https://youtube.com/@ai_out_of_box") }) {
                            Icon(NoirIcons.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // 08 · About
            item {
                SettingsCard("08 · ABOUT NOIR SIGNAL") {
                    Text("NOIR SIGNAL · v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    Text("Platform: Genuine Native Android (Kotlin + Jetpack Compose)", style = MaterialTheme.typography.bodySmall, color = palette.accentPrimary)
                    Text("Stack: Material 3 · Navigation Compose · Hilt · Room · DataStore · WorkManager · Retrofit · Coil · Media3 · ONNX Runtime", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
            }
        }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    val palette = NoirTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(com.aioutofbox.radar.presentation.theme.NoirRadius.surface),
        color = palette.bgSurface,
        border = BorderStroke(1.dp, palette.borderSubtle),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = palette.accentPrimary)
            content()
        }
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = NoirTheme.palette.textPrimary, modifier = Modifier.weight(1f))
        NoirSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    val palette = NoirTheme.palette
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        Text(value, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
    }
}
