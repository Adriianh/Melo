@file:Suppress("FunctionNaming", "LongMethod", "CyclomaticComplexMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.library.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_available_offline
import com.github.adriianh.melo.resources.library_albums_empty
import com.github.adriianh.melo.shortcuts.SwipeCollectionTarget
import com.github.adriianh.melo.ui.components.controls.MeloCollectionSwipeableItem
import com.github.adriianh.melo.ui.components.drag.desktopCollectionDragSource
import com.github.adriianh.melo.ui.components.feedback.MeloEmptyState
import com.github.adriianh.melo.ui.library.LibraryViewMode
import com.github.adriianh.melo.ui.playlist.merge.BatchSelectionIndicator
import com.github.adriianh.melo.ui.playlist.merge.LocalPlaylistBatchSelection
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformAsyncImage
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.getPlatform
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlbumsTabContent(
    albums: List<SearchResult.Album>,
    onAlbumClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewMode: LibraryViewMode = LibraryViewMode.GRID,
    isOffline: Boolean = false,
    offlineAlbumIds: Set<String> = emptySet(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    if (albums.isEmpty()) {
        MeloEmptyState(message = stringResource(Res.string.library_albums_empty), modifier = modifier)
        return
    }

    val batchSelection = LocalPlaylistBatchSelection.current
    val isBatchMode = batchSelection?.isSelectionMode == true
    val accent = MaterialTheme.colorScheme.primary

    if (viewMode == LibraryViewMode.GRID) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = contentPadding,
            modifier = modifier.fillMaxSize(),
        ) {
            items(albums, key = { it.id }) { album ->
                val isAvailable = !isOffline || album.id in offlineAlbumIds
                val hasDownloaded = isOffline && album.id in offlineAlbumIds
                val albumRef = SelectedPlaylistRef.fromAlbum(album)
                val isSelected = batchSelection?.isSelected(albumRef.id) == true
                val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
                val toggleAlbum = { batchSelection?.toggle(albumRef) ?: Unit }

                Card(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .alpha(if (isAvailable) 1f else 0.45f)
                            .combinedClickable(
                                enabled = isAvailable,
                                onClick = {
                                    if (isBatchMode) {
                                        batchSelection.toggle(albumRef)
                                    } else {
                                        onAlbumClick(album.id)
                                    }
                                },
                                onLongClick = if (isDesktop) toggleAlbum else null,
                            ).desktopCollectionDragSource(
                                ref = albumRef,
                                artworkUrl = album.artworkUrl,
                                subtitle = album.author,
                                enabled = isAvailable,
                                onLongPressActivate = toggleAlbum,
                            ),
                    shape = RoundedCornerShape(12.dp),
                    colors =
                        CardDefaults.cardColors(
                            containerColor = if (isSelected) accent.copy(alpha = 0.18f) else MeloColors.cardSurface,
                            contentColor = MeloColors.textPrimary,
                        ),
                    border =
                        BorderStroke(
                            MeloColors.surfaceBorderWidth,
                            if (isSelected) accent.copy(alpha = 0.55f) else MeloColors.cardBorder,
                        ),
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(130.dp),
                        ) {
                            PlatformAsyncImage(
                                url = album.artworkUrl,
                                contentDescription = album.title,
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(8.dp)),
                                size = 130.dp,
                                shape = RoundedCornerShape(8.dp),
                            )
                            if (isBatchMode) {
                                Box(
                                    modifier =
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .clip(CircleShape)
                                            .background(MeloColors.surface0.copy(alpha = 0.85f))
                                            .padding(2.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BatchSelectionIndicator(isSelected = isSelected)
                                }
                            } else if (hasDownloaded) {
                                Box(
                                    modifier =
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .background(
                                                MeloColors.surface0.copy(alpha = 0.85f),
                                                shape = RoundedCornerShape(6.dp),
                                            ).padding(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DownloadDone,
                                        contentDescription = stringResource(Res.string.a11y_available_offline),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = album.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MeloColors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = album.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MeloColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = contentPadding,
            modifier = modifier.fillMaxSize(),
        ) {
            items(albums, key = { "compact_${it.id}" }) { album ->
                val isAvailable = !isOffline || album.id in offlineAlbumIds
                val hasDownloaded = isOffline && album.id in offlineAlbumIds
                val albumRef = SelectedPlaylistRef.fromAlbum(album)
                val isSelected = batchSelection?.isSelected(albumRef.id) == true
                val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
                val toggleAlbum = { batchSelection?.toggle(albumRef) ?: Unit }

                val rowShape = RoundedCornerShape(12.dp)
                MeloCollectionSwipeableItem(
                    target = SwipeCollectionTarget.Album(album),
                    enabled = isAvailable && !isBatchMode,
                    cornerRadius = 12,
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .alpha(if (isAvailable) 1f else 0.45f)
                                .background(if (isSelected) accent.copy(alpha = 0.18f) else MeloColors.cardSurface)
                                .border(
                                    MeloColors.surfaceBorderWidth,
                                    if (isSelected) accent.copy(alpha = 0.55f) else MeloColors.cardBorder,
                                    rowShape,
                                ).combinedClickable(
                                    enabled = isAvailable,
                                    onClick = {
                                        if (isBatchMode) {
                                            batchSelection.toggle(albumRef)
                                        } else {
                                            onAlbumClick(album.id)
                                        }
                                    },
                                    onLongClick = if (isDesktop) toggleAlbum else null,
                                ).desktopCollectionDragSource(
                                    ref = albumRef,
                                    artworkUrl = album.artworkUrl,
                                    subtitle = album.author,
                                    enabled = isAvailable,
                                    onLongPressActivate = toggleAlbum,
                                ).padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(modifier = Modifier.size(56.dp)) {
                            PlatformAsyncImage(
                                url = album.artworkUrl,
                                contentDescription = album.title,
                                modifier =
                                    Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                size = 56.dp,
                                shape = RoundedCornerShape(10.dp),
                            )
                            if (hasDownloaded) {
                                Box(
                                    modifier =
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(3.dp)
                                            .background(
                                                MeloColors.surface0.copy(alpha = 0.85f),
                                                shape = RoundedCornerShape(4.dp),
                                            ).padding(2.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DownloadDone,
                                        contentDescription = stringResource(Res.string.a11y_available_offline),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = album.title,
                                style = MeloType.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MeloColors.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val albumSubtitle =
                                buildString {
                                    append(album.author)
                                    if (!album.year.isNullOrBlank()) {
                                        append(" • ")
                                        append(album.year)
                                    }
                                }
                            Text(
                                text = albumSubtitle,
                                style = MeloType.labelSmall,
                                color = MeloColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val desc = album.description
                            if (!desc.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = desc,
                                    style = MeloType.labelSmall,
                                    color = MeloColors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isBatchMode) {
                            Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                BatchSelectionIndicator(isSelected = isSelected)
                            }
                        }
                    }
                }
            }
        }
    }
}
