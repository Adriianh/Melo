@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.HourStat
import com.github.adriianh.core.domain.model.PlaySource
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.SourceStat
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.TimeBucketStat
import com.github.adriianh.core.domain.model.currentStatsDate
import com.github.adriianh.core.domain.model.epochMsToLocalDateTimeParts
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_back
import com.github.adriianh.melo.resources.stats_a11y_show_chart
import com.github.adriianh.melo.resources.stats_a11y_show_table
import com.github.adriianh.melo.resources.stats_chart_empty
import com.github.adriianh.melo.resources.stats_detail_artist_moments
import com.github.adriianh.melo.resources.stats_detail_completion_high
import com.github.adriianh.melo.resources.stats_detail_completion_low
import com.github.adriianh.melo.resources.stats_detail_completion_mid
import com.github.adriianh.melo.resources.stats_detail_completion_title
import com.github.adriianh.melo.resources.stats_detail_date_day_month
import com.github.adriianh.melo.resources.stats_detail_peak_month
import com.github.adriianh.melo.resources.stats_detail_source_album
import com.github.adriianh.melo.resources.stats_detail_source_other
import com.github.adriianh.melo.resources.stats_detail_source_playlist
import com.github.adriianh.melo.resources.stats_detail_source_queue
import com.github.adriianh.melo.resources.stats_detail_source_radio
import com.github.adriianh.melo.resources.stats_detail_source_search
import com.github.adriianh.melo.resources.stats_detail_source_suggestion
import com.github.adriianh.melo.resources.stats_detail_time_afternoon
import com.github.adriianh.melo.resources.stats_detail_time_evening
import com.github.adriianh.melo.resources.stats_detail_time_morning
import com.github.adriianh.melo.resources.stats_detail_time_night
import com.github.adriianh.melo.resources.stats_detail_today
import com.github.adriianh.melo.resources.stats_detail_yesterday
import com.github.adriianh.melo.resources.stats_months_initials
import com.github.adriianh.melo.resources.stats_months_short
import com.github.adriianh.melo.resources.stats_summary_bar_peak
import com.github.adriianh.melo.resources.wrapped_months_full
import com.github.adriianh.melo.ui.stats.StatsTimeUnit
import com.github.adriianh.melo.ui.stats.buildMonthlyTimeline
import com.github.adriianh.melo.ui.stats.charts.BarChart
import com.github.adriianh.melo.ui.stats.charts.BarDatum
import com.github.adriianh.melo.ui.stats.charts.buildBarChartSummary
import com.github.adriianh.melo.ui.stats.charts.statsChartPalette
import com.github.adriianh.melo.ui.stats.formatCompactBarValue
import com.github.adriianh.melo.ui.stats.formatDurationForUnit
import com.github.adriianh.melo.ui.stats.formatHour12
import com.github.adriianh.melo.ui.stats.parseIsoDateParts
import com.github.adriianh.melo.ui.stats.statsCardContainerColor
import com.github.adriianh.melo.util.ColorUtils
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val MS_PER_DAY = 86_400_000L

internal data class DetailHeaderColors(
    val headerTopBg: Color,
    val headerBottomBg: Color,
    val titleColor: Color,
    val subtitleColor: Color,
    val accentColor: Color,
)

internal fun resolveDetailHeaderColors(
    tint: Color,
    baseSurface: Color,
    baseTextPrimary: Color,
    baseTextSecondary: Color,
): DetailHeaderColors {
    val topBg = lerp(baseSurface, tint, 0.28f)
    val safeTitle = ColorUtils.ensureContrast(baseTextPrimary, topBg, minContrast = 4.5f)
    val safeSubtitle = ColorUtils.ensureContrast(baseTextSecondary, topBg, minContrast = 4.5f)
    val safeAccent = ColorUtils.ensureContrast(tint, topBg, minContrast = 4.5f)
    return DetailHeaderColors(
        headerTopBg = topBg,
        headerBottomBg = baseSurface,
        titleColor = safeTitle,
        subtitleColor = safeSubtitle,
        accentColor = safeAccent,
    )
}

