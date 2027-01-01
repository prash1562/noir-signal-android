package com.aioutofbox.radar.data.seed

import android.content.Context
import com.aioutofbox.radar.domain.model.BenchmarkRegistryItem
import com.aioutofbox.radar.domain.model.ModelBenchmark
import com.aioutofbox.radar.domain.model.RankedModel
import com.aioutofbox.radar.domain.model.RankingCategory
import com.aioutofbox.radar.domain.model.RankingPillar
import com.aioutofbox.radar.domain.model.RankingPreset
import com.aioutofbox.radar.domain.model.ReporterAgent
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.domain.model.Topic
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class SeedStoryDto(
    val id: String,
    val title: String,
    val source: String,
    val publisher: String,
    val date: String,
    val hotScore: Int = 80,
    val breaking: Boolean = false,
    val readTime: String = "3 min read",
    val summary: String = "",
    val whyItMatters: String = "",
    val url: String = "",
    val poster: String = "",
    val tags: List<String> = emptyList(),
    val reason: String = "",
    val shortHook: String = "",
    val longAngle: String = "",
)

@Serializable
data class SeedTopicDto(
    val id: String,
    val name: String,
    val followed: Boolean = false,
    val desc: String = "",
)

@Serializable
data class SeedReporterDto(
    val id: String,
    val name: String,
    val scope: String,
    val schedule: String,
    val status: String = "ACTIVE",
    val discovered: Int = 0,
)

@Serializable
data class SeedHistoryDto(
    val `7d`: List<Double> = emptyList(),
    val `30d`: List<Double> = emptyList(),
    val `90d`: List<Double> = emptyList(),
    val all: List<Double> = emptyList(),
)

@Serializable
data class SeedModelDto(
    val id: String,
    val name: String,
    val provider: String,
    val version: String = "",
    val categories: List<String> = emptyList(),
    val primaryScores: Map<String, Double> = emptyMap(),
    val scoreLabel: String = "",
    val prevRank: Int = 0,
    val rankMove: Int = 0,
    val releaseDate: String = "",
    val lastBenchmarkUpdate: String = "",
    val availability: String = "",
    val openWeight: Boolean = false,
    val license: String = "Proprietary",
    val inputPriceUsd: Double? = null,
    val outputPriceUsd: Double? = null,
    val blendedPriceUsd: Double? = null,
    val costPerTaskUsd: Double? = null,
    val priceUnit: String = "per 1M tokens",
    val pricingNote: String = "",
    val latencyNote: String = "",
    val tokPerSec: Double? = null,
    val contextWindow: String = "",
    val hardwareReq: String = "",
    val memoryReq: String = "",
    val modalities: List<String> = emptyList(),
    val architecture: String = "",
    val verification: String = "",
    val sourceName: String = "",
    val sourceUrl: String = "",
    val docsUrl: String? = null,
    val downloadUrl: String? = null,
    val benchmarks: List<ModelBenchmark> = emptyList(),
    val history: SeedHistoryDto = SeedHistoryDto(),
    val significance: String = "",
)

