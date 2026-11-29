@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.palette

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.palette_a11y_quick_access_count
import com.github.adriianh.melo.resources.palette_a11y_results_count
import com.github.adriianh.melo.resources.palette_clear_a11y
import com.github.adriianh.melo.resources.palette_empty_hint
import com.github.adriianh.melo.resources.palette_empty_no_results
import com.github.adriianh.melo.resources.palette_empty_prompt
import com.github.adriianh.melo.resources.palette_enter_badge
import com.github.adriianh.melo.resources.palette_esc_badge
import com.github.adriianh.melo.resources.palette_footer_nav_hints
import com.github.adriianh.melo.resources.palette_footer_prefix_hints
import com.github.adriianh.melo.resources.palette_kind_album
import com.github.adriianh.melo.resources.palette_kind_artist
import com.github.adriianh.melo.resources.palette_kind_command
import com.github.adriianh.melo.resources.palette_kind_navigation
import com.github.adriianh.melo.resources.palette_kind_playlist
import com.github.adriianh.melo.resources.palette_kind_setting
import com.github.adriianh.melo.resources.palette_kind_song
import com.github.adriianh.melo.resources.palette_pane_title
import com.github.adriianh.melo.resources.palette_search_a11y
import com.github.adriianh.melo.resources.palette_search_placeholder
import com.github.adriianh.melo.resources.palette_section_albums
import com.github.adriianh.melo.resources.palette_section_artists
import com.github.adriianh.melo.resources.palette_section_best_match
import com.github.adriianh.melo.resources.palette_section_commands
import com.github.adriianh.melo.resources.palette_section_online
import com.github.adriianh.melo.resources.palette_section_playlists
import com.github.adriianh.melo.resources.palette_section_settings
import com.github.adriianh.melo.resources.palette_section_songs
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.ui.search.buildHighlightedTitle
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColorScheme
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.isCommandPaletteToggleKey
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val PALETTE_DIALOG_WIDTH = 720.dp
private val PALETTE_DIALOG_RADIUS = 18.dp
private val PALETTE_HEADER_HEIGHT = 60.dp
private val PALETTE_LIST_MAX_HEIGHT = 480.dp
private val PALETTE_ROW_MIN_HEIGHT = 48.dp
private val PALETTE_FOOTER_HEIGHT = 44.dp
private const val SELECTED_TINT_ALPHA = 0.18f
private const val SELECTED_BORDER_ALPHA = 0.45f
private const val ONLINE_SKELETON_COUNT = 3
private const val SCRIM_ALPHA_DARK = 0.55f
private const val SCRIM_ALPHA_LIGHT = 0.35f
private const val SCRIM_ALPHA_REDUCED_TRANSPARENCY = 0.72f

private data class PaletteSurfaceTokens(
    val scrim: Color,
    val surface: Color,
    val border: Color,
    val badgeBg: Color,
    val badgeBorder: Color,
    val skeleton: Color,
)

@Composable
private fun rememberPaletteSurfaceTokens(colors: MeloColorScheme): PaletteSurfaceTokens =
    remember(colors) {
        val scrimAlpha =
            when {
                colors.reduceTransparency -> SCRIM_ALPHA_REDUCED_TRANSPARENCY
                colors.isDark -> SCRIM_ALPHA_DARK
                else -> SCRIM_ALPHA_LIGHT
            }
        if (colors.isDark) {
            PaletteSurfaceTokens(
                scrim = Color.Black.copy(alpha = scrimAlpha),
                surface = colors.surface2,
                border = colors.menuPopupBorder,
                badgeBg = colors.chromePillFill,
                badgeBorder = colors.menuPopupBorder,
                skeleton = colors.border,
            )
        } else {
            PaletteSurfaceTokens(
                scrim = Color.Black.copy(alpha = scrimAlpha),
                surface = colors.surface1,
                border = colors.borderStrong,
                badgeBg = colors.surface2,
                badgeBorder = colors.borderStrong,
                skeleton = colors.surface2,
            )
        }
    }

data class PaletteDisplaySection(
    val title: String,
    val items: List<PaletteResult>,
)

data class CommandPaletteUiState(
    val query: String = "",
    val sections: List<PaletteDisplaySection> = emptyList(),
    val selectedIndex: Int = 0,
    val isLoadingOnline: Boolean = false,
    val isKeyboardSelection: Boolean = false,
) {
    val flatResults: List<PaletteResult>
        get() = sections.flatMap { it.items }
}

