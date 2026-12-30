package com.github.adriianh.melo.ui.palette.providers

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.ui.graphics.vector.ImageVector
import com.github.adriianh.melo.ui.palette.PaletteIcon
import com.github.adriianh.melo.ui.palette.PaletteMatcher
import com.github.adriianh.melo.ui.palette.PaletteProvider
import com.github.adriianh.melo.ui.palette.PaletteResult
import com.github.adriianh.melo.ui.palette.PaletteScope
import com.github.adriianh.melo.ui.palette.ResultAction
import com.github.adriianh.melo.ui.palette.ResultKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private const val PREFIX_SCOPE_BOOST = 20f
private const val EMPTY_STATE_MAX_PLAYLISTS = 4

data class NavigationDestination(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val keywords: List<String> = emptyList(),
    val icon: ImageVector,
    val actionId: String? = null,
    val onOpen: () -> Unit,
)

data class NavigationPlaylistItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val artworkUrl: String? = null,
    val actions: List<ResultAction> = emptyList(),
    val onOpen: () -> Unit,
)

class NavigationPaletteProvider(
    private val destinations: () -> List<NavigationDestination>,
    private val playlists: () -> List<NavigationPlaylistItem>,
) : PaletteProvider {
    override val id: String = "navigation"

    override fun query(
        text: String,
        scope: PaletteScope,
    ): Flow<List<PaletteResult>> {
        val results =
            buildList {
                if (scope.allows(ResultKind.Navigation)) {
                    destinations().forEach { destination ->
                        val score =
                            PaletteMatcher.scoreMatch(
                                query = text,
                                title = destination.title,
                                subtitle = destination.subtitle,
                                keywords = destination.keywords,
                            )
                        if (score != null) {
                            add(destination.toPaletteResult(score))
                        }
                    }
                }
                if (scope.allows(ResultKind.Playlist)) {
                    val playlistBoost = if (scope == PaletteScope.PLAYLISTS) PREFIX_SCOPE_BOOST else 0f
                    playlists().forEach { playlist ->
                        val score =
                            PaletteMatcher.scoreMatch(
                                query = text,
                                title = playlist.title,
                                subtitle = playlist.subtitle,
                                prefixBoost = playlistBoost,
                            )
                        if (score != null) {
                            add(playlist.toPaletteResult(score))
                        }
                    }
                }
            }
        return flowOf(results)
    }

    fun emptyStateDestinations(): List<PaletteResult> =
        buildList {
            destinations().forEach { add(it.toPaletteResult(score = 0f)) }
            playlists()
                .take(EMPTY_STATE_MAX_PLAYLISTS)
                .forEach { add(it.toPaletteResult(score = 0f)) }
        }

    private fun NavigationDestination.toPaletteResult(score: Float): PaletteResult =
        PaletteResult(
            id = "nav:$id",
            kind = ResultKind.Navigation,
            title = title,
            subtitle = subtitle,
            icon = PaletteIcon.Vector(icon),
            defaultAction = onOpen,
            score = score,
            actionId = actionId,
        )

    private fun NavigationPlaylistItem.toPaletteResult(score: Float): PaletteResult =
        PaletteResult(
            id = "playlist:$id",
            kind = ResultKind.Playlist,
            title = title,
            subtitle = subtitle,
            icon =
                PaletteIcon.Cover(
                    url = artworkUrl,
                    fallback = Icons.AutoMirrored.Filled.QueueMusic,
                ),
            defaultAction = onOpen,
            actions = actions,
            score = score,
        )
}
