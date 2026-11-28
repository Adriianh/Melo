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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.palette_back_a11y
import com.github.adriianh.melo.resources.palette_clear_a11y
import com.github.adriianh.melo.resources.palette_empty_hint
import com.github.adriianh.melo.resources.palette_empty_no_results
import com.github.adriianh.melo.resources.palette_empty_prompt
import com.github.adriianh.melo.resources.palette_filter_all
import com.github.adriianh.melo.resources.palette_filter_commands
import com.github.adriianh.melo.resources.palette_filter_music
import com.github.adriianh.melo.resources.palette_filter_settings
import com.github.adriianh.melo.resources.palette_kind_album
import com.github.adriianh.melo.resources.palette_kind_artist
import com.github.adriianh.melo.resources.palette_kind_command
import com.github.adriianh.melo.resources.palette_kind_navigation
import com.github.adriianh.melo.resources.palette_kind_playlist
import com.github.adriianh.melo.resources.palette_kind_setting
import com.github.adriianh.melo.resources.palette_kind_song
import com.github.adriianh.melo.resources.palette_search_a11y
import com.github.adriianh.melo.resources.palette_search_placeholder
import com.github.adriianh.melo.resources.palette_section_online
import com.github.adriianh.melo.ui.search.buildHighlightedTitle
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val COMPACT_CHIP_HEIGHT = 44.dp
private val COMPACT_ROW_MIN_HEIGHT = 56.dp
private const val COMPACT_SKELETON_COUNT = 3

enum class CompactPaletteFilter(
    val labelRes: StringResource,
    val scope: PaletteScope,
) {
    ALL(Res.string.palette_filter_all, PaletteScope.ALL),
    MUSIC(Res.string.palette_filter_music, PaletteScope.MUSIC),
    SETTINGS(Res.string.palette_filter_settings, PaletteScope.SETTINGS),
    COMMANDS(Res.string.palette_filter_commands, PaletteScope.COMMANDS),
}

@Composable
internal fun CompactPaletteSearchScreen(
    query: String,
    selectedFilter: CompactPaletteFilter,
    sections: List<PaletteDisplaySection>,
    isLoadingOnline: Boolean,
    onQueryChange: (String) -> Unit,
    onFilterSelected: (CompactPaletteFilter) -> Unit,
    onExecuteResult: (PaletteResult) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MeloColors
    val focusRequester = remember { FocusRequester() }
    val onlineTitle = stringResource(Res.string.palette_section_online)

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.surface0,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .imePadding(),
        ) {
            CompactPaletteTopBar(
                query = query,
                focusRequester = focusRequester,
                onQueryChange = onQueryChange,
                onBack = onBack,
            )

            CompactPaletteFilterRow(
                selectedFilter = selectedFilter,
                onFilterSelected = onFilterSelected,
            )

            HorizontalDivider(thickness = 1.dp, color = colors.border)

            val hasItems = sections.any { it.items.isNotEmpty() }
            if (!hasItems && !isLoadingOnline) {
                CompactEmptyState(query = query)
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    sections.forEach { section ->
                        if (section.items.isEmpty()) return@forEach
                        item(key = "compact_header:${section.title}") {
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = section.title.uppercase(),
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textMuted,
                                    modifier = Modifier.weight(1f),
                                )
                                if (!section.actionLabel.isNullOrBlank() && section.onAction != null) {
                                    Text(
                                        text = section.actionLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier =
                                            Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable(role = Role.Button, onClick = section.onAction)
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        section.items.forEach { result ->
                            item(key = "compact_item:${section.title}:${result.kind}:${result.id}") {
                                CompactPaletteResultRow(
                                    result = result,
                                    query = query,
                                    onClick = { onExecuteResult(result) },
                                )
                            }
                        }
                    }

                    if (isLoadingOnline) {
                        item(key = "compact_header:online_loading") {
                            Text(
                                text = onlineTitle.uppercase(),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                letterSpacing = 0.8.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textMuted,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                        items(count = COMPACT_SKELETON_COUNT, key = { idx -> "compact_skeleton:$idx" }) {
                            CompactPaletteSkeletonRow()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactPaletteTopBar(
    query: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val colors = MeloColors
    val searchA11y = stringResource(Res.string.palette_search_a11y)

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.palette_back_a11y),
                tint = colors.textPrimary,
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
                    color = colors.textMuted,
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
                        color = colors.textPrimary,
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
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.palette_clear_a11y),
                    tint = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun CompactPaletteFilterRow(
    selectedFilter: CompactPaletteFilter,
    onFilterSelected: (CompactPaletteFilter) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val colors = MeloColors
    val chipShape = RoundedCornerShape(22.dp)

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompactPaletteFilter.entries.forEach { filter ->
            val isSelected = filter == selectedFilter
            Surface(
                shape = chipShape,
                color = if (isSelected) primary.copy(alpha = 0.18f) else colors.surface1,
                border =
                    BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) primary else colors.borderStrong,
                    ),
                modifier =
                    Modifier
                        .heightIn(min = COMPACT_CHIP_HEIGHT)
                        .clip(chipShape)
                        .clickable(role = Role.Tab, onClick = { onFilterSelected(filter) })
                        .semantics { selected = isSelected },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = stringResource(filter.labelRes),
                        fontSize = 13.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) primary else colors.textPrimary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPaletteResultRow(
    result: PaletteResult,
    query: String,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val colors = MeloColors
    val iconShape = RoundedCornerShape(10.dp)
    val highlightedTitle =
        remember(result.title, query, primary) {
            buildHighlightedTitle(
                title = result.title,
                query = query,
                highlightColor = primary,
            )
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = COMPACT_ROW_MIN_HEIGHT)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (val icon = result.icon) {
            is PaletteIcon.Cover -> {
                if (!icon.url.isNullOrBlank()) {
                    MeloAsyncImage(
                        url = icon.url,
                        contentDescription = null,
                        size = 40.dp,
                        shape = iconShape,
                    )
                } else {
                    Surface(
                        shape = iconShape,
                        color = colors.surface2,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon.fallback ?: Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            is PaletteIcon.Vector -> {
                Surface(
                    shape = iconShape,
                    color = colors.surface2,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon.icon,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = highlightedTitle,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!result.subtitle.isNullOrBlank()) {
                Text(
                    text = result.subtitle,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Text(
            text = stringResource(result.kind.compactLabelRes()),
            fontSize = 12.sp,
            color = colors.textMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun CompactPaletteSkeletonRow() {
    val skeletonColor = if (MeloColors.isDark) MeloColors.border else MeloColors.surface2
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = COMPACT_ROW_MIN_HEIGHT)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(skeletonColor),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.6f)
                        .height(13.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(skeletonColor),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.35f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(skeletonColor.copy(alpha = 0.7f)),
            )
        }
    }
}

@Composable
private fun CompactEmptyState(query: String) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 48.dp),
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
            fontSize = 13.sp,
            color = MeloColors.textSecondary,
        )
    }
}

private fun ResultKind.compactLabelRes(): StringResource =
    when (this) {
        ResultKind.Song -> Res.string.palette_kind_song
        ResultKind.Album -> Res.string.palette_kind_album
        ResultKind.Artist -> Res.string.palette_kind_artist
        ResultKind.Playlist -> Res.string.palette_kind_playlist
        ResultKind.Navigation -> Res.string.palette_kind_navigation
        ResultKind.Setting -> Res.string.palette_kind_setting
        ResultKind.Command -> Res.string.palette_kind_command
    }
