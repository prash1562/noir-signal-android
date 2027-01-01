package com.aioutofbox.radar.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class RankingPillar(
    val id: String,
    val label: String,
)

@Serializable
data class RankingCategory(
    val id: String,
    val pillar: String,
    val label: String,
    val metricLabel: String,
    val unit: String,
    val methodology: String,
    val sourceName: String,
    val sourceUrl: String,
)

@Serializable
data class RankingPreset(
    val id: String,
    val label: String,
)

@Serializable
data class ModelScoreMetric(
    val score: Double? = null,
    val label: String = "",
    val unit: String = "",
    val source: String = "",
    val verifiedDate: String = "",
)

@Serializable
data class ModelBenchmark(
    val name: String,
    val score: String,
    val date: String = "",
    val status: String = "",
    val source: String = "",
    val sampleSize: String = "",
)

@Serializable
data class RankedModel(
    val id: String,
    val name: String,
    val provider: String,
    val releaseDate: String = "",
    val license: String = "",
    val licenseType: String = "Proprietary",
    val openWeight: Boolean = false,
    val architecture: String = "",
    val params: String = "",
    val contextWindow: String = "",
    val minRamGb: Int = 0,
    val priceInputUsd: Double? = null,
    val priceOutputUsd: Double? = null,
    val priceBlendedUsd: Double? = null,
    val costPerTaskUsd: Double? = null,
    val priceUnit: String = "per 1M tokens",
    val priceDisplay: String = "",
    val pricingNote: String = "",
    val tokPerSec: Double? = null,
    val latencyNote: String = "",
    val hardwareReq: String = "",
    val memoryReq: String = "",
    val modalities: List<String> = emptyList(),
    val rankMove: Int = 0,
    val verification: String = "",
    val scoreLabel: String = "",
    val sourceName: String = "",
    val downloadUrl: String = "",
    val url: String = "",
    val status: String = "Available",
    val categories: List<String> = emptyList(),
    val primaryMetric: Double = 0.0,
    val scores: Map<String, Double> = emptyMap(),
    val benchmarks: List<ModelBenchmark> = emptyList(),
    val history7d: List<Double> = emptyList(),
    val history30d: List<Double> = emptyList(),
    val history90d: List<Double> = emptyList(),
    val historyAll: List<Double> = emptyList(),
    val significance: String = "",
    val valueScore: Double = 0.0,
    val isFollowed: Boolean = false,
)

@Serializable
data class BenchmarkTopEntry(
    val model: String,
    val score: String,
    val date: String,
)

@Serializable
data class BenchmarkRegistryItem(
    val id: String,
    val name: String,
    val category: String,
    val methodology: String,
    val sampleSize: String,
    val status: String,
    val url: String,
    val topEntries: List<BenchmarkTopEntry>,
)

@Serializable
data class RankingAlertLog(
    val ts: String,
    val title: String,
    val kind: String,
)

@Serializable
data class NotificationPrefs(
    val breaking: Boolean = true,
    val models: Boolean = true,
    val research: Boolean = true,
    val developer: Boolean = true,
    val updates: Boolean = true,
    val dailyBriefing: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val previewsEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val dailyLimit: Int = 8,
)

@Serializable
data class RankingAlertRules(
    val newReleases: Boolean = true,
    val newLeaders: Boolean = true,
    val rankShifts: Boolean = true,
    val benchmarkRecords: Boolean = true,
    val priceDrops: Boolean = true,
    val openWeight: Boolean = true,
    val deprecations: Boolean = false,
)

@Serializable
data class UserPreferences(
    val appearanceMode: String = "dark",
    val themeId: String = "noir-obsidian",
    val densityMode: String = "editorial",
    val dockStyle: String = "liquid-glass",
    val reducedMotion: Boolean = false,
    val immersiveMode: Boolean = false,
    val keepScreenAwake: Boolean = false,
    val autoRefresh: Boolean = true,
    val offlineOnlyMode: Boolean = false,
    val currency: String = "USD",
    val channelHandle: String = "@ai_out_of_box",
    val notifPrefs: NotificationPrefs = NotificationPrefs(),
    val rankingAlertRules: RankingAlertRules = RankingAlertRules(),
    val lastSyncEpochMs: Long = 0L,
    val lastSyncLabel: String = "CACHED",
    val signalKeeperUnlocked: Boolean = false,
    val briefingVoiceEngine: String = "kitten",
    val kittenVoiceKey: String = "eleanor",
    val briefingListenCount: Int = 0,
    val voicePromptDismissCount: Int = 0,
    val voicePromptNeverAsk: Boolean = false,
)
