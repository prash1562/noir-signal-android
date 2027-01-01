package com.aioutofbox.radar.platform.util

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.view.Display
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure JVM representation of an Android display mode so selection logic is unit-testable.
 */
data class DisplayModeCandidate(
    val modeId: Int,
    val width: Int,
    val height: Int,
    val refreshRate: Float,
)

data class RefreshRateTarget(
    val modeId: Int,
    val refreshRate: Float,
    val isPowerSaveLocked: Boolean,
    val hardwareSupportsHighRefresh: Boolean,
) {
    val displayHzLabel: String
        get() = "${refreshRate.roundToInt()} Hz"

    val statusBadge: String
        get() = when {
            isPowerSaveLocked -> "60 HZ · SAVER"
            hardwareSupportsHighRefresh -> "${refreshRate.roundToInt()} HZ · SMOOTH"
            else -> "${refreshRate.roundToInt()} HZ · PANEL MAX"
        }
}

object DisplayRefreshController {

    const val TARGET_HIGH_HZ = 120f
    const val POWER_SAVE_LOCK_HZ = 60f

    /**
     * Picks the best display mode matching the active physical resolution:
     * - Normal mode: prefers 120 Hz (or highest high-refresh mode ≤ 120 Hz, else highest available).
     * - Battery Saver mode: locks strictly to 60 Hz (or closest supported rate ≤ 61 Hz, else lowest).
     */
    fun selectRefreshTarget(
        modes: List<DisplayModeCandidate>,
        currentWidth: Int,
        currentHeight: Int,
        isPowerSaveMode: Boolean,
        targetHighHz: Float = TARGET_HIGH_HZ,
        powerSaveHz: Float = POWER_SAVE_LOCK_HZ,
    ): RefreshRateTarget? {
        if (modes.isEmpty()) return null

        val sameResolution = modes.filter { it.width == currentWidth && it.height == currentHeight }
            .ifEmpty { modes }

        val supportsHigh = sameResolution.any { it.refreshRate >= 89f }

        val chosen = if (isPowerSaveMode) {
            val atOrBelowSixty = sameResolution.filter { it.refreshRate <= powerSaveHz + 1f }
            atOrBelowSixty.minByOrNull { abs(it.refreshRate - powerSaveHz) }
                ?: sameResolution.minByOrNull { it.refreshRate }
        } else {
            val exactOrBelow120 = sameResolution.filter { it.refreshRate <= targetHighHz + 1f }
            val near120 = exactOrBelow120.maxByOrNull { it.refreshRate }
            if (near120 != null && near120.refreshRate >= 89f) {
                near120
            } else {
                // If panel jumps e.g. 60 -> 144 Hz, pick closest to 120 Hz
                sameResolution.minByOrNull { abs(it.refreshRate - targetHighHz) }
                    ?: sameResolution.maxByOrNull { it.refreshRate }
            }
        } ?: return null

        return RefreshRateTarget(
            modeId = chosen.modeId,
            refreshRate = chosen.refreshRate,
            isPowerSaveLocked = isPowerSaveMode,
            hardwareSupportsHighRefresh = supportsHigh,
        )
    }

    /**
     * Queries current system Battery Saver state and display modes, then applies
     * `preferredDisplayModeId` and `preferredRefreshRate` on the Activity window when changed.
     */
    @Suppress("DEPRECATION")
    fun applyForActivity(activity: Activity): RefreshRateTarget? {
        val powerManager = activity.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = powerManager?.isPowerSaveMode == true

        val display: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            activity.windowManager.defaultDisplay
        } ?: return null

        val activeMode = display.mode ?: return null
        val candidates = display.supportedModes.map { mode ->
            DisplayModeCandidate(
                modeId = mode.modeId,
                width = mode.physicalWidth,
                height = mode.physicalHeight,
                refreshRate = mode.refreshRate,
            )
        }

        val target = selectRefreshTarget(
            modes = candidates,
            currentWidth = activeMode.physicalWidth,
            currentHeight = activeMode.physicalHeight,
            isPowerSaveMode = isPowerSave,
        ) ?: return null

        val attrs = activity.window.attributes
        val needsModeUpdate = attrs.preferredDisplayModeId != target.modeId
        val needsRateUpdate = abs(attrs.preferredRefreshRate - target.refreshRate) > 0.5f

        if (needsModeUpdate || needsRateUpdate) {
            attrs.preferredDisplayModeId = target.modeId
            attrs.preferredRefreshRate = target.refreshRate
            activity.window.attributes = attrs
        }
        return target
    }
}
