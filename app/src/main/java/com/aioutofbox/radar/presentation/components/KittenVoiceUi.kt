package com.aioutofbox.radar.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aioutofbox.radar.platform.audio.KittenVoiceManager
import com.aioutofbox.radar.platform.audio.KittenVoiceState
import com.aioutofbox.radar.presentation.theme.NoirIcons
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme

/**
 * Compact, theme-aware Reporter Voice card shared across Briefing and Settings.
 * Keeps Kitten TTS 2 Pico (Eleanor, ~13.5 MB) strictly opt-in and transparent.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KittenVoiceCard(
    voiceState: KittenVoiceState,
    activeEngine: String,
    selectedVoiceKey: String,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDelete: () -> Unit,
    onSelectKittenVoice: (String) -> Unit,
    onSelectSystemVoice: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    val usingKitten = activeEngine != "system" && voiceState.isInstalled
    val displayName = if (usingKitten) KittenVoiceManager.voiceDisplayName(selectedVoiceKey) else "System Default"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NoirRadius.surface),
        color = palette.bgSurface,
        border = BorderStroke(
            NoirStroke.hairline,
            if (usingKitten) palette.semanticGreen.copy(alpha = 0.4f) else palette.borderSubtle,
        ),
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 14.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "AI REPORTER · KITTEN PICO 7M",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.accentPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (usingKitten) "$displayName (On-Device)" else if (voiceState.isInstalled) "System Default selected" else "Eleanor · Somber historian (female)",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = palette.textPrimary,
                    )
                }
                StatusPill(
                    label = when {
                        voiceState.isDownloading -> "DL ${(voiceState.progress * 100).toInt()}%"
                        voiceState.isInstalled -> "READY"
                        else -> "13.5 MB"
                    },
                    container = when {
                        voiceState.isInstalled -> palette.semanticGreen.copy(alpha = 0.14f)
                        else -> palette.activeBg
                    },
                    content = when {
                        voiceState.isInstalled -> palette.semanticGreen
                        else -> palette.accentPrimary
                    },
                )
            }

            if (voiceState.isDownloading) {
                LinearProgressIndicator(
                    progress = { voiceState.progress.coerceIn(0.02f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = palette.accentPrimary,
                    trackColor = palette.bgSurface2,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(voiceState.statusText, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    TextButton(onClick = onCancelDownload) {
                        Text("Cancel", style = MaterialTheme.typography.labelSmall, color = palette.error)
                    }
                }
            } else if (!voiceState.isInstalled) {
                Text(
                    if (voiceState.error != null) voiceState.error
                    else "Not bundled in the APK. Download once (~13.5 MB, Apache 2.0) for offline 24 kHz narration — or keep System Default TTS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (voiceState.error != null) palette.error else palette.textSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onDownload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = palette.accentFg,
                        ),
                        shape = RoundedCornerShape(NoirRadius.control),
                    ) {
                        Icon(NoirIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (voiceState.error != null) "Retry Download" else "Download Eleanor",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            } else {
                Text(
                    "${voiceState.statusText} · Apache 2.0 · Runs locally on CPU",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    KittenVoiceManager.AVAILABLE_VOICES.forEach { v ->
                        NoirFilterPill(
                            label = v.name,
                            selected = usingKitten && selectedVoiceKey.equals(v.key, ignoreCase = true),
                            onClick = { onSelectKittenVoice(v.key) },
                        )
                    }
                    NoirFilterPill(
                        label = "System",
                        selected = !usingKitten,
                        onClick = onSelectSystemVoice,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val activeDesc = KittenVoiceManager.AVAILABLE_VOICES
                        .firstOrNull { it.key.equals(selectedVoiceKey, ignoreCase = true) }?.description
                        ?: "Somber historian · Female"
                    Text(
                        if (usingKitten) activeDesc else "Unmodified Android default voice",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )
                    TextButton(onClick = onDelete) {
                        Icon(NoirIcons.Trash, contentDescription = "Delete voice model", tint = palette.textMuted, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remove", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    }
                }
            }
        }
    }
}

/**
 * Editorial opt-in prompt sheet shown gently after 2–3 Briefing / Listen-Now uses.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KittenVoicePromptSheet(
    listenCount: Int,
    onDownloadNow: () -> Unit,
    onNotNow: () -> Unit,
    onNeverAsk: () -> Unit,
) {
    val palette = NoirTheme.palette
    ModalBottomSheet(
        onDismissRequest = onNotNow,
        containerColor = palette.bgElevated,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NoirSpacing.lg, vertical = NoirSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(NoirSpacing.sm),
        ) {
            Text(
                "UPGRADE BRIEFING VOICE · $listenCount LISTENS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentPrimary,
            )
            Text(
                "Meet Eleanor — Your AI Reporter",
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 24.sp),
                color = palette.textPrimary,
            )
            Text(
                "Replace the robotic system voice with Eleanor (\"somber historian\", female) powered by Kitten TTS 2 Pico — a 7.2M-parameter neural voice model that runs completely offline on your phone's CPU.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatusPill("~13.5 MB once", palette.activeBg, palette.accentPrimary)
                StatusPill("24 kHz ONNX", palette.bgSurface2, palette.textSecondary)
                StatusPill("100% Offline", palette.semanticGreen.copy(alpha = 0.14f), palette.semanticGreen)
                StatusPill("Apache 2.0", palette.bgSurface2, palette.textSecondary)
            }

            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
            Text(
                "Includes 3 bonus voices inside the same pack: Edith (female), Otis (male), and Frank (male). You can switch or delete anytime in Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
            )

            Button(
                onClick = onDownloadNow,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(NoirRadius.control),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentPrimary,
                    contentColor = palette.accentFg,
                ),
            ) {
                Icon(NoirIcons.AudioWave, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Download Eleanor (~13.5 MB)",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = onNeverAsk) {
                    Text("Don't ask again", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                }
                OutlinedButton(
                    onClick = onNotNow,
                    shape = RoundedCornerShape(NoirRadius.control),
                ) {
                    Text("Not Now", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                }
            }
            Spacer(Modifier.height(NoirSpacing.md))
        }
    }
}