@Singleton
class SeedDataLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
) {
    private fun readAsset(name: String): String =
        context.assets.open("seed/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }

    fun loadSeedStories(): List<Story> =
        runCatching {
            json.decodeFromString<List<SeedStoryDto>>(readAsset("seeded_stories.json")).map { dto ->
                Story(
                    id = dto.id,
                    title = dto.title,
                    source = dto.source,
                    publisher = dto.publisher,
                    date = dto.date,
                    hotScore = dto.hotScore,
                    breaking = dto.breaking,
                    readTime = dto.readTime,
                    summary = dto.summary,
                    whyItMatters = dto.whyItMatters,
                    url = dto.url,
                    poster = dto.poster,
                    tags = dto.tags,
                    reason = dto.reason,
                    shortHook = dto.shortHook,
                    longAngle = dto.longAngle,
                    tier = 1,
                )
            }
        }.getOrDefault(emptyList())

    fun loadDefaultTopics(): List<Topic> =
        runCatching {
            json.decodeFromString<List<SeedTopicDto>>(readAsset("default_topics.json")).map {
                Topic(id = it.id, name = it.name, description = it.desc, isFollowed = it.followed)
            }
        }.getOrDefault(emptyList())

    fun loadReporters(): List<ReporterAgent> =
        runCatching {
            json.decodeFromString<List<SeedReporterDto>>(readAsset("newsroom_reporters.json")).map {
                ReporterAgent(it.id, it.name, it.scope, it.schedule, it.status, it.discovered)
            }
        }.getOrDefault(emptyList())

    fun loadRankingPillars(): List<RankingPillar> =
        runCatching {
            json.decodeFromString<List<RankingPillar>>(readAsset("ranking_pillars.json"))
        }.getOrDefault(emptyList())

    fun loadRankingCategories(): List<RankingCategory> =
        runCatching {
            json.decodeFromString<List<RankingCategory>>(readAsset("ranking_categories.json"))
        }.getOrDefault(emptyList())

    fun loadRankingPresets(): List<RankingPreset> =
        runCatching {
            json.decodeFromString<List<RankingPreset>>(readAsset("ranking_presets.json"))
        }.getOrDefault(emptyList())

    fun loadBenchmarks(): List<BenchmarkRegistryItem> =
        runCatching {
            json.decodeFromString<List<BenchmarkRegistryItem>>(readAsset("benchmark_registry.json"))
        }.getOrDefault(emptyList())

    fun loadPowerIndexModels(): List<RankedModel> =
        runCatching {
            json.decodeFromString<List<SeedModelDto>>(readAsset("power_index_models.json")).map { d ->
                val priceDisplay = when {
                    d.pricingNote.isNotBlank() -> d.pricingNote
                    d.openWeight && d.blendedPriceUsd == null && d.inputPriceUsd == null -> "Open-Weight · Free"
                    d.inputPriceUsd != null && d.outputPriceUsd != null && d.inputPriceUsd != d.outputPriceUsd ->
                        "$${"%.2f".format(d.inputPriceUsd)} in · $${"%.2f".format(d.outputPriceUsd)} out / 1M"
                    d.blendedPriceUsd != null && d.blendedPriceUsd > 0.0 -> "$${"%.2f".format(d.blendedPriceUsd)} ${d.priceUnit}"
                    else -> d.availability.ifBlank { "Check provider" }
                }
                val ramGb = Regex("""(\d+)\s*GB""", RegexOption.IGNORE_CASE)
                    .find(d.memoryReq)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                val topScore = d.primaryScores.values.maxOrNull() ?: 0.0
                val blended = d.blendedPriceUsd ?: d.inputPriceUsd
                val valueScore = if (blended != null && blended > 0) topScore / blended else if (d.openWeight) topScore else 0.0

                RankedModel(
                    id = d.id,
                    name = d.name,
                    provider = d.provider,
                    releaseDate = d.releaseDate,
                    license = d.license,
                    licenseType = if (d.openWeight) "Open-Weight" else "Commercial",
                    openWeight = d.openWeight,
                    architecture = d.architecture,
                    params = d.version,
                    contextWindow = d.contextWindow,
                    minRamGb = ramGb,
                    priceInputUsd = d.inputPriceUsd ?: d.blendedPriceUsd,
                    priceOutputUsd = d.outputPriceUsd,
                    priceBlendedUsd = d.blendedPriceUsd,
                    costPerTaskUsd = d.costPerTaskUsd,
                    priceUnit = d.priceUnit.ifBlank { "per 1M tokens" },
                    priceDisplay = priceDisplay,
                    pricingNote = d.pricingNote,
                    tokPerSec = d.tokPerSec,
                    latencyNote = d.latencyNote,
                    hardwareReq = d.hardwareReq,
                    memoryReq = d.memoryReq,
                    modalities = d.modalities,
                    rankMove = d.rankMove,
                    verification = d.verification,
                    scoreLabel = d.scoreLabel,
                    sourceName = d.sourceName,
                    downloadUrl = d.downloadUrl.orEmpty(),
                    url = d.sourceUrl.ifBlank { d.docsUrl ?: "" },
                    status = d.availability,
                    categories = d.categories,
                    primaryMetric = topScore,
                    scores = d.primaryScores,
                    benchmarks = d.benchmarks,
                    history7d = d.history.`7d`,
                    history30d = d.history.`30d`,
                    history90d = d.history.`90d`,
                    historyAll = d.history.all,
                    significance = d.significance,
                    valueScore = valueScore,
                )
            }
        }.getOrDefault(emptyList())
}
