@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.sidebar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.github.adriianh.core.domain.model.AccountProfile
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.sidebar_account_profile
import com.github.adriianh.melo.resources.sidebar_account_sign_in
import com.github.adriianh.melo.resources.sidebar_account_sign_out
import com.github.adriianh.melo.resources.sidebar_account_theme_dark
import com.github.adriianh.melo.resources.sidebar_account_theme_light
import com.github.adriianh.melo.resources.stats_title
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private val AccountPopupWidth = 240.dp
private val AccountPopupShape = RoundedCornerShape(12.dp)
private val AccountPopupRowShape = RoundedCornerShape(8.dp)
private val AccountPopupRowHeight = 38.dp
private val AccountPopupMargin = 8.dp

@Composable
internal fun SidebarExpandedFooter(
    isLoggedIn: Boolean,
    profile: AccountProfile?,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenStatistics: () -> Unit = {},
    compactVertical: Boolean = false,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val dividerColor =
        if (meloColors.isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.08f)
    val itemHeight = if (compactVertical) SidebarCompactNavItemHeight else SidebarNavItemHeight

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = dividerColor, thickness = 1.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = if (compactVertical) 6.dp else 10.dp),
        ) {
            SidebarAccountChip(
                isLoggedIn = isLoggedIn,
                profile = profile,
                isDarkTheme = isDarkTheme,
                itemHeight = itemHeight,
                onToggleTheme = onToggleTheme,
                onOpenAccountSettings = onOpenAccountSettings,
                onOpenStatistics = onOpenStatistics,
                onOpenLogin = onOpenLogin,
                onLogout = onLogout,
                modifier = Modifier.weight(1f),
            )
            SidebarSettingsButton(
                onOpenSettings = onOpenSettings,
                buttonSize = itemHeight,
                tooltipAnchor = TooltipAnchorPosition.Above,
            )
        }
    }
}

@Composable
private fun SidebarAccountChip(
    isLoggedIn: Boolean,
    profile: AccountProfile?,
    isDarkTheme: Boolean,
    itemHeight: Dp = SidebarNavItemHeight,
    onToggleTheme: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenStatistics: () -> Unit = {},
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val meloColors = LocalMeloColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    var menuExpanded by remember { mutableStateOf(false) }

    val displayName =
        if (isLoggedIn) {
            profile?.name?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.sidebar_account_profile)
        } else {
            stringResource(Res.string.sidebar_account_sign_in)
        }

    Box(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clip(SidebarNavItemShape)
                    .background(
                        if (isHovered || menuExpanded) {
                            meloColors.textPrimary.copy(alpha = SIDEBAR_HOVER_BG_ALPHA)
                        } else {
                            Color.Transparent
                        },
                    ).sidebarFocusRing(isFocused, accent)
                    .hoverable(interactionSource)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = { menuExpanded = true },
                    ).padding(horizontal = 8.dp),
        ) {
            SidebarAccountAvatar(
                isLoggedIn = isLoggedIn,
                profile = profile,
                size = 28.dp,
            )
            Text(
                text = displayName,
                style = MeloType.body.copy(fontSize = 14.sp),
                fontWeight = FontWeight.Medium,
                color = meloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        SidebarAccountMenu(
            expanded = menuExpanded,
            isLoggedIn = isLoggedIn,
            profile = profile,
            isDarkTheme = isDarkTheme,
            onDismiss = { menuExpanded = false },
            onOpenAccountSettings = onOpenAccountSettings,
            onOpenStatistics = onOpenStatistics,
            onOpenLogin = onOpenLogin,
            onToggleTheme = onToggleTheme,
            onLogout = onLogout,
        )
    }
}

@Composable
internal fun SidebarAccountAvatar(
    isLoggedIn: Boolean,
    profile: AccountProfile?,
    size: Dp,
) {
    val avatarUrl = profile?.avatarUrl?.takeIf { isLoggedIn && it.isNotBlank() }
    if (avatarUrl != null) {
        MeloAsyncImage(
            url = avatarUrl,
            contentDescription = null,
            size = size,
            shape = CircleShape,
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = SIDEBAR_ACTIVE_PILL_ALPHA)),
        ) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(size * 0.72f),
            )
        }
    }
}

