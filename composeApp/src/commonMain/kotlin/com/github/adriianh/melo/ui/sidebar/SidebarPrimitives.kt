@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.sidebar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.nav_settings
import com.github.adriianh.melo.resources.nav_settings_update_available
import com.github.adriianh.melo.ui.settings.LocalHasAvailableUpdate
import com.github.adriianh.melo.ui.settings.SettingsEntryUpdateBadge
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

internal val SidebarFocusRingWidth = 2.dp
internal val SidebarNavItemHeight = 44.dp
internal val SidebarRailItemSize = 48.dp
internal val SidebarNavIconSize = 20.dp
internal val SidebarPlaylistCoverExpandedSize = 32.dp
internal val SidebarPlaylistCoverRailSize = 40.dp
internal const val SIDEBAR_ACTIVE_PILL_ALPHA = 0.14f
internal const val SIDEBAR_HOVER_BG_ALPHA = 0.08f
internal val SidebarNavItemShape = RoundedCornerShape(12.dp)
internal val SidebarPlaylistRowShape = RoundedCornerShape(10.dp)

internal fun Modifier.sidebarFocusRing(
    isFocused: Boolean,
    accent: Color,
    shape: Shape = SidebarNavItemShape,
): Modifier = if (isFocused) this.border(SidebarFocusRingWidth, accent, shape) else this

@Composable
internal fun SidebarTooltip(
    text: String,
    anchor: TooltipAnchorPosition = TooltipAnchorPosition.End,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(anchor),
        tooltip = {
            PlainTooltip {
                Text(text = text, style = MeloType.labelSmall)
            }
        },
        state = rememberTooltipState(),
    ) {
        content()
    }
}

@Composable
internal fun SidebarPlaylistArtwork(
    title: String,
    artworkUrl: String?,
    size: Dp,
    cornerRadius: Dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (!artworkUrl.isNullOrBlank()) {
        MeloAsyncImage(
            url = artworkUrl,
            contentDescription = title,
            size = size,
            shape = shape,
        )
    } else {
        Surface(
            shape = shape,
            color = MeloColors.surface2,
            modifier = Modifier.size(size),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                    contentDescription = null,
                    tint = MeloColors.textMuted,
                    modifier = Modifier.size(size * 0.52f),
                )
            }
        }
    }
}

@Composable
internal fun SidebarSettingsButton(
    onOpenSettings: () -> Unit,
    buttonSize: Dp,
    tooltipAnchor: TooltipAnchorPosition,
) {
    val accent = MaterialTheme.colorScheme.primary
    val meloColors = LocalMeloColors.current
    val hasAvailableUpdate = LocalHasAvailableUpdate.current
    val settingsDescription =
        stringResource(
            if (hasAvailableUpdate) Res.string.nav_settings_update_available else Res.string.nav_settings,
        )
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    SidebarTooltip(text = settingsDescription, anchor = tooltipAnchor) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(buttonSize)
                    .clip(SidebarNavItemShape)
                    .background(
                        if (isHovered) {
                            meloColors.textPrimary.copy(alpha = SIDEBAR_HOVER_BG_ALPHA)
                        } else {
                            Color.Transparent
                        },
                    ).sidebarFocusRing(isFocused, accent)
                    .hoverable(interactionSource)
                    .semantics { contentDescription = settingsDescription }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onOpenSettings,
                    ),
        ) {
            SettingsEntryUpdateBadge(showDot = hasAvailableUpdate, dotSize = 7.dp) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = if (isHovered) meloColors.textPrimary else meloColors.textSecondary,
                    modifier = Modifier.size(SidebarNavIconSize),
                )
            }
        }
    }
}
