@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.sidebar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.github.adriianh.core.domain.model.SidebarPlaylistSort
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_clear_search
import com.github.adriianh.melo.resources.a11y_new_playlist
import com.github.adriianh.melo.resources.sidebar_filter_placeholder
import com.github.adriianh.melo.resources.sidebar_playlists_landmark
import com.github.adriianh.melo.resources.sidebar_section_playlists
import com.github.adriianh.melo.resources.sidebar_sort_alpha
import com.github.adriianh.melo.resources.sidebar_sort_custom
import com.github.adriianh.melo.resources.sidebar_sort_recent
import com.github.adriianh.melo.resources.sidebar_sort_tooltip
import com.github.adriianh.melo.resources.sidebar_view_all_library
import com.github.adriianh.melo.shortcuts.trackTextInputFocus
import com.github.adriianh.melo.ui.components.drag.BindTrackDragScrollZone
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private val HeaderActionSize = 40.dp
private val CompactHeaderActionSize = 32.dp
private val SortMenuWidth = 196.dp
private val SortMenuShape = RoundedCornerShape(12.dp)
private val SortMenuRowShape = RoundedCornerShape(8.dp)

@Composable
internal fun SidebarPlaylistsSection(
    sections: SidebarPlaylistSections,
    sort: SidebarPlaylistSort,
    filterQuery: String,
    activePlaylistId: String?,
    isPlaybackActive: Boolean,
    reduceMotion: Boolean,
    onSortChange: (SidebarPlaylistSort) -> Unit,
    onFilterChange: (String) -> Unit,
    onCreatePlaylist: () -> Unit,
    onOpenPlaylist: (SidebarPlaylistEntry) -> Unit,
    onPlayPlaylist: (SidebarPlaylistEntry) -> Unit,
    onTogglePin: (SidebarPlaylistEntry) -> Unit,
    onAddToQueue: (SidebarPlaylistEntry) -> Unit,
    onEditPlaylist: (SidebarPlaylistEntry) -> Unit,
    onDeletePlaylist: (SidebarPlaylistEntry) -> Unit,
    onReorderUnpinned: (List<String>) -> Unit,
    onViewAllInLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    compactVertical: Boolean = false,
) {
    val meloColors = LocalMeloColors.current
    val playlistsLandmark = stringResource(Res.string.sidebar_playlists_landmark)
    val sortTooltip = stringResource(Res.string.sidebar_sort_tooltip)
    val filterTooltip = stringResource(Res.string.sidebar_filter_placeholder)
    val newPlaylistLabel = stringResource(Res.string.a11y_new_playlist)
    var sortMenuOpen by remember { mutableStateOf(false) }
    var compactFilterExpanded by remember { mutableStateOf(false) }
    val headerActionSize = if (compactVertical) CompactHeaderActionSize else HeaderActionSize
    val showFilterField = sections.showFilter && (!compactVertical || compactFilterExpanded || filterQuery.isNotEmpty())

    val lazyListState = rememberLazyListState()
    val canDragReorder = sort == SidebarPlaylistSort.CUSTOM && filterQuery.isBlank()
    val reorderableState =
        rememberReorderableLazyListState(lazyListState) { from, to ->
            if (!canDragReorder) return@rememberReorderableLazyListState
            val unpinned = sections.unpinned
            val fromId = from.key as? String ?: return@rememberReorderableLazyListState
            val toId = to.key as? String ?: return@rememberReorderableLazyListState
            val fromIdx = unpinned.indexOfFirst { it.id == fromId }
            val toIdx = unpinned.indexOfFirst { it.id == toId }
            if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                val mutable = unpinned.map { it.id }.toMutableList()
                val moved = mutable.removeAt(fromIdx)
                mutable.add(toIdx, moved)
                onReorderUnpinned(mutable)
            }
        }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp),
        ) {
            Text(
                text = stringResource(Res.string.sidebar_section_playlists),
                style = MeloType.labelSmall.copy(fontSize = 11.5.sp),
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textMuted,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (sections.showFilter && compactVertical) {
                    SidebarTooltip(text = filterTooltip, anchor = TooltipAnchorPosition.Above) {
                        IconButton(
                            onClick = { compactFilterExpanded = !compactFilterExpanded },
                            modifier = Modifier.size(headerActionSize),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = filterTooltip,
                                tint =
                                    if (compactFilterExpanded || filterQuery.isNotEmpty()) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MeloColors.textMuted
                                    },
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
                Box {
                    SidebarTooltip(text = sortTooltip, anchor = TooltipAnchorPosition.Above) {
                        IconButton(
                            onClick = { sortMenuOpen = true },
                            modifier = Modifier.size(headerActionSize),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = sortTooltip,
                                tint = MeloColors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    SidebarSortMenu(
                        expanded = sortMenuOpen,
                        currentSort = sort,
                        onDismiss = { sortMenuOpen = false },
                        onSelect = {
                            sortMenuOpen = false
                            onSortChange(it)
                        },
                    )
                }

                SidebarTooltip(text = newPlaylistLabel, anchor = TooltipAnchorPosition.Above) {
                    IconButton(
                        onClick = onCreatePlaylist,
                        modifier = Modifier.size(headerActionSize),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = newPlaylistLabel,
                            tint = MeloColors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        if (showFilterField) {
            SidebarFilterField(
                query = filterQuery,
                onQueryChange = onFilterChange,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }

        val dividerColor =
            if (meloColors.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
        val hasOverflow = lazyListState.canScrollForward || lazyListState.canScrollBackward
        var listViewportBounds by remember { mutableStateOf<Rect?>(null) }

        BindTrackDragScrollZone(
            zoneId = "sidebar_playlists_expanded",
            viewportBounds = listViewportBounds,
            canScrollBackward = { lazyListState.canScrollBackward },
            canScrollForward = { lazyListState.canScrollForward },
            onScrollBy = { deltaPx -> lazyListState.scrollBy(deltaPx) },
        )

        LazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { listViewportBounds = it.boundsInRoot() }
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        if (lazyListState.canScrollForward) {
                            drawRect(
                                brush =
                                    Brush.verticalGradient(
                                        0f to Color.Black,
                                        0.86f to Color.Black,
                                        1f to Color.Transparent,
                                    ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    }.semantics { contentDescription = playlistsLandmark },
        ) {
            items(sections.pinned, key = { "pinned_${it.id}" }) { entry ->
                SidebarPlaylistItemRow(
                    entry = entry,
                    isPlaying = isPlaybackActive && activePlaylistId == entry.id,
                    reduceMotion = reduceMotion,
                    userPinnedCount = sections.userPinnedCount,
                    compactVertical = compactVertical,
                    onOpen = { onOpenPlaylist(entry) },
                    onPlay = { onPlayPlaylist(entry) },
                    onTogglePin = { onTogglePin(entry) },
                    onAddToQueue = { onAddToQueue(entry) },
                    onEdit = { onEditPlaylist(entry) },
                    onDelete = { onDeletePlaylist(entry) },
                    viewportBounds = listViewportBounds,
                )
            }

            if (sections.pinned.isNotEmpty() && sections.unpinned.isNotEmpty()) {
                item(key = "pinned_divider") {
                    HorizontalDivider(
                        color = dividerColor,
                        thickness = 1.dp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = if (compactVertical) 4.dp else 6.dp),
                    )
                }
            }

            items(sections.unpinned, key = { it.id }) { entry ->
                ReorderableItem(reorderableState, key = entry.id) {
                    SidebarPlaylistItemRow(
                        entry = entry,
                        isPlaying = isPlaybackActive && activePlaylistId == entry.id,
                        reduceMotion = reduceMotion,
                        userPinnedCount = sections.userPinnedCount,
                        compactVertical = compactVertical,
                        onOpen = { onOpenPlaylist(entry) },
                        onPlay = { onPlayPlaylist(entry) },
                        onTogglePin = { onTogglePin(entry) },
                        onAddToQueue = { onAddToQueue(entry) },
                        onEdit = { onEditPlaylist(entry) },
                        onDelete = { onDeletePlaylist(entry) },
                        dragHandleModifier = if (canDragReorder) Modifier.draggableHandle() else null,
                        viewportBounds = listViewportBounds,
                    )
                }
            }

            if (hasOverflow) {
                item(key = "view_all_library") {
                    Text(
                        text = stringResource(Res.string.sidebar_view_all_library),
                        style = MeloType.labelSmall.copy(fontSize = 12.5.sp),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(SidebarPlaylistRowShape)
                                .clickable(onClick = onViewAllInLibrary)
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SidebarSortMenu(
    expanded: Boolean,
    currentSort: SidebarPlaylistSort,
    onDismiss: () -> Unit,
    onSelect: (SidebarPlaylistSort) -> Unit,
) {
    if (!expanded) return

    val meloColors = LocalMeloColors.current
    val accent = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val marginPx = with(density) { 6.dp.roundToPx() }
    val positionProvider = remember(marginPx) { SortMenuPositionProvider(marginPx) }
    val popupSurface = if (meloColors.isDark) meloColors.menuPopupSurface else meloColors.surface1
    val popupBorder = if (meloColors.isDark) meloColors.menuPopupBorder else meloColors.borderStrong
    val hoverColor =
        if (meloColors.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    val options =
        listOf(
            SidebarPlaylistSort.RECENT to Res.string.sidebar_sort_recent,
            SidebarPlaylistSort.ALPHABETICAL to Res.string.sidebar_sort_alpha,
            SidebarPlaylistSort.CUSTOM to Res.string.sidebar_sort_custom,
        )

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Surface(
            modifier = Modifier.width(SortMenuWidth),
            shape = SortMenuShape,
            color = popupSurface,
            border = BorderStroke(1.dp, popupBorder),
            shadowElevation = 12.dp,
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                options.forEach { (sort, labelRes) ->
                    val isSelected = sort == currentSort
                    val interactionSource = remember { MutableInteractionSource() }
                    val isHovered by interactionSource.collectIsHoveredAsState()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                                .heightIn(min = 36.dp)
                                .clip(SortMenuRowShape)
                                .background(
                                    when {
                                        isSelected -> accent.copy(alpha = 0.12f)
                                        isHovered -> hoverColor
                                        else -> Color.Transparent
                                    },
                                ).hoverable(interactionSource)
                                .semantics { selected = isSelected }
                                .clickable(role = Role.RadioButton) { onSelect(sort) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MeloType.body.copy(fontSize = 13.5.sp),
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) accent else meloColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private class SortMenuPositionProvider(
    private val marginPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x =
            (anchorBounds.right - popupContentSize.width).coerceIn(
                marginPx,
                (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx),
            )
        val belowY = anchorBounds.bottom + marginPx
        val y =
            if (belowY + popupContentSize.height + marginPx <= windowSize.height) {
                belowY
            } else {
                val maxY = (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx)
                (anchorBounds.top - popupContentSize.height - marginPx).coerceIn(marginPx, maxY)
            }
        return IntOffset(x, y)
    }
}

@Composable
private fun SidebarFilterField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val meloColors = LocalMeloColors.current
    val primary = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(10.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(shape)
                .background(meloColors.textPrimary.copy(alpha = 0.06f))
                .border(if (isFocused) 2.dp else 1.dp, if (isFocused) primary else meloColors.border, shape)
                .padding(horizontal = 10.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = if (isFocused) primary else meloColors.textMuted,
            modifier = Modifier.size(15.dp),
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(Res.string.sidebar_filter_placeholder),
                    style = MeloType.labelSmall.copy(fontSize = 12.5.sp),
                    color = meloColors.textMuted,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MeloType.labelSmall.copy(fontSize = 12.5.sp, color = meloColors.textPrimary),
                cursorBrush = SolidColor(primary),
                interactionSource = interactionSource,
                modifier = Modifier.fillMaxWidth().trackTextInputFocus(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Default.Clear,
                contentDescription = stringResource(Res.string.a11y_clear_search),
                tint = meloColors.textMuted,
                modifier = Modifier.size(15.dp).clickable { onQueryChange("") },
            )
        }
    }
}
