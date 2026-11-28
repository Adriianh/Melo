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
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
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
import com.github.adriianh.melo.resources.palette_actions_footer_hints
import com.github.adriianh.melo.resources.palette_back_a11y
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
import com.github.adriianh.melo.resources.palette_prefix_artists
import com.github.adriianh.melo.resources.palette_prefix_commands
import com.github.adriianh.melo.resources.palette_prefix_playlists
import com.github.adriianh.melo.resources.palette_remove_prefix_a11y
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
import com.github.adriianh.melo.ui.i18n.resolve
import com.github.adriianh.melo.ui.palette.providers.ACTION_ID_ADD_TO_QUEUE
import com.github.adriianh.melo.ui.palette.providers.ACTION_ID_PLAY_NEXT
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.ui.search.buildHighlightedTitle
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColorScheme
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.isCommandPaletteToggleKey
import com.github.adriianh.melo.util.isMacOsPlatform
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
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

data class CommandPaletteUiState(
    val query: String = "",
    val activePrefix: PalettePrefix? = null,
    val sections: List<PaletteDisplaySection> = emptyList(),
    val selectedIndex: Int = 0,
    val isLoadingOnline: Boolean = false,
    val isKeyboardSelection: Boolean = false,
    val actionsTarget: PaletteResult? = null,
    val selectedActionIndex: Int = 0,
) {
    val flatResults: List<PaletteResult>
        get() = sections.flatMap { it.items }
}

private data class PaletteKeyCallbacks(
    val onMoveSelection: (Int) -> Unit,
    val onExecuteSelected: () -> Unit,
    val onExecuteShortcutAction: (String) -> Unit,
    val onOpenActions: () -> Unit,
    val onCloseActions: () -> Unit,
    val onMoveActionSelection: (Int) -> Unit,
    val onExecuteSelectedAction: () -> Unit,
    val onClearPrefix: () -> Unit,
    val onSectionAction: (() -> Unit)?,
    val onDismiss: () -> Unit,
)

