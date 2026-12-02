@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_a11y_show_chart
import com.github.adriianh.melo.resources.stats_a11y_show_table
import com.github.adriianh.melo.resources.stats_low_data_body
import com.github.adriianh.melo.resources.stats_low_data_progress
import com.github.adriianh.melo.resources.stats_low_data_title
import com.github.adriianh.melo.resources.stats_period_4w
import com.github.adriianh.melo.resources.stats_period_4w_short
import com.github.adriianh.melo.resources.stats_period_6m
import com.github.adriianh.melo.resources.stats_period_all
import com.github.adriianh.melo.resources.stats_period_year
import com.github.adriianh.melo.resources.stats_wrapped_badge
import com.github.adriianh.melo.resources.stats_wrapped_compact_action
import com.github.adriianh.melo.resources.stats_wrapped_title
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val KPI_COUNT_UP_MS = 520

@Composable
internal fun PeriodSelectorBar(
    periods: List<StatsPeriod>,
    selected: StatsPeriod,
    compact: Boolean,
    onSelect: (StatsPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MeloColors.surface1,
        border = BorderStroke(1.dp, MeloColors.border),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            periods.forEach { period ->
                val isSelected = period == selected
                val label = periodLabel(period, compact = compact)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .then(if (compact) Modifier.weight(1f) else Modifier)
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isSelected) accent else Color.Transparent)
                            .clickable(role = Role.Tab) { onSelect(period) }
                            .padding(horizontal = if (compact) 8.dp else 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = label,
                        style = MeloType.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) onAccent else MeloColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun periodLabel(
    period: StatsPeriod,
    compact: Boolean,
): String =
    when (period) {
        StatsPeriod.Last4Weeks ->
            stringResource(if (compact) Res.string.stats_period_4w_short else Res.string.stats_period_4w)
        StatsPeriod.Last6Months -> stringResource(Res.string.stats_period_6m)
        is StatsPeriod.Year -> stringResource(Res.string.stats_period_year)
        is StatsPeriod.Custom -> period.labelShort
        StatsPeriod.AllTime -> stringResource(Res.string.stats_period_all)
    }

@Composable
internal fun WrappedEntryBanner(
    year: Int,
    prominent: Boolean,
    onOpenWrapped: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val badgeText = stringResource(Res.string.stats_wrapped_badge, year)
    val titleText = stringResource(Res.string.stats_wrapped_title)
    val gradient =
        Brush.linearGradient(
            colors = listOf(Color(0xFFE5C853), Color(0xFFF59E0B), Color(0xFFF43F7A)),
        )

    if (prominent) {
        Box(
            modifier =
                modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(gradient)
                    .clickable(role = Role.Button, onClick = onOpenWrapped)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = badgeText,
                        style = MeloType.labelSmall.copy(letterSpacing = 1.2.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A160A),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = titleText,
                        style = MeloType.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF141108),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier =
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A160A)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = titleText,
                        tint = Color(0xFFE5C853),
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MeloColors.surface1,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            onClick = onOpenWrapped,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = badgeText,
                        style = MeloType.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = titleText,
                        style = MeloType.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MeloColors.textPrimary,
                    )
                }
                Text(
                    text = stringResource(Res.string.stats_wrapped_compact_action),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
internal fun StatsKpiTile(
    label: String,
    targetValue: Int,
    valueFormatter: (Int) -> String,
    subtitle: String?,
    highlightValue: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
    val animated =
        remember(effectiveReduceMotion) {
            Animatable(if (effectiveReduceMotion) targetValue.toFloat() else 0f)
        }

    LaunchedEffect(targetValue, effectiveReduceMotion) {
        if (effectiveReduceMotion) {
            animated.snapTo(targetValue.toFloat())
        } else {
            animated.animateTo(
                targetValue = targetValue.toFloat(),
                animationSpec = tween(KPI_COUNT_UP_MS, easing = MeloMotion.EmphasizedDecelerateEasing),
            )
        }
    }

    val formattedValue = valueFormatter(animated.value.roundToInt())
    Surface(
        modifier =
            modifier.semantics(mergeDescendants = true) {
                contentDescription = "$label: ${valueFormatter(targetValue)}${subtitle?.let { ", $it" }.orEmpty()}"
            },
        shape = RoundedCornerShape(18.dp),
        color = MeloColors.surface1,
        border = BorderStroke(1.dp, MeloColors.border),
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(
                text = label,
                style = MeloType.labelMedium,
                color = MeloColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formattedValue,
                style = MeloType.titleLarge.copy(fontSize = 26.sp, lineHeight = 32.sp),
                fontWeight = FontWeight.ExtraBold,
                color = if (highlightValue) MaterialTheme.colorScheme.primary else MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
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
internal fun StatsChartCard(
    modifier: Modifier = Modifier,
    title: String,
    trailingText: String? = null,
    trailingHighlight: Boolean = false,
    showDataTable: Boolean,
    onToggleDataTable: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MeloColors.surface1,
        border = BorderStroke(1.dp, MeloColors.border),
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
                if (!trailingText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = trailingText,
                        style = MeloType.labelMedium,
                        color = if (trailingHighlight) MaterialTheme.colorScheme.primary else MeloColors.textMuted,
                    )
                }
                IconButton(
                    onClick = onToggleDataTable,
                    modifier = Modifier.size(48.dp),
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
                        tint = if (showDataTable) MaterialTheme.colorScheme.primary else MeloColors.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
internal fun StatsLowDataCard(
    playCount: Int,
    requiredPlays: Int,
    modifier: Modifier = Modifier,
) {
    val progress = (playCount.toFloat() / requiredPlays.coerceAtLeast(1)).coerceIn(0f, 1f)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MeloColors.surface1,
        border = BorderStroke(1.dp, MeloColors.border),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Default.BarChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = stringResource(Res.string.stats_low_data_title),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textPrimary,
            )
            Text(
                text = stringResource(Res.string.stats_low_data_body),
                style = MeloType.body,
                color = MeloColors.textSecondary,
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(0.75f).height(8.dp).clip(RoundedCornerShape(999.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MeloColors.surface2,
            )
            Text(
                text = stringResource(Res.string.stats_low_data_progress, playCount, requiredPlays),
                style = MeloType.labelMedium,
                color = MeloColors.textMuted,
            )
        }
    }
}

internal fun formatGroupedInt(value: Int): String {
    val digits = value.coerceAtLeast(0).toString()
    if (digits.length <= 3) return digits
    val sb = StringBuilder()
    val rem = digits.length % 3
    for (i in digits.indices) {
        if (i > 0 && (i - rem) % 3 == 0) sb.append(' ')
        sb.append(digits[i])
    }
    return sb.toString()
}

internal fun formatHour12(hour: Int): String {
    val normalized = ((hour % 24) + 24) % 24
    return when {
        normalized == 0 -> "12 am"
        normalized < 12 -> "$normalized am"
        normalized == 12 -> "12 pm"
        else -> "${normalized - 12} pm"
    }
}
