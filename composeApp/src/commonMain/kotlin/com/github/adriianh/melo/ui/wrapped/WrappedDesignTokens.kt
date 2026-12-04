@file:Suppress(
    "FunctionNaming",
    "MatchingDeclarationName",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.ListeningArchetype
import com.github.adriianh.core.domain.model.PlaySource
import com.github.adriianh.core.domain.model.epochMsToLocalDateTimeParts
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_archetype_all_day_explorer
import com.github.adriianh.melo.resources.wrapped_archetype_deep_listener
import com.github.adriianh.melo.resources.wrapped_archetype_early_bird
import com.github.adriianh.melo.resources.wrapped_archetype_night_owl
import com.github.adriianh.melo.resources.wrapped_archetype_weekday_commuter
import com.github.adriianh.melo.resources.wrapped_archetype_weekend_night_owl
import com.github.adriianh.melo.resources.wrapped_source_albums
import com.github.adriianh.melo.resources.wrapped_source_other
import com.github.adriianh.melo.resources.wrapped_source_playlists
import com.github.adriianh.melo.resources.wrapped_source_queue
import org.jetbrains.compose.resources.StringResource
import kotlin.math.roundToInt

internal object WrappedColors {
    val Background = Color(0xFF1A1917)
    val SurfaceCard = Color(0xFF201F1B)
    val SurfaceDialog = Color(0xFF232220)
    val BorderSubtle = Color(0xFF2E2C27)
    val BorderDialog = Color(0xFF3D3A34)

    val TextPrimary = Color(0xFFF0EEE8)
    val TextSecondary = Color(0xFFB8B5AC)
    val TextTertiary = Color(0xFFA8A59C)

    val AccentYellow = Color(0xFFE0C84A)
    val AccentPink = Color(0xFFE56BB0)
    val AccentSky = Color(0xFF7DD3FC)
    val OnAccent = Color(0xFF1A1917)

    val LikeContainer = Color(0xFF4A2236)
    val OnLikeContainer = Color(0xFFFFA8C9)
    val QueueContainer = Color(0xFF1F3A5A)
    val OnQueueContainer = Color(0xFF9FC9F5)
    val Warning = Color(0xFFD6A64A)

    val DonutPalette: List<Color> =
        listOf(
            AccentYellow,
            AccentSky,
            AccentPink,
            Warning,
            OnQueueContainer,
        )
}

internal fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

internal fun wrappedMobileBackgroundBrush(
    topAccent: Color,
    bottomAccent: Color? = null,
): Brush =
    Brush.verticalGradient(
        colors =
            listOf(
                topAccent.copy(alpha = 0.16f),
                WrappedColors.Background,
                bottomAccent?.copy(alpha = 0.08f) ?: WrappedColors.Background,
            ),
    )

internal fun wrappedDesktopStageBrush(
    topAccent: Color,
    bottomAccent: Color? = null,
): Brush =
    Brush.linearGradient(
        colors =
            listOf(
                topAccent.copy(alpha = 0.16f),
                WrappedColors.SurfaceCard,
                bottomAccent?.copy(alpha = 0.10f) ?: WrappedColors.SurfaceCard,
            ),
    )

@Composable
internal fun WrappedSurfaceCard(
    modifier: Modifier = Modifier,
    containerColor: Color = WrappedColors.SurfaceCard,
    borderColor: Color = WrappedColors.BorderSubtle,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 16.dp,
    enableHover: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val hoverActive = enableHover && isHovered
    val animatedScale by animateFloatAsState(
        targetValue = if (hoverActive) 1.014f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "wrapped-card-hover-scale",
    )
    val animatedBg by animateColorAsState(
        targetValue = if (hoverActive) lerp(containerColor, WrappedColors.SurfaceDialog, 0.55f) else containerColor,
        animationSpec = tween(durationMillis = 140),
        label = "wrapped-card-hover-bg",
    )
    val animatedBorder by animateColorAsState(
        targetValue = if (hoverActive) lerp(borderColor, WrappedColors.TextPrimary, 0.22f) else borderColor,
        animationSpec = tween(durationMillis = 140),
        label = "wrapped-card-hover-border",
    )
    val shape: Shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (enableHover) Modifier.hoverable(interactionSource) else Modifier)
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                }.clip(shape)
                .background(animatedBg)
                .border(width = 1.dp, color = animatedBorder, shape = shape)
                .padding(contentPadding),
        content = content,
    )
}