@Composable
internal fun CommandPaletteOverlay(
    modifier: Modifier = Modifier,
    state: CommandPaletteUiState,
    reduceMotion: Boolean = false,
    onQueryChange: (String) -> Unit,
    onClearPrefix: () -> Unit = {},
    onSelectIndex: (index: Int, fromKeyboard: Boolean) -> Unit,
    onExecuteSelected: () -> Unit,
    onExecuteResult: (PaletteResult) -> Unit,
    onOpenActions: (PaletteResult) -> Unit = {},
    onCloseActions: () -> Unit = {},
    onSelectActionIndex: (Int) -> Unit = {},
    onExecuteAction: (ResultAction) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val colors = MeloColors
    val tokens = rememberPaletteSurfaceTokens(colors)
    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
    val focusRequester = remember { FocusRequester() }
    val actionsFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val flatResults = remember(state.sections) { state.flatResults }
    val paneTitleText = stringResource(Res.string.palette_pane_title)
    var suppressHoverUntilPointerMove by remember { mutableStateOf(false) }
    val safeSelectedIndex =
        if (flatResults.isEmpty()) {
            -1
        } else {
            state.selectedIndex.coerceIn(0, flatResults.lastIndex)
        }
    val selectedResult = flatResults.getOrNull(safeSelectedIndex)
    val firstSectionAction = remember(state.sections) { state.sections.firstOrNull { it.onAction != null }?.onAction }

    LaunchedEffect(state.actionsTarget) {
        if (state.actionsTarget == null) {
            focusRequester.requestFocus()
        } else {
            actionsFocusRequester.requestFocus()
        }
    }

    LaunchedEffect(safeSelectedIndex, state.isKeyboardSelection, state.sections, effectiveReduceMotion) {
        if (state.actionsTarget == null && state.isKeyboardSelection && safeSelectedIndex >= 0) {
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

    val restoreActiveFocus: () -> Unit = {
        if (state.actionsTarget == null) {
            focusRequester.requestFocus()
        } else {
            actionsFocusRequester.requestFocus()
        }
    }

    val keyCallbacks =
        rememberPaletteKeyCallbacks(
            state = state,
            selectedResult = selectedResult,
            firstSectionAction = firstSectionAction,
            focusRequester = focusRequester,
            onSuppressHover = { suppressHoverUntilPointerMove = true },
            onSelectIndex = onSelectIndex,
            onExecuteSelected = onExecuteSelected,
            onExecuteAction = onExecuteAction,
            onOpenActions = onOpenActions,
            onCloseActions = onCloseActions,
            onSelectActionIndex = onSelectActionIndex,
            onClearPrefix = onClearPrefix,
            onDismiss = onDismiss,
        )

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(tokens.scrim)
                .pointerInput(Unit) {
                    detectTapGestures { onDismiss() }
                }.onRealPointerMove {
                    suppressHoverUntilPointerMove = false
                }.semantics { paneTitle = paneTitleText }
                .onPreviewKeyEvent { event ->
                    handlePaletteKeyEvent(
                        event = event,
                        state = state,
                        itemCount = flatResults.size,
                        selectedIndex = safeSelectedIndex,
                        callbacks = keyCallbacks,
                    )
                },
        contentAlignment = Alignment.Center,
    ) {
        CommandPaletteCard(
            state = state,
            safeSelectedIndex = safeSelectedIndex,
            listState = listState,
            focusRequester = focusRequester,
            actionsFocusRequester = actionsFocusRequester,
            reduceMotion = effectiveReduceMotion,
            onQueryChange = { next ->
                onQueryChange(next)
                focusRequester.requestFocus()
            },
            onClearPrefix = {
                onClearPrefix()
                focusRequester.requestFocus()
            },
            onHoverIndex = { idx ->
                if (!suppressHoverUntilPointerMove) {
                    onSelectIndex(idx, false)
                }
            },
            onExecuteResult = onExecuteResult,
            onCloseActions = onCloseActions,
            onSelectActionIndex = { idx ->
                if (!suppressHoverUntilPointerMove) {
                    onSelectActionIndex(idx)
                }
            },
            onExecuteAction = onExecuteAction,
            onRestoreFocus = restoreActiveFocus,
            onDismiss = onDismiss,
            modifier = Modifier.padding(24.dp),
        )
    }
}

@Composable
internal fun CommandPaletteCard(
    modifier: Modifier = Modifier,
    state: CommandPaletteUiState,
    safeSelectedIndex: Int,
    listState: LazyListState,
    focusRequester: FocusRequester,
    actionsFocusRequester: FocusRequester = remember { FocusRequester() },
    reduceMotion: Boolean = false,
    onQueryChange: (String) -> Unit,
    onClearPrefix: () -> Unit = {},
    onHoverIndex: (Int) -> Unit,
    onExecuteResult: (PaletteResult) -> Unit,
    onCloseActions: () -> Unit = {},
    onSelectActionIndex: (Int) -> Unit = {},
    onExecuteAction: (ResultAction) -> Unit = {},
    onRestoreFocus: () -> Unit = {},
    onDismiss: () -> Unit,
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
                .pointerInput(Unit) {
                    detectTapGestures { onRestoreFocus() }
                },
        shape = shape,
        color = tokens.surface,
        border = BorderStroke(1.dp, tokens.border),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (state.actionsTarget != null) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(actionsFocusRequester)
                            .focusable(),
                ) {
                    PaletteActionsHeader(
                        target = state.actionsTarget,
                        tokens = tokens,
                        onBack = onCloseActions,
                    )
                    HorizontalDivider(thickness = 1.dp, color = tokens.border)
                    PaletteActionsList(
                        actions = state.actionsTarget.actions,
                        selectedActionIndex = state.selectedActionIndex,
                        reduceMotion = reduceMotion,
                        tokens = tokens,
                        onHoverAction = onSelectActionIndex,
                        onExecuteAction = onExecuteAction,
                    )
                    HorizontalDivider(thickness = 1.dp, color = tokens.border)
                    PaletteActionsFooter()
                }
            } else {
                PaletteSearchHeader(
                    query = state.query,
                    activePrefix = state.activePrefix,
                    tokens = tokens,
                    focusRequester = focusRequester,
                    onQueryChange = onQueryChange,
                    onClearPrefix = onClearPrefix,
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
                    onAfterSectionAction = onRestoreFocus,
                )

                HorizontalDivider(thickness = 1.dp, color = tokens.border)

                PaletteHintsFooter()
            }
        }
    }
}

