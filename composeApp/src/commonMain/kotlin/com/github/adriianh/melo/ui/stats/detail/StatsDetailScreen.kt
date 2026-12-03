@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.ArtistAlbumStat
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.playlist_track_count
import com.github.adriianh.melo.resources.rankings_deleted_playlist
import com.github.adriianh.melo.resources.stats_detail_artist_albums_count
import com.github.adriianh.melo.resources.stats_detail_artist_discovered_in
import com.github.adriianh.melo.resources.stats_detail_artist_songs_count
import com.github.adriianh.melo.resources.stats_detail_no_data
import com.github.adriianh.melo.ui.components.cards.PlaylistIdentityCover
import com.github.adriianh.melo.ui.stats.DateRangeStepper
import com.github.adriianh.melo.ui.stats.PeriodSelectorBar
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val DetailDesktopBreakpoint = 840.dp

@Composable
fun StatsDetailScreen(
    type: RankingTab,
    entityId: String,
    title: String,
    subtitle: String = "",
    artworkUrl: String? = null,
    initialPeriod: StatsPeriod? = null,
    onBack: () -> Unit,
    onPlayTrack: ((Track) -> Unit)? = null,
    onOpenArtist: ((String) -> Unit)? = null,
    onOpenTrackStats: ((Track, StatsPeriod) -> Unit)? = null,
    onOpenAlbumStats: ((ArtistAlbumStat, String, StatsPeriod) -> Unit)? = null,
    onOpenAlbum: ((title: String, artist: String, artworkUrl: String?) -> Unit)? = null,
    onOpenPlaylist: ((playlistId: String, title: String, artworkUrl: String?) -> Unit)? = null,
    onReviewNeverListened: (
        (playlistId: String, title: String, artworkUrl: String?, trackIds: Set<String>) -> Unit
    )? = null,
    reduceMotion: Boolean = false,
    paddingValues: PaddingValues = PaddingValues(),
    viewModel: StatsDetailViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(type, entityId, initialPeriod) {
        viewModel.load(
            type = type,
            entityId = entityId,
            title = title,
            subtitle = subtitle,
            artworkUrl = artworkUrl,
            period = initialPeriod,
        )
    }

    val accent = state.headerTintColor ?: MaterialTheme.colorScheme.primary
    val deletedFallback = stringResource(Res.string.rankings_deleted_playlist)
    val artistSubtitle =
        (state.content as? StatsDetailContent.Artist)?.detail?.let { formatArtistSubtitle(it) }
    val playlistSubtitle =
        (state.content as? StatsDetailContent.Playlist)?.detail?.takeIf { it.totalPlaylistTracks > 0 }?.let {
            pluralStringResource(Res.plurals.playlist_track_count, it.totalPlaylistTracks, it.totalPlaylistTracks)
        }
    val (resolvedTitle, resolvedSubtitle) =
        resolveDetailHeaderMeta(state, deletedFallback, artistSubtitle, playlistSubtitle)

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MeloColors.surface0),
    ) {
        val isDesktop = maxWidth >= DetailDesktopBreakpoint
        val horizontalPad = if (isDesktop) 28.dp else 16.dp
        val isCustom = state.selectedPeriod is StatsPeriod.Custom

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.28f), MeloColors.surface0),
                            endY = 640f,
                        ),
                    ),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = horizontalPad, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                val localPlaylist = (state.content as? StatsDetailContent.Playlist)?.localPlaylist
                StatsDetailHeader(
                    type = state.type,
                    title = resolvedTitle,
                    subtitle = resolvedSubtitle,
                    artworkUrl = state.fallbackArtworkUrl,
                    tintColor = accent,
                    isDesktop = isDesktop,
                    showBackButton = true,
                    onBack = onBack,
                    topBarTrailing = {
                        DetailPeriodControls(
                            state = state,
                            isCustom = isCustom,
                            compact = !isDesktop,
                            onSelectPeriod = viewModel::selectPeriod,
                            onStepPeriod = viewModel::stepPeriod,
                            onSelectCustomRange = viewModel::selectCustomDateRange,
                            onResetPeriod = viewModel::resetPeriod,
                        )
                    },
                    customArtwork =
                        localPlaylist?.let { local ->
                            { artModifier ->
                                PlaylistIdentityCover(
                                    title = resolvedTitle,
                                    artworks = local.artworks,
                                    coverMode = local.coverMode,
                                    coverUri = local.coverUri,
                                    accent = local.accent,
                                    icon = local.icon,
                                    shape = RoundedCornerShape(16.dp),
                                    glyphSize = if (isDesktop) 42.dp else 32.dp,
                                    modifier = artModifier,
                                )
                            }
                        },
                )

                val currentArtistName =
                    (state.content as? StatsDetailContent.Artist)?.detail?.artistName.orEmpty()
                StatsDetailBody(
                    state = state,
                    isDesktop = isDesktop,
                    reduceMotion = reduceMotion,
                    accent = accent,
                    onPlayTrack = onPlayTrack,
                    onOpenArtist = onOpenArtist,
                    onOpenTrackStats =
                        onOpenTrackStats?.let { handler -> { track -> handler(track, state.selectedPeriod) } },
                    onOpenAlbumStats =
                        onOpenAlbumStats?.let { handler ->
                            { album -> handler(album, currentArtistName, state.selectedPeriod) }
                        },
                    onOpenAlbum = onOpenAlbum,
                    onOpenPlaylist = onOpenPlaylist,
                    onReviewNeverListened = onReviewNeverListened,
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun DetailPeriodControls(
    state: StatsDetailUiState,
    isCustom: Boolean,
    compact: Boolean,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onSelectCustomRange: (String, String) -> Unit,
    onResetPeriod: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PeriodSelectorBar(
            periods = state.availablePeriods,
            selected = state.selectedPeriod,
            compact = compact,
            onSelect = onSelectPeriod,
        )
        DateRangeStepper(
            range = state.displayedDateRange,
            todayIso = state.currentDateIso,
            isCustom = isCustom,
            canStepBackward = state.canStepBackward,
            canStepForward = state.canStepForward,
            onStepBackward = { onStepPeriod(-1) },
            onStepForward = { onStepPeriod(1) },
            onSelectCustomRange = onSelectCustomRange,
            onResetPeriod = onResetPeriod,
        )
    }
}

