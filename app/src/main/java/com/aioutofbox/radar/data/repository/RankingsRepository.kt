package com.aioutofbox.radar.data.repository

import com.aioutofbox.radar.data.local.FollowedModelDao
import com.aioutofbox.radar.data.local.FollowedModelEntity
import com.aioutofbox.radar.data.remote.HuggingFaceApiService
import com.aioutofbox.radar.data.remote.OpenRouterApiService
import com.aioutofbox.radar.data.remote.OpenRouterModelDto
import com.aioutofbox.radar.data.seed.SeedDataLoader
import com.aioutofbox.radar.domain.model.BenchmarkRegistryItem
import com.aioutofbox.radar.domain.model.RankedModel
import com.aioutofbox.radar.domain.model.RankingAlertLog
import com.aioutofbox.radar.domain.model.RankingCategory
import com.aioutofbox.radar.domain.model.RankingPillar
import com.aioutofbox.radar.domain.model.RankingPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Pure Kotlin pricing parser & matcher for OpenRouter `/api/v1/models` responses.
 * Converts per-token USD strings into USD per 1M tokens without touching unrelated benchmark scores.
 */
object OpenRouterPricingSync {
    private val SLUG_STRIP = Regex("""[^a-z0-9]+""")

    fun parsePerMillionUsd(rawPerToken: String?): Double? {
        val v = rawPerToken?.trim()?.toDoubleOrNull() ?: return null
        if (v.isNaN() || v.isInfinite() || v < 0.0) return null
        // Guard against bogus outlier values (> $500 per 1M tokens)
        val perM = v * 1_000_000.0
        return if (perM <= 500.0) perM else null
    }

    fun normalizeKey(value: String): String =
        value.lowercase(Locale.US)
            .substringBefore(':')
            .substringAfterLast('/')
            .replace(SLUG_STRIP, "")

    fun applyLivePricing(
        models: List<RankedModel>,
        remote: List<OpenRouterModelDto>,
    ): Pair<List<RankedModel>, Int> {
        if (remote.isEmpty()) return models to 0

        // Index canonical OpenRouter endpoints (skip free/proxy aliases so paid rows are never zeroed erroneously)
        val index = HashMap<String, OpenRouterModelDto>(remote.size * 2)
        for (dto in remote) {
            if (dto.id.contains(":free", ignoreCase = true) || dto.id.contains(":nitro", ignoreCase = true)) continue
            val inPrice = parsePerMillionUsd(dto.pricing?.prompt)
            val outPrice = parsePerMillionUsd(dto.pricing?.completion)
            if (inPrice == null && outPrice == null) continue
            val idKey = normalizeKey(dto.id)
            val nameKey = normalizeKey(dto.name)
            if (idKey.length >= 4 && idKey !in index) index[idKey] = dto
            if (nameKey.length >= 4 && nameKey !in index) index[nameKey] = dto
        }

        var updatedCount = 0
        val next = models.map { m ->
            val match = index[normalizeKey(m.id)] ?: index[normalizeKey(m.name)] ?: return@map m
            val inUsd = parsePerMillionUsd(match.pricing?.prompt) ?: m.priceInputUsd
            val outUsd = parsePerMillionUsd(match.pricing?.completion) ?: m.priceOutputUsd
            // Ignore unverified zero prices on proprietary models
            if (!m.openWeight && (inUsd == 0.0 && outUsd == 0.0)) return@map m

            val changed = (inUsd != null && (m.priceInputUsd == null || abs(m.priceInputUsd - inUsd) >= 0.01)) ||
                (outUsd != null && (m.priceOutputUsd == null || abs(m.priceOutputUsd - outUsd) >= 0.01))
            val ctxLabel = match.contextLength?.takeIf { it > 0 }?.let { ctx ->
                if (ctx >= 1_000_000) "${ctx / 1_000_000}M" else "${ctx / 1_000}K"
            } ?: m.contextWindow

            val display = when {
                inUsd == 0.0 && outUsd == 0.0 -> "Free (OpenRouter)"
                inUsd != null && outUsd != null -> "$${"%.2f".format(Locale.US, inUsd)} in · $${"%.2f".format(Locale.US, outUsd)} out / 1M"
                inUsd != null -> "$${"%.2f".format(Locale.US, inUsd)} / 1M"
                else -> m.priceDisplay
            }

            if (changed) updatedCount++
            m.copy(
                priceInputUsd = inUsd,
                priceOutputUsd = outUsd,
                priceDisplay = display,
                contextWindow = ctxLabel,
            )
        }
        return next to updatedCount
    }
}

