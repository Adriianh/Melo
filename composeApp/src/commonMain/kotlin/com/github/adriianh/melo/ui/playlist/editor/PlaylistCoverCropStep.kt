@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.playlist.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.playlist_editor_crop_apply
import com.github.adriianh.melo.resources.playlist_editor_crop_back
import com.github.adriianh.melo.resources.playlist_editor_crop_drag_hint
import com.github.adriianh.melo.resources.playlist_editor_crop_keyboard_hint
import com.github.adriianh.melo.resources.playlist_editor_crop_preview_32
import com.github.adriianh.melo.resources.playlist_editor_crop_preview_48
import com.github.adriianh.melo.resources.playlist_editor_crop_preview_title
import com.github.adriianh.melo.resources.playlist_editor_crop_reset
import com.github.adriianh.melo.resources.playlist_editor_crop_title
import com.github.adriianh.melo.util.CoverCropTransform
import com.github.adriianh.melo.util.KEYBOARD_PAN_STEP
import com.github.adriianh.melo.util.KEYBOARD_ZOOM_STEP
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MAX_COVER_ZOOM
import com.github.adriianh.melo.util.MIN_COVER_ZOOM
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.computeSquareCropRect
import com.github.adriianh.melo.util.decodeCoverPreviewBitmap
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun PlaylistCoverCropStep(
    step: PlaylistEditorStep.Crop,
    resolvedAccent: Color,
    isCompact: Boolean,
    onUpdateTransform: (CoverCropTransform) -> Unit,
    onBack: () -> Unit,
    onApply: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    var bitmap by remember(step.sourceRef) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(step.sourceRef) {
        bitmap = decodeCoverPreviewBitmap(step.sourceRef)
    }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .onPreviewKeyEvent { ev ->
                    if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val t = step.transform
                    when (ev.key) {
                        Key.DirectionLeft -> {
                            onUpdateTransform(t.copy(panX = t.panX - KEYBOARD_PAN_STEP))
                            true
                        }
                        Key.DirectionRight -> {
                            onUpdateTransform(t.copy(panX = t.panX + KEYBOARD_PAN_STEP))
                            true
                        }
                        Key.DirectionUp -> {
                            onUpdateTransform(t.copy(panY = t.panY - KEYBOARD_PAN_STEP))
                            true
                        }
                        Key.DirectionDown -> {
                            onUpdateTransform(t.copy(panY = t.panY + KEYBOARD_PAN_STEP))
                            true
                        }
                        Key.Equals, Key.NumPadAdd -> {
                            onUpdateTransform(t.copy(zoom = t.zoom + KEYBOARD_ZOOM_STEP))
                            true
                        }
                        Key.Minus, Key.NumPadSubtract -> {
                            onUpdateTransform(t.copy(zoom = t.zoom - KEYBOARD_ZOOM_STEP))
                            true
                        }
                        else -> false
                    }
                }.focusable(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(Res.string.playlist_editor_crop_back),
                    tint = meloColors.textPrimary,
                )
            }
            Text(
                text = stringResource(Res.string.playlist_editor_crop_title),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
                color = meloColors.textPrimary,
            )
        }

        if (isCompact) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                CropCanvasAndSlider(
                    bitmap = bitmap,
                    transform = step.transform,
                    resolvedAccent = resolvedAccent,
                    onUpdateTransform = onUpdateTransform,
                )
                CropPreviewPanel(
                    bitmap = bitmap,
                    transform = step.transform,
                    onReset = { onUpdateTransform(CoverCropTransform()) },
                )
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CropCanvasAndSlider(
                    bitmap = bitmap,
                    transform = step.transform,
                    resolvedAccent = resolvedAccent,
                    onUpdateTransform = onUpdateTransform,
                    modifier = Modifier.weight(1.3f),
                )
                CropPreviewPanel(
                    bitmap = bitmap,
                    transform = step.transform,
                    onReset = { onUpdateTransform(CoverCropTransform()) },
                    modifier = Modifier.weight(0.75f),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TextButton(onClick = onBack, enabled = !step.isApplying) {
                Text(
                    text = stringResource(Res.string.playlist_editor_crop_back),
                    style = MeloType.labelMedium,
                    color = meloColors.textSecondary,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onApply,
                enabled = bitmap != null && !step.isApplying,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = resolvedAccent),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                if (step.isApplying) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = stringResource(Res.string.playlist_editor_crop_apply),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun CropCanvasAndSlider(
    bitmap: ImageBitmap?,
    transform: CoverCropTransform,
    resolvedAccent: Color,
    onUpdateTransform: (CoverCropTransform) -> Unit,
    modifier: Modifier = Modifier,
) {
    val meloColors = LocalMeloColors.current
    val latestTransform by rememberUpdatedState(transform)
    val latestOnUpdateTransform by rememberUpdatedState(onUpdateTransform)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(1.dp, meloColors.border, RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        var activeTransform = latestTransform
                        detectDragGestures(
                            onDragStart = { activeTransform = latestTransform },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val factor = 1.6f / size.width.coerceAtLeast(1)
                                activeTransform =
                                    activeTransform
                                        .copy(
                                            zoom = latestTransform.zoom,
                                            panX = activeTransform.panX + dragAmount.x * factor,
                                            panY = activeTransform.panY + dragAmount.y * factor,
                                        ).normalized()
                                latestOnUpdateTransform(activeTransform)
                            },
                        )
                    },
        ) {
            if (bitmap != null) {
                CroppedBitmapCanvas(
                    bitmap = bitmap,
                    transform = transform,
                    showThirdsGrid = true,
                    modifier = Modifier.fillMaxSize(0.86f).aspectRatio(1f),
                )
            } else {
                CircularProgressIndicator(color = resolvedAccent)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.OpenWith,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = stringResource(Res.string.playlist_editor_crop_drag_hint),
                    style = MeloType.labelSmall.copy(fontSize = 11.sp),
                    color = Color.White,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Default.ZoomOut,
                contentDescription = null,
                tint = meloColors.textMuted,
                modifier = Modifier.size(18.dp),
            )
            Slider(
                value = transform.zoom,
                onValueChange = { onUpdateTransform(transform.copy(zoom = it)) },
                valueRange = MIN_COVER_ZOOM..MAX_COVER_ZOOM,
                colors =
                    SliderDefaults.colors(
                        thumbColor = resolvedAccent,
                        activeTrackColor = resolvedAccent,
                    ),
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Default.ZoomIn,
                contentDescription = null,
                tint = meloColors.textMuted,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "${(transform.zoom * 100).roundToInt()}%",
                style = MeloType.labelSmall,
                color = meloColors.textSecondary,
                modifier = Modifier.width(42.dp),
            )
        }

        Text(
            text = stringResource(Res.string.playlist_editor_crop_keyboard_hint),
            style = MeloType.labelSmall,
            color = meloColors.textMuted,
        )
    }
}

