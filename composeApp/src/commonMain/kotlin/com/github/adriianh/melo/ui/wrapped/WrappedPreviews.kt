@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.github.adriianh.core.domain.model.ArtistStat
import com.github.adriianh.core.domain.model.GenreStat
import com.github.adriianh.core.domain.model.HourStat
import com.github.adriianh.core.domain.model.ListeningArchetype
import com.github.adriianh.core.domain.model.NewVsRepeatArtistsStat
import com.github.adriianh.core.domain.model.RankDelta
import com.github.adriianh.core.domain.model.RecordDayStat
import com.github.adriianh.core.domain.model.StreakStat
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.core.domain.model.WeekdayGenreHighlight
import com.github.adriianh.core.domain.model.WrappedAlbumStat
import com.github.adriianh.core.domain.model.WrappedLoopRecord
import com.github.adriianh.core.domain.model.WrappedPlaylistStat
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.core.domain.model.WrappedTopArtistHighlight
import com.github.adriianh.core.domain.model.WrappedYearTrackMoment
import com.github.adriianh.melo.ui.wrapped.cards.WrappedAlbumsDiscoveryCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedBookendsCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedGenresCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedHabitsCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedIntroCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedMinutesCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedPeakHourCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedSummaryCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedTopArtistCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedTopPlaylistsCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedTopSongsCard
import com.github.adriianh.melo.ui.wrapped.desktop.WrappedDesktopAlbumsView
import com.github.adriianh.melo.ui.wrapped.desktop.WrappedDesktopBookendsView
import com.github.adriianh.melo.ui.wrapped.desktop.WrappedDesktopCoverView
import com.github.adriianh.melo.ui.wrapped.desktop.WrappedDesktopHabitsView
import com.github.adriianh.melo.ui.wrapped.desktop.WrappedDesktopPeakHourAndGenresView
import com.github.adriianh.melo.ui.wrapped.desktop.WrappedDesktopPlaylistsSummaryView
import com.github.adriianh.melo.ui.wrapped.desktop.WrappedDesktopShell
import com.github.adriianh.melo.ui.wrapped.desktop.WrappedDesktopSongsView
import com.github.adriianh.melo.ui.wrapped.desktop.WrappedDesktopTopArtistView

private val sampleTrack =
    Track(
        id = "1",
        title = "Bohemian Rhapsody",
        artist = "Queen",
        album = "A Night at the Opera",
        durationMs = 354_000L,
        genres = listOf("Rock"),
        artworkUrl = null,
        sourceId = null,
    )

