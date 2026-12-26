@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.ArtistAlbumStat
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.playlist_track_count
import com.github.adriianh.melo.resources.rankings_deleted_playlist
import com.github.adriianh.melo.resources.share_action_share
import com.github.adriianh.melo.resources.stats_detail_action_open_album
import com.github.adriianh.melo.resources.stats_detail_action_open_playlist
import com.github.adriianh.melo.resources.stats_detail_action_play
import com.github.adriianh.melo.resources.stats_detail_action_view_artist
import com.github.adriianh.melo.resources.stats_detail_action_view_in_ranking
import com.github.adriianh.melo.resources.stats_detail_artist_albums_count
import com.github.adriianh.melo.resources.stats_detail_artist_discovered_in
import com.github.adriianh.melo.resources.stats_detail_artist_songs_count
import com.github.adriianh.melo.resources.stats_detail_eyebrow_album
import com.github.adriianh.melo.resources.stats_detail_eyebrow_artist
import com.github.adriianh.melo.resources.stats_detail_eyebrow_playlist
import com.github.adriianh.melo.resources.stats_detail_eyebrow_song
import com.github.adriianh.melo.resources.stats_detail_no_data
import com.github.adriianh.melo.resources.stats_detail_playlist_created_in
import com.github.adriianh.melo.resources.stats_detail_playlist_scope_a11y
import com.github.adriianh.melo.resources.stats_detail_playlist_scope_note
import com.github.adriianh.melo.ui.components.cards.PlaylistIdentityCover
import com.github.adriianh.melo.ui.components.feedback.LocalBannerTopInset
import com.github.adriianh.melo.ui.share.LocalOnOpenShare
import com.github.adriianh.melo.ui.share.ShareDialogRequest
import com.github.adriianh.melo.ui.stats.CompactPeriodMenuChip
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.buildStatsEntityShareUrl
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
    onOpenRanking: ((RankingTab, StatsPeriod) -> Unit)? = null,
    useDynamicColor: Boolean = true,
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

    val accent =
        if (useDynamicColor) {
            state.headerTintColor ?: MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primary
        }
    val deletedFallback = stringResource(Res.string.rankings_deleted_playlist)
    val artistSubtitle =
        (state.content as? StatsDetailContent.Artist)?.detail?.let { formatArtistSubtitle(it) }
    val playlistContent = state.content as? StatsDetailContent.Playlist
    val playlistSubtitle = playlistContent?.let { formatPlaylistSubtitle(it) }
    val (resolvedTitle, resolvedSubtitle) =
        resolveDetailHeaderMeta(state, deletedFallback, artistSubtitle, playlistSubtitle)
    val eyebrow = detailEyebrowLabel(state.type)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
    ) {
        val isDesktop = maxWidth >= DetailDesktopBreakpoint
        val horizontalPad = if (isDesktop) 28.dp else 16.dp

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                            endY = 640f,
                        ),
                    ),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(top = LocalBannerTopInset.current)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = horizontalPad, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                val onOpenShare = LocalOnOpenShare.current
                val localPlaylist = playlistContent?.localPlaylist
                StatsDetailHeader(
                    type = state.type,
                    title = resolvedTitle,
                    subtitle = resolvedSubtitle,
                    artworkUrl = state.fallbackArtworkUrl,
                    tintColor = accent,
                    isDesktop = isDesktop,
                    showBackButton = true,
                    onBack = onBack,
                    eyebrow = eyebrow,
                    topBarTrailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (onOpenShare != null) {
                                IconButton(
                                    onClick = {
                                        val albumTotal =
                                            (state.content as? StatsDetailContent.Album)?.detail?.totalAlbumTracks
                                        val playlistTotal =
                                            playlistContent
                                                ?.detail
                                                ?.totalPlaylistTracks
                                                ?.takeIf { it > 0 }
                                        onOpenShare(
                                            ShareDialogRequest.Entity(
                                                tab = state.type,
                                                entityId = state.entityId,
                                                title = resolvedTitle,
                                                subtitle = resolvedSubtitle,
                                                artworkUrl = state.fallbackArtworkUrl,
                                                period = state.selectedPeriod,
                                                rank = null,
                                                totalAlbumTracks = albumTotal,
                                                totalPlaylistTracks = playlistTotal,
                                                publicUrl =
                                                    buildStatsEntityShareUrl(
                                                        tab = state.type,
                                                        entityId = state.entityId,
                                                        remotePlaylistId = localPlaylist?.remoteId,
                                                    ),
                                                preferLinkTab = false,
                                            ),
                                        )
                                    },
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = stringResource(Res.string.share_action_share),
                                        tint = MeloColors.textPrimary,
                                    )
                                }
                            }
                            CompactPeriodMenuChip(
                                periods = state.availablePeriods,
                                selected = state.selectedPeriod,
                                displayedRange = state.displayedDateRange,
                                todayIso = state.currentDateIso,
                                canStepBackward = state.canStepBackward,
                                canStepForward = state.canStepForward,
                                onSelectPeriod = viewModel::selectPeriod,
                                onStepPeriod = viewModel::stepPeriod,
                                onSelectCustomRange = viewModel::selectCustomDateRange,
                                onResetPeriod = viewModel::resetPeriod,
                                accentColor = accent,
                            )
                        }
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
                    headerActions = {
                        DetailHeaderActionsRow(
                            content = state.content,
                            accent = accent,
                            onPlayTrack = onPlayTrack,
                            onOpenArtist = onOpenArtist,
                            onOpenAlbum = onOpenAlbum,
                            onOpenPlaylist = onOpenPlaylist,
                            onViewInRanking =
                                onOpenRanking?.let { handler ->
                                    { handler(state.type, state.selectedPeriod) }
                                },
                        )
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
                    onOpenTrackStats =
                        onOpenTrackStats?.let { handler -> { track -> handler(track, state.selectedPeriod) } },
                    onOpenAlbumStats =
                        onOpenAlbumStats?.let { handler ->
                            { album -> handler(album, currentArtistName, state.selectedPeriod) }
                        },
                    onOpenPlaylist = onOpenPlaylist,
                    onReviewNeverListened = onReviewNeverListened,
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun detailEyebrowLabel(type: RankingTab): String =
    when (type) {
        RankingTab.SONGS -> stringResource(Res.string.stats_detail_eyebrow_song)
        RankingTab.ALBUMS -> stringResource(Res.string.stats_detail_eyebrow_album)
        RankingTab.ARTISTS -> stringResource(Res.string.stats_detail_eyebrow_artist)
        RankingTab.PLAYLISTS -> stringResource(Res.string.stats_detail_eyebrow_playlist)
    }

@Composable
private fun formatPlaylistSubtitle(content: StatsDetailContent.Playlist): String {
    val parts =
        buildList {
            if (content.detail.totalPlaylistTracks > 0) {
                add(
                    pluralStringResource(
                        Res.plurals.playlist_track_count,
                        content.detail.totalPlaylistTracks,
                        content.detail.totalPlaylistTracks,
                    ),
                )
            }
            val createdAt = content.localPlaylist?.createdAt?.takeIf { it > 0L }
            formatEpochMonthName(createdAt)?.let { month ->
                add(stringResource(Res.string.stats_detail_playlist_created_in, month))
            }
        }
    return parts.joinToString(" · ")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailHeaderActionsRow(
    content: StatsDetailContent?,
    accent: Color,
    onPlayTrack: ((Track) -> Unit)?,
    onOpenArtist: ((String) -> Unit)?,
    onOpenAlbum: ((title: String, artist: String, artworkUrl: String?) -> Unit)?,
    onOpenPlaylist: ((playlistId: String, title: String, artworkUrl: String?) -> Unit)?,
    onViewInRanking: (() -> Unit)? = null,
) {
    val primaryColors =
        ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = detailPrimaryButtonContentColor(accent),
        )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (content) {
            is StatsDetailContent.Song ->
                SongHeaderActions(
                    detail = content.detail,
                    primaryColors = primaryColors,
                    onPlayTrack = onPlayTrack,
                    onOpenArtist = onOpenArtist,
                )

            is StatsDetailContent.Album ->
                AlbumHeaderActions(
                    detail = content.detail,
                    primaryColors = primaryColors,
                    onOpenAlbum = onOpenAlbum,
                    onOpenArtist = onOpenArtist,
                )

            is StatsDetailContent.Playlist ->
                PlaylistHeaderActions(
                    detail = content.detail,
                    primaryColors = primaryColors,
                    onOpenPlaylist = onOpenPlaylist,
                )

            else -> Unit
        }
        if (onViewInRanking != null) {
            OutlinedButton(
                onClick = onViewInRanking,
                shape = CircleShape,
                border = BorderStroke(1.dp, MeloColors.glassBorder),
                contentPadding = PaddingValues(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 38.dp),
            ) {
                Text(
                    text = stringResource(Res.string.stats_detail_action_view_in_ranking),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MeloColors.textPrimary,
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MeloColors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun SongHeaderActions(
    detail: com.github.adriianh.core.domain.model.SongStatsDetail,
    primaryColors: androidx.compose.material3.ButtonColors,
    onPlayTrack: ((Track) -> Unit)?,
    onOpenArtist: ((String) -> Unit)?,
) {
    if (onPlayTrack == null && (onOpenArtist == null || detail.artistName.isBlank())) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onPlayTrack != null) {
            Button(
                onClick = {
                    onPlayTrack(
                        Track(
                            id = detail.trackId,
                            title = detail.title,
                            artist = detail.artistName,
                            album = detail.albumTitle,
                            durationMs = 0L,
                            genres = emptyList(),
                            artworkUrl = detail.artworkUrl,
                            sourceId = detail.trackId,
                        ),
                    )
                },
                shape = CircleShape,
                colors = primaryColors,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 38.dp),
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(Res.string.stats_detail_action_play),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (onOpenArtist != null && detail.artistName.isNotBlank()) {
            OutlinedButton(
                onClick = { onOpenArtist(detail.artistName) },
                shape = CircleShape,
                border = BorderStroke(1.dp, MeloColors.glassBorder),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 38.dp),
            ) {
                Text(
                    text = stringResource(Res.string.stats_detail_action_view_artist),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MeloColors.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun AlbumHeaderActions(
    detail: com.github.adriianh.core.domain.model.AlbumStatsDetail,
    primaryColors: androidx.compose.material3.ButtonColors,
    onOpenAlbum: ((title: String, artist: String, artworkUrl: String?) -> Unit)?,
    onOpenArtist: ((String) -> Unit)?,
) {
    val canOpenAlbum = onOpenAlbum != null && detail.title.isNotBlank()
    val canOpenArtist = onOpenArtist != null && detail.artistName.isNotBlank()
    if (!canOpenAlbum && !canOpenArtist) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (canOpenAlbum) {
            Button(
                onClick = { onOpenAlbum(detail.title, detail.artistName, detail.artworkUrl) },
                shape = CircleShape,
                colors = primaryColors,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 38.dp),
            ) {
                Icon(Icons.Default.Album, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.stats_detail_action_open_album),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (canOpenArtist) {
            OutlinedButton(
                onClick = { onOpenArtist(detail.artistName) },
                shape = CircleShape,
                border = BorderStroke(1.dp, MeloColors.glassBorder),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 38.dp),
            ) {
                Text(
                    text = stringResource(Res.string.stats_detail_action_view_artist),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MeloColors.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun PlaylistHeaderActions(
    detail: com.github.adriianh.core.domain.model.PlaylistStatsDetail,
    primaryColors: androidx.compose.material3.ButtonColors,
    onOpenPlaylist: ((playlistId: String, title: String, artworkUrl: String?) -> Unit)?,
) {
    var showScopeInfo by remember { mutableStateOf(false) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!detail.isDeleted && onOpenPlaylist != null) {
            Button(
                onClick = {
                    onOpenPlaylist(detail.playlistId, detail.playlistName.orEmpty(), detail.artworkUrl)
                },
                shape = CircleShape,
                colors = primaryColors,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 38.dp),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.stats_detail_action_open_playlist),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Box {
            IconButton(
                onClick = { showScopeInfo = true },
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = stringResource(Res.string.stats_detail_playlist_scope_a11y),
                    tint = MeloColors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(
                expanded = showScopeInfo,
                onDismissRequest = { showScopeInfo = false },
                shape = RoundedCornerShape(14.dp),
                containerColor = MeloColors.surface1,
                border = BorderStroke(1.dp, MeloColors.glassBorder),
                modifier = Modifier.width(260.dp),
            ) {
                Text(
                    text = stringResource(Res.string.stats_detail_playlist_scope_note),
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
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
    onOpenTrackStats: ((Track) -> Unit)? = null,
    onOpenAlbumStats: ((ArtistAlbumStat) -> Unit)? = null,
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
            )

        content is StatsDetailContent.Album ->
            AlbumStatsDetailContent(
                detail = content.detail,
                isDesktop = isDesktop,
                reduceMotion = reduceMotion,
                accent = accent,
                onPlayTrack = onPlayTrack,
                onOpenTrackStats = onOpenTrackStats,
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