@Composable
private fun CropPreviewPanel(
    bitmap: ImageBitmap?,
    transform: CoverCropTransform,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val meloColors = LocalMeloColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(Res.string.playlist_editor_crop_preview_title),
            style = MeloType.labelMedium,
            color = meloColors.textSecondary,
        )
        CropPreviewSquare(bitmap = bitmap, transform = transform, size = 180.dp, cornerRadius = 14.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CropPreviewSquare(bitmap = bitmap, transform = transform, size = 48.dp, cornerRadius = 8.dp)
            Text(
                text = stringResource(Res.string.playlist_editor_crop_preview_48),
                style = MeloType.labelSmall,
                color = meloColors.textMuted,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CropPreviewSquare(bitmap = bitmap, transform = transform, size = 32.dp, cornerRadius = 6.dp)
            Text(
                text = stringResource(Res.string.playlist_editor_crop_preview_32),
                style = MeloType.labelSmall,
                color = meloColors.textMuted,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(
            onClick = onReset,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, meloColors.borderStrong),
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                tint = meloColors.textPrimary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(Res.string.playlist_editor_crop_reset),
                style = MeloType.body.copy(fontSize = 13.5.sp),
                color = meloColors.textPrimary,
            )
        }
    }
}

@Composable
private fun CropPreviewSquare(
    bitmap: ImageBitmap?,
    transform: CoverCropTransform,
    size: Dp,
    cornerRadius: Dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val meloColors = LocalMeloColors.current
    Box(
        modifier =
            Modifier
                .size(size)
                .clip(shape)
                .background(meloColors.surface2)
                .border(1.dp, meloColors.border, shape),
    ) {
        if (bitmap != null) {
            CroppedBitmapCanvas(
                bitmap = bitmap,
                transform = transform,
                showThirdsGrid = false,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun CroppedBitmapCanvas(
    bitmap: ImageBitmap,
    transform: CoverCropTransform,
    showThirdsGrid: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val rect = computeSquareCropRect(bitmap.width, bitmap.height, transform)
        val srcX = (rect.left * bitmap.width).roundToInt().coerceIn(0, bitmap.width - 1)
        val srcY = (rect.top * bitmap.height).roundToInt().coerceIn(0, bitmap.height - 1)
        val srcW = (rect.width * bitmap.width).roundToInt().coerceIn(1, bitmap.width - srcX)
        val srcH = (rect.height * bitmap.height).roundToInt().coerceIn(1, bitmap.height - srcY)

        drawImage(
            image = bitmap,
            srcOffset = IntOffset(srcX, srcY),
            srcSize = IntSize(srcW, srcH),
            dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
        )

        if (showThirdsGrid) {
            val gridColor = Color.White.copy(alpha = 0.45f)
            val stroke = 1.dp.toPx()
            val thirdW = size.width / 3f
            val thirdH = size.height / 3f
            drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), stroke)
            drawLine(gridColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), stroke)
            drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), stroke)
            drawLine(gridColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), stroke)
            drawRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset.Zero,
                size = Size(size.width, size.height),
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
    }
}
