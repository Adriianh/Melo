@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.components.drag

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.playlist_batch_selected_count
import com.github.adriianh.melo.resources.selection_count
import com.github.adriianh.melo.resources.sidebar_drop_read_only
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private val GhostCardShape = RoundedCornerShape(12.dp)
private val GhostThumbShape = RoundedCornerShape(6.dp)

@Composable
internal fun TrackDragGhostOverlay(
    controller: TrackDragController,
    modifier: Modifier = Modifier,
) {
    val dragState = controller.state
    val payload = dragState.payload ?: return
    if (payload.isEmpty) return
    val artworkUrl = payload.previewArtworkUrl ?: payload.primaryTrack?.artworkUrl
    val primaryTitle = payload.previewTitle ?: payload.primaryTrack?.title.orEmpty()
    val primarySubtitle = payload.previewSubtitle ?: payload.primaryTrack?.artist.orEmpty()
    val meloColors = LocalMeloColors.current
    val accent = MaterialTheme.colorScheme.primary
    val readOnlyColor = MaterialTheme.colorScheme.error
    val density = LocalDensity.current
    val cursorOffsetPx = with(density) { 14.dp.roundToPx() }
    val touchClearancePx = with(density) { 32.dp.roundToPx() }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    val surfaceColor = if (meloColors.isDark) meloColors.menuPopupSurface else meloColors.surface1
    val borderColor =
        resolveGhostBorderColor(
            dragState = dragState,
            accent = accent,
            readOnlyColor = readOnlyColor,
            defaultBorder = if (meloColors.isDark) meloColors.menuPopupBorder else meloColors.borderStrong,
        )

    Box(modifier = modifier.fillMaxSize()) {
        Surface(
            shape = GhostCardShape,
            color = surfaceColor.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 14.dp,
            modifier =
                Modifier
                    .onSizeChanged { cardSize = it }
                    .offset {
                        resolveGhostOffset(
                            dragState = dragState,
                            cardSize = cardSize,
                            cursorOffsetPx = cursorOffsetPx,
                            touchClearancePx = touchClearancePx,
                        )
                    }.widthIn(max = 260.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DragGhostThumbnail(
                        artworkUrl = artworkUrl,
                        count = payload.count,
                        accent = accent,
                        placeholderBg = meloColors.surface2,
                        placeholderTint = meloColors.textMuted,
                    )

                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text = resolveGhostTitle(payload, primaryTitle),
                            style = MeloType.body.copy(fontSize = 13.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = meloColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitle =
                            if (payload.count > 1) primaryTitle else primarySubtitle
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MeloType.labelSmall.copy(fontSize = 11.5.sp),
                                color = meloColors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                dragState.hoveredTargetTitle?.let { targetTitle ->
                    DragTargetStatusPill(
                        targetTitle = targetTitle,
                        acceptsDrop = dragState.hoveredTargetAcceptsDrop,
                        isCollectionDrag = payload.isCollectionDrag,
                        accent = accent,
                        readOnlyColor = readOnlyColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun resolveGhostTitle(
    payload: TrackDragPayload,
    primaryTitle: String,
): String =
    when {
        payload.count > 1 && payload.isCollectionDrag ->
            stringResource(Res.string.playlist_batch_selected_count, payload.count)
        payload.count > 1 ->
            pluralStringResource(Res.plurals.selection_count, payload.count, payload.count)
        else -> primaryTitle
    }

@Composable
private fun DragGhostThumbnail(
    artworkUrl: String?,
    count: Int,
    accent: Color,
    placeholderBg: Color,
    placeholderTint: Color,
) {
    Box {
        if (!artworkUrl.isNullOrBlank()) {
            MeloAsyncImage(
                url = artworkUrl,
                contentDescription = null,
                size = 32.dp,
                shape = GhostThumbShape,
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(32.dp)
                        .clip(GhostThumbShape)
                        .background(placeholderBg),
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = placeholderTint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        if (count > 1) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-5).dp)
                        .clip(CircleShape)
                        .background(accent)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(
                    text = "$count",
                    style = MeloType.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                )
            }
        }
    }
}

private fun resolveGhostOffset(
    dragState: TrackDragState,
    cardSize: IntSize,
    cursorOffsetPx: Int,
    touchClearancePx: Int,
): IntOffset =
    if (dragState.isTouchDrag) {
        IntOffset(
            x = (dragState.pointerInRoot.x.roundToInt() - cardSize.width / 2).coerceAtLeast(8),
            y = (dragState.pointerInRoot.y.roundToInt() - cardSize.height - touchClearancePx).coerceAtLeast(8),
        )
    } else {
        IntOffset(
            x = dragState.pointerInRoot.x.roundToInt() + cursorOffsetPx,
            y = dragState.pointerInRoot.y.roundToInt() + cursorOffsetPx,
        )
    }

private fun resolveGhostBorderColor(
    dragState: TrackDragState,
    accent: Color,
    readOnlyColor: Color,
    defaultBorder: Color,
): Color =
    when {
        dragState.hoveredTargetId != null && dragState.hoveredTargetAcceptsDrop -> accent
        dragState.hoveredTargetId != null -> readOnlyColor.copy(alpha = 0.65f)
        else -> defaultBorder
    }

@Composable
private fun DragTargetStatusPill(
    targetTitle: String,
    acceptsDrop: Boolean,
    isCollectionDrag: Boolean,
    accent: Color,
    readOnlyColor: Color,
) {
    val pillColor = if (acceptsDrop) accent else readOnlyColor
    val pillLabel = if (acceptsDrop) targetTitle else stringResource(Res.string.sidebar_drop_read_only)
    val pillIcon =
        when {
            !acceptsDrop -> Icons.Default.Lock
            isCollectionDrag -> Icons.AutoMirrored.Filled.PlaylistAdd
            else -> Icons.Default.Add
        }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier =
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(pillColor.copy(alpha = 0.16f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Icon(
            imageVector = pillIcon,
            contentDescription = null,
            tint = pillColor,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = pillLabel,
            style = MeloType.labelSmall.copy(fontSize = 11.5.sp),
            fontWeight = FontWeight.SemiBold,
            color = pillColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
