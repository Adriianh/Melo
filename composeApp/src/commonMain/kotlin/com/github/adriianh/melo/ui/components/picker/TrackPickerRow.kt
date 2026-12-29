@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.picker

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_undo
import com.github.adriianh.melo.resources.merge_review_duplicate_badge
import com.github.adriianh.melo.resources.playlist_suggestions_a11y_add
import com.github.adriianh.melo.resources.playlist_suggestions_a11y_dismiss
import com.github.adriianh.melo.resources.playlist_suggestions_a11y_preview
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.formatDuration
import com.github.adriianh.melo.util.getPlatform
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

@Composable
fun SuggestTrackPickerRow(
    item: SuggestionPickerItem,
    isPlaying: Boolean,
    showReasonAsChip: Boolean,
    showDuration: Boolean,
    onPreviewClick: () -> Unit,
    onAddClick: () -> Unit,
    onUndoAddClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
    val dismissLabel = stringResource(Res.string.playlist_suggestions_a11y_dismiss, item.suggestion.track.title)
    val a11yModifier =
        modifier.semantics {
            if (!item.isAddedUndo) {
                customActions =
                    listOf(
                        CustomAccessibilityAction(label = dismissLabel) {
                            onDismissClick()
                            true
                        },
                    )
            }
        }

    if (isDesktop || item.isAddedUndo) {
        SuggestTrackRowContent(
            item = item,
            isPlaying = isPlaying,
            showReasonAsChip = showReasonAsChip,
            showDuration = showDuration,
            showDesktopDismiss = isDesktop,
            onPreviewClick = onPreviewClick,
            onAddClick = onAddClick,
            onUndoAddClick = onUndoAddClick,
            onDismissClick = onDismissClick,
            modifier = a11yModifier,
        )
    } else {
        val density = LocalDensity.current
        val dismissState = rememberSwipeToDismissBoxState()
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = false,
            enableDismissFromEndToStart = true,
            onDismiss = { direction ->
                if (direction == SwipeToDismissBoxValue.EndToStart) {
                    onDismissClick()
                }
            },
            backgroundContent = {
                val revealPx =
                    if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                        runCatching { abs(dismissState.requireOffset()) }.getOrDefault(0f)
                    } else {
                        0f
                    }
                val revealWidthDp = with(density) { revealPx.toDp() }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    if (revealWidthDp > 0.dp) {
                        Box(
                            modifier =
                                Modifier
                                    .width(revealWidthDp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.20f))
                                    .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            if (revealWidthDp >= 40.dp) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            },
            modifier = a11yModifier,
        ) {
            SuggestTrackRowContent(
                item = item,
                isPlaying = isPlaying,
                showReasonAsChip = showReasonAsChip,
                showDuration = showDuration,
                showDesktopDismiss = false,
                onPreviewClick = onPreviewClick,
                onAddClick = onAddClick,
                onUndoAddClick = onUndoAddClick,
                onDismissClick = onDismissClick,
            )
        }
    }
}

