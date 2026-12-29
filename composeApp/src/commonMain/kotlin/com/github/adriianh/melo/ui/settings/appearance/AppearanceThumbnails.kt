@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.BackgroundMode
import com.github.adriianh.core.domain.model.CornerShape
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.core.domain.model.UiDensity
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.appearance_a11y_mini_preview
import com.github.adriianh.melo.resources.appearance_a11y_option_selected
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.util.ColorUtils
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun BackgroundModeThumbnailGrid(
    state: AppearanceState,
    runtimeAccent: Color?,
    isDarkTheme: Boolean,
    isCompactLayout: Boolean,
    sharedThumbBitmap: ImageBitmap?,
    sidebarConfig: MiniSidebarConfig,
    onSelect: (BackgroundMode) -> Unit,
    onHoverPreview: (AppearanceState?) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth().selectableGroup()) {
        val visibleModes =
            remember(isDarkTheme) {
                if (isDarkTheme) {
                    BackgroundMode.entries
                } else {
                    BackgroundMode.entries.filter { it != BackgroundMode.SOLID_AMOLED }
                }
            }
        val columns = if (maxWidth >= 460.dp) visibleModes.size else 3
        val rows = remember(columns, visibleModes) { visibleModes.chunked(columns) }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            rows.forEach { rowModes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowModes.forEach { mode ->
                        val previewState = remember(state, mode) { state.copy(backgroundMode = mode) }
                        AppearanceOptionThumbnailCard(
                            label = mode.uiLabel(),
                            selected = state.backgroundMode == mode,
                            previewState = previewState,
                            runtimeAccent = runtimeAccent,
                            isDarkTheme = isDarkTheme,
                            isCompactLayout = isCompactLayout,
                            sharedThumbBitmap = sharedThumbBitmap,
                            sidebarConfig = sidebarConfig,
                            onSelect = { onSelect(mode) },
                            onHoverPreview = onHoverPreview,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - rowModes.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun SurfaceStyleThumbnailRow(
    state: AppearanceState,
    runtimeAccent: Color?,
    isDarkTheme: Boolean,
    sharedThumbBitmap: ImageBitmap?,
    sidebarConfig: MiniSidebarConfig,
    onSelect: (SurfaceStyle) -> Unit,
    onHoverPreview: (AppearanceState?) -> Unit,
    modifier: Modifier = Modifier,
    isCompactLayout: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SurfaceStyle.entries.forEach { style ->
            val previewState = remember(state, style) { state.copy(surfaceStyle = style) }
            AppearanceOptionThumbnailCard(
                label = style.uiLabel(),
                selected = state.surfaceStyle == style,
                previewState = previewState,
                runtimeAccent = runtimeAccent,
                isDarkTheme = isDarkTheme,
                isCompactLayout = isCompactLayout,
                sharedThumbBitmap = sharedThumbBitmap,
                sidebarConfig = sidebarConfig,
                onSelect = { onSelect(style) },
                onHoverPreview = onHoverPreview,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun CornerShapeThumbnailRow(
    state: AppearanceState,
    runtimeAccent: Color?,
    isDarkTheme: Boolean,
    sharedThumbBitmap: ImageBitmap?,
    sidebarConfig: MiniSidebarConfig,
    onSelect: (CornerShape) -> Unit,
    onHoverPreview: (AppearanceState?) -> Unit,
    modifier: Modifier = Modifier,
    isCompactLayout: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CornerShape.entries.forEach { shape ->
            val previewState = remember(state, shape) { state.copy(cornerShape = shape) }
            AppearanceOptionThumbnailCard(
                label = "${shape.uiLabel()} · ${shape.cardRadiusDp} dp",
                selected = state.cornerShape == shape,
                previewState = previewState,
                runtimeAccent = runtimeAccent,
                isDarkTheme = isDarkTheme,
                isCompactLayout = isCompactLayout,
                sharedThumbBitmap = sharedThumbBitmap,
                sidebarConfig = sidebarConfig,
                onSelect = { onSelect(shape) },
                onHoverPreview = onHoverPreview,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun DensityThumbnailRow(
    state: AppearanceState,
    runtimeAccent: Color?,
    isDarkTheme: Boolean,
    sharedThumbBitmap: ImageBitmap?,
    sidebarConfig: MiniSidebarConfig,
    onSelect: (UiDensity) -> Unit,
    onHoverPreview: (AppearanceState?) -> Unit,
    modifier: Modifier = Modifier,
    isCompactLayout: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        UiDensity.entries.forEach { density ->
            val previewState = remember(state, density) { state.copy(density = density) }
            AppearanceOptionThumbnailCard(
                label = density.uiLabel(),
                selected = state.density == density,
                previewState = previewState,
                runtimeAccent = runtimeAccent,
                isDarkTheme = isDarkTheme,
                isCompactLayout = isCompactLayout,
                sharedThumbBitmap = sharedThumbBitmap,
                sidebarConfig = sidebarConfig,
                onSelect = { onSelect(density) },
                onHoverPreview = onHoverPreview,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AppearanceOptionThumbnailCard(
    label: String,
    selected: Boolean,
    previewState: AppearanceState,
    runtimeAccent: Color?,
    isDarkTheme: Boolean,
    isCompactLayout: Boolean,
    sharedThumbBitmap: ImageBitmap?,
    sidebarConfig: MiniSidebarConfig,
    onSelect: () -> Unit,
    onHoverPreview: (AppearanceState?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val graphicsLayer = rememberGraphicsLayer()
    val a11yLabel =
        if (selected) {
            stringResource(Res.string.appearance_a11y_option_selected, label)
        } else {
            label
        }
    val miniDesc = stringResource(Res.string.appearance_a11y_mini_preview, label)
    val thumbShape = RoundedCornerShape(12.dp)
    val aspect = if (isCompactLayout) 0.58f else 1.55f

    LaunchedEffect(isHovered, previewState) {
        onHoverPreview(if (isHovered) previewState else null)
    }

    Column(
        modifier =
            modifier
                .hoverable(interactionSource)
                .semantics(mergeDescendants = true) { contentDescription = a11yLabel }
                .selectable(
                    selected = selected,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.RadioButton,
                    onClick = onSelect,
                ),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val borderColor =
            when {
                selected -> primary
                isHovered -> MeloColors.borderStrong
                else -> MeloColors.border
            }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect)
                    .clip(thumbShape)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = borderColor,
                        shape = thumbShape,
                    ),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(graphicsLayer)
                        },
            ) {
                MeloTheme(
                    state = previewState,
                    runtimeAccent = runtimeAccent,
                    isDarkTheme = isDarkTheme,
                ) {
                    MiniApp(
                        isCompactLayout = isCompactLayout,
                        backgroundBitmap = sharedThumbBitmap,
                        animateOrbs = false,
                        consumePointerEvents = false,
                        sidebarConfig = sidebarConfig,
                        contentDescription = miniDesc,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            if (selected) {
                val badgeCheckTint =
                    if (ColorUtils.contrastRatio(Color.White, primary) >= 3f) Color.White else Color.Black
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = badgeCheckTint,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }

        Text(
            text = label,
            style = MeloType.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) MeloColors.textPrimary else MeloColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