@Singleton
class RankingsRepository @Inject constructor(
    private val seedLoader: SeedDataLoader,
    private val followedDao: FollowedModelDao,
    private val hfApi: HuggingFaceApiService,
    private val openRouterApi: OpenRouterApiService,
) {
    val pillars: List<RankingPillar> by lazy { seedLoader.loadRankingPillars() }
    val categories: List<RankingCategory> by lazy { seedLoader.loadRankingCategories() }
    val presets: List<RankingPreset> by lazy { seedLoader.loadRankingPresets() }
    val benchmarks: List<BenchmarkRegistryItem> by lazy { seedLoader.loadBenchmarks() }

    private val _liveModels = MutableStateFlow(seedLoader.loadPowerIndexModels())
    val modelsFlow: StateFlow<List<RankedModel>> = _liveModels.asStateFlow()
    val models: List<RankedModel> get() = _liveModels.value

    val followedIds: Flow<List<String>> = followedDao.observeIds()

    private val _syncLabel = MutableStateFlow("Snapshot · Verified Dec 2026")
    val syncLabel: StateFlow<String> = _syncLabel.asStateFlow()

    private val _alertLogs = MutableStateFlow(
        listOf(
            RankingAlertLog("2026-12-16", "GPT-6.3 Astra climbed +2 to #3 on LMArena Agent Index (1,340)", "Rank Shift"),
            RankingAlertLog("2026-12-05", "FLUX 3.1 Image (Fast) debuted at 1,186 Elo on AA-Image-T2I v2.1", "New Release"),
            RankingAlertLog("2026-12-04", "Qwen4-35B-A3B (18 GB RAM) hit 76% on Artificial Analysis evals", "Open-Weight"),
        ),
    )
    val alertLogs: StateFlow<List<RankingAlertLog>> = _alertLogs.asStateFlow()

    suspend fun toggleFollow(modelId: String, currentlyFollowed: Boolean) = withContext(Dispatchers.IO) {
        if (currentlyFollowed) followedDao.unfollow(modelId)
        else followedDao.follow(FollowedModelEntity(modelId, System.currentTimeMillis()))
    }

    suspend fun refreshLivePulse(): Int = withContext(Dispatchers.IO) {
        var updates = 0
        var syncedPrices = 0
        val newLogs = _alertLogs.value.toMutableList()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        runCatching { hfApi.getTrendingModels(limit = 5) }.getOrNull()?.let { list ->
            if (list.isNotEmpty()) {
                updates += list.size
                val top = list.first()
                newLogs.add(0, RankingAlertLog(today, "Live HF Hub pulse: ${top.id} (${top.likes} likes/7d)", "Live Sync"))
            }
        }
        runCatching { openRouterApi.getModels() }.getOrNull()?.let { res ->
            if (res.data.isNotEmpty()) {
                val (updatedModels, priceChanges) = OpenRouterPricingSync.applyLivePricing(_liveModels.value, res.data)
                _liveModels.value = updatedModels
                syncedPrices = priceChanges
                updates += 1 + priceChanges
                val priceSummary = if (priceChanges > 0) " · $priceChanges live prices synced" else ""
                newLogs.add(0, RankingAlertLog(today, "OpenRouter live catalog: ${res.data.size} endpoints$priceSummary", "Live Sync"))
            }
        }
        _alertLogs.value = newLogs.distinctBy { it.title }.take(20)
        val hhmm = SimpleDateFormat("HH:mm", Locale.US).format(Date())
        _syncLabel.value = when {
            syncedPrices > 0 -> "Live Pricing ($syncedPrices) · $hhmm"
            updates > 0 -> "Live API Sync · $hhmm (Benchmarks: Dec 2026)"
            else -> "Cached Snapshot · Verified Dec 2026"
        }
        updates
    }

    fun formatPrice(usd: Double?, currency: String): String =
        ModelPricingFormatter.formatCurrencyAmount(usd, currency)
}