@Composable
internal fun CommandPaletteOverlay(
    modifier: Modifier = Modifier,
    state: CommandPaletteUiState,
    reduceMotion: Boolean = false,
    onQueryChange: (String) -> Unit,
    onSelectIndex: (index: Int, fromKeyboard: Boolean) -> Unit,
    onExecuteSelected: () -> Unit,
    onExecuteResult: (PaletteResult) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MeloColors
    val tokens = rememberPaletteSurfaceTokens(colors)
    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val flatResults = remember(state.sections) { state.flatResults }
    val paneTitleText = stringResource(Res.string.palette_pane_title)
    val safeSelectedIndex =
        if (flatResults.isEmpty()) {
            -1
        } else {
            state.selectedIndex.coerceIn(0, flatResults.lastIndex)
        }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(safeSelectedIndex, state.isKeyboardSelection, state.sections, effectiveReduceMotion) {
        if (state.isKeyboardSelection && safeSelectedIndex >= 0) {
            val lazyIndex = mapFlatIndexToLazyIndex(state.sections, safeSelectedIndex)
            if (lazyIndex >= 0) {
                if (effectiveReduceMotion) {
                    listState.scrollToItem(lazyIndex)
                } else {
                    listState.animateScrollToItem(lazyIndex)
                }
            }
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(tokens.scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ).semantics { paneTitle = paneTitleText }
                .onPreviewKeyEvent { event ->
                    handlePaletteKeyEvent(
                        event = event,
                        itemCount = flatResults.size,
                        selectedIndex = safeSelectedIndex,
                        onMoveSelection = { next -> onSelectIndex(next, true) },
                        onExecuteSelected = onExecuteSelected,
                        onDismiss = onDismiss,
                    )
                },
        contentAlignment = Alignment.Center,
    ) {
        CommandPaletteCard(
            state = state,
            safeSelectedIndex = safeSelectedIndex,
            listState = listState,
            focusRequester = focusRequester,
            onQueryChange = onQueryChange,
            onHoverIndex = { idx -> onSelectIndex(idx, false) },
            onExecuteResult = onExecuteResult,
            onDismiss = onDismiss,
            modifier = Modifier.padding(24.dp),
        )
    }
}

@Composable
internal fun CommandPaletteCard(
    state: CommandPaletteUiState,
    safeSelectedIndex: Int,
    listState: LazyListState,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onHoverIndex: (Int) -> Unit,
    onExecuteResult: (PaletteResult) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MeloColors
    val tokens = rememberPaletteSurfaceTokens(colors)
    val shape = RoundedCornerShape(PALETTE_DIALOG_RADIUS)
    val totalCount = remember(state.sections) { state.sections.sumOf { it.items.size } }
    val liveAnnouncement =
        if (state.query.isBlank()) {
            stringResource(Res.string.palette_a11y_quick_access_count, totalCount)
        } else {
            stringResource(Res.string.palette_a11y_results_count, totalCount, state.query)
        }

    Surface(
        modifier =
            modifier
                .widthIn(max = PALETTE_DIALOG_WIDTH)
                .fillMaxWidth()
                .shadow(elevation = 24.dp, shape = shape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        shape = shape,
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.border),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            PaletteSearchHeader(
                query = state.query,
                tokens = tokens,
                focusRequester = focusRequester,
                onQueryChange = onQueryChange,
                onDismiss = onDismiss,
            )

            HorizontalDivider(thickness = 1.dp, color = tokens.border)

            Box(
                modifier =
                    Modifier
                        .size(0.dp)
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = liveAnnouncement
                        },
            )

            PaletteResultsList(
                query = state.query,
                sections = state.sections,
                selectedIndex = safeSelectedIndex,
                isLoadingOnline = state.isLoadingOnline,
                tokens = tokens,
                listState = listState,
                onHoverIndex = onHoverIndex,
                onExecuteResult = onExecuteResult,
            )

            HorizontalDivider(thickness = 1.dp, color = tokens.border)

            PaletteHintsFooter()
        }
    }
}

@Composable
private fun PaletteSearchHeader(
    query: String,
    tokens: PaletteSurfaceTokens,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val searchA11y = stringResource(Res.string.palette_search_a11y)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = PALETTE_HEADER_HEIGHT)
                .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = MeloColors.textSecondary,
            modifier = Modifier.size(20.dp),
        )

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(Res.string.palette_search_placeholder),
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = MeloColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle =
                    TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = MeloColors.textPrimary,
                    ),
                cursorBrush = SolidColor(primary),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .semantics { contentDescription = searchA11y },
            )
        }

        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.palette_clear_a11y),
                    tint = MeloColors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        PaletteKeyBadge(
            label = stringResource(Res.string.palette_esc_badge),
            tokens = tokens,
            onClick = onDismiss,
        )
    }
}

