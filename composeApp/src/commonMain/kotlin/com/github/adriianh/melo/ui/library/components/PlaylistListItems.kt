@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.library.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_available_offline
import com.github.adriianh.melo.resources.a11y_more_options
import com.github.adriianh.melo.resources.library_playlist_create_hint
import com.github.adriianh.melo.resources.library_playlist_create_title
import com.github.adriianh.melo.resources.library_playlist_owned_track_count
import com.github.adriianh.melo.resources.playlist_track_count
import com.github.adriianh.melo.shortcuts.SwipeCollectionTarget
import com.github.adriianh.melo.ui.components.cards.PlaylistIdentityCover
import com.github.adriianh.melo.ui.components.controls.MeloCollectionSwipeableItem
import com.github.adriianh.melo.ui.components.drag.desktopCollectionDragSource
import com.github.adriianh.melo.ui.components.track.songMenuRightClick
import com.github.adriianh.melo.ui.playlist.merge.BatchSelectionIndicator
import com.github.adriianh.melo.ui.playlist.merge.LocalPlaylistBatchSelection
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformAsyncImage
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.getPlatform
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CreatePlaylistCompactRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rowShape = RoundedCornerShape(12.dp)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(rowShape)
                .background(MeloColors.cardSurface)
                .border(MeloColors.surfaceBorderWidth, MeloColors.cardBorder, rowShape)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(Res.string.library_playlist_create_title),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.library_playlist_create_title),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(Res.string.library_playlist_create_hint),
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CustomPlaylistCompactRow(
    playlist: Playlist,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    isAvailable: Boolean = true,
    hasDownloaded: Boolean = false,
) {
    var showMenu by remember { mutableStateOf(false) }
    val batchSelection = LocalPlaylistBatchSelection.current
    val batchRef = remember(playlist) { SelectedPlaylistRef.fromLocal(playlist) }
    val isBatchMode = batchSelection?.isSelectionMode == true
    val isBatchSelected = batchSelection?.isSelected(batchRef.id) == true
    val accent = MaterialTheme.colorScheme.primary
    val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
    val toggleBatch = { batchSelection?.toggle(batchRef) ?: Unit }
    val coverUrl = playlist.coverUri ?: playlist.artworks.firstOrNull()

    val rowShape = RoundedCornerShape(12.dp)
    MeloCollectionSwipeableItem(
        target = SwipeCollectionTarget.LocalPlaylist(playlist),
        enabled = isAvailable && !isBatchMode,
        cornerRadius = 12,
        modifier = modifier,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(if (isBatchSelected) accent.copy(alpha = 0.18f) else MeloColors.cardSurface)
                    .border(
                        MeloColors.surfaceBorderWidth,
                        if (isBatchSelected) accent.copy(alpha = 0.55f) else MeloColors.cardBorder,
                        rowShape,
                    ).songMenuRightClick(
                        enabled = !isBatchMode,
                        onOpenMenu = { showMenu = true },
                    ).combinedClickable(
                        onClick = { if (isBatchMode) toggleBatch() else onClick() },
                        onLongClick = if (isDesktop) toggleBatch else null,
                    ).desktopCollectionDragSource(
                        ref = batchRef,
                        artworkUrl = coverUrl,
                        enabled = isAvailable,
                        onLongPressRelease = { showMenu = true },
                        onLongPressActivate = toggleBatch,
                    ).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            customPlaylistRowCover(
                playlist = playlist,
                isAvailable = isAvailable,
                hasDownloaded = hasDownloaded,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MeloType.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MeloColors.textPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text =
                        pluralStringResource(
                            Res.plurals.library_playlist_owned_track_count,
                            playlist.trackCount,
                            playlist.trackCount,
                        ),
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isBatchMode) {
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    BatchSelectionIndicator(isSelected = isBatchSelected)
                }
            } else {
                playlistCompactOptionsMenu(
                    expanded = showMenu,
                    onDismiss = { showMenu = false },
                    onRename = onRename,
                    onDelete = onDelete,
                    onOpen = { showMenu = true },
                    isSelectedForMerge = isBatchSelected,
                    onToggleSelectForMerge = batchSelection?.let { { it.toggle(batchRef) } },
                    onMergeWith = batchSelection?.let { { it.openMergeWithSingle(batchRef) } },
                )
            }
        }
    }
}