@Composable
private fun PaletteSearchHeader(
    query: String,
    activePrefix: PalettePrefix?,
    tokens: PaletteSurfaceTokens,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onClearPrefix: () -> Unit,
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
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = MeloColors.textSecondary,
            modifier = Modifier.size(20.dp),
        )

        if (activePrefix != null) {
            PalettePrefixChip(
                prefix = activePrefix,
                onRemove = onClearPrefix,
            )
        }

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
private fun PalettePrefixChip(
    prefix: PalettePrefix,
    onRemove: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val chipShape = RoundedCornerShape(8.dp)
    Surface(
        shape = chipShape,
        color = primary.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "${prefix.trigger} ${stringResource(prefix.labelRes())}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = primary,
                maxLines = 1,
            )
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(Res.string.palette_remove_prefix_a11y),
                tint = primary,
                modifier =
                    Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(role = Role.Button, onClick = onRemove)
                        .padding(1.dp),
            )
        }
    }
}

@Composable
private fun PaletteActionsHeader(
    target: PaletteResult,
    tokens: PaletteSurfaceTokens,
    onBack: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = PALETTE_HEADER_HEIGHT)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.palette_back_a11y),
                tint = MeloColors.textPrimary,
                modifier = Modifier.size(18.dp),
            )
        }

        PaletteResultLeadingIcon(icon = target.icon, isSelected = false, tokens = tokens)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = target.title,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!target.subtitle.isNullOrBlank()) {
                Text(
                    text = target.subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = MeloColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        PaletteKeyBadge(
            label = stringResource(Res.string.palette_esc_badge),
            tokens = tokens,
            onClick = onBack,
        )
    }
}

@Composable
private fun PaletteActionsList(
    actions: List<ResultAction>,
    selectedActionIndex: Int,
    reduceMotion: Boolean,
    tokens: PaletteSurfaceTokens,
    onHoverAction: (Int) -> Unit,
    onExecuteAction: (ResultAction) -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(selectedActionIndex, reduceMotion) {
        if (selectedActionIndex in actions.indices) {
            if (reduceMotion) {
                listState.scrollToItem(selectedActionIndex)
            } else {
                listState.animateScrollToItem(selectedActionIndex)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = PALETTE_LIST_MAX_HEIGHT)
                .padding(vertical = 8.dp),
    ) {
        itemsIndexed(actions, key = { _, action -> action.id }) { index, action ->
            PaletteActionRow(
                action = action,
                isSelected = index == selectedActionIndex,
                tokens = tokens,
                onHover = { onHoverAction(index) },
                onClick = { onExecuteAction(action) },
            )
        }
    }
}

@Composable
private fun PaletteActionRow(
    action: ResultAction,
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
    val backgroundColor =
        if (isSelected) primary.copy(alpha = SELECTED_TINT_ALPHA) else Color.Transparent
    val borderModifier =
        if (isSelected) {
            Modifier.border(1.dp, primary.copy(alpha = SELECTED_BORDER_ALPHA), rowShape)
        } else {
            Modifier
        }
    val labelColor =
        when {
            !action.enabled -> MeloColors.textMuted
            action.isDestructive -> MeloColors.menuDestructive
            else -> MeloColors.textPrimary
        }
    val iconTint =
        when {
            !action.enabled -> MeloColors.textMuted
            action.isDestructive -> MeloColors.menuDestructive
            isSelected -> primary
            else -> MeloColors.textSecondary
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
                .clickable(
                    enabled = action.enabled,
                    role = Role.Button,
                    onClick = onClick,
                ).semantics { selected = isSelected }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = action.icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = action.label.resolve(),
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!action.shortcutHint.isNullOrBlank()) {
            PaletteKeyBadge(label = action.shortcutHint, tokens = tokens)
        }
    }
}