@Composable
private fun PaletteResultsList(
    query: String,
    sections: List<PaletteDisplaySection>,
    selectedIndex: Int,
    isLoadingOnline: Boolean,
    tokens: PaletteSurfaceTokens,
    listState: LazyListState,
    onHoverIndex: (Int) -> Unit,
    onExecuteResult: (PaletteResult) -> Unit,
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
                PaletteSectionHeader(title = section.title)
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
private fun PaletteSectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.8.sp,
        fontWeight = FontWeight.SemiBold,
        color = MeloColors.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
    )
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

        if (isSelected) {
            PaletteKeyBadge(
                label = stringResource(Res.string.palette_enter_badge),
                tokens = tokens,
            )
        }
    }
}

@Composable
private fun PaletteResultLeadingIcon(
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
private fun PaletteHintsFooter() {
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

@Composable
private fun PaletteKeyBadge(
    label: String,
    tokens: PaletteSurfaceTokens,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(6.dp)
    val clickModifier =
        if (onClick != null) {
            Modifier.clickable(role = Role.Button, onClick = onClick)
        } else {
            Modifier
        }
    Surface(
        shape = shape,
        color = tokens.badgeBg,
        border = BorderStroke(1.dp, tokens.badgeBorder),
        modifier = clickModifier,
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MeloColors.textSecondary,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

private fun handlePaletteKeyEvent(
    event: KeyEvent,
    itemCount: Int,
    selectedIndex: Int,
    onMoveSelection: (Int) -> Unit,
    onExecuteSelected: () -> Unit,
    onDismiss: () -> Unit,
): Boolean =
    when {
        isCommandPaletteToggleKey(event) -> {
            onDismiss()
            true
        }
        event.type != KeyEventType.KeyDown -> false
        event.key == Key.Escape -> {
            onDismiss()
            true
        }
        event.key == Key.DirectionDown -> {
            if (itemCount > 0) onMoveSelection(wrapSelectionIndex(selectedIndex, delta = 1, count = itemCount))
            true
        }
        event.key == Key.DirectionUp -> {
            if (itemCount > 0) onMoveSelection(wrapSelectionIndex(selectedIndex, delta = -1, count = itemCount))
            true
        }
        event.key == Key.Enter || event.key == Key.NumPadEnter -> {
            if (itemCount > 0 && selectedIndex >= 0) onExecuteSelected()
            true
        }
        else -> false
    }

private fun wrapSelectionIndex(
    current: Int,
    delta: Int,
    count: Int,
): Int =
    when {
        current < 0 -> if (delta > 0) 0 else count - 1
        else -> (current + delta + count) % count
    }

private fun mapFlatIndexToLazyIndex(
    sections: List<PaletteDisplaySection>,
    targetFlatIndex: Int,
): Int {
    var lazyIndex = 0
    var flatIndex = 0
    sections.forEach { section ->
        if (section.items.isEmpty()) return@forEach
        lazyIndex++
        if (targetFlatIndex < flatIndex + section.items.size) {
            return lazyIndex + (targetFlatIndex - flatIndex)
        }
        lazyIndex += section.items.size
        flatIndex += section.items.size
    }
    return -1
}

internal fun PaletteSectionKind.titleRes(): StringResource =
    when (this) {
        PaletteSectionKind.BEST_MATCH -> Res.string.palette_section_best_match
        PaletteSectionKind.SONGS -> Res.string.palette_section_songs
        PaletteSectionKind.ALBUMS -> Res.string.palette_section_albums
        PaletteSectionKind.ARTISTS -> Res.string.palette_section_artists
        PaletteSectionKind.PLAYLISTS -> Res.string.palette_section_playlists
        PaletteSectionKind.SETTINGS -> Res.string.palette_section_settings
        PaletteSectionKind.COMMANDS -> Res.string.palette_section_commands
        PaletteSectionKind.ONLINE -> Res.string.palette_section_online
    }

private fun ResultKind.labelRes(): StringResource =
    when (this) {
        ResultKind.Song -> Res.string.palette_kind_song
        ResultKind.Album -> Res.string.palette_kind_album
        ResultKind.Artist -> Res.string.palette_kind_artist
        ResultKind.Playlist -> Res.string.palette_kind_playlist
        ResultKind.Navigation -> Res.string.palette_kind_navigation
        ResultKind.Setting -> Res.string.palette_kind_setting
        ResultKind.Command -> Res.string.palette_kind_command
    }
