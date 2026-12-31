@file:Suppress("FunctionNaming", "LongMethod", "LongParameterList", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.library.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.library_liked_empty
import com.github.adriianh.melo.resources.library_liked_filter_all
import com.github.adriianh.melo.resources.library_liked_filter_empty
import com.github.adriianh.melo.resources.library_liked_filter_local
import com.github.adriianh.melo.resources.library_liked_filter_remote
import com.github.adriianh.melo.resources.library_liked_sync_action
import com.github.adriianh.melo.resources.library_liked_syncing
import com.github.adriianh.melo.resources.library_liked_unsynced_banner
import com.github.adriianh.melo.ui.components.controls.LocalSwipeRevealGroup
import com.github.adriianh.melo.ui.components.controls.MeloSwipeActions
import com.github.adriianh.melo.ui.components.controls.MeloSwipeableItem
import com.github.adriianh.melo.ui.components.controls.rememberSwipeRevealGroup
import com.github.adriianh.melo.ui.components.feedback.MeloEmptyState
import com.github.adriianh.melo.ui.components.track.TrackRow
import com.github.adriianh.melo.ui.library.LikeOrigin
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.autoScrollOnNewItem
import com.github.adriianh.melo.util.desktopScroll
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private enum class LikedSourceFilter(
    val labelRes: StringResource,
) {
    ALL(Res.string.library_liked_filter_all),
    LOCAL(Res.string.library_liked_filter_local),
    REMOTE(Res.string.library_liked_filter_remote),
    ;

    fun matches(origin: LikeOrigin?): Boolean =
        when (this) {
            ALL -> true
            LOCAL -> origin == LikeOrigin.LOCAL_ONLY || origin == LikeOrigin.SYNCED
            REMOTE -> origin == LikeOrigin.REMOTE_ONLY || origin == LikeOrigin.SYNCED
        }
}

@Composable
fun LikedSongsTabContent(
    songs: List<Track>,
    onPlayTrack: (Track) -> Unit,
    onMoreClick: (Track) -> Unit,
    onSwipeLeft: (Track) -> Unit,
    onSwipeRight: (Track) -> Unit,
    modifier: Modifier = Modifier,
    likeOriginOf: (Track) -> LikeOrigin? = { null },
    onToggleLike: ((Track) -> Unit)? = null,
    unsyncedLocalLikesCount: Int = 0,
    isSyncingLocalLikes: Boolean = false,
    showSyncBanner: Boolean = false,
    onSyncLocalLikes: (() -> Unit)? = null,
    isQueued: (Track) -> Boolean = { false },
    onRemoveFromQueue: ((Track) -> Unit)? = null,
    isSelectionMode: Boolean = false,
    selectedTrackIds: Set<String> = emptySet(),
    onToggleSelectTrack: ((Track) -> Unit)? = null,
    onTrackLongClick: ((Track) -> Unit)? = null,
    isOffline: Boolean = false,
    isDownloaded: (Track) -> Boolean = { false },
    isDownloading: (Track) -> Boolean = { false },
    downloadProgress: (Track) -> Float = { 0f },
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    if (songs.isEmpty()) {
        MeloEmptyState(message = stringResource(Res.string.library_liked_empty), modifier = modifier)
        return
    }

    var selectedFilter by remember { mutableStateOf(LikedSourceFilter.ALL) }
    val localCount = remember(songs, likeOriginOf) { songs.count { LikedSourceFilter.LOCAL.matches(likeOriginOf(it)) } }
    val remoteCount =
        remember(songs, likeOriginOf) { songs.count { LikedSourceFilter.REMOTE.matches(likeOriginOf(it)) } }
    val filteredSongs =
        remember(songs, selectedFilter, likeOriginOf) {
            if (selectedFilter == LikedSourceFilter.ALL) {
                songs
            } else {
                songs.filter { selectedFilter.matches(likeOriginOf(it)) }
            }
        }

    val listState = rememberLazyListState()
    listState.autoScrollOnNewItem(filteredSongs) { it.id }
    val revealGroup = rememberSwipeRevealGroup()

    Column(modifier = modifier.fillMaxSize()) {
        if (showSyncBanner && unsyncedLocalLikesCount > 0 && onSyncLocalLikes != null) {
            UnsyncedLocalLikesBanner(
                unsyncedCount = unsyncedLocalLikesCount,
                isSyncing = isSyncingLocalLikes,
                onSyncClick = onSyncLocalLikes,
            )
        }

        LikedSourceFilterRow(
            selectedFilter = selectedFilter,
            totalCount = songs.size,
            localCount = localCount,
            remoteCount = remoteCount,
            onSelectFilter = { selectedFilter = it },
        )

        if (filteredSongs.isEmpty()) {
            MeloEmptyState(
                message = stringResource(Res.string.library_liked_filter_empty),
                modifier = Modifier.fillMaxSize(),
            )
            return
        }

        CompositionLocalProvider(LocalSwipeRevealGroup provides revealGroup) {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = contentPadding,
                modifier = Modifier.fillMaxSize().desktopScroll(listState),
            ) {
                items(filteredSongs, key = { it.id }) { track ->
                    LikedSongRowItem(
                        track = track,
                        isSelected = track.id in selectedTrackIds,
                        downloaded = isDownloaded(track),
                        downloading = isDownloading(track),
                        progress = downloadProgress(track),
                        isOffline = isOffline,
                        isSelectionMode = isSelectionMode,
                        isQueued = isQueued(track),
                        likeOrigin = likeOriginOf(track),
                        onPlayTrack = onPlayTrack,
                        onMoreClick = onMoreClick,
                        onSwipeLeft = onSwipeLeft,
                        onSwipeRight = onSwipeRight,
                        onRemoveFromQueue = onRemoveFromQueue,
                        onToggleSelectTrack = onToggleSelectTrack,
                        onTrackLongClick = onTrackLongClick,
                        onToggleLike = onToggleLike,
                    )
                }
            }
        }
    }
}

