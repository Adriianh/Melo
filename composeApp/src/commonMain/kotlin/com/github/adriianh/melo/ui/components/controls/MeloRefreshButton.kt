@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_refresh
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.getPlatform
import org.jetbrains.compose.resources.stringResource

private const val REFRESH_SPIN_DURATION_MS = 850
private const val REFRESH_BAR_FADE_IN_MS = 150
private const val REFRESH_BAR_FADE_OUT_MS = 200

@Composable
fun MeloRefreshIconButton(
    modifier: Modifier = Modifier,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    tint: Color = MeloColors.textSecondary,
    enabled: Boolean = true,
    iconSize: Dp = 22.dp,
    contentDescription: String = stringResource(Res.string.a11y_refresh),
) {
    IconButton(
        onClick = onRefresh,
        enabled = enabled && !isRefreshing,
        modifier = modifier,
    ) {
        RefreshGlyph(
            isRefreshing = isRefreshing,
            tint = if (isRefreshing) MaterialTheme.colorScheme.primary else tint,
            iconSize = iconSize,
            contentDescription = contentDescription,
        )
    }
}

@Composable
fun MeloSearchBarRefreshButton(
    modifier: Modifier = Modifier,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    enabled: Boolean = true,
    contentDescription: String = stringResource(Res.string.a11y_refresh),
) {
    Surface(
        onClick = onRefresh,
        enabled = enabled && !isRefreshing,
        shape = CircleShape,
        color = MeloColors.pillSurface,
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.pillBorder),
        modifier = modifier.size(48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            RefreshGlyph(
                isRefreshing = isRefreshing,
                tint = if (isRefreshing) MaterialTheme.colorScheme.primary else MeloColors.textSecondary,
                iconSize = 20.dp,
                contentDescription = contentDescription,
            )
        }
    }
}

@Composable
private fun RefreshGlyph(
    isRefreshing: Boolean,
    tint: Color,
    iconSize: Dp,
    contentDescription: String,
) {
    val reduceMotion = rememberPrefersReducedMotion()
    if (isRefreshing && reduceMotion) {
        CircularProgressIndicator(
            modifier = Modifier.size(iconSize - 4.dp),
            strokeWidth = 2.dp,
            color = tint,
        )
        return
    }

    val rotation =
        if (isRefreshing) {
            val transition = rememberInfiniteTransition(label = "MeloRefreshSpin")
            val animated by transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = REFRESH_SPIN_DURATION_MS, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "MeloRefreshRotation",
            )
            animated
        } else {
            0f
        }

    Icon(
        imageVector = Icons.Default.Refresh,
        contentDescription = contentDescription,
        tint = tint,
        modifier =
            Modifier
                .size(iconSize)
                .graphicsLayer { rotationZ = rotation },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeloRefreshContainer(
    modifier: Modifier = Modifier,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val platform = remember { getPlatform() }
    if (platform.type == PlatformType.DESKTOP || !enabled) {
        Box(modifier = modifier) {
            content()
            if (platform.type == PlatformType.DESKTOP) {
                AnimatedVisibility(
                    visible = enabled && isRefreshing,
                    enter = fadeIn(animationSpec = tween(durationMillis = REFRESH_BAR_FADE_IN_MS)),
                    exit = fadeOut(animationSpec = tween(durationMillis = REFRESH_BAR_FADE_OUT_MS)),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.Transparent,
                    )
                }
            }
        }
    } else {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
            content = content,
        )
    }
}