@Composable
private fun PaletteActionsFooter() {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = PALETTE_FOOTER_HEIGHT)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.palette_actions_footer_hints),
            fontSize = 11.5.sp,
            color = MeloColors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
    state: CommandPaletteUiState,
    itemCount: Int,
    selectedIndex: Int,
    callbacks: PaletteKeyCallbacks,
): Boolean =
    when {
        isCommandPaletteToggleKey(event) -> {
            callbacks.onDismiss()
            true
        }
        event.type != KeyEventType.KeyDown -> false
        state.actionsTarget != null -> handleActionsViewKey(event, state, callbacks)
        else -> handleResultsListKey(event, state, itemCount, selectedIndex, callbacks)
    }

private fun handleActionsViewKey(
    event: KeyEvent,
    state: CommandPaletteUiState,
    callbacks: PaletteKeyCallbacks,
): Boolean {
    val count = state.actionsTarget?.actions?.size ?: 0
    val hasPrimaryMod = if (isMacOsPlatform()) event.isMetaPressed else event.isCtrlPressed
    return when (event.key) {
        Key.Escape, Key.DirectionLeft, Key.Tab -> {
            callbacks.onCloseActions()
            true
        }
        Key.DirectionDown -> {
            moveIfNonEmpty(count, state.selectedActionIndex, delta = 1, callbacks.onMoveActionSelection)
            true
        }
        Key.DirectionUp -> {
            moveIfNonEmpty(count, state.selectedActionIndex, delta = -1, callbacks.onMoveActionSelection)
            true
        }
        Key.Enter, Key.NumPadEnter -> {
            when {
                event.isShiftPressed -> callbacks.onExecuteShortcutAction(ACTION_ID_PLAY_NEXT)
                hasPrimaryMod -> callbacks.onExecuteShortcutAction(ACTION_ID_ADD_TO_QUEUE)
                count > 0 -> callbacks.onExecuteSelectedAction()
            }
            true
        }
        else -> false
    }
}

private fun handleResultsListKey(
    event: KeyEvent,
    state: CommandPaletteUiState,
    itemCount: Int,
    selectedIndex: Int,
    callbacks: PaletteKeyCallbacks,
): Boolean =
    when {
        event.key == Key.Escape -> {
            callbacks.onDismiss()
            true
        }
        isClearRecentsKey(event, state, callbacks) -> {
            callbacks.onSectionAction?.invoke()
            true
        }
        isClearPrefixKey(event, state) -> {
            callbacks.onClearPrefix()
            true
        }
        isOpenActionsKey(event, state) -> {
            callbacks.onOpenActions()
            true
        }
        event.key == Key.DirectionDown -> {
            moveIfNonEmpty(itemCount, selectedIndex, delta = 1, callbacks.onMoveSelection)
            true
        }
        event.key == Key.DirectionUp -> {
            moveIfNonEmpty(itemCount, selectedIndex, delta = -1, callbacks.onMoveSelection)
            true
        }
        event.key == Key.Enter || event.key == Key.NumPadEnter -> {
            handleEnterOnResult(event, itemCount, selectedIndex, callbacks)
            true
        }
        else -> false
    }

private fun isClearRecentsKey(
    event: KeyEvent,
    state: CommandPaletteUiState,
    callbacks: PaletteKeyCallbacks,
): Boolean {
    val hasPrimaryMod = if (isMacOsPlatform()) event.isMetaPressed else event.isCtrlPressed
    val isShortcut = (event.key == Key.Backspace && hasPrimaryMod) || event.key == Key.Delete
    return state.query.isEmpty() && callbacks.onSectionAction != null && isShortcut
}

private fun isClearPrefixKey(
    event: KeyEvent,
    state: CommandPaletteUiState,
): Boolean {
    val hasPrimaryMod = if (isMacOsPlatform()) event.isMetaPressed else event.isCtrlPressed
    return event.key == Key.Backspace && !hasPrimaryMod && state.query.isEmpty() && state.activePrefix != null
}