/** Formats an integer using a narrow/regular space as thousands separator (e.g. `52 340`). */
internal fun formatSpaceGroupedInt(value: Int): String {
    val negative = value < 0
    val digits = kotlin.math.abs(value.toLong()).toString()
    val sb = StringBuilder()
    digits.forEachIndexed { index, ch ->
        if (index > 0 && (digits.length - index) % 3 == 0) {
            sb.append(' ')
        }
        sb.append(ch)
    }
    return if (negative) "-$sb" else sb.toString()
}

internal fun formatPercentSpaced(fraction: Float): String {
    val pct = (fraction * 100f).roundToInt().coerceIn(0, 100)
    return "$pct %"
}

internal fun formatHoursMinutesShort(ms: Long): String {
    val totalMinutes = (ms / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "${formatSpaceGroupedInt(hours.toInt())} h $minutes min"
        hours > 0L -> "${formatSpaceGroupedInt(hours.toInt())} h"
        else -> "$minutes min"
    }
}

internal fun formatMinutesSeconds(ms: Long): String {
    val totalSeconds = (ms / 1_000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (minutes > 0L) "$minutes min $seconds s" else "$seconds s"
}

internal fun formatClockSeconds(ms: Long): String {
    val totalSeconds = (ms / 1_000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val paddedSeconds = seconds.toString().padStart(2, '0')
    return "$minutes:$paddedSeconds"
}

internal fun formatIsoDateReadable(
    isoDate: String?,
    monthNames: List<String>,
    shortMonth: Boolean = false,
): String {
    val parts = isoDate?.takeIf { it.isNotBlank() }?.split("-") ?: return ""
    return if (parts.size < 3) {
        isoDate
    } else {
        val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
        val day = parts[2].toIntOrNull() ?: 1
        val rawMonth = monthNames.getOrNull(monthIdx).orEmpty().lowercase()
        val displayMonth = if (shortMonth && rawMonth.length > 3) rawMonth.take(3) else rawMonth
        if (displayMonth.isNotBlank()) "$day de $displayMonth" else isoDate
    }
}

internal fun formatEpochUtcReadable(
    epochMs: Long?,
    monthNames: List<String>,
    shortMonth: Boolean = false,
): String {
    if (epochMs == null) return ""
    val parts = epochMsToLocalDateTimeParts(epochMs)
    return formatIsoDateReadable(parts.isoDate, monthNames, shortMonth)
}

internal fun formatWeekdayList(
    weekdays: List<Int>,
    weekdayNames: List<String>,
): String {
    val labels =
        weekdays.mapNotNull { idx ->
            weekdayNames.getOrNull(idx)?.replaceFirstChar { it.uppercase() }
        }
    return when (labels.size) {
        0 -> ""
        1 -> labels.first()
        else -> "${labels[0]} y ${labels[1]}"
    }
}

internal fun archetypeLabelResource(archetype: ListeningArchetype): StringResource =
    when (archetype) {
        ListeningArchetype.WEEKEND_NIGHT_OWL -> Res.string.wrapped_archetype_weekend_night_owl
        ListeningArchetype.NIGHT_OWL -> Res.string.wrapped_archetype_night_owl
        ListeningArchetype.EARLY_BIRD -> Res.string.wrapped_archetype_early_bird
        ListeningArchetype.WEEKDAY_COMMUTER -> Res.string.wrapped_archetype_weekday_commuter
        ListeningArchetype.ALL_DAY_EXPLORER -> Res.string.wrapped_archetype_all_day_explorer
        ListeningArchetype.DEEP_LISTENER -> Res.string.wrapped_archetype_deep_listener
    }

internal fun playSourceLabelResource(source: PlaySource): StringResource =
    when (source) {
        PlaySource.PLAYLIST -> Res.string.wrapped_source_playlists
        PlaySource.ALBUM -> Res.string.wrapped_source_albums
        PlaySource.QUEUE, PlaySource.RADIO -> Res.string.wrapped_source_queue
        else -> Res.string.wrapped_source_other
    }