@Composable
private fun SuggestTrackRowContent(
    item: SuggestionPickerItem,
    isPlaying: Boolean,
    showReasonAsChip: Boolean,
    showDuration: Boolean,
    showDesktopDismiss: Boolean,
    onPreviewClick: () -> Unit,
    onAddClick: () -> Unit,
    onUndoAddClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = item.suggestion.track
    val accent = MaterialTheme.colorScheme.primary
    val bgColor = if (item.isAddedUndo) accent.copy(alpha = 0.14f) else Color.Transparent

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bgColor)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PreviewArtworkButton(
            artworkUrl = track.artworkUrl,
            title = track.title,
            isPlaying = isPlaying,
            accent = accent,
            onClick = onPreviewClick,
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MeloType.body.copy(fontWeight = FontWeight.Medium),
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!showReasonAsChip && item.formattedReason.isNotBlank()) {
                Text(
                    text = item.formattedReason,
                    style = MeloType.labelSmall,
                    color = if (item.isAddedUndo) accent else MeloColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (showReasonAsChip && item.formattedReason.isNotBlank()) {
            ReasonPillChip(text = item.formattedReason)
        }

        if (showDuration && track.durationMs > 0L) {
            Text(
                text = formatDuration(track.durationMs),
                style = MeloType.labelSmall,
                color = MeloColors.textMuted,
            )
        }

        if (item.isAddedUndo) {
            UndoAddedButton(accent = accent, onClick = onUndoAddClick)
        } else {
            if (showDesktopDismiss) {
                IconButton(
                    onClick = onDismissClick,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.playlist_suggestions_a11y_dismiss, track.title),
                        tint = MeloColors.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            AddSuggestionCircleButton(
                trackTitle = track.title,
                accent = accent,
                onClick = onAddClick,
            )
        }
    }
}

@Composable
fun ReviewTrackPickerRow(
    item: MergeReviewRowItem,
    showSourceNameInline: Boolean,
    showDuration: Boolean,
    onToggleInclude: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entry = item.entry
    val accent = MaterialTheme.colorScheme.primary
    val contentAlpha = if (item.isIncluded) 1f else 0.48f

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleInclude)
                .semantics(mergeDescendants = true) {
                    role = Role.Checkbox
                    toggleableState = if (item.isIncluded) ToggleableState.On else ToggleableState.Off
                }.padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PickerCheckbox(checked = item.isIncluded, accent = accent)

        MeloAsyncImage(
            url = entry.track.artworkUrl,
            contentDescription = null,
            modifier =
                Modifier
                    .size(44.dp)
                    .alpha(contentAlpha)
                    .clip(RoundedCornerShape(8.dp)),
        )

        Column(modifier = Modifier.weight(1f).alpha(contentAlpha)) {
            Text(
                text = entry.track.title,
                style = MeloType.body.copy(fontWeight = FontWeight.Medium),
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!showSourceNameInline) {
                    Box(
                        modifier =
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(item.sourceColor),
                    )
                }
                Text(
                    text = entry.track.artist,
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (entry.isDuplicate) {
            DuplicateBadge(isActive = item.isIncluded, accent = accent)
        }

        if (showSourceNameInline) {
            SourceInlineMarker(
                color = item.sourceColor,
                name = entry.sourcePlaylistName,
                alpha = contentAlpha,
            )
        }

        if (showDuration && entry.track.durationMs > 0L) {
            Text(
                text = formatDuration(entry.track.durationMs),
                style = MeloType.labelSmall,
                color = MeloColors.textMuted,
                modifier = Modifier.alpha(contentAlpha),
            )
        }
    }
}

@Composable
private fun PreviewArtworkButton(
    artworkUrl: String?,
    title: String,
    isPlaying: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(Res.string.playlist_suggestions_a11y_preview, title),
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        MeloAsyncImage(
            url = artworkUrl,
            contentDescription = null,
            modifier = Modifier.size(44.dp),
        )
        Box(
            modifier =
                Modifier
                    .size(44.dp)
                    .background(Color.Black.copy(alpha = if (isPlaying) 0.55f else 0.32f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = stringResource(Res.string.playlist_suggestions_a11y_preview, title),
                tint = if (isPlaying) accent else Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ReasonPillChip(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MeloColors.pillSurface,
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.pillBorder),
        modifier = Modifier.widthIn(max = 180.dp),
    ) {
        Text(
            text = text,
            style = MeloType.labelSmall,
            color = MeloColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun UndoAddedButton(
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(Res.string.common_action_undo),
                style = MeloType.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
            )
        }
    }
}

@Composable
private fun AddSuggestionCircleButton(
    trackTitle: String,
    accent: Color,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(1.dp, MeloColors.borderStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(Res.string.playlist_suggestions_a11y_add, trackTitle),
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PickerCheckbox(
    checked: Boolean,
    accent: Color,
) {
    Box(
        modifier =
            Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (checked) accent else Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = if (checked) accent else MeloColors.borderStrong,
                    shape = RoundedCornerShape(6.dp),
                ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun DuplicateBadge(
    isActive: Boolean,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        border =
            BorderStroke(
                width = 1.dp,
                color = if (isActive) accent.copy(alpha = 0.7f) else MeloColors.borderStrong,
            ),
    ) {
        Text(
            text = stringResource(Res.string.merge_review_duplicate_badge),
            style = MeloType.labelSmall,
            color = if (isActive) accent else MeloColors.textMuted,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun SourceInlineMarker(
    color: Color,
    name: String,
    alpha: Float,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.alpha(alpha),
    ) {
        Box(
            modifier =
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = name,
            style = MeloType.labelSmall,
            color = MeloColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
