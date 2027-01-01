package com.aioutofbox.radar.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aioutofbox.radar.domain.model.AuditEntry
import com.aioutofbox.radar.domain.model.NotificationAlert
import com.aioutofbox.radar.domain.model.NotificationPrefs
import com.aioutofbox.radar.domain.model.SourceHealth
import com.aioutofbox.radar.platform.notification.NoirNotificationManager
import com.aioutofbox.radar.platform.notification.NotificationDiagnostics
import com.aioutofbox.radar.presentation.components.EditorialEmptyState
import com.aioutofbox.radar.presentation.components.NoirBrandEmblem
import com.aioutofbox.radar.presentation.components.NoirSwitch
import com.aioutofbox.radar.presentation.components.SectionHeader
import com.aioutofbox.radar.presentation.components.StatusPill
import com.aioutofbox.radar.presentation.theme.NoirLayout
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.aioutofbox.radar.presentation.theme.NoirIcons

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(
    alerts: List<NotificationAlert>,
    sourceHealth: List<SourceHealth>,
    auditLog: List<AuditEntry>,
    notifPrefs: NotificationPrefs,
    diagnostics: NotificationDiagnostics? = null,
    onOpenStoryId: (String) -> Unit,
    onMarkAlertRead: (NotificationAlert) -> Unit = {},
    onDeleteAlert: (NotificationAlert) -> Unit = {},
    onMarkAllRead: () -> Unit,
    onClearAlerts: () -> Unit,
    onTogglePref: (String, Boolean) -> Unit,
    onSendTestNotification: () -> Unit = {},
    onOpenSystemNotifSettings: () -> Unit = {},
    onOpenChannelSettings: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    val palette = NoirTheme.palette
    var filter by remember { mutableStateOf("all") }
    val filters = listOf(
        "all" to "All",
        "unread" to "Unread",
        "breaking" to "Breaking",
        "launch" to "Models",
        "papers" to "Research",
        "github" to "Dev",
    )

    val unreadCount = remember(alerts) { alerts.count { !it.isRead } }
    val filtered = remember(alerts, filter) {
        when (filter) {
            "unread" -> alerts.filter { !it.isRead }
            "all" -> alerts
            else -> alerts.filter { it.category == filter }
        }
    }

    val isMinimal = NoirTheme.isMinimal
    val dayStartMs = remember {
        java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todayAlerts = remember(filtered, dayStartMs) { filtered.filter { it.createdAt >= dayStartMs } }
    val earlierAlerts = remember(filtered, dayStartMs) { filtered.filter { it.createdAt < dayStartMs } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        com.aioutofbox.radar.presentation.components.NoirSubScreenTopBar(
            title = "INTELLIGENCE ALERTS",
            subtitle = if (unreadCount > 0) "$unreadCount unread alert${if (unreadCount == 1) "" else "s"}" else "All caught up",
            onBack = onBack,
            trailing = {
                IconButton(onClick = onMarkAllRead, enabled = unreadCount > 0) {
                    Icon(NoirIcons.CheckDouble, contentDescription = "Mark all read", tint = if (unreadCount > 0) palette.accentPrimary else palette.textSecondary)
                }
                TextButton(onClick = onClearAlerts, enabled = alerts.isNotEmpty()) {
                    Text("Clear", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                }
            },
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = NoirLayout.maxFeedWidth),
                contentPadding = PaddingValues(
                    start = if (isMinimal) NoirSpacing.minimalHorizontal else NoirSpacing.pageHorizontal,
                    end = if (isMinimal) NoirSpacing.minimalHorizontal else NoirSpacing.pageHorizontal,
                    top = NoirSpacing.md,
                    bottom = NoirSpacing.xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(if (isMinimal) NoirSpacing.xs else NoirSpacing.sm),
            ) {
                item(key = "alert-filters") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(filters, key = { it.first }) { (key, label) ->
                            com.aioutofbox.radar.presentation.components.NoirFilterPill(
                                label = label,
                                selected = filter == key,
                                onClick = { filter = key },
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item(key = "alerts-empty") {
                        EditorialEmptyState(
                            title = if (filter == "unread") "No unread alerts" else "All quiet on the wire",
                            subtitle = "Breaking intelligence, model launches, and briefing alerts appear here and open the exact story directly.",
                        )
                    }
                } else {
                    if (todayAlerts.isNotEmpty()) {
                        item(key = "group-today") {
                            Text(
                                "TODAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentPrimary,
                                modifier = Modifier.padding(top = NoirSpacing.xs, bottom = 2.dp),
                            )
                        }
                        items(todayAlerts, key = { it.id }) { alert ->
                            val dismissState = androidx.compose.material3.rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    when (value) {
                                        androidx.compose.material3.SwipeToDismissBoxValue.EndToStart -> {
                                            onDeleteAlert(alert)
                                            true
                                        }
                                        androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd -> {
                                            if (!alert.isRead) onMarkAlertRead(alert)
                                            false
                                        }
                                        else -> false
                                    }
                                },
                            )
                            androidx.compose.material3.SwipeToDismissBox(
                                state = dismissState,
                                backgroundContent = {},
                            ) {
                                NotificationInboxCard(
                                    alert = alert,
                                    onOpen = {
                                        if (!alert.isRead) onMarkAlertRead(alert)
                                        onOpenStoryId(alert.storyId)
                                    },
                                    onMarkRead = { onMarkAlertRead(alert) },
                                    onDelete = { onDeleteAlert(alert) },
                                )
                            }
                        }
                    }
                    if (earlierAlerts.isNotEmpty()) {
                        item(key = "group-earlier") {
                            Text(
                                "EARLIER",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(top = NoirSpacing.sm, bottom = 2.dp),
                            )
                        }
                        items(earlierAlerts, key = { it.id }) { alert ->
                            val dismissState = androidx.compose.material3.rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    when (value) {
                                        androidx.compose.material3.SwipeToDismissBoxValue.EndToStart -> {
                                            onDeleteAlert(alert)
                                            true
                                        }
                                        androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd -> {
                                            if (!alert.isRead) onMarkAlertRead(alert)
                                            false
                                        }
                                        else -> false
                                    }
                                },
                            )
                            androidx.compose.material3.SwipeToDismissBox(
                                state = dismissState,
                                backgroundContent = {},
                            ) {
                                NotificationInboxCard(
                                    alert = alert,
                                    onOpen = {
                                        if (!alert.isRead) onMarkAlertRead(alert)
                                        onOpenStoryId(alert.storyId)
                                    },
                                    onMarkRead = { onMarkAlertRead(alert) },
                                    onDelete = { onDeleteAlert(alert) },
                                )
                            }
                        }
                    }
                }

                // Push & Local Notification Diagnostics (honest FCM state + physical device test)
                if (diagnostics != null) {
                    item {
                        NotificationDiagnosticsCard(
                            diagnostics = diagnostics,
                            onSendTest = onSendTestNotification,
                            onOpenSystemSettings = onOpenSystemNotifSettings,
                            onOpenChannelSettings = onOpenChannelSettings,
                        )
                    }
                }

                // Granular User Controls + Android Channel Shortcuts
                item {
                    Spacer(Modifier.height(NoirSpacing.xs))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(NoirRadius.card),
                        color = palette.bgSurface,
                        border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                    ) {
                        Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(NoirSpacing.sm)) {
                            Text("DELIVERY & PREFERENCES", style = MaterialTheme.typography.labelMedium, color = palette.accentPrimary)
                            AlertSwitchRow("Breaking Intelligence", notifPrefs.breaking) { onTogglePref("breaking", it) }
                            AlertSwitchRow("AI & Technology Updates", notifPrefs.models) { onTogglePref("models", it) }
                            AlertSwitchRow("Research Papers", notifPrefs.research) { onTogglePref("research", it) }
                            AlertSwitchRow("Developer & GitHub", notifPrefs.developer) { onTogglePref("developer", it) }
                            AlertSwitchRow("Daily Briefing", notifPrefs.dailyBriefing) { onTogglePref("dailyBriefing", it) }
                            AlertSwitchRow("Story Updates", notifPrefs.updates) { onTogglePref("updates", it) }
                            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                            AlertSwitchRow("Notification Sound", notifPrefs.soundEnabled) { onTogglePref("sound", it) }
                            AlertSwitchRow("Vibration", notifPrefs.vibrationEnabled) { onTogglePref("vibration", it) }
                            AlertSwitchRow("Notification Previews", notifPrefs.previewsEnabled) { onTogglePref("previews", it) }
                            AlertSwitchRow("Quiet Hours (23:00–07:00)", notifPrefs.quietHoursEnabled) { onTogglePref("quietHours", it) }
                            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                            Text("ANDROID SYSTEM CHANNELS", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item { ChannelShortcutChip("Breaking") { onOpenChannelSettings(NoirNotificationManager.CHANNEL_BREAKING_ID) } }
                                item { ChannelShortcutChip("AI & Tech") { onOpenChannelSettings(NoirNotificationManager.CHANNEL_UPDATES_ID) } }
                                item { ChannelShortcutChip("Briefing") { onOpenChannelSettings(NoirNotificationManager.CHANNEL_DAILY_BRIEFING_ID) } }
                                item { ChannelShortcutChip("System") { onOpenChannelSettings(NoirNotificationManager.CHANNEL_SYSTEM_ID) } }
                            }
                        }
                    }
                }

                // Newsroom Ops Source Health
                item { SectionHeader("NEWSROOM OPS", "Source Health") }
                items(sourceHealth, key = { it.key }) { src ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(NoirRadius.card),
                        color = palette.bgSurface,
                        border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                    ) {
                        Row(Modifier.padding(NoirSpacing.sm), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(src.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text("HTTP ${src.httpCode} · ${src.itemCount} items · ${src.lastSuccessIso}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                            StatusPill(
                                src.status,
                                when (src.status) {
                                    "LIVE" -> palette.semanticGreen.copy(alpha = 0.16f)
                                    "DEGRADED" -> palette.semanticCrimson.copy(alpha = 0.16f)
                                    else -> palette.semanticGold.copy(alpha = 0.16f)
                                },
                                when (src.status) {
                                    "LIVE" -> palette.semanticGreen
                                    "DEGRADED" -> palette.semanticCrimson
                                    else -> palette.semanticGold
                                },
                            )
                        }
                    }
                }

                if (auditLog.isNotEmpty()) {
                    item { SectionHeader("DEDUP ENGINE", "Recent Audit Log") }
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(NoirRadius.card),
                            color = palette.bgSurface,
                            border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                        ) {
                            Column(modifier = Modifier.padding(NoirSpacing.sm), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                auditLog.take(10).forEachIndexed { idx, entry ->
                                    if (idx > 0) HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("[${entry.outcome}] ${entry.headline}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                        Text(entry.timestamp, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationInboxCard(
    alert: NotificationAlert,
    onOpen: () -> Unit,
    onMarkRead: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = NoirTheme.palette
    val timeStr = remember(alert.createdAt) {
        SimpleDateFormat("HH:mm · MMM d", Locale.US).format(Date(alert.createdAt))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(NoirRadius.card),
        color = if (alert.isRead) palette.bgSurface else palette.bgElevated,
        border = BorderStroke(
            NoirStroke.hairline,
            if (!alert.isRead) palette.accentPrimary.copy(alpha = 0.55f) else palette.borderSubtle,
        ),
    ) {
        Row(
            modifier = Modifier.padding(NoirSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(NoirSpacing.sm),
            verticalAlignment = Alignment.Top,
        ) {
            // Story thumbnail or crisp NOIR SIGNAL emblem
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(NoirRadius.control))
                    .background(palette.bgSurface2),
                contentAlignment = Alignment.Center,
            ) {
                NoirBrandEmblem(
                    color = if (!alert.isRead) palette.semanticGold else palette.textSecondary.copy(alpha = 0.55f),
                    modifier = Modifier.size(20.dp),
                )
                if (alert.imageUrl.startsWith("https://")) {
                    AsyncImage(
                        model = alert.imageUrl,
                        contentDescription = alert.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!alert.isRead) {
                        NoirBrandEmblem(color = palette.semanticGold, modifier = Modifier.size(10.dp))
                    }
                    StatusPill(
                        alert.category.uppercase(),
                        if (alert.priority == "CRITICAL") palette.notifBreaking else palette.activeBg,
                        if (alert.priority == "CRITICAL") palette.notifBreakingFg else palette.accentPrimary,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(timeStr, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                }
                Text(
                    alert.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (alert.isRead) palette.textMuted else palette.textPrimary,
                    maxLines = 2,
                )
                Text(alert.body, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 2)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(alert.source, style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary, modifier = Modifier.weight(1f))
                    if (!alert.isRead) {
                        IconButton(onClick = onMarkRead, modifier = Modifier.size(30.dp)) {
                            Icon(NoirIcons.Check, contentDescription = "Mark read", tint = palette.accentPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(NoirIcons.Close, contentDescription = "Clear notification", tint = palette.textSecondary, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelShortcutChip(label: String, onClick: () -> Unit) {
    val palette = NoirTheme.palette
    Surface(
        shape = RoundedCornerShape(NoirRadius.control),
        color = palette.bgSurface2,
        border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(NoirIcons.Settings, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(12.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
        }
    }
}

@Composable
private fun AlertSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = NoirTheme.palette.textPrimary)
        NoirSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun NotificationDiagnosticsCard(
    diagnostics: NotificationDiagnostics,
    onSendTest: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenChannelSettings: (String) -> Unit,
) {
    val palette = NoirTheme.palette
    val lastTimeStr = remember(diagnostics.lastDeliveryAtMs) {
        if (diagnostics.lastDeliveryAtMs > 0L) {
            SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(diagnostics.lastDeliveryAtMs))
        } else {
            "—"
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NoirRadius.card),
        color = palette.bgSurface,
        border = BorderStroke(NoirStroke.hairline, palette.accentPrimary.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
            Text("PUSH & SYSTEM DIAGNOSTICS", style = MaterialTheme.typography.labelMedium, color = palette.accentPrimary)
            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)

            DiagnosticRow(
                label = "POST_NOTIFICATIONS",
                value = if (diagnostics.postNotificationsGranted) "GRANTED" else "DENIED",
                ok = diagnostics.postNotificationsGranted,
            )
            DiagnosticRow(
                label = "System Notifications",
                value = if (diagnostics.systemNotificationsEnabled) "ENABLED" else "OFF",
                ok = diagnostics.systemNotificationsEnabled,
            )
            DiagnosticRow(
                label = "FCM Push Backend",
                value = if (diagnostics.fcmConfigured) "CONFIGURED" else "NOT CONFIGURED",
                ok = diagnostics.fcmConfigured,
            )
            Text(
                diagnostics.fcmStatusLabel,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )

            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
            diagnostics.channels.forEach { ch ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenChannelSettings(ch.id) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(ch.name, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                    StatusPill(
                        label = "${ch.importanceLabel} · ${if (ch.enabled) "ON" else "OFF"}",
                        container = if (ch.enabled) palette.semanticGreen.copy(alpha = 0.14f) else palette.semanticCrimson.copy(alpha = 0.16f),
                        content = if (ch.enabled) palette.semanticGreen else palette.semanticCrimson,
                    )
                }
            }

            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
            Text(
                "Last Delivery ($lastTimeStr): ${diagnostics.lastDeliveryStatus}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accentPrimary,
            )
            Text(
                diagnostics.lastDeliveryDetail,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )

            Spacer(Modifier.height(NoirSpacing.xxs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NoirSpacing.xs),
            ) {
                Button(
                    onClick = onSendTest,
                    shape = RoundedCornerShape(NoirRadius.control),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentPrimary,
                        contentColor = palette.accentFg,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(NoirIcons.BellRing, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send Test Alert", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenSystemSettings,
                    shape = RoundedCornerShape(NoirRadius.control),
                    border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                ) {
                    Icon(NoirIcons.Settings, contentDescription = "System Settings", modifier = Modifier.size(16.dp), tint = palette.textPrimary)
                }
            }
            Text(
                "Note: Send Test Alert posts a local OS notification referencing a real cached story. It does not simulate server-to-device FCM push.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary,
            )
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String, ok: Boolean) {
    val palette = NoirTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        StatusPill(
            label = value,
            container = if (ok) palette.semanticGreen.copy(alpha = 0.14f) else palette.semanticGold.copy(alpha = 0.18f),
            content = if (ok) palette.semanticGreen else palette.semanticGold,
        )
    }
}
