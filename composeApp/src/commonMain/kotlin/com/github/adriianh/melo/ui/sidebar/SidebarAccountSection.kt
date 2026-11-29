@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.sidebar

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.AccountProfile
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.sidebar_account_profile
import com.github.adriianh.melo.resources.sidebar_account_sign_in
import com.github.adriianh.melo.resources.sidebar_account_sign_out
import com.github.adriianh.melo.resources.sidebar_account_theme_dark
import com.github.adriianh.melo.resources.sidebar_account_theme_light
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SidebarExpandedFooter(
    isLoggedIn: Boolean,
    profile: AccountProfile?,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val dividerColor =
        if (meloColors.isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.08f)

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = dividerColor, thickness = 1.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            SidebarAccountChip(
                isLoggedIn = isLoggedIn,
                profile = profile,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onOpenAccountSettings = onOpenAccountSettings,
                onOpenLogin = onOpenLogin,
                onLogout = onLogout,
                modifier = Modifier.weight(1f),
            )
            SidebarSettingsButton(
                onOpenSettings = onOpenSettings,
                buttonSize = SidebarNavItemHeight,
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
    onToggleTheme: () -> Unit,
    onOpenAccountSettings: () -> Unit,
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
                    .height(SidebarNavItemHeight)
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
            isDarkTheme = isDarkTheme,
            onDismiss = { menuExpanded = false },
            onOpenAccountSettings = onOpenAccountSettings,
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
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenLogin: () -> Unit,
    onToggleTheme: () -> Unit,
    onLogout: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.background(meloColors.menuPopupSurface),
    ) {
        DropdownMenuItem(
            text = {
                Text(
                    text =
                        stringResource(
                            if (isLoggedIn) Res.string.sidebar_account_profile else Res.string.sidebar_account_sign_in,
                        ),
                    style = MeloType.body,
                    color = meloColors.textPrimary,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = meloColors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            },
            onClick = {
                onDismiss()
                if (isLoggedIn) onOpenAccountSettings() else onOpenLogin()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    text =
                        stringResource(
                            if (isDarkTheme) {
                                Res.string.sidebar_account_theme_light
                            } else {
                                Res.string.sidebar_account_theme_dark
                            },
                        ),
                    style = MeloType.body,
                    color = meloColors.textPrimary,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = null,
                    tint = meloColors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            },
            onClick = {
                onDismiss()
                onToggleTheme()
            },
        )
        if (isLoggedIn) {
            HorizontalDivider(color = meloColors.menuDivider)
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(Res.string.sidebar_account_sign_out),
                        style = MeloType.body,
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                },
                onClick = {
                    onDismiss()
                    onLogout()
                },
            )
        }
    }
}
