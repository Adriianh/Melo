@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.PlaylistAccent
import com.github.adriianh.core.domain.model.PlaylistCoverMode
import com.github.adriianh.core.domain.model.PlaylistIcon
import com.github.adriianh.melo.ui.playlist.editor.PlaylistIconGlyph
import com.github.adriianh.melo.ui.playlist.editor.resolvePlaylistAccentColor
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors

/**
 * Renders the canonical visual cover for a playlist honoring its identity:
 * custom cover image > chosen vector icon or emoji > artwork mosaic / single artwork > empty placeholder.
 */
@Composable
fun PlaylistIdentityCover(
    modifier: Modifier = Modifier,
    title: String,
    artworks: List<String>,
    coverMode: PlaylistCoverMode = PlaylistCoverMode.AUTO,
    coverUri: String? = null,
    accent: PlaylistAccent = PlaylistAccent.Auto,
    icon: PlaylistIcon? = null,
    shape: Shape = RoundedCornerShape(10.dp),
    glyphSize: Dp = 40.dp,
) {
    val defaultAccent = MaterialTheme.colorScheme.primary
    val itemAccent = resolvePlaylistAccentColor(accent, defaultAccent)
    val hasCustomCover = coverMode == PlaylistCoverMode.CUSTOM && !coverUri.isNullOrBlank()

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .clip(shape)
                .background(
                    if (!hasCustomCover && icon != null) {
                        itemAccent.copy(alpha = 0.22f)
                    } else {
                        MeloColors.surface2
                    },
                ),
    ) {
        when {
            hasCustomCover ->
                MeloAsyncImage(
                    url = coverUri,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    shape = shape,
                )

            icon != null ->
                PlaylistIconGlyph(
                    icon = icon,
                    tint = itemAccent,
                    iconSize = glyphSize,
                    emojiSizeSp = (glyphSize.value * 0.9f).sp,
                )

            artworks.size > 1 ->
                PlaylistMosaicCover(
                    artworks = artworks,
                    modifier = Modifier.fillMaxSize(),
                    shape = shape,
                    placeholderIconSize = glyphSize,
                )

            artworks.size == 1 ->
                MeloAsyncImage(
                    url = artworks.first(),
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    shape = shape,
                )

            else ->
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = title,
                    tint = MeloColors.textMuted,
                    modifier = Modifier.size(glyphSize),
                )
        }
    }
}

@Composable
fun PlaylistIdentityCover(
    playlist: Playlist,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    glyphSize: Dp = 40.dp,
) {
    PlaylistIdentityCover(
        title = playlist.name,
        artworks = playlist.artworks,
        coverMode = playlist.coverMode,
        coverUri = playlist.coverUri,
        accent = playlist.accent,
        icon = playlist.icon,
        modifier = modifier,
        shape = shape,
        glyphSize = glyphSize,
    )
}
