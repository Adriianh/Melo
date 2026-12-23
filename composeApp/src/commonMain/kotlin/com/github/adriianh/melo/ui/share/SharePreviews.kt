@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AlbumStatsDetail
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.PlaylistStatsDetail
import com.github.adriianh.core.domain.model.RankDelta
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingPageData
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.RecordDayStat
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareCardStyle
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.core.domain.model.SongStatsDetail
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StreakStat
import com.github.adriianh.core.domain.model.TimeBucketStat
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.melo.ui.share.cards.EntityShareCard
import com.github.adriianh.melo.ui.share.cards.RankingShareCard
import com.github.adriianh.melo.ui.share.tabs.ShareLinkTab
import com.github.adriianh.melo.ui.share.tabs.ShareQrTab
import com.github.adriianh.melo.util.AccentPalette

private val PreviewDate = CurrentStatsDate(2026, 12, 1)
private val PreviewPeriod = StatsPeriod.Year(2026)

private fun previewTrack(
    id: String,
    title: String,
    artist: String = "Costa Norte",
) = Track(
    id = id,
    title = title,
    artist = artist,
    album = "Dos veranos",
    durationMs = 210_000L,
    genres = emptyList(),
    artworkUrl = null,
    sourceId = id,
)

private val PreviewMonthlyBuckets =
    listOf(3L, 5L, 8L, 6L, 9L, 14L, 10L, 12L, 18L, 26L, 15L, 7L).mapIndexed { index, hours ->
        val month = (index + 1).toString().padStart(2, '0')
        TimeBucketStat(bucketKey = "2026-$month", totalMs = hours * 3_600_000L, playCount = (hours * 10).toInt())
    }

private val PreviewArtistDetail =
    ArtistStatsDetail(
        artistId = "costa norte",
        artistName = "Costa Norte",
        artworkUrl = null,
        period = PreviewPeriod,
        playCount = 3120,
        totalMs = 142L * 3_600_000L,
        distinctTracksPlayed = 34,
        libraryTrackCount = 40,
        longestStreak = StreakStat(18, "2026-10-01", "2026-10-18"),
        discoveryDateUtc = 1_710_201_600_000L,
        firstTrackTitle = "Camino de vuelta",
        shareOfTotalTime = 0.28f,
        recordDay = RecordDayStat("2026-10-14", playCount = 41, totalMs = 8_200_000L),
        timeByMonth = PreviewMonthlyBuckets,
        hourlyDistribution = emptyList(),
        peakHour = 23,
        topTracks =
            listOf(
                TrackStat(previewTrack("1", "Camino de vuelta"), playCount = 214, totalMs = 45_000_000L),
                TrackStat(previewTrack("2", "Humo azul"), playCount = 187, totalMs = 39_000_000L),
                TrackStat(previewTrack("3", "Brújula"), playCount = 162, totalMs = 34_000_000L),
            ),
        topAlbums = emptyList(),
    )

private val PreviewAlbumDetail =
    AlbumStatsDetail(
        albumId = "MPREb_preview",
        title = "Dos veranos",
        artistName = "Costa Norte",
        artworkUrl = null,
        period = PreviewPeriod,
        playCount = 1240,
        totalMs = 21L * 3_600_000L,
        firstPlayedUtc = 1_710_201_600_000L,
        lastPlayedUtc = 1_760_000_000_000L,
        recordDay = RecordDayStat("2026-08-19", playCount = 28, totalMs = 5_400_000L),
        completionRate = 0.86f,
        listenedTrackCount = 8,
        totalAlbumTracks = 10,
        timeByMonth = PreviewMonthlyBuckets,
        hourlyDistribution = emptyList(),
        peakHour = 21,
        sources = emptyList(),
        topTracks =
            listOf(
                TrackStat(previewTrack("11", "Valle alto"), playCount = 98, totalMs = 19_000_000L),
                TrackStat(previewTrack("12", "Sal y arena"), playCount = 84, totalMs = 17_000_000L),
                TrackStat(previewTrack("13", "Brújula"), playCount = 77, totalMs = 15_000_000L),
            ),
    )

