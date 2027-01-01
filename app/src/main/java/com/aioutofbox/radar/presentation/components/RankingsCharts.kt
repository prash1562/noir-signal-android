package com.aioutofbox.radar.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aioutofbox.radar.data.repository.ModelPricingFormatter
import com.aioutofbox.radar.domain.model.RankedModel
import com.aioutofbox.radar.presentation.theme.NoirRadius
import com.aioutofbox.radar.presentation.theme.NoirSpacing
import com.aioutofbox.radar.presentation.theme.NoirStroke
import com.aioutofbox.radar.presentation.theme.NoirTheme
import kotlin.math.max
import kotlin.math.min

/**
 * Editorial Vertical Bar Graph Card for the Rankings Leaderboard (inspired by dark luxury analytics).
 * Displays Top 10 models in the active parent/child node with a hatched #1 leader highlight zone,
 * dashed Y-axis gridlines, provider vector logos beneath each column, and tap-to-inspect details.
 */
@Composable
fun VerticalScoreBarChart(
    models: List<RankedModel>,
    categoryId: String,
    unit: String,
    currency: String,
    onOpenModel: (RankedModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    val chartModels = remember(models, categoryId) { models.take(10) }
    if (chartModels.isEmpty()) return

    var selectedIdx by remember(chartModels) { mutableIntStateOf(0) }
    val safeIdx = selectedIdx.coerceIn(0, chartModels.lastIndex)
    val activeModel = chartModels[safeIdx]

    val scores = remember(chartModels, categoryId) {
        chartModels.map { it.scores[categoryId] ?: it.primaryMetric }
    }
    val maxVal = (scores.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
    val minRaw = scores.minOrNull() ?: 0.0
    // Start Y-axis near floor when values are tightly clustered Elo scores so vertical differences shine
    val axisMin = if (minRaw > maxVal * 0.65) (minRaw - (maxVal - minRaw) * 0.35).coerceAtLeast(0.0) else 0.0
    val axisSpan = (maxVal - axisMin).coerceAtLeast(1.0)

    val primaryBarColor = if (palette.isChromatic) palette.joyrideCyan else palette.accentPrimary
    val secondaryBarColor = if (!palette.isLight) Color(0xFF38BDF8) else Color(0xFF0284C7)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NoirRadius.card),
        color = palette.bgSurface,
        border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
    ) {
        Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(NoirSpacing.sm)) {
            // KPI Header reacting live to the tapped vertical bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenModel(activeModel) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProviderLogoBadge(activeModel.provider, activeModel.name, size = 34.dp)
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                activeModel.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "#${safeIdx + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = primaryBarColor,
                            )
                        }
                        Text(
                            "${activeModel.provider} · ${ModelPricingFormatter.compactRowPrice(activeModel, currency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        formatScoreValue(scores[safeIdx]),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = primaryBarColor,
                    )
                    Text(
                        unit.ifBlank { "pts" },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = palette.textMuted,
                    )
                }
            }

            HorizontalDivider(thickness = NoirStroke.hairline, color = palette.divider)

            // Y-axis + horizontally scrollable vertical columns for crisp readability of 10 models
            Row(modifier = Modifier.fillMaxWidth()) {
                // Y-axis tick column
                Column(
                    modifier = Modifier
                        .width(38.dp)
                        .height(160.dp)
                        .padding(top = 18.dp, bottom = 2.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    listOf(axisMin + axisSpan, axisMin + axisSpan * 0.5, axisMin).forEach { tick ->
                        Text(
                            formatCompactAxis(tick),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = palette.textMuted,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))

                // Scrollable bar columns
                val barSlotWidth = 52.dp
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    chartModels.forEachIndexed { idx, model ->
                        val score = scores[idx]
                        val frac = ((score - axisMin) / axisSpan).toFloat().coerceIn(0.08f, 1f)
                        val isSelected = idx == safeIdx
                        val isTop = idx == 0

                        Column(
                            modifier = Modifier
                                .width(barSlotWidth)
                                .clickable {
                                    if (isSelected) onOpenModel(model) else selectedIdx = idx
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                formatCompactAxis(score),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = if (isSelected || isTop) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (isSelected) primaryBarColor else palette.textSecondary,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(4.dp))
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(142.dp),
                            ) {
                                val w = size.width
                                val h = size.height
                                // Horizontal gridlines matching Y-axis ticks
                                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                                listOf(0f, h * 0.5f, h - 1f).forEach { y ->
                                    drawLine(
                                        color = palette.divider,
                                        start = Offset(0f, y),
                                        end = Offset(w, y),
                                        strokeWidth = 1f,
                                        pathEffect = if (y < h - 2f) dash else null,
                                    )
                                }
                                // Subtle hatched focal zone behind selected column (Screenshot 6 signature)
                                if (isSelected) {
                                    clipRect(0f, 0f, w, h) {
                                        drawRect(
                                            color = primaryBarColor.copy(alpha = 0.06f),
                                            topLeft = Offset.Zero,
                                            size = Size(w, h),
                                        )
                                        var x = -h
                                        while (x < w + h) {
                                            drawLine(
                                                color = primaryBarColor.copy(alpha = 0.14f),
                                                start = Offset(x, h),
                                                end = Offset(x + h * 0.65f, 0f),
                                                strokeWidth = 1.2f,
                                            )
                                            x += 12f
                                        }
                                    }
                                }

                                val barW = w * 0.58f
                                val barH = (h * frac).coerceAtLeast(10f)
                                val left = (w - barW) / 2f
                                val top = h - barH
                                val barBrush = when {
                                    isSelected -> Brush.verticalGradient(
                                        listOf(primaryBarColor, primaryBarColor.copy(alpha = 0.35f)),
                                        startY = top,
                                        endY = h,
                                    )
                                    isTop -> Brush.verticalGradient(
                                        listOf(palette.accentPrimary.copy(alpha = 0.85f), palette.accentPrimary.copy(alpha = 0.25f)),
                                        startY = top,
                                        endY = h,
                                    )
                                    model.openWeight -> Brush.verticalGradient(
                                        listOf(palette.semanticGreen.copy(alpha = 0.72f), palette.semanticGreen.copy(alpha = 0.18f)),
                                        startY = top,
                                        endY = h,
                                    )
                                    else -> Brush.verticalGradient(
                                        listOf(secondaryBarColor.copy(alpha = 0.62f), secondaryBarColor.copy(alpha = 0.16f)),
                                        startY = top,
                                        endY = h,
                                    )
                                }
                                drawRoundRect(
                                    brush = barBrush,
                                    topLeft = Offset(left, top),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(10f, 10f),
                                )
                                // Crisp top highlight cap
                                drawLine(
                                    color = if (isSelected) Color.White.copy(alpha = 0.85f) else palette.textPrimary.copy(alpha = 0.28f),
                                    start = Offset(left + 4f, top + 1.5f),
                                    end = Offset(left + barW - 4f, top + 1.5f),
                                    strokeWidth = 2f,
                                    cap = StrokeCap.Round,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            ProviderLogoBadge(model.provider, model.name, size = 20.dp)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                shortModelLabel(model.name),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, lineHeight = 10.sp),
                                color = if (isSelected) palette.textPrimary else palette.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Legend row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChartLegendDot(secondaryBarColor.copy(alpha = 0.85f), "Commercial")
                ChartLegendDot(palette.semanticGreen.copy(alpha = 0.85f), "Open-Weights")
                Spacer(Modifier.weight(1f))
                Text(
                    "Tap bar · tap again for specs",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = palette.textMuted,
                )
            }
        }
    }
}

/**
 * Smooth cubic-Bezier spline trend chart directly inspired by the user's dark analytics references:
 * vivid primary curve with soft gradient area fill + hollow nodes + dashed comparison series +
 * hatched latest-period band + KPI header with Δ % pill.
 */
@Composable
fun EditorialSplineTrendChart(
    models: List<RankedModel>,
    trendRange: String,
    onSelectRange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    val chartModels = remember(models) { models.filter { seriesForRange(it, trendRange).size >= 2 }.take(2) }
    if (chartModels.isEmpty()) return

    val primary = chartModels[0]
    val secondary = chartModels.getOrNull(1)
    val pSeries = seriesForRange(primary, trendRange)
    val sSeries = secondary?.let { seriesForRange(it, trendRange) }.orEmpty()

    val allVals = pSeries + sSeries
    val rawMin = allVals.minOrNull() ?: 0.0
    val rawMax = allVals.maxOrNull() ?: 1.0
    val pad = ((rawMax - rawMin) * 0.22).coerceAtLeast(1.0)
    val yMin = (rawMin - pad).coerceAtLeast(0.0)
    val yMax = rawMax + pad
    val ySpan = (yMax - yMin).coerceAtLeast(1.0)

    val delta = pSeries.last() - pSeries.first()
    val deltaPct = if (pSeries.first() > 0.0) (delta / pSeries.first()) * 100.0 else 0.0

    val primaryStroke = if (palette.isChromatic) palette.joyrideCyan else Color(0xFF38BDF8)
    val secondaryStroke = palette.accentPrimary
    val xLabels = remember(trendRange) {
        when (trendRange) {
            "7d" -> listOf("D-6", "D-4", "D-2", "NOW")
            "90d" -> listOf("W1", "W4", "W8", "NOW")
            "all" -> listOf("Q1", "Q2", "Q3", "Q4")
            else -> listOf("D-30", "D-20", "D-10", "NOW")
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NoirRadius.card),
        color = palette.bgSurface,
        border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
    ) {
        Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(NoirSpacing.sm)) {
            // KPI Header + range pill toggles (matching Screenshot 7)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        formatScoreValue(pSeries.last()),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            primary.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                        )
                        Text(
                            "${if (delta >= 0) "↑ +" else "↓ "}${"%.1f".format(deltaPct)}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (delta >= 0) palette.semanticGreen else palette.semanticCrimson,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("7d", "30d", "90d", "all").forEach { range ->
                        val active = trendRange == range
                        Surface(
                            shape = RoundedCornerShape(NoirRadius.pill),
                            color = if (active) primaryStroke.copy(alpha = 0.16f) else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (active) primaryStroke else palette.borderSubtle,
                            ),
                            modifier = Modifier.clickable { onSelectRange(range) },
                        ) {
                            Text(
                                range.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                color = if (active) primaryStroke else palette.textMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Smooth spline canvas with Y-axis ticks & hatched latest window
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .width(38.dp)
                        .height(150.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    listOf(yMax, (yMin + yMax) / 2.0, yMin).forEach { v ->
                        Text(
                            formatCompactAxis(v),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = palette.textMuted,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                        val w = size.width
                        val h = size.height
                        val dashGrid = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                        listOf(4f, h * 0.5f, h - 4f).forEach { y ->
                            drawLine(
                                color = palette.divider,
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1f,
                                pathEffect = if (y < h - 8f) dashGrid else null,
                            )
                        }

                        // Subtle hatched focal zone on the latest interval (Screenshot 6 style)
                        val bandStart = w * 0.72f
                        val bandEnd = w * 0.94f
                        clipRect(bandStart, 4f, bandEnd, h - 4f) {
                            drawRect(
                                color = primaryStroke.copy(alpha = 0.05f),
                                topLeft = Offset(bandStart, 4f),
                                size = Size(bandEnd - bandStart, h - 8f),
                            )
                            var hx = bandStart - h
                            while (hx < bandEnd + h) {
                                drawLine(
                                    color = palette.textMuted.copy(alpha = 0.14f),
                                    start = Offset(hx, h),
                                    end = Offset(hx + h * 0.55f, 0f),
                                    strokeWidth = 1.2f,
                                )
                                hx += 12f
                            }
                        }

                        fun mapPoints(vals: List<Double>): List<Offset> {
                            val step = if (vals.size > 1) w / (vals.size - 1) else w
                            return vals.mapIndexed { i, v ->
                                val norm = ((v - yMin) / ySpan).toFloat().coerceIn(0f, 1f)
                                Offset(i * step, h - 8f - norm * (h - 16f))
                            }
                        }

                        fun buildSmoothPath(pts: List<Offset>): Path = Path().apply {
                            if (pts.isEmpty()) return@apply
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 0 until pts.lastIndex) {
                                val a = pts[i]
                                val b = pts[i + 1]
                                val midX = (a.x + b.x) / 2f
                                cubicTo(midX, a.y, midX, b.y, b.x, b.y)
                            }
                        }

                        // Secondary comparison dashed curve
                        if (sSeries.size >= 2) {
                            val sPts = mapPoints(sSeries)
                            val sPath = buildSmoothPath(sPts)
                            drawPath(
                                path = sPath,
                                color = secondaryStroke.copy(alpha = 0.85f),
                                style = Stroke(
                                    width = 3.2f,
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                                ),
                            )
                            sPts.forEach { pt ->
                                drawCircle(palette.bgSurface, radius = 4.5f, center = pt)
                                drawCircle(secondaryStroke, radius = 4.5f, center = pt, style = Stroke(width = 2.2f))
                            }
                        }

                        // Primary curve with gradient area fill & crisp hollow ring nodes
                        val pPts = mapPoints(pSeries)
                        val pPath = buildSmoothPath(pPts)
                        val fillPath = Path().apply {
                            addPath(pPath)
                            lineTo(pPts.last().x, h - 4f)
                            lineTo(pPts.first().x, h - 4f)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(primaryStroke.copy(alpha = 0.28f), primaryStroke.copy(alpha = 0.01f)),
                                startY = 0f,
                                endY = h,
                            ),
                        )
                        drawPath(
                            path = pPath,
                            color = primaryStroke,
                            style = Stroke(width = 4.2f, cap = StrokeCap.Round),
                        )
                        pPts.forEachIndexed { idx, pt ->
                            if (idx == pPts.lastIndex) {
                                drawCircle(primaryStroke.copy(alpha = 0.28f), radius = 10f, center = pt)
                                drawCircle(primaryStroke, radius = 5.5f, center = pt)
                            } else {
                                drawCircle(palette.bgSurface, radius = 5f, center = pt)
                                drawCircle(primaryStroke, radius = 5f, center = pt, style = Stroke(width = 2.8f))
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        xLabels.forEach { lbl ->
                            Text(
                                lbl,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = palette.textMuted,
                            )
                        }
                    }
                }
            }

            // Curve legend pills
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ChartLegendDot(primaryStroke, primary.name)
                if (secondary != null) {
                    ChartLegendDot(secondaryStroke, secondary.name)
                }
            }
        }
    }
}

/**
 * Grouped side-by-side vertical bar comparison chart for up to 3 selected models in the Compare tab.
 */
@Composable
fun ModelComparisonVerticalChart(
    models: List<RankedModel>,
    modifier: Modifier = Modifier,
) {
    val palette = NoirTheme.palette
    if (models.size < 2) return
    val seriesColors = listOf(
        if (palette.isChromatic) palette.joyrideCyan else palette.accentPrimary,
        Color(0xFF38BDF8),
        palette.semanticGreen,
    )

    val sharedMetrics = remember(models) {
        val candidates = listOf("general-llm", "coding", "agentic-coding", "reasoning", "multimodal", "image-gen", "video-gen", "tts", "ocr", "embedding", "reranking", "3d-gen", "slm", "robotics")
        candidates.filter { cat -> models.count { it.scores.containsKey(cat) } >= 2 }.take(4)
    }

    if (sharedMetrics.isEmpty()) return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NoirRadius.card),
        color = palette.bgSurface,
        border = BorderStroke(NoirStroke.hairline, palette.borderSubtle),
    ) {
        Column(modifier = Modifier.padding(NoirSpacing.md), verticalArrangement = Arrangement.spacedBy(NoirSpacing.sm)) {
            Text(
                "SIDE-BY-SIDE BENCHMARK GRAPH",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.accentPrimary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                sharedMetrics.forEach { metric ->
                    val metricVals = models.map { it.scores[metric] }
                    val valid = metricVals.filterNotNull()
                    val mMax = (valid.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
                    val mMin = valid.minOrNull() ?: 0.0
                    val base = if (mMin > mMax * 0.65) (mMin - (mMax - mMin) * 0.45).coerceAtLeast(0.0) else 0.0
                    val span = (mMax - base).coerceAtLeast(1.0)

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(112.dp).padding(horizontal = 6.dp)) {
                            val h = size.height
                            val count = models.size
                            val gap = 6f
                            val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(8f)
                            drawLine(palette.divider, Offset(0f, h - 1f), Offset(size.width, h - 1f), strokeWidth = 1f)
                            models.forEachIndexed { idx, m ->
                                val v = m.scores[metric] ?: return@forEachIndexed
                                val frac = ((v - base) / span).toFloat().coerceIn(0.1f, 1f)
                                val bh = (h * frac).coerceAtLeast(8f)
                                val x = idx * (barW + gap)
                                val c = seriesColors[idx % seriesColors.size]
                                drawRoundRect(
                                    brush = Brush.verticalGradient(listOf(c, c.copy(alpha = 0.25f)), startY = h - bh, endY = h),
                                    topLeft = Offset(x, h - bh),
                                    size = Size(barW, bh),
                                    cornerRadius = CornerRadius(6f, 6f),
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            metricLabel(metric),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = palette.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                models.forEachIndexed { idx, m ->
                    ChartLegendDot(seriesColors[idx % seriesColors.size], shortModelLabel(m.name))
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = NoirTheme.palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

fun seriesForRange(model: RankedModel, range: String): List<Double> = when (range) {
    "7d" -> model.history7d
    "90d" -> model.history90d
    "all" -> model.historyAll
    else -> model.history30d
}

private fun formatScoreValue(v: Double): String =
    if (v >= 100.0) "%,.0f".format(v) else "%.1f".format(v).removeSuffix(".0")

private fun formatCompactAxis(v: Double): String =
    if (v >= 1000.0) "%,.0f".format(v) else "%.1f".format(v).removeSuffix(".0")

private fun shortModelLabel(name: String): String =
    name
        .replace("Google ", "")
        .replace("OpenAI ", "")
        .replace("Amazon ", "")
        .replace("Anthropic ", "")
        .replace("Claude ", "C.")
        .replace("Gemini ", "Gem ")
        .replace("DeepSeek ", "DS ")
        .replace("Stable Diffusion", "SD")
        .replace("Midjourney", "MJ")
        .replace("Embedding", "Emb")
        .replace("Reranker", "Rer")
        .replace("Translate", "Tr")
        .take(9)

private fun metricLabel(id: String): String = when (id) {
    "general-llm" -> "LLM"
    "coding" -> "Coding"
    "agentic-coding" -> "Agents"
    "reasoning" -> "Reason"
    "multimodal" -> "Multi"
    "image-gen" -> "Image"
    "video-gen" -> "Video"
    "tts" -> "Speech"
    "ocr" -> "OCR"
    "embedding" -> "Embed"
    "reranking" -> "Rerank"
    "3d-gen" -> "3D"
    "slm" -> "SLM"
    "robotics" -> "Robot"
    else -> id
}