private val sampleWrappedSummary =
    WrappedSummary(
        year = 2025,
        totalMs = 18_400_000L,
        playCount = 142,
        distinctTracks = 98,
        distinctArtists = 45,
        peakMonthKey = "2025-11",
        peakMonthMs = 5_400_000L,
        monthlyTotalsMs =
            listOf(
                1_200_000L,
                1_500_000L,
                2_100_000L,
                1_800_000L,
                2_400_000L,
                3_000_000L,
                2_800_000L,
                3_200_000L,
                4_100_000L,
                4_800_000L,
                5_400_000L,
                3_900_000L,
            ),
        topTracks =
            listOf(
                TrackStat(track = sampleTrack, playCount = 45, totalMs = 5_400_000L),
                TrackStat(
                    track = sampleTrack.copy(id = "2", title = "Hotel California", artist = "Eagles"),
                    playCount = 38,
                    totalMs = 4_200_000L,
                ),
                TrackStat(
                    track = sampleTrack.copy(id = "3", title = "Stairway to Heaven", artist = "Led Zeppelin"),
                    playCount = 29,
                    totalMs = 3_800_000L,
                ),
                TrackStat(
                    track = sampleTrack.copy(id = "4", title = "Comfortably Numb", artist = "Pink Floyd"),
                    playCount = 22,
                    totalMs = 2_900_000L,
                ),
                TrackStat(
                    track = sampleTrack.copy(id = "5", title = "Starman", artist = "David Bowie"),
                    playCount = 18,
                    totalMs = 2_100_000L,
                ),
            ),
        topArtists =
            listOf(
                ArtistStat(artist = "Queen", playCount = 60, totalMs = 7_200_000L),
                ArtistStat(artist = "Pink Floyd", playCount = 45, totalMs = 5_400_000L),
                ArtistStat(artist = "Eagles", playCount = 38, totalMs = 4_200_000L),
                ArtistStat(artist = "Led Zeppelin", playCount = 29, totalMs = 3_800_000L),
                ArtistStat(artist = "David Bowie", playCount = 25, totalMs = 3_100_000L),
            ),
        hourlyDistribution =
            List(24) { hour ->
                HourStat(hour = hour, totalMs = if ((hour in 18..22)) hour * 100_000L else 20_000L, playCount = 10)
            },
        peakHour = 20,
        peakHourShareFraction = 0.28f,
        genres =
            listOf(
                GenreStat(genre = "Rock", totalMs = 9_200_000L, playCount = 70, shareFraction = 0.50f),
                GenreStat(genre = "Classic Rock", totalMs = 5_500_000L, playCount = 40, shareFraction = 0.30f),
                GenreStat(genre = "Art Rock", totalMs = 2_700_000L, playCount = 20, shareFraction = 0.15f),
                GenreStat(genre = "Other", totalMs = 1_000_000L, playCount = 12, shareFraction = 0.05f, isOther = true),
            ),
        secondaryWeekdayGenre = WeekdayGenreHighlight(weekday = 4, genre = "Classic Rock"),
        heroArtworkUrl = null,
        topPlaylists =
            listOf(
                WrappedPlaylistStat(
                    playlistId = "p1",
                    name = "Rock Classics",
                    artworkUrl = null,
                    playCount = 120,
                    totalMs = 14_400_000L,
                    shareFraction = 0.45f,
                    distinctTracksPlayed = 35,
                    totalPlaylistTracks = 50,
                    peakWeekdays = listOf(1, 5),
                ),
                WrappedPlaylistStat(
                    playlistId = "p2",
                    name = "Late Night Vibes",
                    artworkUrl = null,
                    playCount = 85,
                    totalMs = 9_600_000L,
                    shareFraction = 0.30f,
                    distinctTracksPlayed = 24,
                    totalPlaylistTracks = 40,
                    peakWeekdays = listOf(6, 7),
                ),
            ),
        topArtistHighlight =
            WrappedTopArtistHighlight(
                artistId = "a1",
                artistName = "Queen",
                artworkUrl = null,
                totalMs = 7_200_000L,
                playCount = 60,
                shareFraction = 0.39f,
                rankDelta = RankDelta.Up(2),
                longestStreak = StreakStat(14, "2025-03-01", "2025-03-14"),
                firstPlayedUtc = 1704067200000L,
                firstTrackTitle = "Bohemian Rhapsody",
                recordDay = RecordDayStat("2025-11-15", 15, 1_800_000L),
                topTrackTitle = "Bohemian Rhapsody",
                topTrackPlayCount = 45,
            ),
        archetype = ListeningArchetype.NIGHT_OWL,
        topAlbums =
            listOf(
                WrappedAlbumStat(
                    albumId = "al1",
                    title = "A Night at the Opera",
                    artist = "Queen",
                    artworkUrl = null,
                    playCount = 50,
                    totalMs = 6_000_000L,
                    distinctTracksPlayed = 12,
                    totalAlbumTracks = 12,
                    completionRate = 0.95f,
                ),
                WrappedAlbumStat(
                    albumId = "al2",
                    title = "Hotel California",
                    artist = "Eagles",
                    artworkUrl = null,
                    playCount = 38,
                    totalMs = 4_500_000L,
                    distinctTracksPlayed = 9,
                    totalAlbumTracks = 9,
                    completionRate = 0.88f,
                ),
            ),
        newVsRepeatArtists = NewVsRepeatArtistsStat(newArtists = 18, repeatArtists = 27),
        firstTrackOfYear =
            WrappedYearTrackMoment(
                trackId = "1",
                title = "Bohemian Rhapsody",
                artist = "Queen",
                artworkUrl = null,
                localDateIso = "2025-01-01",
            ),
        lastTrackOfYear =
            WrappedYearTrackMoment(
                trackId = "5",
                title = "Starman",
                artist = "David Bowie",
                artworkUrl = null,
                localDateIso = "2025-12-31",
            ),
        mostMusicalDay = RecordDayStat(localDateIso = "2025-11-15", playCount = 28, totalMs = 3_600_000L),
        mostMusicalDayTopTrack = "Bohemian Rhapsody",
        maxSingleDayLoop =
            WrappedLoopRecord(
                trackId = "1",
                title = "Bohemian Rhapsody",
                artist = "Queen",
                localDateIso = "2025-11-15",
                playCount = 12,
            ),
        offlineMs = 4_200_000L,
        skipRate = 0.12f,
    )

