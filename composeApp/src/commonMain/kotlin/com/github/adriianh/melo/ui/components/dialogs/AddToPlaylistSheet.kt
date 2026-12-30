@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.common_action_create
import com.github.adriianh.melo.resources.playlist_selected_count
import com.github.adriianh.melo.resources.playlist_sheet_add_selection_title
import com.github.adriianh.melo.resources.playlist_sheet_add_title
import com.github.adriianh.melo.resources.playlist_sheet_all_contain
import com.github.adriianh.melo.resources.playlist_sheet_create_new
import com.github.adriianh.melo.resources.playlist_sheet_empty
import com.github.adriianh.melo.resources.playlist_sheet_filter_placeholder
import com.github.adriianh.melo.resources.playlist_sheet_more_artists
import com.github.adriianh.melo.resources.playlist_sheet_new_name_placeholder
import com.github.adriianh.melo.resources.playlist_sheet_unknown_track
import com.github.adriianh.melo.resources.playlist_track_count
import com.github.adriianh.melo.shortcuts.meloModalKeyboardNavigation
import com.github.adriianh.melo.shortcuts.trackTextInputFocus
import com.github.adriianh.melo.ui.components.cards.PlaylistIdentityCover
import com.github.adriianh.melo.ui.components.cards.PlaylistMosaicCover
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.getPlatform
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    playlists: List<Playlist>,
    onDismissRequest: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreatePlaylistAndAdd: (String) -> Unit,
    modifier: Modifier = Modifier,
    track: Track? = null,
    tracks: List<Track> = emptyList(),
    containingPlaylistIds: Set<Long> = emptySet(),
) {
    val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
    val effectiveTracks = remember(track, tracks) { if (track != null) listOf(track) else tracks }

    if (isDesktop) {
        val shape = RoundedCornerShape(18.dp)
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = shape,
                color = MeloColors.modalSurface,
                tonalElevation = 8.dp,
                shadowElevation = 16.dp,
                border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.modalBorder),
                modifier =
                    modifier
                        .widthIn(min = 380.dp, max = 480.dp)
                        .padding(16.dp)
                        .meloModalKeyboardNavigation(),
            ) {
                AddToPlaylistContent(
                    playlists = playlists,
                    effectiveTracks = effectiveTracks,
                    containingPlaylistIds = containingPlaylistIds,
                    showCloseButton = true,
                    onDismissRequest = onDismissRequest,
                    onSelectPlaylist = onSelectPlaylist,
                    onCreatePlaylistAndAdd = onCreatePlaylistAndAdd,
                )
            }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            containerColor = MeloColors.menuSheetSurface,
            dragHandle = { BottomSheetDefaults.DragHandle(color = MeloColors.textMuted) },
            modifier = modifier,
        ) {
            AddToPlaylistContent(
                playlists = playlists,
                effectiveTracks = effectiveTracks,
                containingPlaylistIds = containingPlaylistIds,
                showCloseButton = false,
                onDismissRequest = onDismissRequest,
                onSelectPlaylist = onSelectPlaylist,
                onCreatePlaylistAndAdd = onCreatePlaylistAndAdd,
            )
        }
    }
}