private val PreviewSongDetail =
    SongStatsDetail(
        trackId = "yt:abc123",
        title = "Camino de vuelta",
        artistId = "costa norte",
        artistName = "Costa Norte",
        albumId = "MPREb_preview",
        albumTitle = "Dos veranos",
        artworkUrl = null,
        period = PreviewPeriod,
        playCount = 214,
        totalMs = 12L * 3_600_000L,
        firstPlayedUtc = 1_710_201_600_000L,
        lastPlayedUtc = 1_760_000_000_000L,
        recordDay = RecordDayStat("2026-10-14", playCount = 16, totalMs = 3_100_000L),
        completionRate = 0.92f,
        timeByMonth = PreviewMonthlyBuckets,
        hourlyDistribution = emptyList(),
        peakHour = 23,
        sources = emptyList(),
    )

private val PreviewPlaylistDetail =
    PlaylistStatsDetail(
        playlistId = "local:1",
        playlistName = "Road trip",
        artworkUrl = null,
        isDeleted = false,
        isLocalEditable = true,
        period = PreviewPeriod,
        playCount = 980,
        totalMs = 64L * 3_600_000L,
        shareOfTotalTime = 0.12f,
        lastPlayedUtc = 1_760_000_000_000L,
        distinctTracksPlayed = 72,
        totalPlaylistTracks = 118,
        coverageFraction = 0.61f,
        peakWeekdays = listOf(4, 5),
        topTracks =
            listOf(
                TrackStat(previewTrack("1", "Camino de vuelta"), playCount = 214, totalMs = 45_000_000L),
                TrackStat(previewTrack("2", "Humo azul"), playCount = 187, totalMs = 39_000_000L),
                TrackStat(previewTrack("3", "Brújula"), playCount = 162, totalMs = 34_000_000L),
                TrackStat(previewTrack("4", "Sal y arena"), playCount = 121, totalMs = 25_000_000L),
            ),
        neverListenedTracks = emptyList(),
    )

private val PreviewRankingPage =
    RankingPageData(
        tab = RankingTab.ARTISTS,
        period = PreviewPeriod,
        sort = RankingSort.MINUTES,
        periodTotalMs = 320L * 3_600_000L,
        periodTotalPlays = 8400,
        entries =
            listOf(
                RankingEntry(1, "1", "Costa Norte", "Artista", null, 3120, 142L * 3_600_000L, 0.44f, RankDelta.Same),
                RankingEntry(2, "2", "Nube Baja", "Artista", null, 1840, 88L * 3_600_000L, 0.27f, RankDelta.Up(1)),
                RankingEntry(3, "3", "Mar Abierto", "Artista", null, 1290, 56L * 3_600_000L, 0.17f, RankDelta.Down(1)),
                RankingEntry(4, "4", "Luz de Faro", "Artista", null, 980, 41L * 3_600_000L, 0.13f, RankDelta.New),
                RankingEntry(5, "5", "Brisa Sur", "Artista", null, 740, 29L * 3_600_000L, 0.09f, RankDelta.Same),
            ),
    )

private fun previewTheme(seed: Color): ShareCardTheme =
    ShareCardPalette.resolve(
        style = ShareCardStyle.COVER,
        coverPalette = AccentPalette(dominant = seed, onDominant = Color.White, rawDominant = seed),
    )

@Preview
@Composable
private fun RankingCard9x16Preview() {
    Box(modifier = Modifier.size(360.dp, 640.dp)) {
        RankingShareCard(
            tab = RankingTab.ARTISTS,
            period = PreviewPeriod,
            page = PreviewRankingPage,
            topCount = 5,
            sort = RankingSort.MINUTES,
            format = ShareCardFormat.STORY_9_16,
            theme = previewTheme(Color(0xFF6B3FA0)),
            artworks = emptyMap(),
            username = "@adrian",
        )
    }
}

@Preview
@Composable
private fun RankingCard1x1Preview() {
    Box(modifier = Modifier.size(360.dp, 360.dp)) {
        RankingShareCard(
            tab = RankingTab.ARTISTS,
            period = PreviewPeriod,
            page = PreviewRankingPage,
            topCount = 5,
            sort = RankingSort.MINUTES,
            format = ShareCardFormat.SQUARE_1_1,
            theme = previewTheme(Color(0xFF6B3FA0)),
            artworks = emptyMap(),
            username = null,
        )
    }
}

@Preview
@Composable
private fun RankingCard16x9Preview() {
    Box(modifier = Modifier.size(640.dp, 360.dp)) {
        RankingShareCard(
            tab = RankingTab.ARTISTS,
            period = PreviewPeriod,
            page = PreviewRankingPage,
            topCount = 5,
            sort = RankingSort.PLAYS,
            format = ShareCardFormat.LANDSCAPE_16_9,
            theme = ShareCardPalette.resolve(ShareCardStyle.DARK, AccentPalette(Color.Gray, Color.White)),
            artworks = emptyMap(),
            username = null,
        )
    }
}