/**
 * Pure Kotlin USD/INR pricing formatter handling token APIs, media generation units
 * (image, second, 1K chars, minute, page, search, 3D asset), and free self-host weights.
 */
object ModelPricingFormatter {
    const val USD_TO_INR = 84.5

    fun shortUnit(priceUnit: String): String = when {
        priceUnit.contains("1M audio", true) -> "/1M tok"
        priceUnit.contains("1M", true) -> "/1M"
        priceUnit.contains("image", true) -> "/img"
        priceUnit.contains("second", true) -> "/sec"
        priceUnit.contains("minute", true) -> "/min"
        priceUnit.contains("1K chars", true) -> "/1K ch"
        priceUnit.contains("1K pages", true) -> "/1K pg"
        priceUnit.contains("1K searches", true) -> "/1K q"
        priceUnit.contains("3D asset", true) -> "/asset"
        priceUnit.contains("free", true) -> "Free"
        priceUnit.contains("partner", true) -> "Partner"
        priceUnit.contains("fleet", true) -> "Fleet"
        priceUnit.contains("research", true) -> "Research"
        else -> ""
    }

    fun formatCurrencyAmount(usd: Double?, currency: String, decimalsForTinyUsd: Boolean = false): String {
        if (usd == null) return "—"
        if (usd == 0.0) return if (currency == "INR") "₹0" else "$0"
        return if (currency == "INR") {
            val inr = usd * USD_TO_INR
            when {
                inr >= 100.0 -> "₹${"%.0f".format(Locale.US, inr)}"
                inr >= 1.0 -> "₹${"%.2f".format(Locale.US, inr).removeSuffix(".00")}"
                else -> "₹${"%.2f".format(Locale.US, inr)}"
            }
        } else {
            when {
                decimalsForTinyUsd && usd < 0.05 -> "$${"%.3f".format(Locale.US, usd)}"
                usd < 0.10 -> "$${"%.3f".format(Locale.US, usd).trimEnd('0').trimEnd('.')}"
                else -> "$${"%.2f".format(Locale.US, usd)}"
            }
        }
    }

    fun compactRowPrice(model: RankedModel, currency: String): String {
        val unit = shortUnit(model.priceUnit)
        val inUsd = model.priceInputUsd
        val outUsd = model.priceOutputUsd
        val blend = model.priceBlendedUsd

        if (model.openWeight && (inUsd == null || inUsd == 0.0) && (blend == null || blend == 0.0)) {
            return "Free · Self-host"
        }
        if (unit in listOf("Partner", "Fleet", "Research")) return unit
        if (inUsd == null && blend == null) return model.priceDisplay.ifBlank { "Check provider" }

        return when {
            unit == "/1M" && inUsd != null && outUsd != null && inUsd != outUsd -> {
                "${formatCurrencyAmount(inUsd, currency)} in · ${formatCurrencyAmount(outUsd, currency)} out"
            }
            inUsd != null && inUsd > 0.0 -> "${formatCurrencyAmount(inUsd, currency, true)}$unit"
            blend != null && blend > 0.0 -> "${formatCurrencyAmount(blend, currency, true)}$unit"
            model.openWeight -> "Free · Self-host"
            else -> model.priceDisplay.ifBlank { "—" }
        }
    }

    fun dualCurrencyLabel(usd: Double?, unit: String = ""): String {
        if (usd == null) return "Undisclosed"
        if (usd == 0.0) return "Free ($0 / ₹0)"
        val suffix = shortUnit(unit).takeIf { it.startsWith("/") }.orEmpty()
        return "${formatCurrencyAmount(usd, "USD", true)}$suffix  ·  ${formatCurrencyAmount(usd, "INR")}$suffix"
    }
}