@Composable
private fun UnsyncedLocalLikesBanner(
    unsyncedCount: Int,
    isSyncing: Boolean,
    onSyncClick: () -> Unit,
) {
    Surface(
        color = MeloColors.cardSurface,
        shape = RoundedCornerShape(10.dp),
        border =
            BorderStroke(
                MeloColors.surfaceBorderWidth,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
            ),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Icon(
                    imageVector = Icons.Default.CloudUpload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text =
                    if (isSyncing) {
                        stringResource(Res.string.library_liked_syncing)
                    } else {
                        pluralStringResource(
                            Res.plurals.library_liked_unsynced_banner,
                            unsyncedCount,
                            unsyncedCount,
                        )
                    },
                style = MeloType.labelMedium,
                color = MeloColors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (!isSyncing) {
                TextButton(onClick = onSyncClick) {
                    Text(
                        text = stringResource(Res.string.library_liked_sync_action),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(8.dp))
            }
        }
    }
}

@Composable
private fun LikedSourceFilterRow(
    selectedFilter: LikedSourceFilter,
    totalCount: Int,
    localCount: Int,
    remoteCount: Int,
    onSelectFilter: (LikedSourceFilter) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LikedSourceFilter.entries.forEach { filter ->
            val isSelected = selectedFilter == filter
            val count =
                when (filter) {
                    LikedSourceFilter.ALL -> totalCount
                    LikedSourceFilter.LOCAL -> localCount
                    LikedSourceFilter.REMOTE -> remoteCount
                }
            FilterChip(
                selected = isSelected,
                onClick = { onSelectFilter(filter) },
                label = { Text("${stringResource(filter.labelRes)} ($count)") },
                colors =
                    FilterChipDefaults.filterChipColors(
                        containerColor = MeloColors.pillSurface,
                        labelColor = MeloColors.textSecondary,
                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                border =
                    FilterChipDefaults.filterChipBorder(
                        borderColor = MeloColors.pillBorder,
                        selectedBorderColor = MaterialTheme.colorScheme.primary,
                        borderWidth = MeloColors.surfaceBorderWidth,
                        selectedBorderWidth = MeloColors.surfaceBorderWidth,
                        enabled = true,
                        selected = isSelected,
                    ),
                shape = RoundedCornerShape(20.dp),
            )
        }
    }
}

@Composable
private fun LikedSongRowItem(
    track: Track,
    isSelected: Boolean,
    downloaded: Boolean,
    downloading: Boolean,
    progress: Float,
    isOffline: Boolean,
    isSelectionMode: Boolean,
    isQueued: Boolean,
    likeOrigin: LikeOrigin?,
    onPlayTrack: (Track) -> Unit,
    onMoreClick: (Track) -> Unit,
    onSwipeLeft: (Track) -> Unit,
    onSwipeRight: (Track) -> Unit,
    onRemoveFromQueue: ((Track) -> Unit)?,
    onToggleSelectTrack: ((Track) -> Unit)?,
    onTrackLongClick: ((Track) -> Unit)?,
    onToggleLike: ((Track) -> Unit)?,
) {
    val isTrackEnabled = !isOffline || downloaded
    MeloSwipeableItem(
        onSwipeRight = { onSwipeRight(track) },
        trailingActions =
            if (!isTrackEnabled) {
                emptyList()
            } else {
                MeloSwipeActions.queueTrailingActions(
                    isQueued = isQueued,
                    onQueue = { onSwipeLeft(track) },
                    onRemove = onRemoveFromQueue?.let { remove -> { remove(track) } },
                )
            },
        leadingAction = MeloSwipeActions.like(isLiked = true),
        enabled = !isSelectionMode,
        track = track,
    ) {
        TrackRow(
            track = track,
            onClick = { if (isTrackEnabled && !downloading) onPlayTrack(track) },
            isEnabled = isTrackEnabled,
            isDownloaded = downloaded,
            isDownloading = downloading,
            downloadProgress = progress,
            onMoreClick = if (isSelectionMode) null else ({ onMoreClick(track) }),
            isSelectionMode = isSelectionMode,
            isSelected = isSelected,
            onSelectionToggle = { onToggleSelectTrack?.invoke(track) },
            onLongClick = onTrackLongClick?.let { onLong -> { onLong(track) } },
            isLiked = true,
            onToggleLike = onToggleLike?.let { toggle -> { toggle(track) } },
            likeOrigin = likeOrigin,
        )
    }
}