@Composable
internal fun detailCardContainerColor(): Color = statsCardContainerColor()

internal fun detailPrimaryButtonContentColor(accent: Color): Color {
    val isLight = accent.luminance() > 0.45f
    return if (isLight) Color(0xFF111111) else Color.White
}

@Composable
internal fun StatsDetailHeader(
    modifier: Modifier = Modifier,
    type: RankingTab,
    title: String,
    subtitle: String,
    artworkUrl: String?,
    tintColor: Color,
    isDesktop: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    eyebrow: String? = null,
    topBarTrailing: (@Composable () -> Unit)? = null,
    customArtwork: (@Composable (Modifier) -> Unit)? = null,
    headerActions: (@Composable () -> Unit)? = null,
) {
    val colors =
        resolveDetailHeaderColors(
            tint = tintColor,
            baseSurface = MeloColors.surface0,
            baseTextPrimary = MeloColors.textPrimary,
            baseTextSecondary = MeloColors.textSecondary,
        )
    val artShape = if (type == RankingTab.ARTISTS) CircleShape else RoundedCornerShape(18.dp)
    val artSize = if (isDesktop) 148.dp else 96.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (showBackButton || topBarTrailing != null) {
            StatsDetailHeaderTopBar(
                showBackButton = showBackButton,
                titleColor = colors.titleColor,
                onBack = onBack,
                topBarTrailing = topBarTrailing,
            )
        }
        Row(
            verticalAlignment = if (isDesktop) Alignment.Bottom else Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isDesktop) 22.dp else 16.dp),
        ) {
            StatsDetailHeaderArtwork(
                title = title,
                artworkUrl = artworkUrl,
                tintColor = tintColor,
                artSize = artSize,
                artShape = artShape,
                customArtwork = customArtwork,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (!eyebrow.isNullOrBlank()) {
                    Text(
                        text = eyebrow,
                        style = MeloType.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = title,
                    style = MeloType.titleLarge.copy(fontSize = if (isDesktop) 30.sp else 24.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MeloType.body,
                        color = colors.subtitleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isDesktop && headerActions != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    headerActions()
                }
            }
        }
        if (!isDesktop && headerActions != null) {
            headerActions()
        }
    }
}

@Composable
private fun StatsDetailHeaderTopBar(
    showBackButton: Boolean,
    titleColor: Color,
    onBack: () -> Unit,
    topBarTrailing: (@Composable () -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (showBackButton) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(Res.string.a11y_back),
                    tint = titleColor,
                )
            }
        } else {
            Box(modifier = Modifier.size(1.dp))
        }
        topBarTrailing?.invoke()
    }
}

