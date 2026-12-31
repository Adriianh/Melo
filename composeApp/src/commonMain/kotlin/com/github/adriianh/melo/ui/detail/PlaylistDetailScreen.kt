@file:Suppress("ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.MergeSourcePlaylist
import com.github.adriianh.core.domain.model.PlaySource
import com.github.adriianh.core.domain.model.PlaylistAccent
import com.github.adriianh.core.domain.model.PlaylistCoverMode
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.model.PlaylistTrackEntry
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.currentStatsDate
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_back
import com.github.adriianh.melo.resources.a11y_clear_selection
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.common_action_undo
import com.github.adriianh.melo.resources.common_action_you
import com.github.adriianh.melo.resources.detail_my_playlist
import com.github.adriianh.melo.resources.detail_offline_empty_title
import com.github.adriianh.melo.resources.detail_playlist_offline_empty_message
import com.github.adriianh.melo.resources.detail_snackbar_removed_from_playlist
import com.github.adriianh.melo.resources.detail_type_playlist
import com.github.adriianh.melo.resources.merge_review_appended_snackbar
import com.github.adriianh.melo.resources.merge_review_created_snackbar
import com.github.adriianh.melo.resources.merge_review_skipped_local_suffix
import com.github.adriianh.melo.resources.playlist_remove_selected_confirm
import com.github.adriianh.melo.resources.playlist_remove_selected_message
import com.github.adriianh.melo.resources.playlist_remove_selected_title
import com.github.adriianh.melo.resources.playlist_track_count
import com.github.adriianh.melo.resources.selection_count
import com.github.adriianh.melo.shortcuts.RegisterRefreshTarget
import com.github.adriianh.melo.ui.LocalSelectionMode
import com.github.adriianh.melo.ui.components.controls.MeloRefreshContainer
import com.github.adriianh.melo.ui.components.drag.BindBatchSelectionForDrag
import com.github.adriianh.melo.ui.components.feedback.LocalBannerTopInset
import com.github.adriianh.melo.ui.components.feedback.MeloEmptyState
import com.github.adriianh.melo.ui.components.feedback.MeloErrorState
import com.github.adriianh.melo.ui.components.track.BatchSelectionBottomBar
import com.github.adriianh.melo.ui.components.track.TrackInteractionContextMenu
import com.github.adriianh.melo.ui.components.track.rememberTrackInteraction
import com.github.adriianh.melo.ui.detail.components.DeletePlaylistDialog
import com.github.adriianh.melo.ui.detail.components.PlaylistHeaderCard
import com.github.adriianh.melo.ui.detail.components.PlaylistTopBarActions
import com.github.adriianh.melo.ui.detail.components.RenamePlaylistDialog
import com.github.adriianh.melo.ui.detail.components.ReorderablePlaylistTrackItem
import com.github.adriianh.melo.ui.detail.components.detailTrackItems
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.library.LibraryViewModel
import com.github.adriianh.melo.ui.library.components.PlaylistLocalOnlyDeleteDialog
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.ui.playlist.editor.PlaylistEditorTarget
import com.github.adriianh.melo.ui.playlist.merge.MergeReviewDialog
import com.github.adriianh.melo.ui.playlist.merge.MergeReviewViewModel
import com.github.adriianh.melo.ui.playlist.suggestions.EmptyPlaylistSuggestionsSection
import com.github.adriianh.melo.ui.playlist.suggestions.PlaylistSuggestionsCollapsibleSection
import com.github.adriianh.melo.ui.playlist.suggestions.PlaylistSuggestionsSidePanel
import com.github.adriianh.melo.ui.playlist.suggestions.PlaylistSuggestionsViewModel
import com.github.adriianh.melo.ui.share.LocalOnOpenShare
import com.github.adriianh.melo.ui.share.ShareDialogRequest
import com.github.adriianh.melo.ui.stats.EntityStatsStrip
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.buildPlaylistShareUrl
import com.github.adriianh.melo.util.formatCollectionDuration
import com.github.adriianh.melo.util.getPlatform
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    onBack: () -> Unit,
    onArtistClick: (String) -> Unit = {},
    onAlbumClick: (String) -> Unit = {},
    onAlbumWithArtistClick: (album: String, artist: String) -> Unit = { album, _ -> onAlbumClick(album) },
    onEditPlaylist: ((PlaylistEditorTarget) -> Unit)? = null,
    onViewStats: ((playlistId: String, title: String, artwork: String?) -> Unit)? = null,
    initialTitle: String = "",
    initialArtwork: String? = null,
    initialAuthor: String = "",
    initialSelectedTrackIds: Set<String> = emptySet(),
    bottomPadding: PaddingValues = PaddingValues(0.dp),
    viewModel: EntityDetailViewModel = koinViewModel(),
    queueViewModel: QueueViewModel = koinViewModel(),
    playerViewModel: PlayerViewModel = koinViewModel(),
    libraryViewModel: LibraryViewModel = koinViewModel(),
    suggestionsViewModel: PlaylistSuggestionsViewModel = koinViewModel(),
    mergeReviewViewModel: MergeReviewViewModel = koinViewModel(),
) {
    val platform = remember { getPlatform() }
    val uiState by viewModel.uiState.collectAsState()
    val suggestionsState by suggestionsViewModel.uiState.collectAsState()
    val mergeState by mergeReviewViewModel.uiState.collectAsState()
    val reduceMotion = rememberPrefersReducedMotion()
    val isPlaying by remember(playerViewModel) {
        playerViewModel.stableUiState
            .map { it.isPlaying }
            .distinctUntilChanged()
    }.collectAsState(initial = playerViewModel.stableUiState.value.isPlaying)
    val accentPalette by playerViewModel.accentPalette.collectAsState()
    val libraryState by libraryViewModel.uiState.collectAsState()
    val queueState by queueViewModel.queueState.collectAsState()

    val interaction = rememberTrackInteraction(libraryViewModel, queueViewModel)
    val activeAccent = interaction.resolveActiveAccent(accentPalette.dominant)
    val accentColor = MaterialTheme.colorScheme.primary
    val isTrackLiked: (Track) -> Boolean = { track -> libraryState.isTrackLiked(track) }
    val isLikedMusicPlaylist = playlistId == "LM" || playlistId == "VLLM"
    val queuedTrackIds = interaction.rememberQueuedTrackIds()

    val isCustomPlaylist =
        remember(playlistId) {
            playlistId.startsWith("local:") ||
                playlistId.startsWith("custom:") ||
                (
                    playlistId.toLongOrNull() != null &&
                        !playlistId.startsWith(
                            "VL",
                        ) &&
                        !playlistId.startsWith("PL") &&
                        !playlistId.startsWith("RD")
                )
        }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRemoveSelectedDialog by remember { mutableStateOf(false) }
    var selectedTrackIds by remember { mutableStateOf(setOf<String>()) }
    var appliedInitialSelection by remember(playlistId, initialSelectedTrackIds) { mutableStateOf(false) }
    val isSelectionMode = selectedTrackIds.isNotEmpty()

    val selectionModeState = LocalSelectionMode.current
    LaunchedEffect(isSelectionMode) {
        selectionModeState.value = isSelectionMode
    }
    DisposableEffect(Unit) {
        onDispose {
            selectionModeState.value = false
        }
    }

    LaunchedEffect(playlistId) {
        viewModel.loadPlaylist(playlistId, initialTitle, initialArtwork, initialAuthor)
    }

    val canRefresh = !isCustomPlaylist
    RegisterRefreshTarget(enabled = canRefresh && !isSelectionMode, onRefresh = viewModel::refresh)

    val playlist =
        (uiState.entity as? SearchResult.Playlist)?.takeIf {
            it.id == playlistId ||
                it.id == "local:$playlistId" ||
                it.id.removePrefix("local:") == playlistId.removePrefix("local:")
        }
    val songs = remember(playlist) { playlist?.songs.orEmpty() }
    LaunchedEffect(songs, initialSelectedTrackIds, appliedInitialSelection) {
        if (!appliedInitialSelection && initialSelectedTrackIds.isNotEmpty() && songs.isNotEmpty()) {
            val matchingIds = songs.map { it.id }.toSet().intersect(initialSelectedTrackIds)
            if (matchingIds.isNotEmpty()) {
                selectedTrackIds = matchingIds
            }
            appliedInitialSelection = true
        }
    }
    val selectedTracks =
        remember(songs, selectedTrackIds) {
            if (selectedTrackIds.isEmpty()) emptyList() else songs.filter { it.id in selectedTrackIds }
        }
    BindBatchSelectionForDrag(
        selectedTracks = selectedTracks,
        onClearSelection = { selectedTrackIds = emptySet() },
    )
    val fallbackTitle =
        stringResource(
            if (isCustomPlaylist) Res.string.detail_my_playlist else Res.string.detail_type_playlist,
        )
    val effectiveTitle =
        remember(playlist, initialTitle, fallbackTitle) {
            playlist?.title?.takeIf { it.isNotBlank() }
                ?: initialTitle.takeIf { it.isNotBlank() }
                ?: fallbackTitle
        }

    val localIdLong =
        remember(playlistId) {
            playlistId.removePrefix("local:").removePrefix("custom:").toLongOrNull()
        }
    val localPlaylistMeta =
        remember(localIdLong, libraryState.customPlaylists) {
            localIdLong?.let { id -> libraryState.customPlaylists.firstOrNull { it.id == id } }
        }
    val canEditPlaylist =
        remember(isCustomPlaylist, playlist) {
            isCustomPlaylist || (playlist?.isEditable == true && playlist.id != "LM")
        }
    val currentPlaylistTags = remember(localPlaylistMeta) { localPlaylistMeta?.tags.orEmpty() }

    val isPlaylistLoaded = !uiState.isLoading && playlist != null

    LaunchedEffect(playlistId, isCustomPlaylist, currentPlaylistTags, songs, canEditPlaylist, isPlaylistLoaded) {
        if (canEditPlaylist && isPlaylistLoaded) {
            suggestionsViewModel.bindPlaylist(
                playlistId = playlistId,
                isLocal = isCustomPlaylist,
                tags = currentPlaylistTags,
                tracks = songs,
            )
        }
    }

    val canonicalPlaylistId =
        remember(isCustomPlaylist, localIdLong, playlistId) {
            if (isCustomPlaylist && localIdLong != null) "local:$localIdLong" else playlistId
        }

    val openMergeReview = {
        val initialSource =
            MergeSourcePlaylist(
                id = canonicalPlaylistId,
                name = effectiveTitle,
                isLocal = isCustomPlaylist,
                localPlaylistId = localIdLong,
                isEditable = canEditPlaylist,
                colorIndex = 0,
                tags = currentPlaylistTags,
                entries =
                    songs.mapIndexed { idx, track ->
                        PlaylistTrackEntry(track = track, addedAt = (songs.size - idx).toLong())
                    },
            )
        mergeReviewViewModel.openWithSources(
            initialSources = listOf(initialSource),
            canCreateRemote = libraryState.isLoggedIn,
        )
    }

    val createdSnackbarTemplate = stringResource(Res.string.merge_review_created_snackbar, "__NAME__", 0)
    val appendedSnackbarTemplate = stringResource(Res.string.merge_review_appended_snackbar, 0, "__NAME__")
    val skippedSuffixTemplate = stringResource(Res.string.merge_review_skipped_local_suffix, 0)
    val undoLabel = stringResource(Res.string.common_action_undo)

    MergeReviewDialog(
        state = mergeState,
        availableLocalPlaylists = libraryState.customPlaylists,
        availableRemotePlaylists = libraryState.playlists,
        reduceMotion = reduceMotion,
        viewModel = mergeReviewViewModel,
        onCreated = { result, createdName ->
            val baseMsg =
                createdSnackbarTemplate
                    .replace("__NAME__", createdName)
                    .replace("0", result.addedCount.toString())
            val msg =
                if (result.skippedLocalOnlyCount > 0) {
                    baseMsg + skippedSuffixTemplate.replace("0", result.skippedLocalOnlyCount.toString())
                } else {
                    baseMsg
                }
            interaction.snackbar.show(
                msg = msg,
                vector = Icons.Default.Check,
                action = result.undoAction?.let { undoLabel },
                actionColor = activeAccent,
                onAction = result.undoAction?.let { action -> { mergeReviewViewModel.undoMerge(action) } },
            )
        },
        onAppended = { result, targetName ->
            val baseMsg =
                appendedSnackbarTemplate
                    .replace("__NAME__", targetName)
                    .replace("0", result.addedCount.toString())
            val msg =
                if (result.skippedLocalOnlyCount > 0) {
                    baseMsg + skippedSuffixTemplate.replace("0", result.skippedLocalOnlyCount.toString())
                } else {
                    baseMsg
                }
            interaction.snackbar.show(
                msg = msg,
                vector = Icons.Default.Check,
                action = result.undoAction?.let { undoLabel },
                actionColor = activeAccent,
                onAction = result.undoAction?.let { action -> { mergeReviewViewModel.undoMerge(action) } },
            )
        },
    )

    if (showRenameDialog) {
        RenamePlaylistDialog(
            currentName = effectiveTitle,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                viewModel.renameLocalPlaylist(newName)
                showRenameDialog = false
            },
        )
    }

    if (showDeleteDialog) {
        DeletePlaylistDialog(
            playlistName = effectiveTitle,
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteLocalPlaylist(onBack)
            },
        )
    }

    if (uiState.showLocalOnlyDeleteConfirm) {
        PlaylistLocalOnlyDeleteDialog(
            playlistName = effectiveTitle,
            onDismiss = viewModel::dismissLocalOnlyDelete,
            onConfirm = { viewModel.confirmLocalOnlyDelete(onBack) },
        )
    }

    TrackInteractionContextMenu(
        interaction = interaction,
        libraryState = libraryState,
        activeAccent = activeAccent,
        onArtistClick = onArtistClick,
        onAlbumClick = onAlbumClick,
        onAlbumWithArtistClick = onAlbumWithArtistClick,
        onSelectTrack = { track -> selectedTrackIds = selectedTrackIds + track.id },
        onRemoveFromPlaylist =
            if (isCustomPlaylist) {
                { track ->
                    viewModel.removeTrackFromLocalPlaylist(track.id)
                    interaction.snackbar.show(
                        msg = UiText.Resource(Res.string.detail_snackbar_removed_from_playlist),
                        vector = Icons.Default.DeleteOutline,
                        action = UiText.Resource(Res.string.common_action_undo),
                        actionColor = activeAccent,
                        onAction = {
                            val playlistIdLong =
                                playlistId.removePrefix("local:").removePrefix("custom:").toLongOrNull()
                            if (playlistIdLong != null) {
                                libraryViewModel.addTrackToPlaylist(playlistIdLong, track)
                            }
                        },
                    )
                }
            } else {
                null
            },
    )

    var isExpandedLayout by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                modifier = Modifier.padding(top = LocalBannerTopInset.current),
                title = {
                    Text(
                        if (isSelectionMode) {
                            pluralStringResource(
                                Res.plurals.selection_count,
                                selectedTrackIds.size,
                                selectedTrackIds.size,
                            )
                        } else {
                            effectiveTitle
                        },
                        style = MeloType.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (isSelectionMode) {
                        IconButton(onClick = { selectedTrackIds = emptySet() }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(Res.string.a11y_clear_selection),
                                tint = MeloColors.textPrimary,
                            )
                        }
                    } else {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.a11y_back),
                                tint = MeloColors.textPrimary,
                            )
                        }
                    }
                },
                actions = {
                    PlaylistTopBarActions(
                        isSelectionMode = isSelectionMode,
                        selectedCount = selectedTrackIds.size,
                        totalCount = songs.size,
                        isCustomPlaylist = isCustomPlaylist,
                        accentColor = accentColor,
                        onToggleSelectAll = {
                            selectedTrackIds =
                                if (selectedTrackIds.size == songs.size) {
                                    emptySet()
                                } else {
                                    songs.map { it.id }.toSet()
                                }
                        },
                        onRenameRequest = {
                            val localIdLong =
                                playlistId.removePrefix("local:").removePrefix("custom:").toLongOrNull()
                            val localMatch =
                                localIdLong?.let { id ->
                                    libraryState.customPlaylists.firstOrNull { it.id == id }
                                }
                            if (onEditPlaylist != null && localMatch != null) {
                                onEditPlaylist(PlaylistEditorTarget.EditLocal(localMatch))
                            } else {
                                showRenameDialog = true
                            }
                        },
                        onDeleteRequest = { showDeleteDialog = true },
                        onAddAllToPlaylist = {
                            if (mergeState.reviewBeforeMerging) {
                                openMergeReview()
                            } else {
                                interaction.openAddToPlaylist(songs)
                            }
                        },
                        onMergeDirectRequest = { interaction.openAddToPlaylist(songs) },
                        showSuggestionsToggle = canEditPlaylist && isExpandedLayout && songs.isNotEmpty(),
                        isSuggestionsOpen = suggestionsState.isSidePanelOpen,
                        onToggleSuggestions = suggestionsViewModel::toggleSidePanel,
                        showRefreshButton = canRefresh && platform.type == PlatformType.DESKTOP,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = viewModel::refresh,
                        onShare =
                            LocalOnOpenShare.current?.let { openShare ->
                                {
                                    val art =
                                        playlist?.artworkUrl?.takeIf { it.isNotBlank() }
                                            ?: initialArtwork?.takeIf { it.isNotBlank() }
                                            ?: songs.firstOrNull()?.artworkUrl
                                    openShare(
                                        ShareDialogRequest.Entity(
                                            tab = RankingTab.PLAYLISTS,
                                            entityId = canonicalPlaylistId,
                                            title = effectiveTitle,
                                            subtitle = "",
                                            artworkUrl = art,
                                            period = StatsPeriod.Year(currentStatsDate().year),
                                            totalPlaylistTracks = songs.size.takeIf { it > 0 },
                                            publicUrl =
                                                buildPlaylistShareUrl(
                                                    id = canonicalPlaylistId,
                                                    remoteId = localPlaylistMeta?.remoteId,
                                                ),
                                            preferLinkTab = true,
                                        ),
                                    )
                                }
                            },
                        onViewStats =
                            onViewStats?.let { handler ->
                                {
                                    val art =
                                        playlist?.artworkUrl?.takeIf { it.isNotBlank() }
                                            ?: initialArtwork?.takeIf { it.isNotBlank() }
                                            ?: songs.firstOrNull()?.artworkUrl
                                    handler(canonicalPlaylistId, effectiveTitle, art)
                                }
                            },
                        onStartSelection = {
                            if (songs.isNotEmpty()) selectedTrackIds = setOf(songs.first().id)
                        },
                    )
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MeloColors.textPrimary,
                    ),
            )
        },
    ) { paddingValues ->
        if (uiState.isLoading && songs.isEmpty() && initialTitle.isBlank() && initialArtwork == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = accentColor)
            }
        } else if (uiState.error != null && songs.isEmpty() && initialTitle.isBlank()) {
            if (uiState.isOffline) {
                MeloEmptyState(
                    icon = Icons.Default.CloudOff,
                    title = stringResource(Res.string.detail_offline_empty_title),
                    message = stringResource(Res.string.detail_playlist_offline_empty_message),
                    modifier = Modifier.padding(paddingValues),
                )
            } else {
                MeloErrorState(
                    error = uiState.error,
                    onRetry = {
                        viewModel.loadPlaylist(
                            playlistId,
                            initialTitle,
                            initialArtwork,
                            initialAuthor,
                        )
                    },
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
                val totalDurationMs = remember(songs) { songs.sumOf { it.durationMs } }
                val totalDurationFormatted =
                    remember(totalDurationMs) {
                        formatCollectionDuration(totalDurationMs)
                    }

                val isGenericAuthor = { s: String? ->
                    val c = s?.trim()?.lowercase() ?: ""
                    c.isBlank() ||
                        c == "unknown" ||
                        c == "desconocido" ||
                        c == "playlist" ||
                        c == "lista de reproducción" ||
                        c == "lista de reproduccion" ||
                        c == "álbum" ||
                        c == "album" ||
                        c == "youtube music"
                }

                val youLabel = stringResource(Res.string.common_action_you)
                val authorText =
                    playlist?.author?.takeIf { !isGenericAuthor(it) }
                        ?: initialAuthor.takeIf { !isGenericAuthor(it) }
                        ?: if (isCustomPlaylist) {
                            youLabel
                        } else {
                            playlist?.author?.takeIf { it.isNotBlank() }
                                ?: initialAuthor.takeIf { it.isNotBlank() } ?: "YouTube Music"
                        }
                val metaParts =
                    listOfNotNull(
                        pluralStringResource(Res.plurals.playlist_track_count, songs.size, songs.size),
                        totalDurationFormatted.takeIf { it.isNotBlank() && songs.isNotEmpty() },
                    ).joinToString(" · ")

                val effectiveArtwork =
                    playlist?.artworkUrl?.takeIf { it.isNotBlank() }
                        ?: initialArtwork?.takeIf { it.isNotBlank() }
                        ?: songs.firstOrNull()?.artworkUrl?.takeIf { it.isNotBlank() }

                val lazyListState = rememberLazyListState()
                val reorderState =
                    rememberReorderableLazyListState(lazyListState) { from, to ->
                        val fromIndex = songs.indexOfFirst { "custom_pl_${it.id}" == from.key }
                        val toIndex = songs.indexOfFirst { "custom_pl_${it.id}" == to.key }
                        if (fromIndex != -1 && toIndex != -1 && fromIndex != toIndex) {
                            viewModel.moveLocalPlaylistTrack(fromIndex, toIndex)
                        }
                    }

                val isTrackDownloaded: (Track) -> Boolean =
                    remember(uiState.downloadedTrackIds) {
                        { track ->
                            track.id in uiState.downloadedTrackIds ||
                                track.id.removePrefix("piped:") in uiState.downloadedTrackIds ||
                                (track.sourceId != null && track.sourceId in uiState.downloadedTrackIds)
                        }
                    }

                val playableTracks =
                    remember(songs, uiState.downloadedTrackIds, uiState.isOffline) {
                        if (uiState.isOffline) {
                            songs.filter { isTrackDownloaded(it) }
                        } else {
                            songs
                        }
                    }

                BoxWithConstraints(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                ) {
                    val expanded = maxWidth >= 840.dp
                    LaunchedEffect(expanded) { isExpandedLayout = expanded }

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MeloRefreshContainer(
                            isRefreshing = uiState.isRefreshing,
                            onRefresh = viewModel::refresh,
                            enabled = canRefresh && !isSelectionMode,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                        ) {
                            LazyColumn(
                                state = lazyListState,
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                contentPadding = PaddingValues(bottom = 32.dp + bottomPadding.calculateBottomPadding()),
                            ) {
                                item {
                                    val effectiveDescription =
                                        localPlaylistMeta?.description?.takeIf { it.isNotBlank() }
                                            ?: playlist?.description?.takeIf { it.isNotBlank() }
                                    val headerArtworks =
                                        if (isCustomPlaylist) {
                                            localPlaylistMeta?.artworks
                                                ?: songs.mapNotNull { it.artworkUrl }
                                        } else {
                                            listOfNotNull(effectiveArtwork)
                                        }
                                    PlaylistHeaderCard(
                                        title = effectiveTitle,
                                        author = authorText,
                                        description = effectiveDescription,
                                        tags = currentPlaylistTags,
                                        metadataText = metaParts,
                                        artworks = headerArtworks,
                                        coverMode = localPlaylistMeta?.coverMode ?: PlaylistCoverMode.AUTO,
                                        coverUri = localPlaylistMeta?.coverUri,
                                        playlistAccent = localPlaylistMeta?.accent ?: PlaylistAccent.Auto,
                                        playlistIcon = localPlaylistMeta?.icon,
                                        accentColor = accentColor,
                                        isExpanded = expanded,
                                        hasTracks = playableTracks.isNotEmpty(),
                                        isSaved = uiState.isSaved,
                                        isDownloaded = uiState.isDownloaded,
                                        isDownloading = uiState.isDownloading,
                                        onPlayClick = {
                                            if (playableTracks.isNotEmpty()) {
                                                queueViewModel.playTracks(
                                                    tracks = playableTracks,
                                                    startIndex = 0,
                                                    source = PlaySource.PLAYLIST,
                                                    sourceId = canonicalPlaylistId,
                                                    sourceName = effectiveTitle,
                                                )
                                            }
                                        },
                                        onShuffleClick = {
                                            if (playableTracks.isNotEmpty()) {
                                                queueViewModel.playShuffled(
                                                    tracks = playableTracks,
                                                    source = PlaySource.PLAYLIST,
                                                    sourceId = canonicalPlaylistId,
                                                    sourceName = effectiveTitle,
                                                )
                                            }
                                        },
                                        onAddToQueue = {
                                            if (playableTracks.isNotEmpty()) {
                                                queueViewModel.addAllToQueue(playableTracks)
                                            }
                                        },
                                        onDownloadClick =
                                            if (!uiState.isOffline && songs.isNotEmpty()) {
                                                viewModel::toggleDownload
                                            } else {
                                                null
                                            },
                                        onToggleSave = if (isCustomPlaylist) null else viewModel::toggleSave,
                                        onAuthorClick =
                                            if (isCustomPlaylist || authorText.equals(youLabel, ignoreCase = true)) {
                                                null
                                            } else {
                                                { onArtistClick(authorText) }
                                            },
                                        onEditClick =
                                            if (onEditPlaylist != null && localPlaylistMeta != null) {
                                                { onEditPlaylist(PlaylistEditorTarget.EditLocal(localPlaylistMeta)) }
                                            } else if (onEditPlaylist != null && playlist != null && canEditPlaylist) {
                                                {
                                                    onEditPlaylist(
                                                        PlaylistEditorTarget.EditRemote(playlist, PlaylistIdentity()),
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                    )
                                }

                                if (onViewStats != null && canonicalPlaylistId.isNotBlank()) {
                                    item(key = "playlist_stats_strip") {
                                        EntityStatsStrip(
                                            tab = RankingTab.PLAYLISTS,
                                            entityId = canonicalPlaylistId,
                                            accentColor = accentColor,
                                            onClick = {
                                                onViewStats(canonicalPlaylistId, effectiveTitle, effectiveArtwork)
                                            },
                                        )
                                    }
                                }

                                if (songs.isNotEmpty()) {
                                    if (isCustomPlaylist) {
                                        itemsIndexed(
                                            songs,
                                            key = { _, song -> "custom_pl_${song.id}" },
                                        ) { index, song ->
                                            ReorderablePlaylistTrackItem(
                                                song = song,
                                                index = index,
                                                reorderState = reorderState,
                                                isSelectionMode = isSelectionMode,
                                                isSelected = song.id in selectedTrackIds,
                                                isCurrent = queueState.currentTrack?.id == song.id,
                                                isPlaying = queueState.currentTrack?.id == song.id && isPlaying,
                                                isDownloaded = isTrackDownloaded(song),
                                                isDownloading =
                                                    song.id in uiState.activeDownloadsMap ||
                                                        song.id.removePrefix("piped:") in uiState.activeDownloadsMap,
                                                downloadProgress =
                                                    uiState.activeDownloadsMap[song.id]
                                                        ?: uiState.activeDownloadsMap[song.id.removePrefix("piped:")]
                                                        ?: 0f,
                                                isEnabled = !uiState.isOffline || isTrackDownloaded(song),
                                                itemKey = "custom_pl_${song.id}",
                                                accentColor = accentColor,
                                                activeAccent = activeAccent,
                                                onSelectionToggle = {
                                                    selectedTrackIds =
                                                        if (song.id in selectedTrackIds) {
                                                            selectedTrackIds - song.id
                                                        } else {
                                                            selectedTrackIds + song.id
                                                        }
                                                },
                                                onLongPress = {
                                                    if (!isSelectionMode) selectedTrackIds = setOf(song.id)
                                                },
                                                onPlay = {
                                                    queueViewModel.playTracks(
                                                        tracks = songs,
                                                        startIndex = index,
                                                        source = PlaySource.PLAYLIST,
                                                        sourceId = canonicalPlaylistId,
                                                        sourceName = effectiveTitle,
                                                    )
                                                },
                                                onMoreClick =
                                                    if (isSelectionMode) {
                                                        null
                                                    } else {
                                                        { interaction.openContextMenu(song) }
                                                    },
                                                onSwipeLeft = {
                                                    interaction.showAddedToQueueSnackbar(song, activeAccent)
                                                },
                                                isQueued = song.id in queuedTrackIds,
                                                onRemoveFromQueue = {
                                                    interaction.showRemovedFromQueueSnackbar(song, activeAccent)
                                                },
                                                onSwipeRight = {
                                                    interaction.showToggledLikeSnackbar(
                                                        song,
                                                        isTrackLiked(song),
                                                        activeAccent,
                                                    )
                                                },
                                                isLiked = isTrackLiked(song),
                                                onToggleLike = {
                                                    interaction.showToggledLikeSnackbar(
                                                        song,
                                                        isTrackLiked(song),
                                                        activeAccent,
                                                    )
                                                },
                                                swipeRightIcon =
                                                    if (
                                                        isTrackLiked(song)
                                                    ) {
                                                        Icons.Default.HeartBroken
                                                    } else {
                                                        Icons.Default.Favorite
                                                    },
                                            )
                                        }
                                    } else {
                                        detailTrackItems(
                                            tracks = songs,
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
                                            likeOriginOf =
                                                if (isLikedMusicPlaylist) {
                                                    { song -> libraryState.likeOriginOf(song) }
                                                } else {
                                                    null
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
                                            isSelectionMode = isSelectionMode,
                                            selectedTrackIds = selectedTrackIds,
                                            onTrackLongClick = { song ->
                                                if (!isSelectionMode) {
                                                    selectedTrackIds = setOf(song.id)
                                                }
                                            },
                                            onToggleSelectTrack = { song ->
                                                selectedTrackIds =
                                                    if (song.id in selectedTrackIds) {
                                                        selectedTrackIds - song.id
                                                    } else {
                                                        selectedTrackIds + song.id
                                                    }
                                            },
                                            onTrackClick = { _, song ->
                                                val trackIndex = playableTracks.indexOfFirst { it.id == song.id }
                                                if (trackIndex != -1) {
                                                    queueViewModel.playTracks(
                                                        tracks = playableTracks,
                                                        startIndex = trackIndex,
                                                        source = PlaySource.PLAYLIST,
                                                        sourceId = canonicalPlaylistId,
                                                        sourceName = effectiveTitle,
                                                    )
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
                                            onRemoveFromQueue = {
                                                interaction.showRemovedFromQueueSnackbar(it, activeAccent)
                                            },
                                            accentColor = accentColor,
                                            keyPrefix = "playlist",
                                        )
                                    }
                                } else if (uiState.isLoading || (playlist == null && uiState.error == null)) {
                                    items(6) {
                                        Box(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(56.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(MeloColors.surface2.copy(alpha = 0.5f)),
                                        )
                                    }
                                } else if (uiState.isOffline && songs.isEmpty()) {
                                    item {
                                        MeloEmptyState(
                                            icon = Icons.Default.CloudOff,
                                            title = stringResource(Res.string.detail_offline_empty_title),
                                            message = stringResource(Res.string.detail_playlist_offline_empty_message),
                                            modifier = Modifier.padding(vertical = 32.dp),
                                        )
                                    }
                                } else if (canEditPlaylist && isPlaylistLoaded && songs.isEmpty()) {
                                    item(key = "empty_playlist_suggestions") {
                                        EmptyPlaylistSuggestionsSection(
                                            state = suggestionsState,
                                            playingTrackId = if (isPlaying) queueState.currentTrack?.id else null,
                                            onSelectSeed = suggestionsViewModel::selectSeed,
                                            onRefresh = suggestionsViewModel::refresh,
                                            onPreviewTrack = { track -> queueViewModel.playTracks(listOf(track), 0) },
                                            onAddSuggestion = suggestionsViewModel::addSuggestion,
                                            onUndoAdd = suggestionsViewModel::undoAdd,
                                            onDismissSuggestion = suggestionsViewModel::dismissSuggestion,
                                        )
                                    }
                                }

                                if (canEditPlaylist && songs.isNotEmpty() && !expanded) {
                                    item(key = "compact_playlist_suggestions") {
                                        PlaylistSuggestionsCollapsibleSection(
                                            state = suggestionsState,
                                            playingTrackId = if (isPlaying) queueState.currentTrack?.id else null,
                                            onToggleExpanded = suggestionsViewModel::toggleCompactSection,
                                            onRefresh = suggestionsViewModel::refresh,
                                            onPreviewTrack = { track -> queueViewModel.playTracks(listOf(track), 0) },
                                            onAddSuggestion = suggestionsViewModel::addSuggestion,
                                            onUndoAdd = suggestionsViewModel::undoAdd,
                                            onDismissSuggestion = suggestionsViewModel::dismissSuggestion,
                                        )
                                    }
                                }
                            }
                        }

                        if (canEditPlaylist && songs.isNotEmpty() && expanded) {
                            AnimatedVisibility(
                                visible = suggestionsState.isSidePanelOpen,
                                enter =
                                    if (reduceMotion) {
                                        fadeIn()
                                    } else {
                                        expandHorizontally(
                                            expandFrom = Alignment.End,
                                            animationSpec = MeloMotion.medium(),
                                        ) + fadeIn(animationSpec = MeloMotion.fast())
                                    },
                                exit =
                                    if (reduceMotion) {
                                        fadeOut()
                                    } else {
                                        shrinkHorizontally(
                                            shrinkTowards = Alignment.End,
                                            animationSpec = MeloMotion.medium(),
                                        ) + fadeOut(animationSpec = MeloMotion.fast())
                                    },
                                modifier =
                                    Modifier
                                        .fillMaxHeight()
                                        .padding(end = 16.dp, bottom = 16.dp + bottomPadding.calculateBottomPadding()),
                            ) {
                                PlaylistSuggestionsSidePanel(
                                    state = suggestionsState,
                                    playingTrackId = if (isPlaying) queueState.currentTrack?.id else null,
                                    reduceMotion = reduceMotion,
                                    onRefresh = suggestionsViewModel::refresh,
                                    onClose = suggestionsViewModel::closeSidePanel,
                                    onPreviewTrack = { track -> queueViewModel.playTracks(listOf(track), 0) },
                                    onAddSuggestion = suggestionsViewModel::addSuggestion,
                                    onUndoAdd = suggestionsViewModel::undoAdd,
                                    onDismissSuggestion = suggestionsViewModel::dismissSuggestion,
                                )
                            }
                        }
                    }
                }

                BatchSelectionBottomBar(
                    isVisible = isSelectionMode,
                    selectedCount = selectedTrackIds.size,
                    totalCount = songs.size,
                    onClearSelection = { selectedTrackIds = emptySet() },
                    onSelectAllToggle = {
                        selectedTrackIds =
                            if (selectedTrackIds.size == songs.size) {
                                emptySet()
                            } else {
                                songs
                                    .map { it.id }
                                    .toSet()
                            }
                    },
                    onAddToPlaylist = {
                        val selTracks = songs.filter { it.id in selectedTrackIds }
                        interaction.openAddToPlaylist(selTracks)
                        selectedTrackIds = emptySet()
                    },
                    onAddToQueue = {
                        val selTracks = songs.filter { it.id in selectedTrackIds }
                        queueViewModel.addAllToQueue(selTracks)
                        interaction.snackbar.show(
                            msg =
                                if (selTracks.size ==
                                    1
                                ) {
                                    "1 canción añadida a la cola"
                                } else {
                                    "${selTracks.size} canciones añadidas a la cola"
                                },
                            actionColor = activeAccent,
                        )
                        selectedTrackIds = emptySet()
                    },
                    onDownload = {
                        val selTracks = songs.filter { it.id in selectedTrackIds }
                        selTracks.forEach { libraryViewModel.downloadTrack(it) }
                        interaction.snackbar.show(
                            msg = "Descargando ${selTracks.size} canciones...",
                            actionColor = activeAccent,
                        )
                        selectedTrackIds = emptySet()
                    },
                    onDeleteSelected =
                        if (isCustomPlaylist) {
                            { showRemoveSelectedDialog = true }
                        } else {
                            null
                        },
                    accentColor = accentColor,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )

                if (showRemoveSelectedDialog && selectedTrackIds.isNotEmpty()) {
                    val countToRemove = selectedTrackIds.size
                    AlertDialog(
                        onDismissRequest = { showRemoveSelectedDialog = false },
                        containerColor = MeloColors.modalSurface,
                        title = {
                            Text(
                                text = stringResource(Res.string.playlist_remove_selected_title),
                                style = MeloType.titleMedium,
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(Res.string.playlist_remove_selected_message, countToRemove),
                                style = MeloType.body,
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val selIds = selectedTrackIds.toList()
                                    selIds.forEach { viewModel.removeTrackFromLocalPlaylist(it) }
                                    selectedTrackIds = emptySet()
                                    showRemoveSelectedDialog = false
                                    interaction.snackbar.show(
                                        msg =
                                            if (selIds.size == 1) {
                                                "1 canción eliminada de la playlist"
                                            } else {
                                                "${selIds.size} canciones eliminadas de la playlist"
                                            },
                                        actionColor = activeAccent,
                                    )
                                },
                            ) {
                                Text(
                                    text = stringResource(Res.string.playlist_remove_selected_confirm),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showRemoveSelectedDialog = false }) {
                                Text(text = stringResource(Res.string.common_action_cancel))
                            }
                        },
                    )
                }
            }
        }
    }
}
