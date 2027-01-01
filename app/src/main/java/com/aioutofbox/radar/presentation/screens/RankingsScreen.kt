package com.aioutofbox.radar.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aioutofbox.radar.data.repository.ModelPricingFormatter
import com.aioutofbox.radar.domain.model.RankedModel
import com.aioutofbox.radar.platform.util.PlatformUtils
import com.aioutofbox.radar.presentation.components.EditorialSplineTrendChart
import com.aioutofbox.radar.presentation.components.ModelComparisonVerticalChart
import com.aioutofbox.radar.presentation.components.NoirPullToRefreshContainer
import com.aioutofbox.radar.presentation.components.NoirSwitch
import com.aioutofbox.radar.presentation.components.ProviderLogoBadge
import com.aioutofbox.radar.presentation.components.StatusPill
import com.aioutofbox.radar.presentation.components.VerticalScoreBarChart
import com.aioutofbox.radar.presentation.components.seriesForRange
import com.aioutofbox.radar.presentation.theme.NoirIcons
import com.aioutofbox.radar.presentation.theme.NoirLayout
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme
import com.aioutofbox.radar.presentation.viewmodel.RankingsViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RankingsScreen(
    viewModel: RankingsViewModel = hiltViewModel(),
    listState: LazyListState = rememberLazyListState(),
    bottomClearance: androidx.compose.ui.unit.Dp = NoirSpacing.dockBottomClearance,
) {
    val palette = NoirTheme.palette
    val isMinimal = NoirTheme.isMinimal
    val context = LocalContext.current

    val selectedTab by viewModel.selectedTab.collectAsState()
    val selectedLicenseNode by viewModel.selectedLicenseNode.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val selectedPreset by viewModel.selectedPreset.collectAsState()
    val trendRange by viewModel.trendRange.collectAsState()
    val compareIds by viewModel.compareIds.collectAsState()
    val models by viewModel.filteredModels.collectAsState()
    val categoryCounts by viewModel.categoryCounts.collectAsState()
    val parentCounts by viewModel.parentNodeCounts.collectAsState()
    val syncLabel by viewModel.syncLabel.collectAsState()
    val alertLogs by viewModel.alertLogs.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val refreshState by viewModel.refreshState.collectAsState()
    val modalModel by viewModel.selectedModel.collectAsState()

    val tabs = remember {
        listOf(
            "leaderboard" to "Leaderboard",
            "compare" to "Compare",
            "trends" to "Trends",
            "benchmarks" to "Benchmarks",
            "alerts" to "Alerts",
        )
    }

    val activeCatObj = remember(selectedCategory) {
        viewModel.childCategories.firstOrNull { it.id == selectedCategory }
            ?: viewModel.categories.firstOrNull { it.id == selectedCategory }
    }

    val compactPresets = remember {
        listOf(
            "all" to "Top Ranked",
            "best-inr" to "Best Value",
            "low-memory" to "Edge / Local",
            "following" to "★ Following",
        )
    }

    NoirPullToRefreshContainer(
        refreshState = refreshState,
        onRefresh = { viewModel.refreshLivePulse() },
        onDismissStatus = { viewModel.dismissRefreshStatus() },
        refreshLabel = "Syncing index",
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = NoirLayout.maxFeedWidth),
                contentPadding = PaddingValues(
                    start = if (isMinimal) NoirSpacing.minimalHorizontal else NoirSpacing.pageHorizontal,
                    end = if (isMinimal) NoirSpacing.minimalHorizontal else NoirSpacing.pageHorizontal,
                    top = if (isMinimal) NoirSpacing.lg else NoirSpacing.md,
                    bottom = bottomClearance,
                ),
                verticalArrangement = Arrangement.spacedBy(if (isMinimal) NoirSpacing.md else NoirSpacing.sm),
            ) {
                // Editorial Header
                item(key = "rankings-header", contentType = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(NoirSpacing.xxs)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                if (isMinimal) "Rankings" else "AI POWER INDEX",
                                style = if (isMinimal) MaterialTheme.typography.displayMedium else MaterialTheme.typography.labelSmall,
                                color = if (isMinimal) palette.textPrimary else palette.accentPrimary,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // Dual currency toggle pill
                                Surface(
                                    shape = RoundedCornerShape(NoirRadius.pill),
                                    color = palette.bgSurface,
                                    border = BorderStroke(NoirStroke.hairline, palette.accentPrimary.copy(alpha = 0.45f)),
                                    modifier = Modifier.clickable { viewModel.toggleCurrency() },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            if (prefs.currency == "INR") "₹ INR" else "$ USD",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.accentPrimary,
                                        )
                                        Text(
                                            "⇄",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.refreshLivePulse() },
                                    enabled = !isRefreshing,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(NoirIcons.Refresh, contentDescription = "Sync rankings pulse", tint = palette.accentPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        if (!isMinimal) {
                            Text("Model Intelligence", style = MaterialTheme.typography.displayMedium, color = palette.textPrimary)
                        }
                        Text(
                            "$syncLabel · ${viewModel.allModels.size} models tracked",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                        )
                        Spacer(Modifier.height(NoirSpacing.xxs))
                        if (!isMinimal) {
                            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                        }
                    }
                }

                // Primary Mode Tabs
                item(key = "rankings-tabs", contentType = "tabs") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                        items(tabs, key = { it.first }) { (id, label) ->
                            val active = selectedTab == id
                            FilterChip(
                                selected = active,
                                onClick = { viewModel.selectTab(id) },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(NoirRadius.control),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = palette.bgSurface,
                                    labelColor = palette.textMuted,
                                    selectedContainerColor = palette.accentPrimary,
                                    selectedLabelColor = palette.accentFg,
                                ),
                            )
                        }
                    }
                }

                when (selectedTab) {
                    "leaderboard" -> {
                        // Two Prominent Parent Nodes: Commercial vs Open-Weights (with compact All toggle)
                        item(key = "rankings-parent-nodes") {
                            ParentLicenseNodeBar(
                                selectedNode = selectedLicenseNode,
                                totalCount = parentCounts.first,
                                commercialCount = parentCounts.second,
                                openWeightCount = parentCounts.third,
                                onSelect = viewModel::selectLicenseNode,
                            )
                        }

                        // Child Nodes: LLM, Coding, Agents, Image, Video, Reasoning, Multimodal, Speech, OCR...
                        item(key = "rankings-child-nodes") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(viewModel.childCategories, key = { it.id }) { cat ->
                                    val sel = cat.id == selectedCategory
                                    val count = categoryCounts[cat.id] ?: 0
                                    Surface(
                                        shape = RoundedCornerShape(NoirRadius.control),
                                        color = if (sel) palette.activeBg else palette.bgSurface2,
                                        border = BorderStroke(
                                            NoirStroke.hairline,
                                            if (sel) palette.accentPrimary.copy(alpha = 0.65f) else palette.borderSubtle,
                                        ),
                                        modifier = Modifier.clickable { viewModel.selectCategory(cat.id) },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Text(
                                                shortCategoryLabel(cat.id, cat.label),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                                                ),
                                                color = if (sel) palette.accentPrimary else palette.textMuted,
                                            )
                                            Text(
                                                "$count",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                color = if (sel) palette.accentPrimary.copy(alpha = 0.85f) else palette.textSecondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Sort / lens presets
                        item(key = "rankings-presets") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(compactPresets, key = { it.first }) { (id, label) ->
                                    val active = selectedPreset == id
                                    FilterChip(
                                        selected = active,
                                        onClick = { viewModel.selectPreset(id) },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                        shape = RoundedCornerShape(NoirRadius.control),
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = palette.bgSurface,
                                            labelColor = palette.textMuted,
                                            selectedContainerColor = palette.bgSurface2,
                                            selectedLabelColor = palette.textPrimary,
                                        ),
                                    )
                                }
                            }
                        }

                        // Hero Vertical Bar Graph (Top 10 models in active Parent → Child slice)
                        if (models.isNotEmpty()) {
                            item(key = "rankings-vertical-chart") {
                                VerticalScoreBarChart(
                                    models = models,
                                    categoryId = selectedCategory,
                                    unit = activeCatObj?.unit ?: "pts",
                                    currency = prefs.currency,
                                    onOpenModel = { viewModel.openModelProfile(it) },
                                )
                            }
                        }

                        // Methodology & Benchmark Source Strip
                        if (activeCatObj != null) {
                            item(key = "rankings-methodology") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(NoirRadius.card),
                                    color = palette.bgSurface,
                                    border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                                ) {
                                    Column(modifier = Modifier.padding(NoirSpacing.sm), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${activeCatObj.metricLabel} (${activeCatObj.unit})", style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                                            Text(activeCatObj.sourceName, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                        }
                                        Text(activeCatObj.methodology, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                    }
                                }
                            }
                        }

                        // Complete Ranked Table (10–28 models, logos, clean USD/INR pricing)
                        item(key = "rankings-list") {
                            if (models.isEmpty()) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(NoirRadius.card),
                                    color = palette.bgSurface,
                                    border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(NoirSpacing.lg),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs),
                                    ) {
                                        Text("No models match this filter", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        Text("Switch parent node or reset lens to explore all ${viewModel.allModels.size} models.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                        TextButton(onClick = {
                                            viewModel.selectLicenseNode("all")
                                            viewModel.selectPreset("all")
                                        }) {
                                            Text("Reset Filters", color = palette.accentPrimary)
                                        }
                                    }
                                }
                            } else {
                                val maxScore = models.maxOfOrNull { it.scores[selectedCategory] ?: it.primaryMetric }?.coerceAtLeast(1.0) ?: 1.0
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(NoirRadius.card),
                                    color = palette.bgSurface,
                                    border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = NoirSpacing.sm, vertical = 4.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp, horizontal = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                "${models.size} MODELS · ${when (selectedLicenseNode) {
                                                    "commercial" -> "COMMERCIAL"
                                                    "open-weights" -> "OPEN-WEIGHTS"
                                                    else -> "ALL LICENSES"
                                                }}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                color = palette.textSecondary,
                                            )
                                            Text(
                                                if (prefs.currency == "INR") "Prices in INR (₹84.5/$)" else "Prices in USD ($)",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                color = palette.textMuted,
                                            )
                                        }
                                        HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)

                                        models.forEachIndexed { idx, model ->
                                            if (idx > 0) HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                                            val score = model.scores[selectedCategory] ?: model.primaryMetric
                                            val ratio = (score / maxScore).toFloat().coerceIn(0.08f, 1f)
                                            HorizontalRankRow(
                                                rank = idx + 1,
                                                model = model,
                                                score = score,
                                                ratio = ratio,
                                                priceLine = ModelPricingFormatter.compactRowPrice(model, prefs.currency),
                                                unitLabel = ModelPricingFormatter.shortUnit(model.priceUnit),
                                                onClick = { viewModel.openModelProfile(model) },
                                                onToggleFollow = { viewModel.toggleFollow(model) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "compare" -> {
                        item(key = "cmp-picker") {
                            Column(verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                                ParentLicenseNodeBar(
                                    selectedNode = selectedLicenseNode,
                                    totalCount = parentCounts.first,
                                    commercialCount = parentCounts.second,
                                    openWeightCount = parentCounts.third,
                                    onSelect = viewModel::selectLicenseNode,
                                )
                                Text("Select up to 3 models to compare side by side:", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val pool = when (selectedLicenseNode) {
                                        "commercial" -> viewModel.allModels.filter { !it.openWeight }
                                        "open-weights" -> viewModel.allModels.filter { it.openWeight }
                                        else -> viewModel.allModels
                                    }.take(24)
                                    items(pool, key = { it.id }) { m ->
                                        val selected = m.id in compareIds
                                        Surface(
                                            shape = RoundedCornerShape(NoirRadius.control),
                                            color = if (selected) palette.activeBg else palette.bgSurface,
                                            border = BorderStroke(
                                                NoirStroke.hairline,
                                                if (selected) palette.accentPrimary else palette.borderSubtle,
                                            ),
                                            modifier = Modifier.clickable { viewModel.toggleCompare(m.id) },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                ProviderLogoBadge(m.provider, m.name, size = 18.dp)
                                                Text(
                                                    m.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) palette.accentPrimary else palette.textMuted,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val comparedModels = viewModel.allModels.filter { it.id in compareIds }
                        if (comparedModels.size >= 2) {
                            item(key = "cmp-chart") {
                                ModelComparisonVerticalChart(models = comparedModels)
                            }
                        }

                        items(comparedModels, key = { "cmp-${it.id}" }) { m ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.openModelProfile(m) },
                                shape = RoundedCornerShape(NoirRadius.card),
                                color = palette.bgSurface,
                                border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                            ) {
                                Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        ProviderLogoBadge(m.provider, m.name, size = 34.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.name, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 17.sp), color = palette.textPrimary)
                                            Text("${m.provider} · ${m.architecture}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 1)
                                        }
                                        StatusPill(
                                            m.licenseType,
                                            if (m.openWeight) palette.semanticGreen.copy(alpha = 0.14f) else palette.activeBg,
                                            if (m.openWeight) palette.semanticGreen else palette.accentPrimary,
                                        )
                                    }
                                    HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                                    SpecPair("Input Price", ModelPricingFormatter.dualCurrencyLabel(m.priceInputUsd, m.priceUnit))
                                    if (m.priceOutputUsd != null && m.priceOutputUsd != m.priceInputUsd) {
                                        SpecPair("Output Price", ModelPricingFormatter.dualCurrencyLabel(m.priceOutputUsd, m.priceUnit))
                                    }
                                    if (m.priceBlendedUsd != null && m.priceBlendedUsd > 0.0) {
                                        SpecPair("Blended Avg", ModelPricingFormatter.dualCurrencyLabel(m.priceBlendedUsd, m.priceUnit))
                                    }
                                    SpecPair("Context Window", m.contextWindow.ifBlank { "Undisclosed" })
                                    SpecPair("Speed", m.tokPerSec?.let { "${it.toInt()} tok/s" } ?: m.latencyNote.ifBlank { "—" })
                                    SpecPair("Release Date", m.releaseDate.ifBlank { "—" })
                                }
                            }
                        }
                    }

                    "trends" -> {
                        item(key = "tr-parent") {
                            ParentLicenseNodeBar(
                                selectedNode = selectedLicenseNode,
                                totalCount = parentCounts.first,
                                commercialCount = parentCounts.second,
                                openWeightCount = parentCounts.third,
                                onSelect = viewModel::selectLicenseNode,
                            )
                        }

                        val trendPool = (if (models.isNotEmpty()) models else viewModel.allModels).take(15)
                        item(key = "tr-spline-hero") {
                            EditorialSplineTrendChart(
                                models = trendPool,
                                trendRange = trendRange,
                                onSelectRange = viewModel::selectTrendRange,
                            )
                        }

                        items(trendPool, key = { "tr-${it.id}" }) { m ->
                            val series = seriesForRange(m, trendRange)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.openModelProfile(m) },
                                shape = RoundedCornerShape(NoirRadius.card),
                                color = palette.bgSurface,
                                border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                            ) {
                                Row(
                                    modifier = Modifier.padding(NoirSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    ProviderLogoBadge(m.provider, m.name, size = 30.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${m.provider} · ${ModelPricingFormatter.compactRowPrice(m, prefs.currency)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (series.size >= 2) {
                                        SparklineCanvas(points = series, modifier = Modifier.width(68.dp).height(26.dp))
                                        val delta = series.last() - series.first()
                                        Text(
                                            "${if (delta >= 0) "+" else ""}${"%.1f".format(delta).removeSuffix(".0")}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (delta >= 0) palette.semanticGreen else palette.semanticCrimson,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "benchmarks" -> {
                        items(viewModel.benchmarks, key = { it.id }) { bm ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(NoirRadius.card),
                                color = palette.bgSurface,
                                border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                            ) {
                                Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(NoirSpacing.xs)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(bm.name, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                        StatusPill(bm.status, palette.activeBg, palette.accentPrimary)
                                    }
                                    Text(bm.methodology, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                    Text("Sample: ${bm.sampleSize}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                    HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                                    bm.topEntries.forEachIndexed { idx, e ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${idx + 1}. ${e.model}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                            Text(e.score, style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                                        }
                                    }
                                    TextButton(onClick = { PlatformUtils.openExternalUrl(context, bm.url) }) {
                                        Text("View Leaderboard", style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(NoirIcons.ExternalLink, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }
                    }

                    "alerts" -> {
                        item(key = "al-rules") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(NoirRadius.card),
                                color = palette.bgSurface,
                                border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                            ) {
                                Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(NoirSpacing.sm)) {
                                    Text("RANKING WATCH RULES", style = MaterialTheme.typography.labelMedium, color = palette.accentPrimary)
                                    val rules = prefs.rankingAlertRules
                                    RuleToggle("New Model Releases", rules.newReleases) { viewModel.toggleAlertRule("newReleases", it) }
                                    RuleToggle("New #1 Leaders", rules.newLeaders) { viewModel.toggleAlertRule("newLeaders", it) }
                                    RuleToggle("Rank Shifts (±2)", rules.rankShifts) { viewModel.toggleAlertRule("rankShifts", it) }
                                    RuleToggle("Benchmark Records", rules.benchmarkRecords) { viewModel.toggleAlertRule("benchmarkRecords", it) }
                                    RuleToggle("API Price Drops", rules.priceDrops) { viewModel.toggleAlertRule("priceDrops", it) }
                                    RuleToggle("Open-Weight Drops", rules.openWeight) { viewModel.toggleAlertRule("openWeight", it) }
                                }
                            }
                        }
                        items(alertLogs, key = { "${it.ts}-${it.title}" }) { log ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(NoirRadius.card),
                                color = palette.bgSurface,
                                border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                            ) {
                                Column(modifier = Modifier.padding(NoirSpacing.sm), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        StatusPill(log.kind, palette.activeBg, palette.accentPrimary)
                                        Text(log.ts, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    }
                                    Text(log.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Rich Scrollable Model Profile & Full USD/INR Pricing Breakdown Sheet
    if (modalModel != null) {
        val m = modalModel!!
        ModalBottomSheet(onDismissRequest = { viewModel.openModelProfile(null) }, containerColor = palette.bgElevated) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NoirSpacing.lg, vertical = NoirSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(NoirSpacing.sm),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProviderLogoBadge(m.provider, m.name, size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.provider.uppercase(), style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                        Text(m.name, style = MaterialTheme.typography.headlineLarge.copy(fontSize = 22.sp), color = palette.textPrimary)
                    }
                    StatusPill(
                        m.licenseType,
                        if (m.openWeight) palette.semanticGreen.copy(alpha = 0.14f) else palette.activeBg,
                        if (m.openWeight) palette.semanticGreen else palette.accentPrimary,
                    )
                }

                if (m.significance.isNotBlank()) {
                    Text(m.significance, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                }

                // Detailed USD & INR Pricing Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NoirRadius.card),
                    color = palette.bgSurface,
                    border = BorderStroke(NoirStroke.hairline, palette.accentPrimary.copy(alpha = 0.35f)),
                ) {
                    Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("PRICING BREAKDOWN (USD · INR)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.accentPrimary)
                            Text("₹${ModelPricingFormatter.USD_TO_INR}/$", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                        SpecPair("Unit", m.priceUnit.ifBlank { "per 1M tokens" })
                        SpecPair("Input / Base", ModelPricingFormatter.dualCurrencyLabel(m.priceInputUsd, m.priceUnit))
                        if (m.priceOutputUsd != null && m.priceOutputUsd != m.priceInputUsd) {
                            SpecPair("Output", ModelPricingFormatter.dualCurrencyLabel(m.priceOutputUsd, m.priceUnit))
                        }
                        if (m.priceBlendedUsd != null && m.priceBlendedUsd > 0.0) {
                            SpecPair("Blended Avg", ModelPricingFormatter.dualCurrencyLabel(m.priceBlendedUsd, m.priceUnit))
                        }
                        if (m.costPerTaskUsd != null && m.costPerTaskUsd > 0.0) {
                            SpecPair("Est. Cost / Task", ModelPricingFormatter.dualCurrencyLabel(m.costPerTaskUsd))
                        }
                        if (m.pricingNote.isNotBlank()) {
                            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)
                            Text(m.pricingNote, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                    }
                }

                // Technical Specs
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NoirRadius.card),
                    color = palette.bgSurface,
                    border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
                ) {
                    Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SPECIFICATIONS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.accentPrimary)
                        SpecPair("License", m.license.ifBlank { m.licenseType })
                        SpecPair("Architecture", m.architecture.ifBlank { "—" })
                        SpecPair("Context / Output", m.contextWindow.ifBlank { "Undisclosed" })
                        SpecPair("Release Date", m.releaseDate.ifBlank { "—" })
                        if (m.tokPerSec != null) SpecPair("Speed", "${m.tokPerSec.toInt()} tok/sec")
                        if (m.hardwareReq.isNotBlank()) SpecPair("Hardware", m.hardwareReq)
                        if (m.memoryReq.isNotBlank()) SpecPair("Memory / VRAM", m.memoryReq)
                        if (m.modalities.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp),
                            ) {
                                m.modalities.forEach { mod ->
                                    StatusPill(mod, palette.bgSurface2, palette.textSecondary)
                                }
                            }
                        }
                    }
                }

                if (m.benchmarks.isNotEmpty()) {
                    Text("VERIFIED BENCHMARKS", style = MaterialTheme.typography.labelMedium, color = palette.accentPrimary)
                    m.benchmarks.forEach { bm ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(bm.name, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                            Text(bm.score, style = MaterialTheme.typography.labelSmall, color = palette.accentPrimary)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = { viewModel.toggleCompare(m.id) }) {
                        Text(if (m.id in compareIds) "✓ In Compare" else "+ Compare", style = MaterialTheme.typography.labelMedium, color = palette.accentPrimary)
                    }
                    if (m.url.startsWith("https://")) {
                        TextButton(onClick = { PlatformUtils.openExternalUrl(context, m.url) }) {
                            Text("Source", style = MaterialTheme.typography.labelMedium, color = palette.accentPrimary)
                            Spacer(Modifier.width(4.dp))
                            Icon(NoirIcons.ExternalLink, contentDescription = null, tint = palette.accentPrimary, modifier = Modifier.size(14.dp))
                        }
                    }
                    if (m.downloadUrl.startsWith("https://")) {
                        TextButton(onClick = { PlatformUtils.openExternalUrl(context, m.downloadUrl) }) {
                            Text("Weights", style = MaterialTheme.typography.labelMedium, color = palette.semanticGreen)
                        }
                    }
                }
                Spacer(Modifier.height(NoirSpacing.xl))
            }
        }
    }
}

/**
 * Two primary parent nodes: **Commercial** vs **Open-Weights** (plus compact **All** toggle).
 */
@Composable
private fun ParentLicenseNodeBar(
    selectedNode: String,
    totalCount: Int,
    commercialCount: Int,
    openWeightCount: Int,
    onSelect: (String) -> Unit,
) {
    val palette = NoirTheme.palette
    val items = listOf(
        Triple("all", "All", totalCount),
        Triple("commercial", "Commercial", commercialCount),
        Triple("open-weights", "Open-Weights", openWeightCount),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NoirRadius.card),
        color = palette.bgSurface,
        border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items.forEach { (id, label, count) ->
                val active = selectedNode == id
                val activeTint = when (id) {
                    "open-weights" -> palette.semanticGreen
                    "commercial" -> Color(0xFF38BDF8)
                    else -> palette.accentPrimary
                }
                val bg = if (active) activeTint.copy(alpha = 0.16f) else Color.Transparent
                val border = if (active) BorderStroke(1.dp, activeTint.copy(alpha = 0.55f)) else null

                Surface(
                    modifier = Modifier
                        .weight(if (id == "all") 0.72f else 1.15f)
                        .clickable { onSelect(id) },
                    shape = RoundedCornerShape(NoirRadius.control),
                    color = bg,
                    border = border,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp,
                            ),
                            color = if (active) activeTint else palette.textMuted,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "$count",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = if (active) activeTint.copy(alpha = 0.9f) else palette.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalRankRow(
    rank: Int,
    model: RankedModel,
    score: Double,
    ratio: Float,
    priceLine: String,
    unitLabel: String,
    onClick: () -> Unit,
    onToggleFollow: () -> Unit,
) {
    val palette = NoirTheme.palette
    val barBrush = when {
        palette.isChromatic && rank == 1 -> Brush.horizontalGradient(listOf(palette.joyrideViolet, palette.joyrideCyan))
        rank == 1 -> Brush.horizontalGradient(listOf(palette.accentPrimary, palette.accentSecondary))
        model.openWeight -> Brush.horizontalGradient(listOf(palette.semanticGreen.copy(alpha = 0.72f), palette.semanticGreen.copy(alpha = 0.2f)))
        else -> Brush.horizontalGradient(listOf(Color(0xFF38BDF8).copy(alpha = 0.65f), Color(0xFF38BDF8).copy(alpha = 0.18f)))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.width(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    rank.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                    color = if (rank <= 3) palette.accentPrimary else palette.textSecondary,
                )
                if (model.rankMove != 0) {
                    Text(
                        if (model.rankMove > 0) "▲${model.rankMove}" else "▼${-model.rankMove}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 9.sp),
                        color = if (model.rankMove > 0) palette.semanticGreen else palette.semanticCrimson,
                    )
                }
            }
            ProviderLogoBadge(model.provider, model.name, size = 32.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        model.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (model.openWeight) palette.semanticGreen.copy(alpha = 0.14f) else Color(0xFF38BDF8).copy(alpha = 0.12f),
                    ) {
                        Text(
                            if (model.openWeight) "OW" else "API",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold, lineHeight = 9.sp),
                            color = if (model.openWeight) palette.semanticGreen else Color(0xFF38BDF8),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    "${model.provider} · ${model.releaseDate.take(7).ifBlank { "2026" }}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (unitLabel.startsWith("/") && !priceLine.contains(unitLabel) && !priceLine.startsWith("Free")) "$priceLine $unitLabel" else priceLine,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                    color = if (priceLine.startsWith("Free")) palette.semanticGreen else palette.accentPrimary.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (score >= 100.0) "%,.0f".format(score) else "%.1f".format(score).removeSuffix(".0"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                    color = if (rank == 1) palette.accentPrimary else palette.textPrimary,
                )
            }
            IconButton(onClick = onToggleFollow, modifier = Modifier.size(28.dp)) {
                Icon(
                    if (model.isFollowed) NoirIcons.StarFilled else NoirIcons.Star,
                    contentDescription = "Follow ${model.name}",
                    tint = if (model.isFollowed) palette.accentPrimary else palette.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 32.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(palette.bgSurface2),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barBrush),
            )
        }
    }
}

private fun shortCategoryLabel(id: String, fallback: String): String = when (id) {
    "general-llm" -> "LLM"
    "coding" -> "Coding"
    "agentic-coding" -> "Agents"
    "image-gen" -> "Image"
    "video-gen" -> "Video"
    "reasoning" -> "Reasoning"
    "embedding" -> "Embeddings"
    "reranking" -> "Rerank"
    "tts" -> "Speech"
    "multimodal" -> "Multimodal"
    "ocr" -> "OCR"
    "3d-gen" -> "3D"
    "robotics" -> "Robotics"
    "slm" -> "Small/Edge"
    else -> fallback
}

@Composable
private fun SpecPair(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = NoirTheme.palette.textSecondary)
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = NoirTheme.palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SparklineCanvas(points: List<Double>, modifier: Modifier = Modifier) {
    val palette = NoirTheme.palette
    val min = points.minOrNull() ?: 0.0
    val max = points.maxOrNull() ?: 1.0
    val span = (max - min).takeIf { it > 0.0 } ?: 1.0
    val color = if (points.last() >= points.first()) palette.semanticGreen else palette.semanticCrimson

    Canvas(modifier = modifier) {
        val path = Path()
        points.forEachIndexed { idx, v ->
            val x = (idx.toFloat() / (points.size - 1).coerceAtLeast(1)) * size.width
            val y = size.height - (((v - min) / span).toFloat() * (size.height - 6f)) - 3f
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = color, style = Stroke(width = 2.5f, cap = StrokeCap.Round))
        val lastY = size.height - (((points.last() - min) / span).toFloat() * (size.height - 6f)) - 3f
        drawCircle(color = color, radius = 3.5f, center = Offset(size.width, lastY))
    }
}

@Composable
private fun RuleToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = NoirTheme.palette.textPrimary)
        NoirSwitch(checked = checked, onCheckedChange = onChange)
    }
}