@Composable
internal fun SidebarAccountMenu(
    expanded: Boolean,
    isLoggedIn: Boolean,
    profile: AccountProfile?,
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenStatistics: () -> Unit = {},
    onOpenLogin: () -> Unit,
    onToggleTheme: () -> Unit,
    onLogout: () -> Unit,
) {
    if (!expanded) return

    val meloColors = LocalMeloColors.current
    val density = LocalDensity.current
    val marginPx = with(density) { AccountPopupMargin.roundToPx() }
    val positionProvider = remember(marginPx) { AccountPopupPositionProvider(marginPx) }
    val popupSurface = if (meloColors.isDark) meloColors.menuPopupSurface else meloColors.surface1
    val popupBorder = if (meloColors.isDark) meloColors.menuPopupBorder else meloColors.borderStrong
    val dividerColor = if (meloColors.isDark) meloColors.menuDivider else meloColors.border
    val destructiveColor =
        if (meloColors.isDark) meloColors.menuDestructive else MaterialTheme.colorScheme.error

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Surface(
            modifier = Modifier.width(AccountPopupWidth),
            shape = AccountPopupShape,
            color = popupSurface,
            border = BorderStroke(1.dp, popupBorder),
            shadowElevation = 12.dp,
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                if (isLoggedIn && profile != null) {
                    AccountMenuHeader(profile = profile)
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = dividerColor,
                    )
                }

                AccountMenuActionRow(
                    label =
                        stringResource(
                            if (isLoggedIn) Res.string.sidebar_account_profile else Res.string.sidebar_account_sign_in,
                        ),
                    icon = Icons.Default.Person,
                    contentColor = meloColors.textPrimary,
                    iconTint = meloColors.textSecondary,
                    onClick = {
                        onDismiss()
                        if (isLoggedIn) onOpenAccountSettings() else onOpenLogin()
                    },
                )

                AccountMenuActionRow(
                    label = stringResource(Res.string.stats_title),
                    icon = Icons.Default.BarChart,
                    contentColor = meloColors.textPrimary,
                    iconTint = meloColors.textSecondary,
                    onClick = {
                        onDismiss()
                        onOpenStatistics()
                    },
                )

                AccountMenuActionRow(
                    label =
                        stringResource(
                            if (isDarkTheme) {
                                Res.string.sidebar_account_theme_light
                            } else {
                                Res.string.sidebar_account_theme_dark
                            },
                        ),
                    icon = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentColor = meloColors.textPrimary,
                    iconTint = meloColors.textSecondary,
                    onClick = {
                        onDismiss()
                        onToggleTheme()
                    },
                )

                if (isLoggedIn) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = dividerColor,
                    )
                    AccountMenuActionRow(
                        label = stringResource(Res.string.sidebar_account_sign_out),
                        icon = Icons.AutoMirrored.Filled.Logout,
                        contentColor = destructiveColor,
                        iconTint = destructiveColor,
                        onClick = {
                            onDismiss()
                            onLogout()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountMenuHeader(profile: AccountProfile) {
    val meloColors = LocalMeloColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        SidebarAccountAvatar(isLoggedIn = true, profile = profile, size = 32.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.name,
                style = MeloType.body.copy(fontSize = 13.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = meloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle =
                profile.channelHandle?.takeIf { it.isNotBlank() }
                    ?: profile.email?.takeIf { it.isNotBlank() }
            subtitle?.let { text ->
                Text(
                    text = text,
                    style = MeloType.labelSmall,
                    color = meloColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AccountMenuActionRow(
    label: String,
    icon: ImageVector,
    contentColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val meloColors = LocalMeloColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val hoverColor =
        if (meloColors.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .heightIn(min = AccountPopupRowHeight)
                .clip(AccountPopupRowShape)
                .background(if (isHovered || isFocused) hoverColor else Color.Transparent)
                .sidebarFocusRing(isFocused, accent, AccountPopupRowShape)
                .hoverable(interactionSource)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ).padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MeloType.body.copy(fontSize = 13.5.sp),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private class AccountPopupPositionProvider(
    private val marginPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x =
            anchorBounds.left
                .coerceIn(marginPx, (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx))
        val aboveY = anchorBounds.top - popupContentSize.height - marginPx
        val belowY = anchorBounds.bottom + marginPx
        val y =
            if (aboveY >= marginPx) {
                aboveY
            } else {
                belowY.coerceIn(
                    marginPx,
                    (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx),
                )
            }
        return IntOffset(x, y)
    }
}
