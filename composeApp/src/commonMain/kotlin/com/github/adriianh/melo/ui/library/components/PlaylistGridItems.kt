@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.library.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_available_offline
import com.github.adriianh.melo.resources.a11y_more_options
import com.github.adriianh.melo.resources.library_playlist_create_title
import com.github.adriianh.melo.resources.library_playlist_custom_subtitle
import com.github.adriianh.melo.resources.library_playlist_owned_track_count
import com.github.adriianh.melo.resources.playlist_track_count
import com.github.adriianh.melo.ui.components.cards.PlaylistIdentityCover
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
fun CreatePlaylistGridCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MeloColors.cardSurface,
                contentColor = MeloColors.textPrimary,
            ),
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.cardBorder),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(Res.string.library_playlist_create_title),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(Res.string.library_playlist_create_title),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.library_playlist_custom_subtitle),
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CustomPlaylistGridCard(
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

    val coverArtworkUrl = playlist.coverUri ?: playlist.artworks.firstOrNull()
    val longClickAction = if (isDesktop) toggleBatch else null

    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(12.dp))
                .songMenuRightClick(
                    enabled = !isBatchMode,
                    onOpenMenu = { showMenu = true },
                ).combinedClickable(
                    onClick = {
                        if (isBatchMode) {
                            batchSelection.toggle(batchRef)
                        } else {
                            onClick()
                        }
                    },
                    onLongClick = longClickAction,
                ).desktopCollectionDragSource(
                    ref = batchRef,
                    artworkUrl = coverArtworkUrl,
                    enabled = isAvailable,
                    onLongPressRelease = { showMenu = true },
                    onLongPressActivate = toggleBatch,
                ),
        shape = RoundedCornerShape(12.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = if (isBatchSelected) accent.copy(alpha = 0.18f) else MeloColors.cardSurface,
                contentColor = MeloColors.textPrimary,
            ),
        border =
            BorderStroke(
                MeloColors.surfaceBorderWidth,
                if (isBatchSelected) accent.copy(alpha = 0.55f) else MeloColors.cardBorder,
            ),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(10.dp),
        ) {
            customPlaylistGridCover(
                playlist = playlist,
                isAvailable = isAvailable,
                hasDownloaded = hasDownloaded,
                isBatchMode = isBatchMode,
                isBatchSelected = isBatchSelected,
                showMenu = showMenu,
                onOpenMenu = { showMenu = true },
                onDismissMenu = { showMenu = false },
                onRename = onRename,
                onDelete = onDelete,
                onToggleSelectForMerge = batchSelection?.let { { it.toggle(batchRef) } },
                onMergeWith = batchSelection?.let { { it.openMergeWithSingle(batchRef) } },
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = playlist.name,
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MeloColors.textPrimary,
            )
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
    }
}

@Suppress("LongParameterList")
@Composable
private fun customPlaylistGridCover(
    playlist: Playlist,
    isAvailable: Boolean,
    hasDownloaded: Boolean,
    isBatchMode: Boolean,
    isBatchSelected: Boolean,
    showMenu: Boolean,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onToggleSelectForMerge: (() -> Unit)?,
    onMergeWith: (() -> Unit)?,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(115.dp),
    ) {
        PlaylistIdentityCover(
            playlist = playlist,
            glyphSize = 44.dp,
            modifier =
                Modifier
                    .fillMaxSize()
                    .alpha(if (isAvailable) 1f else 0.45f),
        )

        if (hasDownloaded) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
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
                BatchSelectionIndicator(isSelected = isBatchSelected)
            }
        } else {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
            ) {
                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(Res.string.a11y_more_options),
                        tint = MeloColors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                PlaylistOptionsMenu(
                    expanded = showMenu,
                    onDismiss = onDismissMenu,
                    onRename = onRename,
                    onDelete = onDelete,
                    isSelectedForMerge = isBatchSelected,
                    onToggleSelectForMerge = onToggleSelectForMerge,
                    onMergeWith = onMergeWith,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RemotePlaylistGridCard(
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

    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(12.dp))
                .alpha(if (isAvailable) 1f else 0.45f)
                .combinedClickable(
                    enabled = isAvailable,
                    onClick = {
                        if (isBatchMode) {
                            batchSelection.toggle(batchRef)
                        } else {
                            onClick()
                        }
                    },
                    onLongClick = if (isDesktop) toggleBatch else null,
                ).desktopCollectionDragSource(
                    ref = batchRef,
                    artworkUrl = playlist.artworkUrl,
                    subtitle = playlist.author,
                    enabled = isAvailable,
                    onLongPressActivate = toggleBatch,
                ),
        shape = RoundedCornerShape(12.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = if (isBatchSelected) accent.copy(alpha = 0.18f) else MeloColors.cardSurface,
                contentColor = MeloColors.textPrimary,
            ),
        border =
            BorderStroke(
                MeloColors.surfaceBorderWidth,
                if (isBatchSelected) accent.copy(alpha = 0.55f) else MeloColors.cardBorder,
            ),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(10.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                remotePlaylistGridCover(
                    artworkUrl = playlist.artworkUrl,
                    title = playlist.title,
                    hasDownloaded = hasDownloaded,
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
                        BatchSelectionIndicator(isSelected = isBatchSelected)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = playlist.title,
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MeloColors.textPrimary,
            )
            val trackCount = playlist.trackCount ?: 0
            val countLabel = pluralStringResource(Res.plurals.playlist_track_count, trackCount, trackCount)
            Text(
                text = "$countLabel • ${playlist.author}",
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun remotePlaylistGridCover(
    artworkUrl: String?,
    title: String,
    hasDownloaded: Boolean,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(115.dp),
    ) {
        PlatformAsyncImage(
            url = artworkUrl,
            contentDescription = title,
            modifier =
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp)),
            size = 140.dp,
            shape = RoundedCornerShape(8.dp),
        )
        if (hasDownloaded) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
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
}