@Composable
private fun AddToPlaylistContent(
    playlists: List<Playlist>,
    effectiveTracks: List<Track>,
    containingPlaylistIds: Set<Long>,
    showCloseButton: Boolean,
    onDismissRequest: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreatePlaylistAndAdd: (String) -> Unit,
) {
    val singleTrack = effectiveTracks.singleOrNull()
    val isBatch = effectiveTracks.size > 1
    val accent = MaterialTheme.colorScheme.primary
    var isCreatingNew by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var filterQuery by remember { mutableStateOf("") }

    val availablePlaylists =
        remember(playlists, containingPlaylistIds, filterQuery) {
            val q = filterQuery.trim().lowercase()
            playlists
                .filter { it.id !in containingPlaylistIds }
                .filter { q.isEmpty() || it.name.lowercase().contains(q) }
        }

    Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
    ) {
        AddToPlaylistHeader(
            isBatch = isBatch,
            singleTrack = singleTrack,
            effectiveTracks = effectiveTracks,
            showCloseButton = showCloseButton,
            onDismissRequest = onDismissRequest,
        )

        HorizontalDivider(color = MeloColors.border.copy(alpha = 0.25f))
        Spacer(Modifier.height(12.dp))

        AnimatedVisibility(
            visible = isCreatingNew,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            InlineCreatePlaylistRow(
                name = newPlaylistName,
                accent = accent,
                onNameChange = { newPlaylistName = it },
                onConfirm = {
                    if (newPlaylistName.isNotBlank()) {
                        onCreatePlaylistAndAdd(newPlaylistName.trim())
                        onDismissRequest()
                    }
                },
                onCancel = {
                    isCreatingNew = false
                    newPlaylistName = ""
                },
            )
        }

        if (!isCreatingNew) {
            Surface(
                onClick = { isCreatingNew = true },
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).trackTextInputFocus(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = stringResource(Res.string.playlist_sheet_create_new),
                        style = MeloType.body.copy(fontWeight = FontWeight.SemiBold),
                        color = accent,
                    )
                }
            }
        }

        if (playlists.size > 4) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MeloColors.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(Res.string.playlist_sheet_filter_placeholder),
                        style = MeloType.body,
                        color = MeloColors.textMuted,
                    )
                },
                shape = RoundedCornerShape(999.dp),
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = MeloColors.pillBorder,
                        focusedContainerColor = MeloColors.pillElevatedSurface,
                        unfocusedContainerColor = MeloColors.pillSurface,
                        focusedTextColor = MeloColors.textPrimary,
                        unfocusedTextColor = MeloColors.textPrimary,
                    ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).trackTextInputFocus(),
            )
        }

        Spacer(Modifier.height(10.dp))

        when {
            playlists.isEmpty() -> EmptySheetMessage(stringResource(Res.string.playlist_sheet_empty))
            availablePlaylists.isEmpty() && filterQuery.isBlank() ->
                EmptySheetMessage(stringResource(Res.string.playlist_sheet_all_contain))
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(availablePlaylists, key = { it.id }) { playlist ->
                        AddToPlaylistRow(
                            playlist = playlist,
                            onClick = {
                                onSelectPlaylist(playlist)
                                onDismissRequest()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddToPlaylistHeader(
    isBatch: Boolean,
    singleTrack: Track?,
    effectiveTracks: List<Track>,
    showCloseButton: Boolean,
    onDismissRequest: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isBatch) {
            PlaylistMosaicCover(
                artworks = effectiveTracks.mapNotNull { it.artworkUrl },
                modifier = Modifier.size(48.dp).border(1.dp, MeloColors.border, RoundedCornerShape(10.dp)),
                placeholderIconSize = 24.dp,
                shape = RoundedCornerShape(10.dp),
            )
        } else {
            MeloAsyncImage(
                url = singleTrack?.artworkUrl,
                contentDescription = singleTrack?.title,
                size = 48.dp,
                shape = RoundedCornerShape(10.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text =
                    stringResource(
                        if (isBatch) {
                            Res.string.playlist_sheet_add_selection_title
                        } else {
                            Res.string.playlist_sheet_add_title
                        },
                    ),
                style = MeloType.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text =
                    if (isBatch) {
                        pluralStringResource(
                            Res.plurals.playlist_selected_count,
                            effectiveTracks.size,
                            effectiveTracks.size,
                        )
                    } else {
                        singleTrack?.title ?: stringResource(Res.string.playlist_sheet_unknown_track)
                    },
                style = MeloType.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle =
                if (isBatch) {
                    val artists = effectiveTracks.map { it.artist }.filter { it.isNotBlank() }.distinct()
                    if (artists.size <= 1) {
                        artists.firstOrNull().orEmpty()
                    } else {
                        stringResource(Res.string.playlist_sheet_more_artists, artists.take(2).joinToString(", "))
                    }
                } else {
                    singleTrack?.artist.orEmpty()
                }
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showCloseButton) {
            IconButton(onClick = onDismissRequest, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.common_action_cancel),
                    tint = MeloColors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun InlineCreatePlaylistRow(
    name: String,
    accent: Color,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            placeholder = {
                Text(stringResource(Res.string.playlist_sheet_new_name_placeholder), style = MeloType.body)
            },
            singleLine = true,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = MeloColors.borderStrong,
                    focusedTextColor = MeloColors.textPrimary,
                    unfocusedTextColor = MeloColors.textPrimary,
                    cursorColor = accent,
                ),
        )
        Button(
            onClick = onConfirm,
            enabled = name.isNotBlank(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(Res.string.common_action_create), style = MeloType.labelMedium)
        }
        IconButton(onClick = onCancel, modifier = Modifier.size(44.dp)) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(Res.string.common_action_cancel),
                tint = MeloColors.textSecondary,
            )
        }
    }
}

@Composable
private fun AddToPlaylistRow(
    playlist: Playlist,
    onClick: () -> Unit,
) {
    val hoverSource = remember { MutableInteractionSource() }
    val isHovered by hoverSource.collectIsHoveredAsState()

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isHovered) MeloColors.surface2.copy(alpha = 0.8f) else Color.Transparent)
                .hoverable(hoverSource)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PlaylistIdentityCover(
            playlist = playlist,
            glyphSize = 22.dp,
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(8.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = MeloType.body.copy(fontWeight = FontWeight.Medium),
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = pluralStringResource(Res.plurals.playlist_track_count, playlist.trackCount, playlist.trackCount),
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
            )
        }
    }
}

@Composable
private fun EmptySheetMessage(text: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = MeloType.labelSmall, color = MeloColors.textSecondary)
    }
}
