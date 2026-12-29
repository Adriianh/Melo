@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.search.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.HomeSectionType
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.search_explore_error_subtitle
import com.github.adriianh.melo.resources.search_explore_error_title
import com.github.adriianh.melo.resources.search_explore_offline_subtitle
import com.github.adriianh.melo.resources.search_explore_offline_title
import com.github.adriianh.melo.resources.section_recently_played
import com.github.adriianh.melo.ui.components.cards.AlbumCard
import com.github.adriianh.melo.ui.components.cards.CategoryCard
import com.github.adriianh.melo.ui.components.drag.desktopCollectionDragSource
import com.github.adriianh.melo.ui.components.feedback.MeloEmptyState
import com.github.adriianh.melo.ui.components.layout.AdaptiveLazyRow
import com.github.adriianh.melo.ui.components.layout.SectionHeader
import com.github.adriianh.melo.ui.components.menu.LocalEntityContextMenu
import com.github.adriianh.melo.ui.components.track.TrackFourRowCarousel
import com.github.adriianh.melo.ui.i18n.displayTitle
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.playlist.merge.LocalPlaylistBatchSelection
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
import com.github.adriianh.melo.ui.search.SearchUiState
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
fun ExploreContent(
    uiState: SearchUiState,
    paddingValues: PaddingValues,
    onAlbumClick: (String) -> Unit,
    onPlaylistClick: (String, String, String?, String) -> Unit,
    onBrowseCategory: (String, String?) -> Unit,
    queueViewModel: QueueViewModel,
    onMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier,
    isSelectionMode: Boolean = false,
    selectedTrackIds: Set<String> = emptySet(),
    onToggleSelectTrack: ((Track) -> Unit)? = null,
    onTrackLongClick: ((Track) -> Unit)? = null,
) {
    val isEmpty =
        uiState.recentHistory.isEmpty() &&
            uiState.exploreSections.isEmpty() &&
            uiState.moodAndGenres.isEmpty()

    if (uiState.isLoadingExplore && isEmpty) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    if (isEmpty) {
        MeloEmptyState(
            title =
                stringResource(
                    if (uiState.isOffline) {
                        Res.string.search_explore_offline_title
                    } else {
                        Res.string.search_explore_error_title
                    },
                ),
            message =
                stringResource(
                    if (uiState.isOffline) {
                        Res.string.search_explore_offline_subtitle
                    } else {
                        Res.string.search_explore_error_subtitle
                    },
                ),
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                top = 8.dp,
                bottom = paddingValues.calculateBottomPadding() + 16.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        if (uiState.recentHistory.isNotEmpty()) {
            item {
                SectionHeader(
                    title = stringResource(Res.string.section_recently_played),
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                TrackFourRowCarousel(
                    tracks = uiState.recentHistory,
                    onTrackClick = { track -> queueViewModel.playTrack(track) },
                    modifier = Modifier.padding(top = 8.dp),
                    onMoreClick = onMoreClick,
                    isSelectionMode = isSelectionMode,
                    selectedTrackIds = selectedTrackIds,
                    onToggleSelectTrack = onToggleSelectTrack,
                    onTrackLongClick = onTrackLongClick,
                )
            }
        }

        uiState.exploreSections.forEach { section ->
            when (section.type) {
                HomeSectionType.SONGS -> {
                    val songs =
                        section.items.filterIsInstance<SearchResult.Song>().map { it.track }
                    if (songs.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = section.displayTitle(),
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                            TrackFourRowCarousel(
                                tracks = songs,
                                onTrackClick = { track -> queueViewModel.playTrack(track) },
                                modifier = Modifier.padding(top = 8.dp),
                                onMoreClick = onMoreClick,
                                isSelectionMode = isSelectionMode,
                                selectedTrackIds = selectedTrackIds,
                                onToggleSelectTrack = onToggleSelectTrack,
                                onTrackLongClick = onTrackLongClick,
                            )
                        }
                    }
                }

                HomeSectionType.MIXED -> {
                    item {
                        SectionHeader(
                            title = section.displayTitle(),
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                        AdaptiveLazyRow(
                            items = section.items,
                            minCardWidth = 140.dp,
                            spacing = 12.dp,
                            horizontalPadding = 24.dp,
                        ) { item, cardWidth ->
                            when (item) {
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
                                        cardWidth = cardWidth,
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
                                        cardWidth = cardWidth,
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

                                else -> {}
                            }
                        }
                    }
                }

                else -> {}
            }
        }

        if (uiState.isLoadingMoodAndGenres) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        } else if (uiState.moodAndGenres.isNotEmpty()) {
            uiState.moodAndGenres.forEach { group ->
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            group.title,
                            style = MeloType.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MeloColors.textPrimary,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                        BoxWithConstraints(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp),
                        ) {
                            val availableWidth = maxWidth
                            val minCardWidth = 140.dp
                            val spacing = 10.dp
                            val columns =
                                ((availableWidth + spacing) / (minCardWidth + spacing))
                                    .toInt()
                                    .coerceIn(2, 6)

                            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                                group.items.chunked(columns).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(spacing),
                                    ) {
                                        rowItems.forEach { category ->
                                            CategoryCard(
                                                title = category.title,
                                                color = Color(category.stripeColor.toInt()),
                                                onClick = {
                                                    onBrowseCategory(
                                                        category.browseId,
                                                        category.params,
                                                    )
                                                },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(columns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
