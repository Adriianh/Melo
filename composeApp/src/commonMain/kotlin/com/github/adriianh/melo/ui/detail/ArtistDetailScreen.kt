@file:Suppress("ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.currentStatsDate
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_back
import com.github.adriianh.melo.resources.detail_artist_offline_empty_content
import com.github.adriianh.melo.resources.detail_artist_offline_empty_tracks
import com.github.adriianh.melo.resources.detail_in_your_downloads
import com.github.adriianh.melo.resources.detail_offline_empty_title
import com.github.adriianh.melo.resources.detail_show_all_count
import com.github.adriianh.melo.resources.detail_show_less
import com.github.adriianh.melo.resources.player_artist_biography
import com.github.adriianh.melo.resources.player_artist_popular_songs
import com.github.adriianh.melo.resources.search_type_artist
import com.github.adriianh.melo.resources.share_action_share
import com.github.adriianh.melo.resources.stats_action_view_stats
import com.github.adriianh.melo.shortcuts.RegisterRefreshTarget
import com.github.adriianh.melo.ui.components.cards.AlbumCard
import com.github.adriianh.melo.ui.components.cards.ArtistCircle
import com.github.adriianh.melo.ui.components.controls.MeloRefreshContainer
import com.github.adriianh.melo.ui.components.controls.MeloRefreshIconButton
import com.github.adriianh.melo.ui.components.drag.desktopCollectionDragSource
import com.github.adriianh.melo.ui.components.feedback.LocalBannerTopInset
import com.github.adriianh.melo.ui.components.feedback.MeloEmptyState
import com.github.adriianh.melo.ui.components.feedback.MeloErrorState
import com.github.adriianh.melo.ui.components.layout.AdaptiveLazyRow
import com.github.adriianh.melo.ui.components.layout.SectionHeader
import com.github.adriianh.melo.ui.components.track.TrackInteractionContextMenu
import com.github.adriianh.melo.ui.components.track.TrackRow
import com.github.adriianh.melo.ui.components.track.rememberTrackInteraction
import com.github.adriianh.melo.ui.detail.components.ArtistHeaderCard
import com.github.adriianh.melo.ui.detail.components.ExpandableDescriptionCard
import com.github.adriianh.melo.ui.detail.components.detailTrackItems
import com.github.adriianh.melo.ui.library.LibraryViewModel
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.playlist.merge.LocalPlaylistBatchSelection
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
import com.github.adriianh.melo.ui.share.LocalOnOpenShare
import com.github.adriianh.melo.ui.share.ShareDialogRequest
import com.github.adriianh.melo.ui.stats.EntityStatsStrip
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.buildArtistShareUrl
import com.github.adriianh.melo.util.getPlatform
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val DOWNLOADED_PREVIEW_COUNT = 4

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistDetailScreen(
    artistId: String,
    onBack: () -> Unit,
    onAlbumClick: (id: String, title: String, artwork: String?, author: String) -> Unit = { _, _, _, _ -> },
    onArtistClick: (String) -> Unit = {},
    onPlaylistClick: (id: String, title: String, artwork: String?, author: String) -> Unit = { _, _, _, _ -> },
    onViewStats: ((artistId: String, name: String, artwork: String?) -> Unit)? = null,
    initialName: String = "",
    initialArtwork: String? = null,
    bottomPadding: PaddingValues = PaddingValues(0.dp),
    viewModel: EntityDetailViewModel = koinViewModel(),
    queueViewModel: QueueViewModel = koinViewModel(),
    playerViewModel: PlayerViewModel = koinViewModel(),
    libraryViewModel: LibraryViewModel = koinViewModel(),
) {
    val platform = remember { getPlatform() }
    val uiState by viewModel.uiState.collectAsState()
    val isPlaying by remember(playerViewModel) {
        playerViewModel.stableUiState
            .map { it.isPlaying }
            .distinctUntilChanged()
    }.collectAsState(initial = playerViewModel.stableUiState.value.isPlaying)
    val accentPalette by playerViewModel.accentPalette.collectAsState()
    val libraryState by libraryViewModel.uiState.collectAsState()
    val queueState by queueViewModel.queueState.collectAsState()
    var showAllDownloads by remember { mutableStateOf(false) }

    val interaction = rememberTrackInteraction(libraryViewModel, queueViewModel)
    val activeAccent = interaction.resolveActiveAccent(accentPalette.dominant)
    val accentColor = MaterialTheme.colorScheme.primary
    val isTrackLiked: (Track) -> Boolean = { track -> libraryState.isTrackLiked(track) }
    val queuedTrackIds = interaction.rememberQueuedTrackIds()

    LaunchedEffect(artistId) {
        viewModel.loadArtist(artistId, initialName, initialArtwork)
    }

    RegisterRefreshTarget(onRefresh = viewModel::refresh)

    val artist = uiState.entity as? SearchResult.Artist
    val downloadedTracks = uiState.downloadedArtistTracks
    val fallbackArtistName = downloadedTracks.firstOrNull()?.artist
    val fallbackArtistLabel = stringResource(Res.string.search_type_artist)
    val effectiveName =
        remember(artist, initialName, downloadedTracks, fallbackArtistLabel) {
            artist?.name?.takeIf { it.isNotBlank() }
                ?: initialName.takeIf { it.isNotBlank() }
                ?: fallbackArtistName?.takeIf { it.isNotBlank() }
                ?: fallbackArtistLabel
        }

    TrackInteractionContextMenu(
        interaction = interaction,
        libraryState = libraryState,
        activeAccent = activeAccent,
        onAlbumWithArtistClick = { album, artistName -> onAlbumClick(album, album, null, artistName) },
        isOnArtistScreen = true,
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                modifier = Modifier.padding(top = LocalBannerTopInset.current),
                title = {
                    Text(
                        effectiveName,
                        style = MeloType.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.a11y_back),
                            tint = MeloColors.textPrimary,
                        )
                    }
                },
                actions = {
                    if (platform.type == PlatformType.DESKTOP) {
                        MeloRefreshIconButton(
                            isRefreshing = uiState.isRefreshing,
                            onRefresh = viewModel::refresh,
                            tint = MeloColors.textPrimary,
                        )
                    }
                    val onOpenShare = LocalOnOpenShare.current
                    if (onOpenShare != null && effectiveName.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val art =
                                    artist?.artworkUrl?.takeIf { it.isNotBlank() }
                                        ?: initialArtwork?.takeIf { it.isNotBlank() }
                                onOpenShare(
                                    ShareDialogRequest.Entity(
                                        tab = RankingTab.ARTISTS,
                                        entityId = effectiveName.trim().lowercase(),
                                        title = effectiveName,
                                        subtitle = "",
                                        artworkUrl = art,
                                        period = StatsPeriod.Year(currentStatsDate().year),
                                        publicUrl = buildArtistShareUrl(artist?.id ?: artistId),
                                        preferLinkTab = true,
                                    ),
                                )
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(Res.string.share_action_share),
                                tint = MeloColors.textPrimary,
                            )
                        }
                    }
                    if (onViewStats != null && effectiveName.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val art =
                                    artist?.artworkUrl?.takeIf { it.isNotBlank() }
                                        ?: initialArtwork?.takeIf { it.isNotBlank() }
                                onViewStats(effectiveName.trim().lowercase(), effectiveName, art)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = stringResource(Res.string.stats_action_view_stats),
                                tint = MeloColors.textPrimary,
                            )
                        }
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MeloColors.textPrimary,
                    ),
            )
        },
    ) { paddingValues ->
        val downloadedSongs = uiState.downloadedArtistTracks
        val topSongs = remember(artist) { artist?.topSongs.orEmpty() }
        val isTrackDownloaded: (Track) -> Boolean =
            remember(uiState.downloadedTrackIds) {
                { track ->
                    val cleanId = cleanTrackId(track.id)
                    val sourceId = track.sourceId
                    track.id in uiState.downloadedTrackIds ||
                        cleanId in uiState.downloadedTrackIds ||
                        (sourceId != null && cleanTrackId(sourceId) in uiState.downloadedTrackIds)
                }
            }
        val allPlayableTracks =
            remember(downloadedSongs, topSongs, uiState.isOffline, isTrackDownloaded) {
                if (uiState.isOffline) {
                    (downloadedSongs + topSongs.filter { isTrackDownloaded(it) }).distinctBy { it.id }
                } else {
                    (downloadedSongs + topSongs).distinctBy { it.id }
                }
            }
        val hasArtistContent = allPlayableTracks.isNotEmpty() || !artist?.sections.isNullOrEmpty()

        if (uiState.isLoading && !hasArtistContent && initialName.isBlank() && initialArtwork == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = accentColor)
            }
        } else if (uiState.error != null && !hasArtistContent && initialName.isBlank()) {
            if (uiState.isOffline) {
                MeloEmptyState(
                    icon = Icons.Default.CloudOff,
                    title = stringResource(Res.string.detail_offline_empty_title),
                    message = stringResource(Res.string.detail_artist_offline_empty_tracks),
                    modifier = Modifier.padding(paddingValues),
                )
            } else {
                MeloErrorState(
                    error = uiState.error,
                    onRetry = { viewModel.loadArtist(artistId, initialName, initialArtwork) },
                    modifier = Modifier.padding(paddingValues),
                )
            }
        } else {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(accentColor.copy(alpha = 0.20f), Color.Transparent),
                                endY = 600f,
                            ),
                        ),
            ) {
                val effectiveArtwork =
                    artist?.artworkUrl?.takeIf { it.isNotBlank() }
                        ?: initialArtwork?.takeIf { it.isNotBlank() }
                        ?: allPlayableTracks.firstOrNull()?.artworkUrl?.takeIf { it.isNotBlank() }

                val subtitleParts =
                    listOfNotNull(
                        artist?.monthlyListenerCount?.takeIf { it.isNotBlank() },
                        artist?.subscriberCountText?.takeIf { it.isNotBlank() },
                    ).joinToString(" • ")

                MeloRefreshContainer(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = viewModel::refresh,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 32.dp + bottomPadding.calculateBottomPadding()),
                    ) {
                        item {
                            ArtistHeaderCard(
                                artworkUrl = effectiveArtwork,
                                name = effectiveName,
                                subtitleText = subtitleParts,
                                isSaved = uiState.isSaved,
                                onPlayClick = { queueViewModel.playTracks(allPlayableTracks, 0) },
                                onShuffleClick = { queueViewModel.playShuffled(allPlayableTracks) },
                                onRadioClick = {
                                    if (!uiState.isOffline) {
                                        queueViewModel.startArtistRadio(
                                            artistId = artistId,
                                            fallbackTracks = allPlayableTracks,
                                        )
                                    }
                                },
                                onToggleFollow = {
                                    if (!uiState.isOffline) {
                                        viewModel.toggleSave()
                                    }
                                },
                                accentColor = accentColor,
                                hasTracks = allPlayableTracks.isNotEmpty(),
                            )
                        }

                        if (onViewStats != null && effectiveName.isNotBlank()) {
                            item(key = "artist_stats_strip") {
                                EntityStatsStrip(
                                    tab = RankingTab.ARTISTS,
                                    entityId = effectiveName.trim().lowercase(),
                                    accentColor = accentColor,
                                    onClick = {
                                        onViewStats(effectiveName.trim().lowercase(), effectiveName, effectiveArtwork)
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        }

                        val bio = artist?.description
                        if (!bio.isNullOrBlank()) {
                            item {
                                ExpandableDescriptionCard(
                                    title = stringResource(Res.string.player_artist_biography),
                                    description = bio,
                                    accentColor = accentColor,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        }

                        if (uiState.isOffline && !hasArtistContent && !uiState.isLoading) {
                            item {
                                MeloEmptyState(
                                    icon = Icons.Default.CloudOff,
                                    title = stringResource(Res.string.detail_offline_empty_title),
                                    message = stringResource(Res.string.detail_artist_offline_empty_content),
                                    modifier = Modifier.padding(vertical = 32.dp),
                                )
                            }
                        }

                        if (downloadedSongs.isNotEmpty()) {
                            val isDownloadsCollapsed =
                                !showAllDownloads && downloadedSongs.size > DOWNLOADED_PREVIEW_COUNT
                            val visibleDownloadedSongs =
                                if (isDownloadsCollapsed) {
                                    downloadedSongs.take(DOWNLOADED_PREVIEW_COUNT)
                                } else {
                                    downloadedSongs
                                }
                            item {
                                SectionHeader(
                                    title = stringResource(Res.string.detail_in_your_downloads),
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    action =
                                        if (downloadedSongs.size > DOWNLOADED_PREVIEW_COUNT) {
                                            {
                                                val label =
                                                    if (showAllDownloads) {
                                                        stringResource(Res.string.detail_show_less)
                                                    } else {
                                                        stringResource(
                                                            Res.string.detail_show_all_count,
                                                            downloadedSongs.size,
                                                        )
                                                    }
                                                TextButton(onClick = { showAllDownloads = !showAllDownloads }) {
                                                    Text(label)
                                                }
                                            }
                                        } else {
                                            null
                                        },
                                )
                            }
                            detailTrackItems(
                                tracks = visibleDownloadedSongs,
                                currentTrackId = queueState.currentTrack?.id,
                                isPlaying = isPlaying,
                                isLiked = isTrackLiked,
                                onToggleLike = { song ->
                                    interaction.showToggledLikeSnackbar(
                                        song,
                                        isTrackLiked(song),
                                        activeAccent,
                                    )
                                },
                                isOffline = uiState.isOffline,
                                isDownloaded = { true },
                                isDownloading = { false },
                                downloadProgress = { 0f },
                                onTrackClick = { index, _ ->
                                    queueViewModel.playTracks(
                                        visibleDownloadedSongs,
                                        index,
                                    )
                                },
                                onMoreClick = { interaction.openContextMenu(it) },
                                onSwipeLeft = {
                                    interaction.showAddedToQueueSnackbar(
                                        it,
                                        activeAccent,
                                    )
                                },
                                onSwipeRight = { song ->
                                    interaction.showToggledLikeSnackbar(
                                        song,
                                        isTrackLiked(song),
                                        activeAccent,
                                    )
                                },
                                isQueued = { song -> song.id in queuedTrackIds },
                                onRemoveFromQueue = { interaction.showRemovedFromQueueSnackbar(it, activeAccent) },
                                accentColor = accentColor,
                                keyPrefix = "artist_downloaded",
                                itemModifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }

                        if (topSongs.isNotEmpty()) {
                            item {
                                SectionHeader(
                                    title = stringResource(Res.string.player_artist_popular_songs),
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                            detailTrackItems(
                                tracks = topSongs,
                                currentTrackId = queueState.currentTrack?.id,
                                isPlaying = isPlaying,
                                isLiked = isTrackLiked,
                                onToggleLike = { song ->
                                    interaction.showToggledLikeSnackbar(
                                        song,
                                        isTrackLiked(song),
                                        activeAccent,
                                    )
                                },
                                isOffline = uiState.isOffline,
                                isDownloaded = isTrackDownloaded,
                                isDownloading = { song ->
                                    song.id in uiState.activeDownloadsMap ||
                                        song.id.removePrefix("piped:") in uiState.activeDownloadsMap
                                },
                                downloadProgress = { song ->
                                    uiState.activeDownloadsMap[song.id]
                                        ?: uiState.activeDownloadsMap[song.id.removePrefix("piped:")]
                                        ?: 0f
                                },
                                onTrackClick = { _, song ->
                                    val playableList =
                                        if (uiState.isOffline) {
                                            topSongs.filter { isTrackDownloaded(it) }
                                        } else {
                                            topSongs
                                        }
                                    val trackIndex = playableList.indexOfFirst { it.id == song.id }
                                    if (trackIndex != -1) {
                                        queueViewModel.playTracks(playableList, trackIndex)
                                    }
                                },
                                onMoreClick = { interaction.openContextMenu(it) },
                                onSwipeLeft = {
                                    interaction.showAddedToQueueSnackbar(
                                        it,
                                        activeAccent,
                                    )
                                },
                                onSwipeRight = { song ->
                                    interaction.showToggledLikeSnackbar(
                                        song,
                                        isTrackLiked(song),
                                        activeAccent,
                                    )
                                },
                                isQueued = { song -> song.id in queuedTrackIds },
                                onRemoveFromQueue = { interaction.showRemovedFromQueueSnackbar(it, activeAccent) },
                                accentColor = accentColor,
                                keyPrefix = "artist_top",
                                itemModifier = Modifier.padding(horizontal = 16.dp),
                            )
                        } else if (uiState.isLoading && downloadedSongs.isEmpty()) {
                            item {
                                SectionHeader(
                                    title = stringResource(Res.string.player_artist_popular_songs),
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                            items(5) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp)
                                            .height(56.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MeloColors.surface2.copy(alpha = 0.5f)),
                                )
                            }
                        }

                        val sections = artist?.sections.orEmpty()
                        for ((title, items) in sections) {
                            if (items.isEmpty()) continue

                            item(key = "section_$title") {
                                SectionHeader(
                                    title = title,
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                AdaptiveLazyRow(
                                    items = items,
                                    minCardWidth = 130.dp,
                                    spacing = 12.dp,
                                    horizontalPadding = 16.dp,
                                ) { item, cardWidth ->
                                    when (item) {
                                        is SearchResult.Album -> {
                                            val hasOfflineTracks =
                                                downloadedSongs.any { it.album.equals(item.title, ignoreCase = true) }
                                            val isAvailable =
                                                !uiState.isOffline ||
                                                    item.id in libraryState.offlineAlbumIds ||
                                                    hasOfflineTracks
                                            val albumRef = SelectedPlaylistRef.fromAlbum(item)
                                            val batchSelection = LocalPlaylistBatchSelection.current
                                            val toggleAlbum = batchSelection?.let { { it.toggle(albumRef) } }
                                            AlbumCard(
                                                title = item.title,
                                                subtitle = item.author,
                                                artworkUrl = item.artworkUrl,
                                                cardWidth = cardWidth,
                                                isSelectionMode = batchSelection?.isSelectionMode == true,
                                                isSelected = batchSelection?.isSelected(albumRef.id) == true,
                                                onClick = {
                                                    if (batchSelection?.isSelectionMode == true) {
                                                        batchSelection.toggle(albumRef)
                                                    } else {
                                                        onAlbumClick(item.id, item.title, item.artworkUrl, item.author)
                                                    }
                                                },
                                                onLongClick = toggleAlbum,
                                                modifier = Modifier.alpha(if (isAvailable) 1f else 0.45f),
                                                dragModifier =
                                                    Modifier.desktopCollectionDragSource(
                                                        ref = albumRef,
                                                        artworkUrl = item.artworkUrl,
                                                        subtitle = item.author,
                                                        enabled = isAvailable,
                                                        onLongPressActivate = toggleAlbum,
                                                    ),
                                            )
                                        }

                                        is SearchResult.Artist -> {
                                            val isAvailable =
                                                !uiState.isOffline || item.id in libraryState.offlineArtistIds
                                            ArtistCircle(
                                                name = item.name,
                                                artworkUrl = item.artworkUrl,
                                                onClick = { if (isAvailable) onArtistClick(item.id) },
                                                size = cardWidth,
                                                modifier = Modifier.alpha(if (isAvailable) 1f else 0.45f),
                                            )
                                        }

                                        is SearchResult.Song -> {
                                            val isDownloaded = isTrackDownloaded(item.track)
                                            val isPlayable = !uiState.isOffline || isDownloaded
                                            TrackRow(
                                                track = item.track,
                                                onClick = {
                                                    if (isPlayable) {
                                                        queueViewModel.playTrack(item.track)
                                                    }
                                                },
                                                onMoreClick = { interaction.openContextMenu(item.track) },
                                                modifier = Modifier.width(280.dp).alpha(if (isPlayable) 1f else 0.45f),
                                            )
                                        }

                                        is SearchResult.Playlist -> {
                                            val isAvailable =
                                                !uiState.isOffline || item.id in libraryState.offlineRemotePlaylistIds
                                            val plRef = SelectedPlaylistRef.fromRemote(item)
                                            val batchSelection = LocalPlaylistBatchSelection.current
                                            val togglePl = batchSelection?.let { { it.toggle(plRef) } }
                                            AlbumCard(
                                                title = item.title,
                                                subtitle = item.author,
                                                artworkUrl = item.artworkUrl,
                                                cardWidth = cardWidth,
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
                                                onLongClick = togglePl,
                                                modifier = Modifier.alpha(if (isAvailable) 1f else 0.45f),
                                                dragModifier =
                                                    Modifier.desktopCollectionDragSource(
                                                        ref = plRef,
                                                        artworkUrl = item.artworkUrl,
                                                        subtitle = item.author,
                                                        enabled = isAvailable,
                                                        onLongPressActivate = togglePl,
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
        }
    }
}
