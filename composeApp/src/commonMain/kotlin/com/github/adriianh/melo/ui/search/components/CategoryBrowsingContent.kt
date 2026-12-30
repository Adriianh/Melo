@file:Suppress("CyclomaticComplexMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.search.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_back
import com.github.adriianh.melo.ui.components.cards.AlbumCard
import com.github.adriianh.melo.ui.components.cards.ArtistCircle
import com.github.adriianh.melo.ui.components.controls.LocalSwipeRevealGroup
import com.github.adriianh.melo.ui.components.controls.MeloSwipeActions
import com.github.adriianh.melo.ui.components.controls.MeloSwipeableItem
import com.github.adriianh.melo.ui.components.controls.rememberSwipeRevealGroup
import com.github.adriianh.melo.ui.components.drag.desktopCollectionDragSource
import com.github.adriianh.melo.ui.components.layout.SectionHeader
import com.github.adriianh.melo.ui.components.menu.LocalEntityContextMenu
import com.github.adriianh.melo.ui.components.track.TrackRow
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.playlist.merge.LocalPlaylistBatchSelection
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
import com.github.adriianh.melo.ui.search.SearchUiState
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
fun CategoryBrowsingContent(
    uiState: SearchUiState,
    paddingValues: PaddingValues,
    onBack: () -> Unit,
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onPlaylistClick: (String, String, String?, String) -> Unit,
    queueViewModel: QueueViewModel,
    onMoreClick: (Track) -> Unit,
    onSwipeLeft: (Track) -> Unit,
    onSwipeRight: (Track) -> Unit,
    isLiked: (Track) -> Boolean,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    selectedTrackIds: Set<String> = emptySet(),
    onToggleSelectTrack: ((Track) -> Unit)? = null,
    onTrackLongClick: ((Track) -> Unit)? = null,
) {
    if (uiState.isBrowsingCategory) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    } else {
        val browseResult = uiState.browseCategoryResult
        val revealGroup = rememberSwipeRevealGroup()
        CompositionLocalProvider(LocalSwipeRevealGroup provides revealGroup) {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        start = 24.dp,
                        end = 24.dp,
                        top = 8.dp,
                        bottom = paddingValues.calculateBottomPadding() + 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onBack() }
                                .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(Res.string.common_action_back),
                            style = MeloType.body,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                browseResult?.sections?.forEach { section ->
                    section.title?.let { item { SectionHeader(title = it) } }
                    items(section.items) { item ->
                        when (item) {
                            is SearchResult.Song -> {
                                val isSelected = item.track.id in selectedTrackIds
                                MeloSwipeableItem(
                                    onSwipeRight = { onSwipeRight(item.track) },
                                    trailingActions =
                                        MeloSwipeActions.queueTrailingActions(item.track) {
                                            onSwipeLeft(item.track)
                                        },
                                    leadingAction = MeloSwipeActions.like(isLiked(item.track)),
                                    enabled = !isSelectionMode,
                                    track = item.track,
                                ) {
                                    TrackRow(
                                        track = item.track,
                                        onClick = { queueViewModel.playTrack(item.track) },
                                        onMoreClick =
                                            if (isSelectionMode) {
                                                null
                                            } else {
                                                { onMoreClick(item.track) }
                                            },
                                        isSelectionMode = isSelectionMode,
                                        isSelected = isSelected,
                                        onSelectionToggle = { onToggleSelectTrack?.invoke(item.track) },
                                        onLongClick = onTrackLongClick?.let { onLong -> { onLong(item.track) } },
                                    )
                                }
                            }

                            is SearchResult.Album -> {
                                val entityMenu = LocalEntityContextMenu.current
                                val batchSelection = LocalPlaylistBatchSelection.current
                                val albumRef = SelectedPlaylistRef.fromAlbum(item)
                                AlbumCard(
                                    item.title,
                                    item.author,
                                    item.artworkUrl,
                                    isSelectionMode = batchSelection?.isSelectionMode == true,
                                    isSelected = batchSelection?.isSelected(albumRef.id) == true,
                                    onClick = {
                                        if (batchSelection?.isSelectionMode == true) {
                                            batchSelection.toggle(albumRef)
                                        } else {
                                            onAlbumClick(item.id)
                                        }
                                    },
                                    onLongClick = batchSelection?.let { { it.toggle(albumRef) } },
                                    cardWidth = 140.dp,
                                    onOpenContextMenu =
                                        entityMenu?.let { menu -> { anchor -> menu.openAlbum(item, anchor) } },
                                    dragModifier =
                                        Modifier.desktopCollectionDragSource(
                                            ref = albumRef,
                                            artworkUrl = item.artworkUrl,
                                            subtitle = item.author,
                                            onLongPressRelease =
                                                entityMenu?.let { menu -> { menu.openAlbum(item, null) } },
                                            onLongPressActivate = batchSelection?.let { { it.toggle(albumRef) } },
                                        ),
                                )
                            }

                            is SearchResult.Artist ->
                                ArtistCircle(
                                    item.name,
                                    item.artworkUrl,
                                    onClick = { onArtistClick(item.id) },
                                    size = 80.dp,
                                )

                            is SearchResult.Playlist -> {
                                val entityMenu = LocalEntityContextMenu.current
                                val batchSelection = LocalPlaylistBatchSelection.current
                                val plRef = SelectedPlaylistRef.fromRemote(item)
                                AlbumCard(
                                    item.title,
                                    item.author,
                                    item.artworkUrl,
                                    isSelectionMode = batchSelection?.isSelectionMode == true,
                                    isSelected = batchSelection?.isSelected(plRef.id) == true,
                                    onClick = {
                                        if (batchSelection?.isSelectionMode == true) {
                                            batchSelection.toggle(plRef)
                                        } else {
                                            onPlaylistClick(
                                                item.id,
                                                item.title,
                                                item.artworkUrl,
                                                item.author,
                                            )
                                        }
                                    },
                                    onLongClick = batchSelection?.let { { it.toggle(plRef) } },
                                    cardWidth = 140.dp,
                                    onOpenContextMenu =
                                        entityMenu?.let { menu -> { anchor -> menu.openPlaylist(item, anchor) } },
                                    dragModifier =
                                        Modifier.desktopCollectionDragSource(
                                            ref = plRef,
                                            artworkUrl = item.artworkUrl,
                                            subtitle = item.author,
                                            onLongPressRelease =
                                                entityMenu?.let { menu -> { menu.openPlaylist(item, null) } },
                                            onLongPressActivate = batchSelection?.let { { it.toggle(plRef) } },
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