private val samplePalette = WrappedPalette.default

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun WrappedStoryPagerPreview() {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center,
    ) {
        WrappedStoryPager(
            summary = sampleWrappedSummary,
            palette = samplePalette,
            effectiveReduceMotion = true,
            autoAdvanceDisabled = false,
            isExporting = false,
            onClose = {},
            initialPage = 0,
            onShareImage = { _, _ -> },
            onSaveImage = { _, _ -> },
        )
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun WrappedStoryPagerTopSongsPreview() {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center,
    ) {
        WrappedStoryPager(
            summary = sampleWrappedSummary,
            palette = samplePalette,
            effectiveReduceMotion = true,
            autoAdvanceDisabled = false,
            isExporting = false,
            onClose = {},
            initialPage = 2,
            onShareImage = { _, _ -> },
            onSaveImage = { _, _ -> },
        )
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun WrappedStoryPagerTopArtistPreview() {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center,
    ) {
        WrappedStoryPager(
            summary = sampleWrappedSummary,
            palette = samplePalette,
            effectiveReduceMotion = true,
            autoAdvanceDisabled = false,
            isExporting = false,
            onClose = {},
            initialPage = 6,
            onShareImage = { _, _ -> },
            onSaveImage = { _, _ -> },
        )
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun WrappedStoryPagerHabitsPreview() {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center,
    ) {
        WrappedStoryPager(
            summary = sampleWrappedSummary,
            palette = samplePalette,
            effectiveReduceMotion = true,
            autoAdvanceDisabled = false,
            isExporting = false,
            onClose = {},
            initialPage = 7,
            onShareImage = { _, _ -> },
            onSaveImage = { _, _ -> },
        )
    }
}

@Preview(widthDp = 390, heightDp = 800)
@Composable
private fun WrappedStoryPagerPosterPreview() {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center,
    ) {
        WrappedStoryPager(
            summary = sampleWrappedSummary,
            palette = samplePalette,
            effectiveReduceMotion = true,
            autoAdvanceDisabled = false,
            isExporting = false,
            onClose = {},
            initialPage = 10,
            onShareImage = { _, _ -> },
            onSaveImage = { _, _ -> },
        )
    }
}

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun WrappedIntroCardPreview() {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        WrappedIntroCard(
            summary = sampleWrappedSummary,
            theme = samplePalette.intro,
        )
    }
}

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun WrappedMinutesCardPreview() {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        WrappedMinutesCard(
            summary = sampleWrappedSummary,
            theme = samplePalette.minutes,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun WrappedTopSongsCardPreview() {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        WrappedTopSongsCard(
            summary = sampleWrappedSummary,
            theme = samplePalette.topSongs,
        )
    }
}

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun WrappedPeakHourCardPreview() {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        WrappedPeakHourCard(
            summary = sampleWrappedSummary,
            theme = samplePalette.peakHour,
        )
    }
}

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun WrappedGenresCardPreview() {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        WrappedGenresCard(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun WrappedTopPlaylistsCardPreview() {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        WrappedTopPlaylistsCard(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun WrappedTopArtistCardPreview() {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        WrappedTopArtistCard(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun WrappedHabitsCardPreview() {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        WrappedHabitsCard(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun WrappedAlbumsDiscoveryCardPreview() {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        WrappedAlbumsDiscoveryCard(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun WrappedBookendsCardPreview() {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        WrappedBookendsCard(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun WrappedSummaryCardPreview() {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        WrappedSummaryCard(
            summary = sampleWrappedSummary,
            theme = samplePalette.summary,
            isExporting = false,
            onShareImage = {},
            onSaveImage = {},
        )
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun WrappedDesktopShellPreview() {
    Box(
        modifier = Modifier.fillMaxSize().background(WrappedColors.Background),
    ) {
        WrappedDesktopShell(
            summary = sampleWrappedSummary,
            palette = samplePalette,
            reduceMotion = true,
            isExporting = false,
            onClose = {},
            onShareImage = { _, _ -> },
            onSaveImage = { _, _ -> },
        )
    }
}

@Preview(widthDp = 1000, heightDp = 650)
@Composable
private fun WrappedDesktopCoverPreview() {
    Box(modifier = Modifier.fillMaxSize().background(WrappedColors.Background)) {
        WrappedDesktopCoverView(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 1000, heightDp = 650)
@Composable
private fun WrappedDesktopSongsPreview() {
    Box(modifier = Modifier.fillMaxSize().background(WrappedColors.Background)) {
        WrappedDesktopSongsView(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 1000, heightDp = 650)
@Composable
private fun WrappedDesktopPeakHourAndGenresPreview() {
    Box(modifier = Modifier.fillMaxSize().background(WrappedColors.Background)) {
        WrappedDesktopPeakHourAndGenresView(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 1000, heightDp = 650)
@Composable
private fun WrappedDesktopArtistPreview() {
    Box(modifier = Modifier.fillMaxSize().background(WrappedColors.Background)) {
        WrappedDesktopTopArtistView(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 1000, heightDp = 650)
@Composable
private fun WrappedDesktopHabitsPreview() {
    Box(modifier = Modifier.fillMaxSize().background(WrappedColors.Background)) {
        WrappedDesktopHabitsView(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 1000, heightDp = 650)
@Composable
private fun WrappedDesktopAlbumsPreview() {
    Box(modifier = Modifier.fillMaxSize().background(WrappedColors.Background)) {
        WrappedDesktopAlbumsView(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 1000, heightDp = 650)
@Composable
private fun WrappedDesktopBookendsPreview() {
    Box(modifier = Modifier.fillMaxSize().background(WrappedColors.Background)) {
        WrappedDesktopBookendsView(
            summary = sampleWrappedSummary,
            reduceMotion = true,
        )
    }
}

@Preview(widthDp = 1000, heightDp = 650)
@Composable
private fun WrappedDesktopPlaylistsSummaryPreview() {
    Box(modifier = Modifier.fillMaxSize().background(WrappedColors.Background)) {
        WrappedDesktopPlaylistsSummaryView(
            summary = sampleWrappedSummary,
            summaryTheme = samplePalette.summaryThemeFor(WrappedSummaryPreset.OBSIDIAN),
            summaryConfig = WrappedSummaryConfig(),
            palette = samplePalette,
            reduceMotion = true,
        )
    }
}
