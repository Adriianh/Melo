package com.github.adriianh.core.domain.model

import kotlinx.serialization.Serializable

enum class RankingTab {
    SONGS,
    ALBUMS,
    ARTISTS,
    PLAYLISTS,
}

@Serializable
enum class RankingSort {
    MINUTES,
    PLAYS,
}

sealed interface RankDelta {
    data class Up(
        val positions: Int,
    ) : RankDelta

    data class Down(
        val positions: Int,
    ) : RankDelta

    data object Same : RankDelta

    data object New : RankDelta

    /** Used for [StatsPeriod.AllTime] where no previous period exists. */
    data object None : RankDelta
}

data class RankingEntry(
    val rank: Int,
    val entityId: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String?,
    val playCount: Int,
    val totalMs: Long,
    val shareFraction: Float,
    val delta: RankDelta,
    val isDeleted: Boolean = false,
)

data class RankingPageData(
    val tab: RankingTab,
    val period: StatsPeriod,
    val sort: RankingSort,
    val periodTotalMs: Long,
    val periodTotalPlays: Int,
    val entries: List<RankingEntry>,
)

data class RecordDayStat(
    val localDateIso: String,
    val playCount: Int,
    val totalMs: Long,
)

data class ArtistAlbumStat(
    val albumId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val playCount: Int,
    val totalMs: Long,
    val distinctTracksPlayed: Int,
)

data class NeverListenedTrackStat(
    val track: Track,
    val addedAtUtc: Long? = null,
    val skipCount: Int = 0,
    val totalAttempts: Int = 0,
)

data class SongStatsDetail(
    val trackId: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val albumId: String,
    val albumTitle: String,
    val artworkUrl: String?,
    val period: StatsPeriod,
    val playCount: Int,
    val totalMs: Long,
    val firstPlayedUtc: Long?,
    val lastPlayedUtc: Long?,
    val recordDay: RecordDayStat?,
    val completionRate: Float,
    val timeByMonth: List<TimeBucketStat>,
    val hourlyDistribution: List<HourStat>,
    val peakHour: Int?,
    val sources: List<SourceStat>,
)

data class AlbumStatsDetail(
    val albumId: String,
    val title: String,
    val artistName: String,
    val artworkUrl: String?,
    val period: StatsPeriod,
    val playCount: Int,
    val totalMs: Long,
    val firstPlayedUtc: Long?,
    val lastPlayedUtc: Long?,
    val recordDay: RecordDayStat?,
    val completionRate: Float,
    val listenedTrackCount: Int,
    val totalAlbumTracks: Int?,
    val timeByMonth: List<TimeBucketStat>,
    val hourlyDistribution: List<HourStat>,
    val peakHour: Int?,
    val sources: List<SourceStat>,
    val topTracks: List<TrackStat>,
)

data class ArtistStatsDetail(
    val artistId: String,
    val artistName: String,
    val artworkUrl: String?,
    val period: StatsPeriod,
    val playCount: Int,
    val totalMs: Long,
    val distinctTracksPlayed: Int,
    val libraryTrackCount: Int,
    val longestStreak: StreakStat,
    val discoveryDateUtc: Long?,
    val firstTrackTitle: String?,
    val shareOfTotalTime: Float,
    val recordDay: RecordDayStat?,
    val timeByMonth: List<TimeBucketStat>,
    val hourlyDistribution: List<HourStat>,
    val peakHour: Int?,
    val topTracks: List<TrackStat>,
    val topAlbums: List<ArtistAlbumStat>,
)

data class PlaylistStatsDetail(
    val playlistId: String,
    val playlistName: String?,
    val artworkUrl: String?,
    val isDeleted: Boolean,
    val isLocalEditable: Boolean,
    val period: StatsPeriod,
    val playCount: Int,
    val totalMs: Long,
    val shareOfTotalTime: Float,
    val lastPlayedUtc: Long?,
    val distinctTracksPlayed: Int,
    val totalPlaylistTracks: Int,
    val coverageFraction: Float,
    val peakWeekdays: List<Int>,
    val topTracks: List<TrackStat>,
    val neverListenedTracks: List<NeverListenedTrackStat>,
)