@Composable
private fun StatsDetailHeaderArtwork(
    title: String,
    artworkUrl: String?,
    tintColor: Color,
    artSize: Dp,
    artShape: androidx.compose.ui.graphics.Shape,
    customArtwork: (@Composable (Modifier) -> Unit)?,
) {
    if (customArtwork != null) {
        customArtwork(Modifier.size(artSize))
        return
    }
    Box(
        modifier =
            Modifier
                .size(artSize)
                .clip(artShape)
                .background(
                    Brush.linearGradient(
                        listOf(tintColor, tintColor.copy(alpha = 0.55f)),
                    ),
                ),
        contentAlignment = Alignment.Center,
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            MeloAsyncImage(
                url = artworkUrl,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = title.take(1).uppercase(),
                style = MeloType.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

@Composable
internal fun DetailChartCard(
    modifier: Modifier = Modifier,
    title: String,
    insightText: String? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    showDataTable: Boolean,
    onToggleDataTable: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = detailCardContainerColor(),
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.cardBorder),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MeloType.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MeloColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (!insightText.isNullOrBlank()) {
                        Text(
                            text = insightText,
                            style = MeloType.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onToggleDataTable,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (showDataTable) Icons.Default.BarChart else Icons.Default.TableRows,
                            contentDescription =
                                stringResource(
                                    if (showDataTable) {
                                        Res.string.stats_a11y_show_chart
                                    } else {
                                        Res.string.stats_a11y_show_table
                                    },
                                ),
                            tint = if (showDataTable) accent else MeloColors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
internal fun DetailMonthlyBarCard(
    modifier: Modifier = Modifier,
    title: String,
    period: StatsPeriod,
    timeByMonth: List<TimeBucketStat>,
    accent: Color,
    reduceMotion: Boolean,
    chartHeight: Dp = 180.dp,
) {
    var showTable by remember { mutableStateOf(false) }
    val monthInitials = stringResource(Res.string.stats_months_initials).split(",")
    val fullMonths = stringResource(Res.string.wrapped_months_full).split(",")
    val emptyText = stringResource(Res.string.stats_chart_empty)
    val peakTemplate = stringResource(Res.string.stats_summary_bar_peak, "__L__", "__V__")
    val currentDate = remember { currentStatsDate() }

    var selectedBarIndex by remember(period, timeByMonth) { mutableStateOf<Int?>(null) }
    val timeline =
        remember(period, timeByMonth, currentDate) {
            buildMonthlyTimeline(period, timeByMonth, currentDate)
        }
    val peakBucket = remember(timeline) { timeline.filter { it.totalMs > 0L }.maxByOrNull { it.totalMs } }
    val maxMs = peakBucket?.totalMs ?: 0L
    val selectedBucket = selectedBarIndex?.let { timeline.getOrNull(it) }
    val activeInsight =
        if (selectedBucket != null) {
            val monthIdx =
                selectedBucket.bucketKey
                    .substringAfter("-", "")
                    .toIntOrNull()
                    ?.minus(1)
                    ?.coerceIn(0, fullMonths.lastIndex)
            val monthName = monthIdx?.let { fullMonths[it] } ?: selectedBucket.bucketKey
            val durationText = formatDurationForUnit(selectedBucket.totalMs, StatsTimeUnit.AUTO)
            "$monthName: $durationText"
        } else {
            peakBucket?.let { bucket ->
                val monthIdx =
                    bucket.bucketKey
                        .substringAfter("-", "")
                        .toIntOrNull()
                        ?.minus(1)
                        ?.coerceIn(0, fullMonths.lastIndex)
                val monthName = monthIdx?.let { fullMonths[it].lowercase() } ?: bucket.bucketKey
                val durationText = formatDurationForUnit(bucket.totalMs, StatsTimeUnit.AUTO)
                stringResource(Res.string.stats_detail_peak_month, monthName, durationText)
            }
        }
    val bars =
        remember(timeline, monthInitials, maxMs, selectedBarIndex) {
            timeline.mapIndexed { index, bucket ->
                val monthIdx =
                    bucket.bucketKey
                        .substringAfter("-", "")
                        .toIntOrNull()
                        ?.minus(1)
                        ?.coerceIn(0, monthInitials.lastIndex)
                val label = monthIdx?.let { monthInitials[it] } ?: bucket.bucketKey.takeLast(2)
                val highlighted =
                    if (selectedBarIndex != null) {
                        index == selectedBarIndex
                    } else {
                        maxMs > 0L && bucket.totalMs == maxMs
                    }
                BarDatum(
                    label = label,
                    value = bucket.totalMs.toFloat(),
                    valueLabel = formatCompactBarValue(bucket.totalMs, StatsTimeUnit.AUTO),
                    isHighlighted = highlighted,
                )
            }
        }
    val summary =
        remember(bars, emptyText, peakTemplate) {
            buildBarChartSummary(bars, emptyText) { l, v ->
                peakTemplate.replace("__L__", l).replace("__V__", v)
            }
        }

    DetailChartCard(
        title = title,
        insightText = activeInsight,
        accent = accent,
        showDataTable = showTable,
        onToggleDataTable = { showTable = !showTable },
        modifier = modifier,
    ) {
        BarChart(
            bars = bars,
            barColor = accent.copy(alpha = 0.35f),
            highlightColor = accent,
            labelColor = MeloColors.textMuted,
            summaryDescription = summary,
            chartHeight = chartHeight,
            showValueLabels = false,
            reduceMotion = reduceMotion,
            showDataTableFallback = showTable,
            onBarClick = { idx ->
                selectedBarIndex = if (selectedBarIndex == idx) null else idx
            },
        )
    }
}

@Composable
internal fun DetailHourlyBarCard(
    modifier: Modifier = Modifier,
    title: String,
    hourly: List<HourStat>,
    accent: Color,
    reduceMotion: Boolean,
    chartHeight: Dp = 96.dp,
) {
    var showTable by remember { mutableStateOf(false) }
    var selectedBarIndex by remember(hourly) { mutableStateOf<Int?>(null) }
    val emptyText = stringResource(Res.string.stats_chart_empty)
    val peakTemplate = stringResource(Res.string.stats_summary_bar_peak, "__L__", "__V__")
    val topPeakHours =
        remember(hourly) {
            hourly
                .filter { it.totalMs > 0L }
                .sortedByDescending { it.totalMs }
                .take(3)
                .map { it.hour }
                .toSet()
        }
    val peakHourStat = remember(hourly) { hourly.filter { it.totalMs > 0L }.maxByOrNull { it.totalMs } }
    val selectedStat = selectedBarIndex?.let { hourly.getOrNull(it) }
    val activeInsight =
        if (selectedStat != null) {
            "${formatHour12(selectedStat.hour)}: ${formatDurationForUnit(selectedStat.totalMs, StatsTimeUnit.AUTO)}"
        } else {
            peakHourStat?.hour?.let { timeOfDayPeriodLabel(it) }
        }
    val bars =
        remember(hourly, topPeakHours, selectedBarIndex, showTable) {
            hourly.mapIndexed { index, stat ->
                val highlighted =
                    if (selectedBarIndex != null) {
                        index == selectedBarIndex
                    } else {
                        stat.hour in topPeakHours
                    }
                BarDatum(
                    label = if (showTable) "${stat.hour} h" else "",
                    value = stat.totalMs.toFloat(),
                    valueLabel = formatCompactBarValue(stat.totalMs, StatsTimeUnit.AUTO),
                    isHighlighted = highlighted,
                )
            }
        }
    val summary =
        remember(bars, emptyText, peakTemplate) {
            buildBarChartSummary(bars, emptyText) { l, v ->
                peakTemplate.replace("__L__", l).replace("__V__", v)
            }
        }

    DetailChartCard(
        title = title,
        insightText = activeInsight,
        accent = accent,
        showDataTable = showTable,
        onToggleDataTable = { showTable = !showTable },
        modifier = modifier,
    ) {
        BarChart(
            bars = bars,
            barColor = accent.copy(alpha = 0.35f),
            highlightColor = accent,
            labelColor = MeloColors.textMuted,
            summaryDescription = summary,
            chartHeight = chartHeight,
            showValueLabels = false,
            reduceMotion = reduceMotion,
            showDataTableFallback = showTable,
            onBarClick = { idx ->
                selectedBarIndex = if (selectedBarIndex == idx) null else idx
            },
        )
        if (!showTable) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf("0 h", "6 h", "12 h", "18 h", "23 h").forEach { tick ->
                    Text(
                        text = tick,
                        style = MeloType.labelSmall,
                        color = MeloColors.textMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun PlaybackSourcesCard(
    title: String,
    sources: List<SourceStat>,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val topSources = remember(sources) { sources.take(4).filter { it.shareFraction > 0f } }
    if (topSources.isEmpty()) return
    val palette = remember(accent) { statsChartPalette(accent) }
    val totalShare = topSources.sumOf { it.shareFraction.toDouble() }.toFloat().coerceAtLeast(0.001f)
    val topPct = (topSources.first().shareFraction * 100f).roundToInt().coerceIn(0, 100)
    val emptyRingColor = MeloColors.surface2

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = detailCardContainerColor(),
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                style = MeloType.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MeloColors.textPrimary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    modifier = Modifier.size(104.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(104.dp)) {
                        val strokePx = 15.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(inset, inset)
                        val stroke = Stroke(width = strokePx, cap = StrokeCap.Butt)
                        drawArc(
                            color = emptyRingColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = stroke,
                        )
                        var startAngle = -90f
                        topSources.forEachIndexed { index, sourceStat ->
                            val sweep = (sourceStat.shareFraction / totalShare) * 360f
                            if (sweep > 0.5f) {
                                drawArc(
                                    color = palette[index % palette.size],
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = stroke,
                                )
                                startAngle += sweep
                            }
                        }
                    }
                    Text(
                        text = "$topPct %",
                        style = MeloType.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MeloColors.textPrimary,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    topSources.forEachIndexed { index, sourceStat ->
                        val pct = (sourceStat.shareFraction * 100f).roundToInt().coerceIn(0, 100)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(palette[index % palette.size]),
                                )
                                Text(
                                    text = playSourceLabel(sourceStat.source),
                                    style = MeloType.body,
                                    color = MeloColors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "$pct %",
                                style = MeloType.body,
                                fontWeight = FontWeight.SemiBold,
                                color = MeloColors.textPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompletionRateCard(
    completionRate: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val completionPercent = (completionRate * 100f).roundToInt().coerceIn(0, 100)
    val caption =
        when {
            completionPercent >= 85 -> stringResource(Res.string.stats_detail_completion_high)
            completionPercent >= 60 -> stringResource(Res.string.stats_detail_completion_mid)
            else -> stringResource(Res.string.stats_detail_completion_low)
        }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = detailCardContainerColor(),
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.cardBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(Res.string.stats_detail_completion_title),
                    style = MeloType.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MeloColors.textPrimary,
                )
                Text(
                    text = "$completionPercent %",
                    style = MeloType.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                )
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(MeloColors.surface2),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(completionRate.coerceIn(0f, 1f))
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(accent),
                )
            }
            Text(
                text = caption,
                style = MeloType.labelSmall,
                color = MeloColors.textMuted,
            )
        }
    }
}

@Composable
internal fun DetailMomentsCard(
    moments: List<Pair<String, String>>,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    if (moments.isEmpty()) return
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = lerp(detailCardContainerColor(), accent, 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(Res.string.stats_detail_artist_moments),
                style = MeloType.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            moments.forEach { (dateLabel, body) ->
                Text(
                    text =
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MeloColors.textPrimary)) {
                                append("$dateLabel: ")
                            }
                            withStyle(SpanStyle(color = MeloColors.textSecondary)) {
                                append(body)
                            }
                        },
                    style = MeloType.body,
                )
            }
        }
    }
}

@Composable
internal fun DetailKpiTile(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    subtitle: String = "",
    accent: Color? = null,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = detailCardContainerColor(),
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.cardBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MeloType.titleLarge.copy(fontSize = 22.sp),
                fontWeight = FontWeight.ExtraBold,
                color = accent ?: MeloColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MeloType.labelSmall,
                    color = MeloColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun timeOfDayPeriodLabel(hour: Int): String =
    when (hour) {
        in 6..11 -> stringResource(Res.string.stats_detail_time_morning)
        in 12..17 -> stringResource(Res.string.stats_detail_time_afternoon)
        in 18..20 -> stringResource(Res.string.stats_detail_time_evening)
        else -> stringResource(Res.string.stats_detail_time_night)
    }

@Composable
internal fun playSourceLabel(source: PlaySource): String =
    when (source) {
        PlaySource.PLAYLIST -> stringResource(Res.string.stats_detail_source_playlist)
        PlaySource.ALBUM -> stringResource(Res.string.stats_detail_source_album)
        PlaySource.SEARCH -> stringResource(Res.string.stats_detail_source_search)
        PlaySource.SUGGESTION -> stringResource(Res.string.stats_detail_source_suggestion)
        PlaySource.QUEUE -> stringResource(Res.string.stats_detail_source_queue)
        PlaySource.RADIO -> stringResource(Res.string.stats_detail_source_radio)
        PlaySource.OTHER -> stringResource(Res.string.stats_detail_source_other)
    }

@Composable
internal fun formatIsoDateShort(isoDate: String?): String {
    val months = stringResource(Res.string.stats_months_short).split(",")
    val parts = isoDate?.takeIf { it.isNotBlank() }?.let(::parseIsoDateParts)
    return when {
        isoDate.isNullOrBlank() -> "—"
        parts == null -> isoDate
        else -> "${parts.third} ${months.getOrElse(parts.second - 1) { parts.second.toString() }}"
    }
}

@Composable
internal fun formatIsoDateLong(isoDate: String?): String {
    val months = stringResource(Res.string.wrapped_months_full).split(",")
    val parts = isoDate?.takeIf { it.isNotBlank() }?.let(::parseIsoDateParts)
    return when {
        isoDate.isNullOrBlank() -> "—"
        parts == null -> isoDate
        else -> {
            val monthName = months.getOrElse(parts.second - 1) { parts.second.toString() }.lowercase()
            stringResource(Res.string.stats_detail_date_day_month, parts.third, monthName)
        }
    }
}

@Composable
internal fun formatEpochDateShort(ms: Long?): String {
    val iso = ms?.let(::epochMsToIsoDateUtc)
    return formatIsoDateShort(iso)
}

@Composable
internal fun formatEpochDateLong(ms: Long?): String {
    val iso = ms?.let { epochMsToLocalDateTimeParts(it).isoDate }
    return formatIsoDateLong(iso)
}

@Composable
internal fun formatEpochLastPlayed(ms: Long?): Pair<String, String> {
    if (ms == null) return "—" to ""
    val parts = epochMsToLocalDateTimeParts(ms)
    val dayLabel =
        when (parts.daysAgo) {
            0 -> stringResource(Res.string.stats_detail_today)
            1 -> stringResource(Res.string.stats_detail_yesterday)
            else -> formatIsoDateLong(parts.isoDate)
        }
    return dayLabel to formatTime12Hour(parts.hour, parts.minute)
}

internal fun formatTime12Hour(
    hour24: Int,
    minute: Int,
): String {
    val h = hour24.coerceIn(0, 23)
    val m = minute.coerceIn(0, 59).toString().padStart(2, '0')
    val suffix = if (h < 12) "am" else "pm"
    val h12 =
        when (val mod = h % 12) {
            0 -> 12
            else -> mod
        }
    return "$h12:$m $suffix"
}

@Composable
internal fun formatEpochMonthName(epochMs: Long?): String? {
    val months = stringResource(Res.string.wrapped_months_full).split(",")
    val monthIdx = epochMs?.let { parseIsoDateParts(epochMsToIsoDateUtc(it))?.second }
    return monthIdx?.let { months.getOrNull(it - 1)?.lowercase() }
}

/** Pure-Kotlin civil date from Unix epoch milliseconds (Howard Hinnant algorithm). */
internal fun epochMsToIsoDateUtc(epochMs: Long): String {
    val z = (epochMs / MS_PER_DAY) + 719_468L
    val era = (if (z >= 0L) z else z - 146_096L) / 146_097L
    val doe = z - era * 146_097L
    val yoe = (doe - doe / 1460L + doe / 36_524L - doe / 146_096L) / 365L
    val y = yoe + era * 400L
    val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
    val mp = (5L * doy + 2L) / 153L
    val d = doy - (153L * mp + 2L) / 5L + 1L
    val m = mp + (if (mp < 10L) 3L else -9L)
    val year = y + if (m <= 2L) 1L else 0L
    val monthStr = m.toString().padStart(2, '0')
    val dayStr = d.toString().padStart(2, '0')
    return "$year-$monthStr-$dayStr"
}
