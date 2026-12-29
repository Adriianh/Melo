@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.detail.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.PlaylistAccent
import com.github.adriianh.core.domain.model.PlaylistCoverMode
import com.github.adriianh.core.domain.model.PlaylistIcon
import com.github.adriianh.core.domain.model.PlaylistTag
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_download
import com.github.adriianh.melo.resources.a11y_downloaded
import com.github.adriianh.melo.resources.a11y_play
import com.github.adriianh.melo.resources.a11y_shuffle
import com.github.adriianh.melo.resources.common_action_add_to_queue
import com.github.adriianh.melo.resources.detail_action_save
import com.github.adriianh.melo.resources.detail_action_saved
import com.github.adriianh.melo.resources.detail_type_playlist
import com.github.adriianh.melo.resources.sidebar_playlist_action_edit
import com.github.adriianh.melo.ui.components.cards.PlaylistIdentityCover
import com.github.adriianh.melo.ui.playlist.editor.labelRes
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlaylistHeaderCard(
    modifier: Modifier = Modifier,
    title: String,
    author: String?,
    description: String?,
    tags: List<String>,
    metadataText: String,
    artworks: List<String>,
    coverMode: PlaylistCoverMode,
    coverUri: String?,
    playlistAccent: PlaylistAccent,
    playlistIcon: PlaylistIcon?,
    accentColor: Color,
    isExpanded: Boolean,
    hasTracks: Boolean,
    isSaved: Boolean,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onAddToQueue: () -> Unit,
    onDownloadClick: (() -> Unit)? = null,
    onToggleSave: (() -> Unit)? = null,
    onAuthorClick: (() -> Unit)? = null,
    onEditClick: (() -> Unit)? = null,
) {
    val coverShape = RoundedCornerShape(16.dp)
    if (isExpanded) {
        Row(
            modifier = modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            PlaylistIdentityCover(
                title = title,
                artworks = artworks,
                coverMode = coverMode,
                coverUri = coverUri,
                accent = playlistAccent,
                icon = playlistIcon,
                shape = coverShape,
                glyphSize = 68.dp,
                modifier =
                    Modifier
                        .size(180.dp)
                        .shadow(16.dp, coverShape)
                        .border(1.dp, MeloColors.borderStrong, coverShape),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlaylistHeaderInfoBlock(
                    title = title,
                    author = author,
                    description = description,
                    tags = tags,
                    metadataText = metadataText,
                    centered = false,
                    onAuthorClick = onAuthorClick,
                )
                Spacer(Modifier.height(4.dp))
                PlaylistHeaderActionsRow(
                    accentColor = accentColor,
                    hasTracks = hasTracks,
                    isSaved = isSaved,
                    isDownloaded = isDownloaded,
                    isDownloading = isDownloading,
                    centered = false,
                    onPlayClick = onPlayClick,
                    onShuffleClick = onShuffleClick,
                    onAddToQueue = onAddToQueue,
                    onDownloadClick = onDownloadClick,
                    onToggleSave = onToggleSave,
                    onEditClick = onEditClick,
                )
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlaylistIdentityCover(
                title = title,
                artworks = artworks,
                coverMode = coverMode,
                coverUri = coverUri,
                accent = playlistAccent,
                icon = playlistIcon,
                shape = coverShape,
                glyphSize = 64.dp,
                modifier =
                    Modifier
                        .size(188.dp)
                        .shadow(16.dp, coverShape)
                        .border(1.dp, MeloColors.borderStrong, coverShape),
            )
            PlaylistHeaderInfoBlock(
                title = title,
                author = author,
                description = description,
                tags = tags,
                metadataText = metadataText,
                centered = true,
                onAuthorClick = onAuthorClick,
            )
            PlaylistHeaderActionsRow(
                accentColor = accentColor,
                hasTracks = hasTracks,
                isSaved = isSaved,
                isDownloaded = isDownloaded,
                isDownloading = isDownloading,
                centered = true,
                onPlayClick = onPlayClick,
                onShuffleClick = onShuffleClick,
                onAddToQueue = onAddToQueue,
                onDownloadClick = onDownloadClick,
                onToggleSave = onToggleSave,
                onEditClick = onEditClick,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistHeaderInfoBlock(
    title: String,
    author: String?,
    description: String?,
    tags: List<String>,
    metadataText: String,
    centered: Boolean,
    onAuthorClick: (() -> Unit)?,
) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start

    Column(
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(Res.string.detail_type_playlist).uppercase(),
            style = MeloType.labelSmall.copy(letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold),
            color = MeloColors.textMuted,
            textAlign = textAlign,
        )
        Text(
            text = title,
            style = MeloType.titleLarge.copy(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
            color = MeloColors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
        )
        if (!description.isNullOrBlank()) {
            Text(
                text = description,
                style = MeloType.body,
                color = MeloColors.textSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                textAlign = textAlign,
            )
        }
        FlowRow(
            horizontalArrangement =
                if (centered) Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            tags.forEach { tagId ->
                val label = PlaylistTag.fromId(tagId)?.let { stringResource(it.labelRes()) } ?: tagId
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MeloColors.pillSurface,
                    border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.pillBorder),
                ) {
                    Text(
                        text = label,
                        style = MeloType.labelSmall,
                        color = MeloColors.textSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            if (!author.isNullOrBlank()) {
                Text(
                    text = author,
                    style = MeloType.labelMedium,
                    color = MeloColors.textSecondary,
                    modifier =
                        if (onAuthorClick != null) {
                            Modifier.clickable(onClick = onAuthorClick)
                        } else {
                            Modifier
                        },
                )
            }
            if (metadataText.isNotBlank()) {
                Text(
                    text = metadataText,
                    style = MeloType.labelMedium,
                    color = MeloColors.textMuted,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistHeaderActionsRow(
    accentColor: Color,
    hasTracks: Boolean,
    isSaved: Boolean,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    centered: Boolean,
    onPlayClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onAddToQueue: () -> Unit,
    onDownloadClick: (() -> Unit)?,
    onToggleSave: (() -> Unit)?,
    onEditClick: (() -> Unit)?,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            if (centered) Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasTracks) {
            Button(
                onClick = onPlayClick,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.defaultMinSize(minHeight = 42.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.a11y_play),
                    style = MeloType.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                )
            }
            IconButton(onClick = onShuffleClick, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Default.Shuffle,
                    contentDescription = stringResource(Res.string.a11y_shuffle),
                    tint = MeloColors.textPrimary,
                )
            }
            IconButton(onClick = onAddToQueue, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = stringResource(Res.string.common_action_add_to_queue),
                    tint = MeloColors.textPrimary,
                )
            }
        }
        if (onDownloadClick != null) {
            IconButton(onClick = onDownloadClick, modifier = Modifier.size(40.dp)) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = accentColor,
                    )
                } else {
                    Icon(
                        imageVector = if (isDownloaded) Icons.Default.DownloadDone else Icons.Default.Download,
                        contentDescription =
                            stringResource(if (isDownloaded) Res.string.a11y_downloaded else Res.string.a11y_download),
                        tint = if (isDownloaded) accentColor else MeloColors.textPrimary,
                    )
                }
            }
        }
        if (onToggleSave != null) {
            IconButton(onClick = onToggleSave, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription =
                        stringResource(if (isSaved) Res.string.detail_action_saved else Res.string.detail_action_save),
                    tint = if (isSaved) accentColor else MeloColors.textPrimary,
                )
            }
        }
        if (onEditClick != null) {
            IconButton(onClick = onEditClick, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = stringResource(Res.string.sidebar_playlist_action_edit),
                    tint = MeloColors.textSecondary,
                )
            }
        }
    }
}
