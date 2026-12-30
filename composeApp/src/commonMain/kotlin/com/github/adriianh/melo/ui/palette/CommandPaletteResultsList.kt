@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.palette

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.palette_empty_hint
import com.github.adriianh.melo.resources.palette_empty_no_results
import com.github.adriianh.melo.resources.palette_empty_prompt
import com.github.adriianh.melo.resources.palette_enter_badge
import com.github.adriianh.melo.resources.palette_footer_nav_hints
import com.github.adriianh.melo.resources.palette_footer_prefix_hints
import com.github.adriianh.melo.resources.palette_section_online
import com.github.adriianh.melo.shortcuts.LocalKeymap
import com.github.adriianh.melo.shortcuts.rememberKeyLabels
import com.github.adriianh.melo.ui.search.buildHighlightedTitle
import com.github.adriianh.melo.ui.settings.shortcuts.KeyCapSequence
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.isMacOsPlatform
import org.jetbrains.compose.resources.stringResource

private const val ONLINE_SKELETON_COUNT = 3

@Composable
internal fun PaletteResultsList(
    query: String,
    sections: List<PaletteDisplaySection>,
    selectedIndex: Int,
    isLoadingOnline: Boolean,
    tokens: PaletteSurfaceTokens,
    listState: LazyListState,
    onHoverIndex: (Int) -> Unit,
    onExecuteResult: (PaletteResult) -> Unit,
    onAfterSectionAction: () -> Unit = {},
) {
    val hasItems = sections.any { it.items.isNotEmpty() }
    val onlineTitle = stringResource(Res.string.palette_section_online)

    if (!hasItems && !isLoadingOnline) {
        PaletteEmptyResultsState(query = query)
        return
    }

    LazyColumn(
        state = listState,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = PALETTE_LIST_MAX_HEIGHT)
                .padding(vertical = 8.dp),
    ) {
        var runningIndex = 0
        sections.forEach { section ->
            if (section.items.isEmpty()) return@forEach
            item(key = "header:${section.title}") {
                PaletteSectionHeader(
                    title = section.title,
                    actionLabel = section.actionLabel,
                    onAction =
                        section.onAction?.let { action ->
                            {
                                action()
                                onAfterSectionAction()
                            }
                        },
                )
            }
            section.items.forEach { result ->
                val itemIndex = runningIndex++
                item(key = "item:${section.title}:${result.kind}:${result.id}") {
                    PaletteResultRow(
                        result = result,
                        query = query,
                        isSelected = itemIndex == selectedIndex,
                        tokens = tokens,
                        onHover = { onHoverIndex(itemIndex) },
                        onClick = { onExecuteResult(result) },
                    )
                }
            }
        }

        if (isLoadingOnline) {
            item(key = "header:online_loading") {
                PaletteSectionHeader(title = onlineTitle)
            }
            items(count = ONLINE_SKELETON_COUNT, key = { idx -> "skeleton:$idx" }) {
                PaletteSkeletonRow(tokens = tokens)
            }
        }
    }
}