private fun isOpenActionsKey(
    event: KeyEvent,
    state: CommandPaletteUiState,
): Boolean = event.key == Key.Tab || (event.key == Key.DirectionRight && state.query.isEmpty())

private fun Modifier.onRealPointerMove(onMoved: () -> Unit): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Move &&
                    event.changes.any { it.position != it.previousPosition }
                ) {
                    onMoved()
                }
            }
        }
    }

private fun rememberPaletteKeyCallbacks(
    state: CommandPaletteUiState,
    selectedResult: PaletteResult?,
    firstSectionAction: (() -> Unit)?,
    focusRequester: FocusRequester,
    onSuppressHover: () -> Unit,
    onSelectIndex: (index: Int, fromKeyboard: Boolean) -> Unit,
    onExecuteSelected: () -> Unit,
    onExecuteAction: (ResultAction) -> Unit,
    onOpenActions: (PaletteResult) -> Unit,
    onCloseActions: () -> Unit,
    onSelectActionIndex: (Int) -> Unit,
    onClearPrefix: () -> Unit,
    onDismiss: () -> Unit,
): PaletteKeyCallbacks =
    PaletteKeyCallbacks(
        onMoveSelection = { next ->
            onSuppressHover()
            onSelectIndex(next, true)
        },
        onExecuteSelected = onExecuteSelected,
        onExecuteShortcutAction = { actionId ->
            val target = state.actionsTarget ?: selectedResult
            target?.actions?.firstOrNull { it.id == actionId && it.enabled }?.let(onExecuteAction)
        },
        onOpenActions = {
            selectedResult?.takeIf { it.actions.isNotEmpty() }?.let(onOpenActions)
        },
        onCloseActions = onCloseActions,
        onMoveActionSelection = { next ->
            onSuppressHover()
            onSelectActionIndex(next)
        },
        onExecuteSelectedAction = {
            val actions = state.actionsTarget?.actions.orEmpty()
            val safeIdx = state.selectedActionIndex.coerceIn(0, (actions.size - 1).coerceAtLeast(0))
            val action = actions.getOrNull(safeIdx)
            if (action != null && action.enabled) {
                onExecuteAction(action)
            }
        },
        onClearPrefix = {
            onClearPrefix()
            focusRequester.requestFocus()
        },
        onSectionAction =
            firstSectionAction?.let { action ->
                {
                    action()
                    focusRequester.requestFocus()
                }
            },
        onDismiss = onDismiss,
    )

private fun moveIfNonEmpty(
    itemCount: Int,
    selectedIndex: Int,
    delta: Int,
    onMove: (Int) -> Unit,
) {
    if (itemCount > 0) {
        onMove(wrapSelectionIndex(selectedIndex, delta, itemCount))
    }
}

private fun handleEnterOnResult(
    event: KeyEvent,
    itemCount: Int,
    selectedIndex: Int,
    callbacks: PaletteKeyCallbacks,
) {
    if (itemCount <= 0 || selectedIndex < 0) return
    val hasPrimaryMod = if (isMacOsPlatform()) event.isMetaPressed else event.isCtrlPressed
    when {
        event.isShiftPressed -> callbacks.onExecuteShortcutAction(ACTION_ID_PLAY_NEXT)
        hasPrimaryMod -> callbacks.onExecuteShortcutAction(ACTION_ID_ADD_TO_QUEUE)
        else -> callbacks.onExecuteSelected()
    }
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
        val headerLazyIndex = lazyIndex
        lazyIndex++
        if (targetFlatIndex < flatIndex + section.items.size) {
            val offsetInSection = targetFlatIndex - flatIndex
            return if (offsetInSection == 0) headerLazyIndex else lazyIndex + offsetInSection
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

private fun PalettePrefix.labelRes(): StringResource =
    when (this) {
        PalettePrefix.COMMANDS -> Res.string.palette_prefix_commands
        PalettePrefix.ARTISTS -> Res.string.palette_prefix_artists
        PalettePrefix.PLAYLISTS -> Res.string.palette_prefix_playlists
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
