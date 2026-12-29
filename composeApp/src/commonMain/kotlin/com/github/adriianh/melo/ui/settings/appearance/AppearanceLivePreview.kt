@file:Suppress("FunctionNaming", "LongMethod", "LongParameterList", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.BackgroundMode
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.appearance_image_crop_hint
import com.github.adriianh.melo.resources.appearance_preview_fullscreen
import com.github.adriianh.melo.resources.appearance_preview_return
import com.github.adriianh.melo.resources.appearance_preview_title
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun AppearanceLivePreview(
    previewState: AppearanceState,
    runtimeAccent: Color?,
    isDarkTheme: Boolean,
    isCompact: Boolean,
    largeBitmap: ImageBitmap?,
    sidebarConfig: MiniSidebarConfig,
    onCropChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectiveReduceMotion = previewState.isReducedMotion || rememberPrefersReducedMotion()
    val activeImage = previewState.activeBackgroundImage(isCompact)
    val canDragCrop = previewState.backgroundMode == BackgroundMode.OWN_IMAGE && activeImage.hasImage
    val cropHintLabel = stringResource(Res.string.appearance_image_crop_hint)

    if (isCompact) {
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppearanceLivePreviewFrame(
                previewState = previewState,
                runtimeAccent = runtimeAccent,
                isDarkTheme = isDarkTheme,
                isCompact = true,
                largeBitmap = largeBitmap,
                sidebarConfig = sidebarConfig,
                effectiveReduceMotion = effectiveReduceMotion,
                canDragCrop = canDragCrop,
                showOverlayHint = false,
                onCropChange = onCropChange,
                modifier = Modifier.width(96.dp).height(166.dp),
            )
            LegibilityContrastBadge(
                contrastRatio = previewState.currentContrastRatio(isCompact = isCompact, isDarkTheme = isDarkTheme),
            )
            if (canDragCrop) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenWith,
                        contentDescription = null,
                        tint = MeloColors.textSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = cropHintLabel,
                        style = MeloType.labelSmall,
                        color = MeloColors.textSecondary,
                    )
                }
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppearanceLivePreviewFrame(
                previewState = previewState,
                runtimeAccent = runtimeAccent,
                isDarkTheme = isDarkTheme,
                isCompact = false,
                largeBitmap = largeBitmap,
                sidebarConfig = sidebarConfig,
                effectiveReduceMotion = effectiveReduceMotion,
                canDragCrop = canDragCrop,
                showOverlayHint = true,
                onCropChange = onCropChange,
                modifier = Modifier.fillMaxWidth().aspectRatio(1.62f),
            )
            LegibilityContrastBadge(
                contrastRatio = previewState.currentContrastRatio(isCompact = isCompact, isDarkTheme = isDarkTheme),
            )
        }
    }
}

@Composable
private fun AppearanceLivePreviewFrame(
    previewState: AppearanceState,
    runtimeAccent: Color?,
    isDarkTheme: Boolean,
    isCompact: Boolean,
    largeBitmap: ImageBitmap?,
    sidebarConfig: MiniSidebarConfig,
    effectiveReduceMotion: Boolean,
    canDragCrop: Boolean,
    showOverlayHint: Boolean,
    onCropChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeImage = previewState.activeBackgroundImage(isCompact)
    val latestActiveImage by rememberUpdatedState(activeImage)
    val latestOnCropChange by rememberUpdatedState(onCropChange)
    val primary = MaterialTheme.colorScheme.primary
    val previewTitle = stringResource(Res.string.appearance_preview_title)
    val cropHintLabel = stringResource(Res.string.appearance_image_crop_hint)
    val cropStateDesc =
        "${(activeImage.clampedCropX * 100f).roundToInt()} %, ${(activeImage.clampedCropY * 100f).roundToInt()} %"
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, MeloColors.borderStrong, RoundedCornerShape(14.dp))
                .onSizeChanged { boxSize = it }
                .then(
                    if (canDragCrop) {
                        Modifier
                            .semantics {
                                contentDescription = cropHintLabel
                                stateDescription = cropStateDesc
                            }.pointerInput(isCompact, activeImage.storedPath) {
                                var dragCropX = latestActiveImage.clampedCropX
                                var dragCropY = latestActiveImage.clampedCropY
                                detectDragGestures(
                                    onDragStart = {
                                        dragCropX = latestActiveImage.clampedCropX
                                        dragCropY = latestActiveImage.clampedCropY
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        if (boxSize.width > 0 && boxSize.height > 0) {
                                            dragCropX =
                                                (dragCropX + dragAmount.x / boxSize.width.toFloat())
                                                    .coerceIn(0f, 1f)
                                            dragCropY =
                                                (dragCropY + dragAmount.y / boxSize.height.toFloat())
                                                    .coerceIn(0f, 1f)
                                            latestOnCropChange(dragCropX, dragCropY)
                                        }
                                    },
                                )
                            }
                    } else {
                        Modifier
                    },
                ),
    ) {
        MeloTheme(
            state = previewState,
            runtimeAccent = runtimeAccent,
            isDarkTheme = isDarkTheme,
        ) {
            MiniApp(
                isCompactLayout = isCompact,
                backgroundBitmap = largeBitmap,
                animateOrbs = !effectiveReduceMotion,
                consumePointerEvents = !canDragCrop,
                sidebarConfig = sidebarConfig,
                contentDescription = previewTitle,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (canDragCrop && boxSize.width > 0 && boxSize.height > 0) {
            val markerX = (activeImage.clampedCropX * boxSize.width).roundToInt()
            val markerY = (activeImage.clampedCropY * boxSize.height).roundToInt()
            Box(
                modifier =
                    Modifier
                        .offset {
                            val half = 10.dp.roundToPx()
                            IntOffset(markerX - half, markerY - half)
                        }.size(20.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.85f))
                        .border(2.dp, Color.White, CircleShape),
            )
            if (showOverlayHint) {
                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenWith,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = cropHintLabel,
                            style = MeloType.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FullscreenAppearanceDraftOverlay(
    draftState: AppearanceState,
    runtimeAccent: Color?,
    isDarkTheme: Boolean,
    isCompact: Boolean,
    largeBitmap: ImageBitmap?,
    sidebarConfig: MiniSidebarConfig,
    onDismiss: () -> Unit,
) {
    val effectiveReduceMotion = draftState.isReducedMotion || rememberPrefersReducedMotion()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MeloTheme(
                state = draftState,
                runtimeAccent = runtimeAccent,
                isDarkTheme = isDarkTheme,
            ) {
                MiniApp(
                    isCompactLayout = isCompact,
                    backgroundBitmap = largeBitmap,
                    animateOrbs = !effectiveReduceMotion,
                    sidebarConfig = sidebarConfig,
                    contentDescription = stringResource(Res.string.appearance_preview_fullscreen),
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Button(
                onClick = onDismiss,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 28.dp)
                        .heightIn(min = 48.dp),
                shape = RoundedCornerShape(999.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.appearance_preview_return))
            }
        }
    }
}
