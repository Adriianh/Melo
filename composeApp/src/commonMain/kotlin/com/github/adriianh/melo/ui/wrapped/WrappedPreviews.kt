@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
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
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.core.domain.model.WeekdayGenreHighlight
import com.github.adriianh.core.domain.model.WrappedSummary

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
                GenreStat(genre = "Otros", totalMs = 1_000_000L, playCount = 12, shareFraction = 0.05f, isOther = true),
            ),
        secondaryWeekdayGenre = WeekdayGenreHighlight(weekday = 4, genre = "Classic Rock"),
        heroArtworkUrl = null,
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
            onShareImage = { _, _ -> },
            onSaveImage = { _, _ -> },
        )
    }
}
