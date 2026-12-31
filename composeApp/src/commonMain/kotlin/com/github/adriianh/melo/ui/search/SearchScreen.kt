@file:Suppress("ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.search_placeholder_library
import com.github.adriianh.melo.shortcuts.LocalSearchFocusController
import com.github.adriianh.melo.shortcuts.RegisterRefreshTarget
import com.github.adriianh.melo.shortcuts.RegisterSearchFocusTarget
import com.github.adriianh.melo.ui.LocalSelectionMode
import com.github.adriianh.melo.ui.components.controls.LocalQueueSwipeContext
import com.github.adriianh.melo.ui.components.controls.MeloRefreshContainer
import com.github.adriianh.melo.ui.components.controls.MeloSearchBar
import com.github.adriianh.melo.ui.components.controls.MeloSearchBarRefreshButton
import com.github.adriianh.melo.ui.components.drag.BindBatchSelectionForDrag
import com.github.adriianh.melo.ui.components.feedback.LocalBannerTopInset
import com.github.adriianh.melo.ui.components.menu.EntityContextMenuHost
import com.github.adriianh.melo.ui.components.menu.LocalEntityContextMenu
import com.github.adriianh.melo.ui.components.menu.rememberEntityContextMenuState
import com.github.adriianh.melo.ui.components.track.BatchSelectionBottomBar
import com.github.adriianh.melo.ui.components.track.TrackInteractionContextMenu
import com.github.adriianh.melo.ui.components.track.rememberTrackInteraction
import com.github.adriianh.melo.ui.library.LibraryViewModel
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.search.components.CategoryBrowsingContent
import com.github.adriianh.melo.ui.search.components.ExploreContent
import com.github.adriianh.melo.ui.search.components.SearchFilterChipsRow
import com.github.adriianh.melo.ui.search.components.SearchOverlayWrapper
import com.github.adriianh.melo.ui.search.components.SearchResultsContent
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.getPlatform
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SearchScreen(
    onAlbumClick: (String) -> Unit = {},
    onAlbumWithArtistClick: (album: String, artist: String) -> Unit = { album, _ -> onAlbumClick(album) },
    onPlaylistClick: (String, String, String?, String) -> Unit = { _, _, _, _ -> },
    onArtistClick: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    showAccountButtonInSearchBar: Boolean = true,
    paddingValues: PaddingValues = PaddingValues(0.dp),
    viewModel: SearchViewModel = koinViewModel(),
    queueViewModel: QueueViewModel = koinViewModel(),
    libraryViewModel: LibraryViewModel = koinViewModel(),
) {
    val platform = remember { getPlatform() }
    val uiState by viewModel.uiState.collectAsState()
    val libraryState by libraryViewModel.uiState.collectAsState()
    val playerViewModel: PlayerViewModel = koinViewModel()
    val accentPalette by playerViewModel.accentPalette.collectAsState()

    val interaction = rememberTrackInteraction(libraryViewModel, queueViewModel)
    val activeAccent = interaction.resolveActiveAccent(accentPalette.dominant)
    val isTrackLiked: (Track) -> Boolean = { track -> libraryState.isTrackLiked(track) }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusController = LocalSearchFocusController.current
    val searchFocusRequester = remember { FocusRequester() }
    var isSearchActive by remember { mutableStateOf(false) }

    RegisterSearchFocusTarget(focusRequester = searchFocusRequester)
    LaunchedEffect(searchFocusController.pendingNavigateToSearchFocus) {
        if (searchFocusController.consumePendingNavigateToSearchFocus()) {
            withFrameNanos { }
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }
    var selectedTrackIds by remember { mutableStateOf(setOf<String>()) }
    val isSelectionMode = selectedTrackIds.isNotEmpty()
    RegisterRefreshTarget(enabled = !isSelectionMode, onRefresh = viewModel::refresh)

    val selectionModeState = LocalSelectionMode.current
    LaunchedEffect(isSelectionMode) {
        selectionModeState.value = isSelectionMode
    }
    DisposableEffect(Unit) {
        onDispose {
            selectionModeState.value = false
        }
    }

    val visibleSongs =
        remember(uiState) {
            when {
                uiState.isBrowsingCategory || uiState.browseCategoryResult != null -> {
                    uiState.browseCategoryResult
                        ?.sections
                        .orEmpty()
                        .flatMap { it.items }
                        .filterIsInstance<SearchResult.Song>()
                        .map { it.track }
                }

                uiState.selectedFilter == SearchFilterType.SONGS -> uiState.songResults
                uiState.query.isNotBlank() -> {
                    uiState.summarySections
                        .flatMap { it.items }
                        .filterIsInstance<SearchResult.Song>()
                        .map { it.track }
                        .distinctBy { it.id }
                }

                else -> {
                    val exploreSongs =
                        uiState.exploreSections
                            .flatMap { it.items }
                            .filterIsInstance<SearchResult.Song>()
                            .map { it.track }
                    (uiState.recentHistory + exploreSongs).distinctBy { it.id }
                }
            }
        }

    LaunchedEffect(uiState.query, uiState.selectedFilter, uiState.isBrowsingCategory) {
        selectedTrackIds = emptySet()
    }

    val entityMenuState = rememberEntityContextMenuState()

    TrackInteractionContextMenu(
        interaction = interaction,
        libraryState = libraryState,
        activeAccent = activeAccent,
        onArtistClick = onArtistClick,
        onAlbumClick = onAlbumClick,
        onAlbumWithArtistClick = onAlbumWithArtistClick,
        onSelectTrack = { track -> selectedTrackIds = selectedTrackIds + track.id },
    )

    EntityContextMenuHost(
        state = entityMenuState,
        queueViewModel = queueViewModel,
        interaction = interaction,
        onOpenAlbum = { album -> onAlbumClick(album.id) },
        onOpenPlaylist = { pl -> onPlaylistClick(pl.id, pl.title, pl.artworkUrl, pl.author) },
    )

    val shouldShowOverlay =
        isSearchActive &&
            (
                (uiState.query.isBlank() && uiState.recentSearches.isNotEmpty()) ||
                    (uiState.query.isNotBlank() && uiState.suggestions.isNotEmpty())
            )
    val density = LocalDensity.current
    val bannerTopInset = LocalBannerTopInset.current
    var searchBarHeightPx by remember { mutableIntStateOf(0) }
    val searchBarSpacerHeight =
        if (searchBarHeightPx > 0) with(density) { searchBarHeightPx.toDp() } else 72.dp

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(bannerTopInset + searchBarSpacerHeight))

            AnimatedVisibility(
                visible = uiState.query.isNotBlank(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                SearchFilterChipsRow(
                    selectedFilter = uiState.selectedFilter,
                    onFilterSelected = { filter ->
                        isSearchActive = false
                        focusManager.clearFocus()
                        viewModel.onFilterSelected(filter)
                    },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 6.dp),
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                val queueSwipeContext = interaction.rememberQueueSwipeContext(activeAccent)
                val toggleSelectTrack: (Track) -> Unit = { track ->
                    selectedTrackIds =
                        if (track.id in selectedTrackIds) {
                            selectedTrackIds - track.id
                        } else {
                            selectedTrackIds + track.id
                        }
                }
                val startTrackSelection: (Track) -> Unit = { track ->
                    if (!isSelectionMode) selectedTrackIds = setOf(track.id)
                }
                CompositionLocalProvider(
                    LocalQueueSwipeContext provides queueSwipeContext,
                    LocalEntityContextMenu provides entityMenuState,
                ) {
                    MeloRefreshContainer(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = viewModel::refresh,
                        enabled = !isSelectionMode && !shouldShowOverlay,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Crossfade(
                            targetState =
                                when {
                                    uiState.isBrowsingCategory || uiState.browseCategoryResult != null -> "category"
                                    uiState.query.isNotBlank() -> "results"
                                    else -> "explore"
                                },
                        ) { state ->
                            when (state) {
                                "category" ->
                                    CategoryBrowsingContent(
                                        uiState = uiState,
                                        paddingValues = paddingValues,
                                        onBack = viewModel::exitBrowsing,
                                        onAlbumClick = onAlbumClick,
                                        onArtistClick = onArtistClick,
                                        onPlaylistClick = onPlaylistClick,
                                        queueViewModel = queueViewModel,
                                        onMoreClick = { interaction.openContextMenu(it) },
                                        onSwipeLeft = { interaction.showAddedToQueueSnackbar(it, activeAccent) },
                                        isLiked = isTrackLiked,
                                        onSwipeRight = { track ->
                                            interaction.showToggledLikeSnackbar(
                                                track,
                                                isTrackLiked(track),
                                                activeAccent,
                                            )
                                        },
                                        isSelectionMode = isSelectionMode,
                                        selectedTrackIds = selectedTrackIds,
                                        onToggleSelectTrack = toggleSelectTrack,
                                        onTrackLongClick = startTrackSelection,
                                    )

                                "results" ->
                                    SearchResultsContent(
                                        uiState = uiState,
                                        paddingValues = paddingValues,
                                        onLoadMore = viewModel::loadMoreResults,
                                        onAlbumClick = onAlbumClick,
                                        onArtistClick = onArtistClick,
                                        onPlaylistClick = onPlaylistClick,
                                        queueViewModel = queueViewModel,
                                        onMoreClick = { interaction.openContextMenu(it) },
                                        onSwipeLeft = { interaction.showAddedToQueueSnackbar(it, activeAccent) },
                                        isLiked = isTrackLiked,
                                        onSwipeRight = { track ->
                                            interaction.showToggledLikeSnackbar(
                                                track,
                                                isTrackLiked(track),
                                                activeAccent,
                                            )
                                        },
                                        isSelectionMode = isSelectionMode,
                                        selectedTrackIds = selectedTrackIds,
                                        onToggleSelectTrack = toggleSelectTrack,
                                        onTrackLongClick = startTrackSelection,
                                    )

                                "explore" ->
                                    ExploreContent(
                                        uiState = uiState,
                                        paddingValues = paddingValues,
                                        onAlbumClick = onAlbumClick,
                                        onPlaylistClick = onPlaylistClick,
                                        onBrowseCategory = viewModel::browseCategory,
                                        queueViewModel = queueViewModel,
                                        onMoreClick = { interaction.openContextMenu(it) },
                                        isSelectionMode = isSelectionMode,
                                        selectedTrackIds = selectedTrackIds,
                                        onToggleSelectTrack = toggleSelectTrack,
                                        onTrackLongClick = startTrackSelection,
                                    )
                            }
                        }
                    }
                }

                BindBatchSelectionForDrag(
                    selectedTracks =
                        remember(visibleSongs, selectedTrackIds) {
                            if (selectedTrackIds.isEmpty()) {
                                emptyList()
                            } else {
                                visibleSongs.filter { it.id in selectedTrackIds }
                            }
                        },
                    onClearSelection = { selectedTrackIds = emptySet() },
                )

                BatchSelectionBottomBar(
                    isVisible = isSelectionMode,
                    selectedCount = selectedTrackIds.size,
                    totalCount = visibleSongs.size,
                    onClearSelection = { selectedTrackIds = emptySet() },
                    onSelectAllToggle = {
                        selectedTrackIds =
                            if (selectedTrackIds.size == visibleSongs.size) {
                                emptySet()
                            } else {
                                visibleSongs
                                    .map { it.id }
                                    .toSet()
                            }
                    },
                    onAddToPlaylist = {
                        val selTracks = visibleSongs.filter { it.id in selectedTrackIds }
                        interaction.openAddToPlaylist(selTracks)
                        selectedTrackIds = emptySet()
                    },
                    onAddToQueue = {
                        val selTracks = visibleSongs.filter { it.id in selectedTrackIds }
                        queueViewModel.addAllToQueue(selTracks)
                        interaction.snackbar.show(
                            msg =
                                if (selTracks.size == 1) {
                                    "1 canción añadida a la cola"
                                } else {
                                    "${selTracks.size} canciones añadidas a la cola"
                                },
                            actionColor = activeAccent,
                        )
                        selectedTrackIds = emptySet()
                    },
                    onDownload = {
                        val selTracks = visibleSongs.filter { it.id in selectedTrackIds }
                        selTracks.forEach { libraryViewModel.downloadTrack(it) }
                        interaction.snackbar.show(
                            msg = "Descargando ${selTracks.size} canciones...",
                            actionColor = activeAccent,
                        )
                        selectedTrackIds = emptySet()
                    },
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }

        AnimatedVisibility(
            visible = shouldShowOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                        ) {
                            isSearchActive = false
                            focusManager.clearFocus()
                        },
            )
        }

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = bannerTopInset),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .onSizeChanged { searchBarHeightPx = it.height },
            ) {
                MeloSearchBar(
                    query = uiState.query,
                    onQueryChange = { q ->
                        isSearchActive = true
                        viewModel.onQueryChange(q)
                    },
                    onSearch = { q ->
                        isSearchActive = false
                        focusManager.clearFocus()
                        viewModel.executeSearch(q)
                    },
                    onClear = {
                        isSearchActive = false
                        focusManager.clearFocus()
                        viewModel.clearQuery()
                    },
                    onOpenSettings = onOpenSettings,
                    showAccountButton = showAccountButtonInSearchBar,
                    focusRequester = searchFocusRequester,
                    onFocusChanged = { focused ->
                        if (focused) {
                            isSearchActive = true
                            if (uiState.query.isNotBlank()) {
                                viewModel.onQueryChange(uiState.query)
                            }
                        }
                    },
                    onDismissFocus = { isSearchActive = false },
                    placeholderText = stringResource(Res.string.search_placeholder_library),
                    trailingAction =
                        if (platform.type == PlatformType.DESKTOP) {
                            {
                                MeloSearchBarRefreshButton(
                                    isRefreshing = uiState.isRefreshing || uiState.isSearching,
                                    onRefresh = viewModel::refresh,
                                )
                            }
                        } else {
                            null
                        },
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }

            SearchOverlayWrapper(
                visible = shouldShowOverlay,
                query = uiState.query,
                suggestions = uiState.suggestions,
                recentSearches = uiState.recentSearches,
                onSelect = { selectedQuery ->
                    isSearchActive = false
                    focusManager.clearFocus()
                    viewModel.onSuggestionSelected(selectedQuery)
                },
                onDeleteRecentSearch = viewModel::deleteRecentSearch,
            )
        }
    }
}
