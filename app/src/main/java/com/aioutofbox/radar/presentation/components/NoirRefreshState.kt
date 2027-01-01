package com.aioutofbox.radar.presentation.components

import androidx.compose.runtime.Immutable

/**
 * Six-stage interaction lifecycle for the NOIR SIGNAL custom pull-to-refresh experience.
 */
enum class RefreshPhase {
    IDLE,
    PULLING,
    READY,
    REFRESHING,
    SUCCESS,
    ERROR,
}

@Immutable
data class RefreshUiState(
    val phase: RefreshPhase = RefreshPhase.IDLE,
    val message: String? = null,
    val activeSyncId: Long = 0L,
) {
    val isRefreshing: Boolean get() = phase == RefreshPhase.REFRESHING
}

/**
 * Pure-Kotlin state machine governing pull progress, resistance damping, threshold detection,
 * duplicate-refresh protection, completion confirmation, and error recovery.
 */
object NoirRefreshPhysics {
    const val RESISTANCE_FACTOR = 0.50f
    const val MAX_PULL_MULTIPLIER = 1.65f
    const val SUCCESS_HOLD_MS = 720L
    const val ERROR_HOLD_MS = 3200L

    fun applyPullDelta(
        currentOffsetPx: Float,
        dragDeltaY: Float,
        thresholdPx: Float,
    ): Float {
        if (thresholdPx <= 0f) return 0f
        val maxOffset = thresholdPx * MAX_PULL_MULTIPLIER
        val damped = if (dragDeltaY > 0f) dragDeltaY * RESISTANCE_FACTOR else dragDeltaY
        return (currentOffsetPx + damped).coerceIn(0f, maxOffset)
    }

    fun progress(offsetPx: Float, thresholdPx: Float): Float {
        if (thresholdPx <= 0f) return 0f
        return (offsetPx / thresholdPx).coerceIn(0f, 1f)
    }

    fun dragPhase(offsetPx: Float, thresholdPx: Float): RefreshPhase = when {
        offsetPx <= 1f -> RefreshPhase.IDLE
        offsetPx >= thresholdPx -> RefreshPhase.READY
        else -> RefreshPhase.PULLING
    }

    fun shouldTriggerOnRelease(
        offsetPx: Float,
        thresholdPx: Float,
        alreadyRefreshing: Boolean,
    ): Boolean = !alreadyRefreshing && thresholdPx > 0f && offsetPx >= thresholdPx
}
