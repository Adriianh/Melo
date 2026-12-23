@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_a11y_card_preview
import com.github.adriianh.melo.ui.share.cards.RankingShareCard
import org.jetbrains.compose.resources.stringResource

/**
 * Renders the live share card scaled down to fit the preview viewport via an adjusted
 * [LocalDensity], keeping text wrapping and proportions identical to the 1080p PNG capture.
 */
@Composable
internal fun ShareCardPreviewStage(
    state: ShareUiState,
    modifier: Modifier = Modifier,
    entityCardContent: (@Composable () -> Unit)? = null,
) {
    val hostDensity = LocalDensity.current
    val previewDescription =
        stringResource(
            Res.string.share_a11y_card_preview,
            state.displayTitle.ifBlank { shareDialogTitle(state) },
            state.format.widthPx,
            state.format.heightPx,
        )

    BoxWithConstraints(
        modifier =
            modifier.semantics(mergeDescendants = true) {
                contentDescription = previewDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(
                color = ShareDialogColors.Accent,
                modifier = Modifier.size(32.dp),
                strokeWidth = 3.dp,
            )
        } else {
            val availW = with(hostDensity) { maxWidth.toPx() }.coerceAtLeast(1f)
            val availH = with(hostDensity) { maxHeight.toPx() }.coerceAtLeast(1f)
            val scalePxPerDp =
                minOf(
                    availW / state.format.widthDp.toFloat(),
                    availH / state.format.heightDp.toFloat(),
                ).coerceAtLeast(0.1f)
            val renderedW = with(hostDensity) { (state.format.widthDp * scalePxPerDp).toDp() }
            val renderedH = with(hostDensity) { (state.format.heightDp * scalePxPerDp).toDp() }

            Box(
                modifier =
                    Modifier
                        .size(width = renderedW, height = renderedH)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, ShareDialogColors.Border, RoundedCornerShape(16.dp)),
            ) {
                CompositionLocalProvider(LocalDensity provides Density(density = scalePxPerDp, fontScale = 1f)) {
                    Box(
                        modifier =
                            Modifier.requiredSize(
                                width = state.format.widthDp.dp,
                                height = state.format.heightDp.dp,
                            ),
                    ) {
                        if (state.cardMode == ShareCardMode.ENTITY && entityCardContent != null) {
                            entityCardContent()
                        } else {
                            RankingShareCard(
                                tab = state.selectedTab,
                                period = state.period,
                                page = state.rankingPage,
                                topCount = state.rankingTopCount,
                                sort = state.rankingSort,
                                format = state.format,
                                theme = state.cardThemeWithAccent(MaterialTheme.colorScheme.primary),
                                artworks = state.preloadedArtworks,
                                username = if (state.rankingShowUsername) state.accountHandle else null,
                            )
                        }
                    }
                }
            }
        }
    }
}
