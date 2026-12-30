@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.palette

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.shortcuts.ShortcutContext
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.core.domain.shortcuts.ActionRegistry
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.palette_a11y_quick_access_count
import com.github.adriianh.melo.resources.palette_a11y_results_count
import com.github.adriianh.melo.resources.palette_clear_a11y
import com.github.adriianh.melo.resources.palette_esc_badge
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
import com.github.adriianh.melo.shortcuts.LocalKeymap
import com.github.adriianh.melo.shortcuts.PushShortcutContext
import com.github.adriianh.melo.shortcuts.meloModalKeyboardNavigation
import com.github.adriianh.melo.shortcuts.trackTextInputFocus
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.MeloColorScheme
import com.github.adriianh.melo.util.MeloColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val PALETTE_DIALOG_WIDTH = 720.dp
private val PALETTE_DIALOG_RADIUS = 18.dp
internal val PALETTE_HEADER_HEIGHT = 60.dp
internal val PALETTE_LIST_MAX_HEIGHT = 480.dp
internal val PALETTE_ROW_MIN_HEIGHT = 48.dp
internal val PALETTE_FOOTER_HEIGHT = 44.dp
internal const val SELECTED_TINT_ALPHA = 0.18f
internal const val SELECTED_BORDER_ALPHA = 0.45f
private const val SCRIM_ALPHA_DARK = 0.55f
private const val SCRIM_ALPHA_LIGHT = 0.35f
private const val SCRIM_ALPHA_REDUCED_TRANSPARENCY = 0.72f

internal data class PaletteSurfaceTokens(
    val scrim: Color,
    val surface: Color,
    val border: Color,
    val badgeBg: Color,
    val badgeBorder: Color,
    val skeleton: Color,
)

@Composable
internal fun rememberPaletteSurfaceTokens(colors: MeloColorScheme): PaletteSurfaceTokens =
    remember(colors) {
        val scrimAlpha =
            when {
                colors.reduceTransparency -> SCRIM_ALPHA_REDUCED_TRANSPARENCY
                colors.isDark -> SCRIM_ALPHA_DARK
                else -> SCRIM_ALPHA_LIGHT
            }
        PaletteSurfaceTokens(
            scrim = Color.Black.copy(alpha = scrimAlpha),
            surface = colors.modalSurface,
            border = colors.modalBorder,
            badgeBg = colors.pillSurface,
            badgeBorder = colors.pillBorder,
            skeleton = if (colors.isDark) colors.border else colors.surface2,
        )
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

internal data class PaletteKeyCallbacks(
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

    PushShortcutContext(ShortcutContext.DIALOG_SHEET)
    val paletteToggleBindings =
        LocalKeymap.current[ActionIds.NAV_COMMAND_PALETTE]
            ?: ActionRegistry.defaultBindingsFor(ActionIds.NAV_COMMAND_PALETTE)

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
                .meloModalKeyboardNavigation(allowDirectionalNavigation = false)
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
                        paletteToggleBindings = paletteToggleBindings,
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
        border = BorderStroke(colors.surfaceBorderWidth, tokens.border),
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
                        .trackTextInputFocus()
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
internal fun PaletteKeyBadge(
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

internal fun ResultKind.labelRes(): StringResource =
    when (this) {
        ResultKind.Song -> Res.string.palette_kind_song
        ResultKind.Album -> Res.string.palette_kind_album
        ResultKind.Artist -> Res.string.palette_kind_artist
        ResultKind.Playlist -> Res.string.palette_kind_playlist
        ResultKind.Navigation -> Res.string.palette_kind_navigation
        ResultKind.Setting -> Res.string.palette_kind_setting
        ResultKind.Command -> Res.string.palette_kind_command
    }
