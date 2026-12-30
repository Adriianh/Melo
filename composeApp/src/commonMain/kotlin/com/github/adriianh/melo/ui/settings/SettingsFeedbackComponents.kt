@file:Suppress(
    "FunctionNaming",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.shortcuts.meloModalKeyboardNavigation
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

internal enum class StatusTone {
    NEUTRAL,
    PRIMARY,
    SUCCESS,
    ERROR,
}

internal enum class SettingActionEmphasis {
    PRIMARY,
    DESTRUCTIVE,
    SECONDARY,
}

@Suppress("LongMethod")
@Composable
internal fun SettingActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasis: SettingActionEmphasis = SettingActionEmphasis.PRIMARY,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(12.dp)
    val buttonModifier = modifier.heightIn(min = 48.dp)
    val contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)

    when (emphasis) {
        SettingActionEmphasis.PRIMARY -> {
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                contentPadding = contentPadding,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                modifier = buttonModifier,
            ) {
                SettingActionButtonContent(text = text, icon = icon, fontWeight = FontWeight.SemiBold)
            }
        }

        SettingActionEmphasis.DESTRUCTIVE -> {
            val errorColor = MaterialTheme.colorScheme.error
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                contentPadding = contentPadding,
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        containerColor = errorColor.copy(alpha = 0.12f),
                        contentColor = errorColor,
                    ),
                border = BorderStroke(1.dp, errorColor.copy(alpha = 0.55f)),
                modifier = buttonModifier,
            ) {
                SettingActionButtonContent(
                    text = text,
                    icon = icon ?: Icons.Default.DeleteOutline,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        SettingActionEmphasis.SECONDARY -> {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                shape = shape,
                contentPadding = contentPadding,
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        containerColor = MeloColors.surface2.copy(alpha = 0.5f),
                        contentColor = MeloColors.textPrimary,
                    ),
                border = BorderStroke(1.dp, MeloColors.borderStrong),
                modifier = buttonModifier,
            ) {
                SettingActionButtonContent(text = text, icon = icon, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun SettingActionButtonContent(
    text: String,
    icon: ImageVector?,
    fontWeight: FontWeight,
) {
    if (icon != null) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
    }
    Text(
        text = text,
        style = MeloType.labelMedium,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private data class StatusBannerPalette(
    val containerColor: Color,
    val borderColor: Color,
    val titleColor: Color,
    val iconTint: Color,
)

@Composable
private fun StatusTone.resolvePalette(): StatusBannerPalette {
    val primary = MaterialTheme.colorScheme.primary
    val successColor = Color(0xFF34C759)
    val errorColor = Color(0xFFFF453A)
    return when (this) {
        StatusTone.NEUTRAL ->
            StatusBannerPalette(
                containerColor = MeloColors.surface1,
                borderColor = MeloColors.border,
                titleColor = MeloColors.textPrimary,
                iconTint = primary,
            )
        StatusTone.PRIMARY ->
            StatusBannerPalette(
                containerColor = primary.copy(alpha = 0.1f),
                borderColor = primary.copy(alpha = 0.35f),
                titleColor = primary,
                iconTint = primary,
            )
        StatusTone.SUCCESS ->
            StatusBannerPalette(
                containerColor = MeloColors.surface1,
                borderColor = successColor.copy(alpha = 0.35f),
                titleColor = MeloColors.textPrimary,
                iconTint = successColor,
            )
        StatusTone.ERROR ->
            StatusBannerPalette(
                containerColor = errorColor.copy(alpha = 0.1f),
                borderColor = errorColor.copy(alpha = 0.35f),
                titleColor = errorColor,
                iconTint = errorColor,
            )
    }
}

@Composable
internal fun SettingsStatusBanner(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isLoading: Boolean = false,
    body: String? = null,
    tone: StatusTone = StatusTone.NEUTRAL,
    titleBadge: (@Composable () -> Unit)? = null,
    extraContent: (@Composable ColumnScope.() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val palette = tone.resolvePalette()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.containerColor,
        border = BorderStroke(1.dp, palette.borderColor),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SettingsStatusBannerHeader(
                title = title,
                body = body,
                icon = icon,
                isLoading = isLoading,
                palette = palette,
                titleBadge = titleBadge,
            )
            extraContent?.invoke(this)
            if (actions != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        }
    }
}

@Composable
private fun SettingsStatusBannerHeader(
    title: String,
    body: String?,
    icon: ImageVector?,
    isLoading: Boolean,
    palette: StatusBannerPalette,
    titleBadge: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = palette.iconTint,
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.iconTint,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.titleColor,
                    modifier = Modifier.weight(1f, fill = false),
                )
                titleBadge?.invoke()
            }
            if (!body.isNullOrBlank()) {
                Text(
                    text = body,
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                )
            }
        }
    }
}

@Suppress("LongMethod")
@Composable
internal fun SettingsConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    icon: ImageVector = Icons.Default.DeleteOutline,
    dismissText: String = stringResource(Res.string.common_action_cancel),
) {
    val errorColor = MaterialTheme.colorScheme.error
    val dialogShape = RoundedCornerShape(24.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = dialogShape,
        containerColor = MeloColors.surface1,
        titleContentColor = MeloColors.textPrimary,
        textContentColor = MeloColors.textSecondary,
        modifier =
            Modifier
                .meloModalKeyboardNavigation()
                .border(
                    BorderStroke(1.dp, MeloColors.borderStrong),
                    dialogShape,
                ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = errorColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, errorColor.copy(alpha = 0.35f)),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = errorColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text(
                    text = title,
                    style = MeloType.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MeloColors.textPrimary,
                )
            }
        },
        text = {
            Text(
                text = message,
                style = MeloType.body,
                color = MeloColors.textSecondary,
            )
        },
        confirmButton = {
            SettingActionButton(
                text = confirmText,
                onClick = onConfirm,
                emphasis = SettingActionEmphasis.DESTRUCTIVE,
                icon = icon,
            )
        },
        dismissButton = {
            SettingActionButton(
                text = dismissText,
                onClick = onDismiss,
                emphasis = SettingActionEmphasis.SECONDARY,
            )
        },
    )
}