@Composable
private fun PaletteSectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title.uppercase(),
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.SemiBold,
            color = MeloColors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            val shortcutHint = if (isMacOsPlatform()) "⌘⌫" else "Ctrl+⌫"
            val interactionSource = remember { MutableInteractionSource() }
            val isFocused by interactionSource.collectIsFocusedAsState()
            val primary = MaterialTheme.colorScheme.primary
            val shape = RoundedCornerShape(6.dp)
            Text(
                text = "$actionLabel · $shortcutHint",
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = primary,
                modifier =
                    Modifier
                        .clip(shape)
                        .then(if (isFocused) Modifier.border(1.dp, primary, shape) else Modifier)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = onAction,
                        ).padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun PaletteResultRow(
    result: PaletteResult,
    query: String,
    isSelected: Boolean,
    tokens: PaletteSurfaceTokens,
    onHover: () -> Unit,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val rowShape = RoundedCornerShape(10.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    LaunchedEffect(isHovered) {
        if (isHovered) onHover()
    }
    val highlightedTitle =
        remember(result.title, query, primary) {
            buildHighlightedTitle(
                title = result.title,
                query = query,
                highlightColor = primary,
            )
        }

    val backgroundColor =
        if (isSelected) primary.copy(alpha = SELECTED_TINT_ALPHA) else Color.Transparent
    val borderModifier =
        if (isSelected) {
            Modifier.border(1.dp, primary.copy(alpha = SELECTED_BORDER_ALPHA), rowShape)
        } else {
            Modifier
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 1.dp)
                .heightIn(min = PALETTE_ROW_MIN_HEIGHT)
                .clip(rowShape)
                .background(backgroundColor)
                .then(borderModifier)
                .hoverable(interactionSource = interactionSource)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { selected = isSelected }
                .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PaletteResultLeadingIcon(icon = result.icon, isSelected = isSelected, tokens = tokens)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = highlightedTitle,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!result.subtitle.isNullOrBlank()) {
                Text(
                    text = result.subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = MeloColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Text(
            text = stringResource(result.kind.labelRes()),
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            color = MeloColors.textMuted,
            maxLines = 1,
        )

        val shortcutBinding = result.actionId?.let { LocalKeymap.current[it]?.firstOrNull() }
        if (shortcutBinding != null) {
            val isMacOs = remember { isMacOsPlatform() }
            val keyLabels = rememberKeyLabels()
            KeyCapSequence(
                binding = shortcutBinding,
                isMacOs = isMacOs,
                labels = keyLabels,
                compact = true,
            )
        }

        if (isSelected) {
            PaletteKeyBadge(
                label = stringResource(Res.string.palette_enter_badge),
                tokens = tokens,
            )
        }
    }
}

@Composable
internal fun PaletteResultLeadingIcon(
    icon: PaletteIcon,
    isSelected: Boolean,
    tokens: PaletteSurfaceTokens,
) {
    val primary = MaterialTheme.colorScheme.primary
    val iconShape = RoundedCornerShape(8.dp)
    when (icon) {
        is PaletteIcon.Cover -> {
            if (!icon.url.isNullOrBlank()) {
                MeloAsyncImage(
                    url = icon.url,
                    contentDescription = null,
                    size = 32.dp,
                    shape = iconShape,
                )
            } else {
                Surface(
                    shape = iconShape,
                    color = tokens.badgeBg,
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon.fallback ?: Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = if (isSelected) primary else MeloColors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        is PaletteIcon.Vector -> {
            Surface(
                shape = iconShape,
                color = if (isSelected) primary.copy(alpha = 0.22f) else tokens.badgeBg,
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon.icon,
                        contentDescription = null,
                        tint = if (isSelected) primary else MeloColors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PaletteSkeletonRow(tokens: PaletteSurfaceTokens) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = PALETTE_ROW_MIN_HEIGHT)
                .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tokens.skeleton),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.55f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(tokens.skeleton),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.32f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(tokens.skeleton.copy(alpha = 0.7f)),
            )
        }
    }
}

@Composable
private fun PaletteEmptyResultsState(query: String) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text =
                if (query.isBlank()) {
                    stringResource(Res.string.palette_empty_prompt)
                } else {
                    stringResource(Res.string.palette_empty_no_results, query.trim())
                },
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = MeloColors.textPrimary,
        )
        Text(
            text = stringResource(Res.string.palette_empty_hint),
            fontSize = 12.5.sp,
            color = MeloColors.textSecondary,
        )
    }
}

@Composable
internal fun PaletteHintsFooter() {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = PALETTE_FOOTER_HEIGHT)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(Res.string.palette_footer_nav_hints),
            fontSize = 11.5.sp,
            color = MeloColors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(Res.string.palette_footer_prefix_hints),
            fontSize = 11.5.sp,
            color = MeloColors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