@Composable
private fun playlistCompactOptionsMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onOpen: () -> Unit,
    isSelectedForMerge: Boolean = false,
    onToggleSelectForMerge: (() -> Unit)? = null,
    onMergeWith: (() -> Unit)? = null,
) {
    Box {
        IconButton(onClick = onOpen) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(Res.string.a11y_more_options),
                tint = MeloColors.textSecondary,
            )
        }
        PlaylistOptionsMenu(
            expanded = expanded,
            onDismiss = onDismiss,
            onRename = onRename,
            onDelete = onDelete,
            isSelectedForMerge = isSelectedForMerge,
            onToggleSelectForMerge = onToggleSelectForMerge,
            onMergeWith = onMergeWith,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RemotePlaylistCompactRow(
    playlist: SearchResult.Playlist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAvailable: Boolean = true,
    hasDownloaded: Boolean = false,
) {
    val batchSelection = LocalPlaylistBatchSelection.current
    val batchRef = remember(playlist) { SelectedPlaylistRef.fromRemote(playlist) }
    val isBatchMode = batchSelection?.isSelectionMode == true
    val isBatchSelected = batchSelection?.isSelected(batchRef.id) == true
    val accent = MaterialTheme.colorScheme.primary
    val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
    val toggleBatch = { batchSelection?.toggle(batchRef) ?: Unit }

    val rowShape = RoundedCornerShape(12.dp)
    MeloCollectionSwipeableItem(
        target = SwipeCollectionTarget.RemotePlaylist(playlist),
        enabled = isAvailable && !isBatchMode,
        cornerRadius = 12,
        modifier = modifier,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .alpha(if (isAvailable) 1f else 0.45f)
                    .background(if (isBatchSelected) accent.copy(alpha = 0.18f) else MeloColors.cardSurface)
                    .border(
                        MeloColors.surfaceBorderWidth,
                        if (isBatchSelected) accent.copy(alpha = 0.55f) else MeloColors.cardBorder,
                        rowShape,
                    ).combinedClickable(
                        enabled = isAvailable,
                        onClick = { if (isBatchMode) toggleBatch() else onClick() },
                        onLongClick = if (isDesktop) toggleBatch else null,
                    ).desktopCollectionDragSource(
                        ref = batchRef,
                        artworkUrl = playlist.artworkUrl,
                        subtitle = playlist.author,
                        enabled = isAvailable,
                        onLongPressActivate = toggleBatch,
                    ).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            remotePlaylistRowCover(
                artworkUrl = playlist.artworkUrl,
                title = playlist.title,
                hasDownloaded = hasDownloaded,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.title,
                    style = MeloType.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MeloColors.textPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                val trackCount = playlist.trackCount ?: 0
                val countLabel = pluralStringResource(Res.plurals.playlist_track_count, trackCount, trackCount)
                Text(
                    text = "${playlist.author} • $countLabel",
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val desc = playlist.description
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
                    BatchSelectionIndicator(isSelected = isBatchSelected)
                }
            }
        }
    }
}

@Composable
private fun customPlaylistRowCover(
    playlist: Playlist,
    isAvailable: Boolean,
    hasDownloaded: Boolean,
) {
    Box(modifier = Modifier.size(56.dp)) {
        PlaylistIdentityCover(
            playlist = playlist,
            glyphSize = 26.dp,
            shape = RoundedCornerShape(10.dp),
            modifier =
                Modifier
                    .size(56.dp)
                    .alpha(if (isAvailable) 1f else 0.45f),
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
}

@Composable
private fun remotePlaylistRowCover(
    artworkUrl: String?,
    title: String,
    hasDownloaded: Boolean,
) {
    Box(modifier = Modifier.size(56.dp)) {
        PlatformAsyncImage(
            url = artworkUrl,
            contentDescription = title,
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
}
