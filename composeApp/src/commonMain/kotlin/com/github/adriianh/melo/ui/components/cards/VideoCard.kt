@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.cards

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.ui.components.track.CardContextMenuButton
import com.github.adriianh.melo.ui.components.track.SongMenuAnchor
import com.github.adriianh.melo.ui.components.track.songMenuRightClick
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.getPlatform

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoCard(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 260.dp,
    onOpenContextMenu: ((SongMenuAnchor?) -> Unit)? = null,
    dragModifier: Modifier = Modifier,
) {
    val hoverSource = remember { MutableInteractionSource() }
    val isHovered by hoverSource.collectIsHoveredAsState()
    val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
    var cardBounds by remember { mutableStateOf<Rect?>(null) }
    val resolvedLongClick =
        if (!isDesktop && dragModifier !== Modifier) {
            null
        } else {
            onOpenContextMenu?.let { open -> { open(cardBounds?.let { SongMenuAnchor.Bounds(it) }) } }
        }

    Column(
        modifier =
            modifier
                .width(cardWidth)
                .clip(RoundedCornerShape(10.dp))
                .hoverable(hoverSource)
                .onGloballyPositioned { cardBounds = it.boundsInWindow() }
                .songMenuRightClick(
                    enabled = onOpenContextMenu != null,
                    onOpenMenu = { anchor -> onOpenContextMenu?.invoke(anchor) },
                ).combinedClickable(onClick = onClick, onLongClick = resolvedLongClick)
                .then(dragModifier)
                .padding(4.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(146.dp)) {
            MeloAsyncImage(
                url = artworkUrl,
                contentDescription = title,
                modifier = Modifier.fillMaxWidth().height(146.dp).clip(RoundedCornerShape(10.dp)),
                size = cardWidth,
                shape = RoundedCornerShape(10.dp),
            )
            if (onOpenContextMenu != null) {
                CardContextMenuButton(isHovered, onOpenContextMenu, Modifier.align(Alignment.TopEnd))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MeloType.body,
            fontWeight = FontWeight.SemiBold,
            color = MeloColors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MeloType.labelSmall,
            color = MeloColors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