@Preview
@Composable
private fun EntityCardsAllFour9x16Preview() {
    Row(
        modifier = Modifier.background(Color(0xFF141311)).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(modifier = Modifier.size(360.dp, 640.dp)) {
            EntityShareCard(
                detail = ShareEntityDetail.Artist(PreviewArtistDetail),
                fallbackTitle = "Costa Norte",
                period = PreviewPeriod,
                currentDate = PreviewDate,
                useUtcDates = true,
                rank = 1,
                fields = ShareEntityField.defaultSelectedFor(RankingTab.ARTISTS),
                format = ShareCardFormat.STORY_9_16,
                theme = previewTheme(Color(0xFF6D28D9)),
                artworks = emptyMap(),
                accountHandle = "@adrian",
            )
        }
        Box(modifier = Modifier.size(360.dp, 640.dp)) {
            EntityShareCard(
                detail = ShareEntityDetail.Album(PreviewAlbumDetail),
                fallbackTitle = "Dos veranos",
                period = PreviewPeriod,
                currentDate = PreviewDate,
                useUtcDates = true,
                rank = 3,
                fields = ShareEntityField.defaultSelectedFor(RankingTab.ALBUMS),
                format = ShareCardFormat.STORY_9_16,
                theme = previewTheme(Color(0xFF059669)),
                artworks = emptyMap(),
                accountHandle = null,
            )
        }
        Box(modifier = Modifier.size(360.dp, 640.dp)) {
            EntityShareCard(
                detail = ShareEntityDetail.Song(PreviewSongDetail),
                fallbackTitle = "Camino de vuelta",
                period = PreviewPeriod,
                currentDate = PreviewDate,
                useUtcDates = true,
                rank = 1,
                fields = ShareEntityField.defaultSelectedFor(RankingTab.SONGS),
                format = ShareCardFormat.STORY_9_16,
                theme = previewTheme(Color(0xFFBE185D)),
                artworks = emptyMap(),
                accountHandle = null,
            )
        }
        Box(modifier = Modifier.size(360.dp, 640.dp)) {
            EntityShareCard(
                detail = ShareEntityDetail.Playlist(PreviewPlaylistDetail, "Road trip"),
                fallbackTitle = "Road trip",
                period = PreviewPeriod,
                currentDate = PreviewDate,
                useUtcDates = true,
                rank = 2,
                fields = ShareEntityField.defaultSelectedFor(RankingTab.PLAYLISTS),
                format = ShareCardFormat.STORY_9_16,
                theme = previewTheme(Color(0xFF1D4ED8)),
                artworks = emptyMap(),
                accountHandle = null,
            )
        }
    }
}

@Preview
@Composable
private fun ArtistCardMinimalStandardCompletePreview() {
    val theme = previewTheme(Color(0xFF6D28D9))
    Row(
        modifier = Modifier.background(Color(0xFF141311)).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(modifier = Modifier.size(360.dp, 640.dp)) {
            EntityShareCard(
                detail = ShareEntityDetail.Artist(PreviewArtistDetail),
                fallbackTitle = "Costa Norte",
                period = PreviewPeriod,
                currentDate = PreviewDate,
                useUtcDates = true,
                rank = 1,
                fields = setOf(ShareEntityField.PLAYS, ShareEntityField.RANK_POSITION),
                format = ShareCardFormat.STORY_9_16,
                theme = theme,
                artworks = emptyMap(),
                accountHandle = "@adrian",
            )
        }
        Box(modifier = Modifier.size(360.dp, 640.dp)) {
            EntityShareCard(
                detail = ShareEntityDetail.Artist(PreviewArtistDetail),
                fallbackTitle = "Costa Norte",
                period = PreviewPeriod,
                currentDate = PreviewDate,
                useUtcDates = true,
                rank = 1,
                fields = ShareEntityField.defaultSelectedFor(RankingTab.ARTISTS),
                format = ShareCardFormat.STORY_9_16,
                theme = theme,
                artworks = emptyMap(),
                accountHandle = "@adrian",
            )
        }
        Box(modifier = Modifier.size(360.dp, 640.dp)) {
            EntityShareCard(
                detail = ShareEntityDetail.Artist(PreviewArtistDetail),
                fallbackTitle = "Costa Norte",
                period = PreviewPeriod,
                currentDate = PreviewDate,
                useUtcDates = true,
                rank = 1,
                fields = ShareEntityField.availableFor(RankingTab.ARTISTS).toSet(),
                format = ShareCardFormat.STORY_9_16,
                theme = theme,
                artworks = emptyMap(),
                accountHandle = "@adrian",
            )
        }
    }
}

