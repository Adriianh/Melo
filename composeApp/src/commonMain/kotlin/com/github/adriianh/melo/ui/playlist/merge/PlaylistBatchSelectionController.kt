@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.playlist.merge

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_clear_selection
import com.github.adriianh.melo.resources.a11y_not_selected
import com.github.adriianh.melo.resources.a11y_selected
import com.github.adriianh.melo.resources.playlist_batch_merge_action
import com.github.adriianh.melo.resources.playlist_batch_selected_count
import com.github.adriianh.melo.ui.components.drag.LocalTrackDragController
import com.github.adriianh.melo.ui.dock.LocalDockInsets
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

data class SelectedPlaylistRef(
    val id: String,
    val name: String,
    val isLocal: Boolean,
    val localPlaylistId: Long? = null,
    val isEditable: Boolean = isLocal,
    val tags: List<String> = emptyList(),
    val remotePlaylist: SearchResult.Playlist? = null,
    val remoteAlbum: SearchResult.Album? = null,
) {
    companion object {
        fun fromLocal(playlist: Playlist): SelectedPlaylistRef =
            SelectedPlaylistRef(
                id = "local:${playlist.id}",
                name = playlist.name,
                isLocal = true,
                localPlaylistId = playlist.id,
                isEditable = true,
                tags = playlist.tags,
            )

        fun fromRemote(playlist: SearchResult.Playlist): SelectedPlaylistRef =
            SelectedPlaylistRef(
                id = playlist.id,
                name = playlist.title,
                isLocal = false,
                localPlaylistId = null,
                isEditable = playlist.isEditable && playlist.id != "LM",
                remotePlaylist = playlist,
            )

        fun fromAlbum(album: SearchResult.Album): SelectedPlaylistRef =
            SelectedPlaylistRef(
                id = "album:${album.id}",
                name = album.title,
                isLocal = false,
                localPlaylistId = null,
                isEditable = false,
                remoteAlbum = album,
            )
    }
}

@Stable
class PlaylistBatchSelectionController(
    private val onOpenMergeReview: (List<SelectedPlaylistRef>) -> Unit,
) {
    var selectedMap by mutableStateOf<Map<String, SelectedPlaylistRef>>(emptyMap())
        private set

    val isSelectionMode: Boolean get() = selectedMap.isNotEmpty()
    val count: Int get() = selectedMap.size
    val selectedList: List<SelectedPlaylistRef> get() = selectedMap.values.toList()

    fun isSelected(id: String): Boolean = id in selectedMap

    fun toggle(ref: SelectedPlaylistRef) {
        selectedMap =
            if (ref.id in selectedMap) {
                selectedMap - ref.id
            } else {
                selectedMap + (ref.id to ref)
            }
    }

    fun selectAll(refs: List<SelectedPlaylistRef>) {
        selectedMap = refs.associateBy { it.id }
    }

    fun clear() {
        selectedMap = emptyMap()
    }

    fun openMergeWithSelected() {
        val list = selectedList
        if (list.isEmpty()) return
        onOpenMergeReview(list)
        clear()
    }

    fun openMergeWithSingle(ref: SelectedPlaylistRef) {
        onOpenMergeReview(listOf(ref))
    }
}

val LocalPlaylistBatchSelection = compositionLocalOf<PlaylistBatchSelectionController?> { null }

/**
 * Shared selection indicator matching [TrackRow]'s song batch selection icon and colors.
 */
@Composable
fun BatchSelectionIndicator(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
) {
    Icon(
        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
        contentDescription =
            stringResource(
                if (isSelected) Res.string.a11y_selected else Res.string.a11y_not_selected,
            ),
        tint = if (isSelected) MaterialTheme.colorScheme.primary else MeloColors.textMuted,
        modifier = modifier.size(iconSize),
    )
}

@Composable
fun PlaylistBatchSelectionBar(
    controller: PlaylistBatchSelectionController,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val dragState = LocalTrackDragController.current?.state
    val hideForMobileDrag =
        dragState?.isDragging == true && (dragState.isTouchDrag || LocalDockInsets.current.dockHeight > 0.dp)

    AnimatedVisibility(
        visible = controller.isSelectionMode && !hideForMobileDrag,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier =
                    Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                color = MeloColors.popupSurface,
                border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.popupBorder),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = controller::clear,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(Res.string.a11y_clear_selection),
                                tint = MeloColors.textMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = stringResource(Res.string.playlist_batch_selected_count, controller.count),
                            style = MeloType.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MeloColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f))
                                .clickable(onClick = controller::openMergeWithSelected)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(Res.string.playlist_batch_merge_action, controller.count),
                            style = MeloType.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
