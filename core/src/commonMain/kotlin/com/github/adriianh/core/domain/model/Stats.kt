package com.github.adriianh.core.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

data class CurrentStatsDate(
    val year: Int,
    val monthNumber: Int,
    val dayOfMonth: Int = 1,
) {
    val isDecember: Boolean get() = monthNumber == DECEMBER_MONTH

    fun toIsoDate(): String = toLocalDate().toString()

    internal fun toLocalDate(): LocalDate = LocalDate(year, monthNumber, dayOfMonth.coerceIn(1, MAX_DAY_OF_MONTH))

    private companion object {
        private const val DECEMBER_MONTH = 12
        private const val MAX_DAY_OF_MONTH = 31
    }
}

fun currentStatsDate(clock: Clock = Clock.System): CurrentStatsDate {
    val localDate = clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    return CurrentStatsDate(
        year = localDate.year,
        monthNumber = localDate.month.number,
        dayOfMonth = localDate.day,
    )
}

/** Local civil date, relative day delta from today, and wall-clock time for a UTC epoch timestamp. */
data class LocalDateTimeParts(
    val isoDate: String,
    val daysAgo: Int,
    val hour: Int,
    val minute: Int,
)

fun epochMsToLocalDateTimeParts(
    epochMs: Long,
    clock: Clock = Clock.System,
): LocalDateTimeParts {
    val tz = TimeZone.currentSystemDefault()
    val today = clock.now().toLocalDateTime(tz).date
    val local = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(tz)
    return LocalDateTimeParts(
        isoDate = local.date.toString(),
        daysAgo = local.date.daysUntil(today),
        hour = local.hour,
        minute = local.minute,
    )
}

data class TrackStat(
    val track: Track,
    val playCount: Int,
    val totalMs: Long,
)

data class ArtistStat(
    val artist: String,
    val playCount: Int,
    val totalMs: Long,
    val artistId: String = artist.trim().lowercase(),
    val artworkUrl: String? = null,
)

data class AlbumStat(
    val albumId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val playCount: Int,
    val totalMs: Long,
)

data class ListeningStats(
    val totalMs: Long,
    val totalPlays: Int,
    val uniqueTracks: Int,
    val uniqueArtists: Int,
)

data class StreakStat(
    val days: Int,
    val startDateIso: String?,
    val endDateIso: String?,
)

data class TimeBucketStat(
    val bucketKey: String,
    val totalMs: Long,
    val playCount: Int,
)

data class HeatmapCell(
    val weekday: Int,
    val twoHourBucket: Int,
    val totalMs: Long,
    val playCount: Int,
)

data class HourStat(
    val hour: Int,
    val totalMs: Long,
    val playCount: Int,
)

data class GenreStat(
    val genre: String,
    val totalMs: Long,
    val playCount: Int,
    val shareFraction: Float,
    val isOther: Boolean = false,
)

data class SourceStat(
    val source: PlaySource,
    val totalMs: Long,
    val playCount: Int,
    val shareFraction: Float,
)

data class NewVsRepeatArtistsStat(
    val newArtists: Int,
    val repeatArtists: Int,
)

data class WeekdayGenreHighlight(
    val weekday: Int,
    val genre: String,
    val shareFraction: Float = 0f,
)

enum class ListeningArchetype {
    WEEKEND_NIGHT_OWL,
    NIGHT_OWL,
    EARLY_BIRD,
    WEEKDAY_COMMUTER,
    ALL_DAY_EXPLORER,
    DEEP_LISTENER,
}

data class WrappedPlaylistStat(
    val playlistId: String,
    val name: String,
    val artworkUrl: String?,
    val playCount: Int,
    val totalMs: Long,
    val shareFraction: Float,
    val distinctTracksPlayed: Int,
    val totalPlaylistTracks: Int?,
    val peakWeekdays: List<Int>,
)

data class WrappedTopArtistHighlight(
    val artistId: String,
    val artistName: String,
    val artworkUrl: String?,
    val totalMs: Long,
    val playCount: Int,
    val shareFraction: Float,
    val rankDelta: RankDelta,
    val longestStreak: StreakStat,
    val firstPlayedUtc: Long?,
    val firstTrackTitle: String?,
    val recordDay: RecordDayStat?,
    val topTrackTitle: String?,
    val topTrackPlayCount: Int,
)

data class WrappedAlbumStat(
    val albumId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val playCount: Int,
    val totalMs: Long,
    val distinctTracksPlayed: Int,
    val totalAlbumTracks: Int?,
    val completionRate: Float,
)

data class WrappedYearTrackMoment(
    val trackId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val localDateIso: String,
)

