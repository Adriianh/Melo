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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.selection_count
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.pluralStringResource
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
    val track = payload.primaryTrack ?: return
    val meloColors = LocalMeloColors.current
    val accent = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val cursorOffsetPx = with(density) { 14.dp.roundToPx() }
    val surfaceColor = if (meloColors.isDark) meloColors.menuPopupSurface else meloColors.surface1
    val borderColor =
        if (dragState.hoveredTargetId != null) {
            accent
        } else if (meloColors.isDark) {
            meloColors.menuPopupBorder
        } else {
            meloColors.borderStrong
        }

    Box(modifier = modifier.fillMaxSize()) {
        Surface(
            shape = GhostCardShape,
            color = surfaceColor.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 14.dp,
            modifier =
                Modifier
                    .offset {
                        IntOffset(
                            x = dragState.pointerInRoot.x.roundToInt() + cursorOffsetPx,
                            y = dragState.pointerInRoot.y.roundToInt() + cursorOffsetPx,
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
                    Box {
                        if (!track.artworkUrl.isNullOrBlank()) {
                            MeloAsyncImage(
                                url = track.artworkUrl,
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
                                        .background(meloColors.surface2),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = meloColors.textMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        if (payload.count > 1) {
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
                                    text = "${payload.count}",
                                    style = MeloType.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(
                            text =
                                if (payload.count > 1) {
                                    pluralStringResource(Res.plurals.selection_count, payload.count, payload.count)
                                } else {
                                    track.title
                                },
                            style = MeloType.body.copy(fontSize = 13.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = meloColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitle =
                            if (payload.count > 1) track.title else track.artist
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = targetTitle,
                            style = MeloType.labelSmall.copy(fontSize = 11.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