@Composable
private fun formatArtistSubtitle(detail: ArtistStatsDetail): String {
    val parts =
        buildList {
            formatEpochMonthName(detail.discoveryDateUtc)?.let { monthName ->
                add(stringResource(Res.string.stats_detail_artist_discovered_in, monthName))
            }
            if (detail.topAlbums.isNotEmpty()) {
                add(stringResource(Res.string.stats_detail_artist_albums_count, detail.topAlbums.size))
            }
            if (detail.distinctTracksPlayed > 0) {
                add(stringResource(Res.string.stats_detail_artist_songs_count, detail.distinctTracksPlayed))
            }
        }
    return parts.joinToString(" · ")
}

private fun resolveDetailHeaderMeta(
    state: StatsDetailUiState,
    deletedFallback: String,
    artistSubtitle: String?,
    playlistSubtitle: String?,
): Pair<String, String> =
    when (val content = state.content) {
        is StatsDetailContent.Song -> {
            val subtitle =
                listOfNotNull(
                    content.detail.artistName.takeIf { it.isNotBlank() },
                    content.detail.albumTitle.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
            content.detail.title.ifBlank { state.fallbackTitle } to subtitle
        }

        is StatsDetailContent.Album ->
            content.detail.title.ifBlank { state.fallbackTitle } to content.detail.artistName

        is StatsDetailContent.Artist ->
            content.detail.artistName.ifBlank { state.fallbackTitle } to artistSubtitle.orEmpty()

        is StatsDetailContent.Playlist -> {
            val title =
                content.detail.playlistName?.takeIf { it.isNotBlank() }
                    ?: state.fallbackTitle.takeIf { it.isNotBlank() }
                    ?: deletedFallback
            title to playlistSubtitle.orEmpty()
        }

        null -> state.fallbackTitle.ifBlank { deletedFallback } to state.fallbackSubtitle
    }

@Composable
internal fun StatsDetailBody(
    state: StatsDetailUiState,
    isDesktop: Boolean,
    reduceMotion: Boolean,
    accent: Color,
    onPlayTrack: ((Track) -> Unit)? = null,
    onOpenArtist: ((String) -> Unit)? = null,
    onOpenTrackStats: ((Track) -> Unit)? = null,
    onOpenAlbumStats: ((ArtistAlbumStat) -> Unit)? = null,
    onOpenAlbum: ((title: String, artist: String, artworkUrl: String?) -> Unit)? = null,
    onOpenPlaylist: ((playlistId: String, title: String, artworkUrl: String?) -> Unit)? = null,
    onReviewNeverListened: (
        (playlistId: String, title: String, artworkUrl: String?, trackIds: Set<String>) -> Unit
    )? = null,
) {
    val content = state.content
    when {
        state.isLoading && content == null ->
            Box(
                modifier = Modifier.fillMaxWidth().height(200.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = accent)
            }

        content == null ->
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.stats_detail_no_data),
                    style = MeloType.body,
                    color = MeloColors.textSecondary,
                )
            }

        content is StatsDetailContent.Song ->
            SongStatsDetailContent(
                detail = content.detail,
                isDesktop = isDesktop,
                reduceMotion = reduceMotion,
                accent = accent,
                onPlayTrack = onPlayTrack,
                onOpenArtist = onOpenArtist,
            )

        content is StatsDetailContent.Album ->
            AlbumStatsDetailContent(
                detail = content.detail,
                isDesktop = isDesktop,
                reduceMotion = reduceMotion,
                accent = accent,
                onPlayTrack = onPlayTrack,
                onOpenTrackStats = onOpenTrackStats,
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
            )

        content is StatsDetailContent.Artist ->
            ArtistStatsDetailContent(
                detail = content.detail,
                isDesktop = isDesktop,
                reduceMotion = reduceMotion,
                accent = accent,
                onPlayTrack = onPlayTrack,
                onOpenTrackStats = onOpenTrackStats,
                onOpenAlbumStats = onOpenAlbumStats,
            )

        content is StatsDetailContent.Playlist ->
            PlaylistStatsDetailContent(
                detail = content.detail,
                isDesktop = isDesktop,
                reduceMotion = reduceMotion,
                accent = accent,
                onPlayTrack = onPlayTrack,
                onOpenTrackStats = onOpenTrackStats,
                onOpenPlaylist = onOpenPlaylist,
                onReviewNeverListened = onReviewNeverListened,
            )
    }
}