data class WrappedLoopRecord(
    val trackId: String,
    val title: String,
    val artist: String,
    val localDateIso: String,
    val playCount: Int,
)

data class WrappedLongestTrack(
    val title: String,
    val artist: String,
    val durationMs: Long,
)

data class StatsSnapshot(
    val period: StatsPeriod,
    val totalMs: Long,
    val offlineMs: Long,
    val playCount: Int,
    val distinctTracks: Int,
    val distinctArtists: Int,
    val longestStreak: StreakStat,
    val newVsRepeatArtists: NewVsRepeatArtistsStat,
    val skipRate: Float,
    val timeByMonth: List<TimeBucketStat>,
    val timeByWeek: List<TimeBucketStat>,
    val timeByDay: List<TimeBucketStat>,
    val topTracksByMinutes: List<TrackStat>,
    val topTracksByPlays: List<TrackStat>,
    val topArtistsByMinutes: List<ArtistStat>,
    val topArtistsByPlays: List<ArtistStat>,
    val topAlbumsByMinutes: List<AlbumStat>,
    val topAlbumsByPlays: List<AlbumStat>,
    val heatmap: List<HeatmapCell>,
    val hourlyDistribution: List<HourStat>,
    val peakHour: Int?,
    val peakHourShareFraction: Float,
    val genres: List<GenreStat>,
    val sources: List<SourceStat>,
)

data class WrappedSummary(
    val year: Int,
    val totalMs: Long,
    val playCount: Int,
    val distinctTracks: Int,
    val distinctArtists: Int,
    val peakMonthKey: String?,
    val peakMonthMs: Long,
    val monthlyTotalsMs: List<Long>,
    val topTracks: List<TrackStat>,
    val topArtists: List<ArtistStat>,
    val hourlyDistribution: List<HourStat>,
    val peakHour: Int,
    val peakHourShareFraction: Float,
    val genres: List<GenreStat>,
    val secondaryWeekdayGenre: WeekdayGenreHighlight?,
    val heroArtworkUrl: String?,
    val topTrackCompletionRate: Float? = null,
    val topPlaylists: List<WrappedPlaylistStat> = emptyList(),
    val topArtistHighlight: WrappedTopArtistHighlight? = null,
    val heatmap: List<HeatmapCell> = emptyList(),
    val sources: List<SourceStat> = emptyList(),
    val offlineMs: Long = 0L,
    val skipRate: Float = 0f,
    val archetype: ListeningArchetype = ListeningArchetype.DEEP_LISTENER,
    val topAlbums: List<WrappedAlbumStat> = emptyList(),
    val newVsRepeatArtists: NewVsRepeatArtistsStat = NewVsRepeatArtistsStat(0, 0),
    val firstTrackOfYear: WrappedYearTrackMoment? = null,
    val lastTrackOfYear: WrappedYearTrackMoment? = null,
    val mostMusicalDay: RecordDayStat? = null,
    val mostMusicalDayTopTrack: String? = null,
    val maxSingleDayLoop: WrappedLoopRecord? = null,
    val avgTrackDurationMs: Long = 0L,
    val typicalSkipAtMs: Long? = null,
    val longestCompletedTrack: WrappedLongestTrack? = null,
)

/** Time range for stats queries. */
sealed interface StatsPeriod {
    val labelShort: String

    data object Last4Weeks : StatsPeriod {
        override val labelShort: String = "4w"
    }

    data object Last6Months : StatsPeriod {
        override val labelShort: String = "6m"
    }

    data class Year(
        val year: Int,
    ) : StatsPeriod {
        override val labelShort: String = year.toString()
    }

    /** Inclusive local ISO-8601 date range (`YYYY-MM-DD` to `YYYY-MM-DD`). */
    data class Custom(
        val startDateIso: String,
        val endDateIso: String,
    ) : StatsPeriod {
        override val labelShort: String = "$startDateIso..$endDateIso"
    }

    data object AllTime : StatsPeriod {
        override val labelShort: String = "All"
    }

    companion object {
        fun defaultTabs(currentYear: Int): List<StatsPeriod> =
            listOf(
                Last4Weeks,
                Last6Months,
                Year(currentYear),
                AllTime,
            )

        fun fromCliName(
            raw: String,
            currentYear: Int,
        ): StatsPeriod =
            when (raw.trim().uppercase()) {
                "WEEK", "4W", "LAST4WEEKS" -> Last4Weeks
                "MONTH", "6M", "LAST6MONTHS" -> Last6Months
                "YEAR" -> Year(currentYear)
                "ALL", "ALL_TIME", "ALLTIME" -> AllTime
                else -> raw.toIntOrNull()?.let(::Year) ?: Last4Weeks
            }
    }
}