@Preview
@Composable
private fun EntityCardsSquareAndLandscapePreview() {
    Row(
        modifier = Modifier.background(Color(0xFF141311)).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(modifier = Modifier.size(360.dp, 360.dp)) {
            EntityShareCard(
                detail = ShareEntityDetail.Artist(PreviewArtistDetail),
                fallbackTitle = "Costa Norte",
                period = PreviewPeriod,
                currentDate = PreviewDate,
                useUtcDates = true,
                rank = 1,
                fields = ShareEntityField.defaultSelectedFor(RankingTab.ARTISTS),
                format = ShareCardFormat.SQUARE_1_1,
                theme = previewTheme(Color(0xFF6D28D9)),
                artworks = emptyMap(),
                accountHandle = null,
            )
        }
        Box(modifier = Modifier.size(360.dp, 360.dp)) {
            EntityShareCard(
                detail = ShareEntityDetail.Album(PreviewAlbumDetail),
                fallbackTitle = "Dos veranos",
                period = PreviewPeriod,
                currentDate = PreviewDate,
                useUtcDates = true,
                rank = 3,
                fields = ShareEntityField.defaultSelectedFor(RankingTab.ALBUMS),
                format = ShareCardFormat.SQUARE_1_1,
                theme = previewTheme(Color(0xFF059669)),
                artworks = emptyMap(),
                accountHandle = null,
            )
        }
        Box(modifier = Modifier.size(640.dp, 360.dp)) {
            EntityShareCard(
                detail = ShareEntityDetail.Song(PreviewSongDetail),
                fallbackTitle = "Camino de vuelta",
                period = PreviewPeriod,
                currentDate = PreviewDate,
                useUtcDates = true,
                rank = 1,
                fields = ShareEntityField.defaultSelectedFor(RankingTab.SONGS),
                format = ShareCardFormat.LANDSCAPE_16_9,
                theme = previewTheme(Color(0xFFBE185D)),
                artworks = emptyMap(),
                accountHandle = null,
            )
        }
    }
}

@Preview
@Composable
private fun ShareLinkPublicAndPrivatePreview() {
    val publicState =
        ShareUiState(
            request =
                ShareDialogRequest.Entity(
                    tab = RankingTab.SONGS,
                    entityId = "yt:abc123",
                    title = "Camino de vuelta",
                    subtitle = "Costa Norte",
                    period = PreviewPeriod,
                    publicUrl = "https://music.youtube.com/watch?v=abc123",
                ),
            selectedTab = RankingTab.SONGS,
            period = PreviewPeriod,
        )
    val privateState =
        ShareUiState(
            request =
                ShareDialogRequest.Entity(
                    tab = RankingTab.PLAYLISTS,
                    entityId = "local:1",
                    title = "Road trip",
                    period = PreviewPeriod,
                    publicUrl = null,
                ),
            selectedTab = RankingTab.PLAYLISTS,
            period = PreviewPeriod,
        )
    Column(
        modifier = Modifier.background(ShareDialogColors.Surface).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ShareLinkTab(
            state = publicState,
            compact = false,
            onCopyLink = {},
            onOpenLink = {},
            onShareLink = {},
            onSwitchToCard = {},
        )
        ShareLinkTab(
            state = privateState,
            compact = false,
            onCopyLink = {},
            onOpenLink = {},
            onShareLink = {},
            onSwitchToCard = {},
        )
    }
}

@Preview
@Composable
private fun ShareQrWithLogoPreview() {
    val state =
        ShareUiState(
            request =
                ShareDialogRequest.Entity(
                    tab = RankingTab.ARTISTS,
                    entityId = "UC12345",
                    title = "Costa Norte",
                    period = PreviewPeriod,
                    publicUrl = "https://music.youtube.com/channel/UC12345",
                ),
            selectedTab = RankingTab.ARTISTS,
            period = PreviewPeriod,
            qrIncludeLogo = true,
        )
    Box(modifier = Modifier.background(ShareDialogColors.Surface).padding(20.dp)) {
        ShareQrTab(
            state = state,
            compact = false,
            onToggleIncludeLogo = {},
            onSwitchToCard = {},
        )
    }
}
