@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.shortcuts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.shortcuts.ShortcutCategory
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.shortcuts_action_export
import com.github.adriianh.melo.resources.shortcuts_action_import
import com.github.adriianh.melo.resources.shortcuts_action_reset_all
import com.github.adriianh.melo.resources.shortcuts_android_keyboard_banner
import com.github.adriianh.melo.resources.shortcuts_android_keyboard_disconnected
import com.github.adriianh.melo.resources.shortcuts_filter_all
import com.github.adriianh.melo.resources.shortcuts_screen_subtitle
import com.github.adriianh.melo.resources.shortcuts_screen_title
import com.github.adriianh.melo.resources.shortcuts_search_placeholder
import com.github.adriianh.melo.shortcuts.ActionStrings
import com.github.adriianh.melo.shortcuts.trackTextInputFocus
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ShortcutsDesktopHeader(
    onImport: (() -> Unit)?,
    onExport: (() -> Unit)?,
    onResetAll: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(Res.string.shortcuts_screen_title),
                style = MeloType.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textPrimary,
            )
            Text(
                text = stringResource(Res.string.shortcuts_screen_subtitle),
                style = MeloType.labelMedium,
                color = MeloColors.textSecondary,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onImport != null) {
                HeaderPillActionButton(
                    icon = Icons.Default.Upload,
                    label = stringResource(Res.string.shortcuts_action_import),
                    onClick = onImport,
                )
            }
            if (onExport != null) {
                HeaderPillActionButton(
                    icon = Icons.Default.Download,
                    label = stringResource(Res.string.shortcuts_action_export),
                    onClick = onExport,
                )
            }
            HeaderPillActionButton(
                icon = Icons.Default.RestartAlt,
                label = stringResource(Res.string.shortcuts_action_reset_all),
                onClick = onResetAll,
            )
        }
    }
}

@Composable
private fun HeaderPillActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier =
            Modifier
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = MeloColors.surface2.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MeloColors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MeloColors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MeloType.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MeloColors.textPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun AndroidPhysicalKeyboardBanner(connected: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    val textRes =
        if (connected) {
            Res.string.shortcuts_android_keyboard_banner
        } else {
            Res.string.shortcuts_android_keyboard_disconnected
        }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MeloColors.surface2.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MeloColors.border),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Keyboard,
                contentDescription = null,
                tint = if (connected) accent else MeloColors.textMuted,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(textRes),
                style = MeloType.labelMedium,
                color = MeloColors.textSecondary,
            )
        }
    }
}

@Composable
internal fun ShortcutsSearchAndFilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedCategory: ShortcutCategory?,
    onSelectCategory: (ShortcutCategory?) -> Unit,
    isCompactLayout: Boolean,
) {
    if (isCompactLayout) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ShortcutsSearchField(query = query, onQueryChange = onQueryChange, modifier = Modifier.fillMaxWidth())
            ShortcutsCategoryFilterRow(selectedCategory = selectedCategory, onSelectCategory = onSelectCategory)
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShortcutsSearchField(query = query, onQueryChange = onQueryChange, modifier = Modifier.weight(1f))
            ShortcutsCategoryFilterRow(selectedCategory = selectedCategory, onSelectCategory = onSelectCategory)
        }
    }
}

@Composable
private fun ShortcutsSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(999.dp),
        color = MeloColors.surface2.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MeloColors.border),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MeloColors.textMuted,
                modifier = Modifier.size(18.dp),
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.shortcuts_search_placeholder),
                        style = MeloType.body,
                        color = MeloColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MeloType.body.copy(color = MeloColors.textPrimary),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().trackTextInputFocus(),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = MeloColors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutsCategoryFilterRow(
    selectedCategory: ShortcutCategory?,
    onSelectCategory: (ShortcutCategory?) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShortcutCategoryChip(
            label = stringResource(Res.string.shortcuts_filter_all),
            isSelected = selectedCategory == null,
            onClick = { onSelectCategory(null) },
        )
        ShortcutCategory.entries.forEach { category ->
            ShortcutCategoryChip(
                label = stringResource(ActionStrings.categoryTitle(category)),
                isSelected = selectedCategory == category,
                onClick = { onSelectCategory(category) },
            )
        }
    }
}

@Composable
private fun ShortcutCategoryChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val bgColor = if (isSelected) accent.copy(alpha = 0.2f) else MeloColors.surface2.copy(alpha = 0.55f)
    val borderColor = if (isSelected) accent.copy(alpha = 0.55f) else MeloColors.border
    val textColor = if (isSelected) accent else MeloColors.textSecondary

    Surface(
        modifier =
            Modifier
                .heightIn(min = 40.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable(role = Role.Tab, onClick = onClick)
                .semantics { selected = isSelected },
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MeloType.labelMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
            )
        }
    }
}
