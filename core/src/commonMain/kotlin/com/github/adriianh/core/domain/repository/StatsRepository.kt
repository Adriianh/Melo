package com.github.adriianh.core.domain.repository

import com.github.adriianh.core.domain.model.AlbumStatsDetail
import com.github.adriianh.core.domain.model.ArtistStat
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.ListeningStats
import com.github.adriianh.core.domain.model.PlaylistStatsDetail
import com.github.adriianh.core.domain.model.RankingPageData
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.SongStatsDetail
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StatsSnapshot
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.core.domain.model.WrappedSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

/** Provides aggregated listening statistics derived from play events. */
@Suppress("TooManyFunctions")
interface StatsRepository {
    suspend fun getTopTracks(
        period: StatsPeriod,
        limit: Int = 10,
    ): List<TrackStat>

    suspend fun getTopArtists(
        period: StatsPeriod,
        limit: Int = 10,
    ): List<ArtistStat>

    suspend fun getListeningStats(period: StatsPeriod): ListeningStats

    suspend fun getStatsSnapshot(
        period: StatsPeriod,
        topLimit: Int = 10,
    ): StatsSnapshot

    suspend fun getWrappedSummary(year: Int): WrappedSummary?

    suspend fun getRanking(
        tab: RankingTab,
        period: StatsPeriod,
        sort: RankingSort = RankingSort.MINUTES,
        clock: Clock? = null,
        timeZone: TimeZone? = null,
    ): RankingPageData =
        RankingPageData(
            tab = tab,
            period = period,
            sort = sort,
            periodTotalMs = 0L,
            periodTotalPlays = 0,
            entries = emptyList(),
        )

    suspend fun getSongStatsDetail(
        trackId: String,
        period: StatsPeriod,
        clock: Clock? = null,
        timeZone: TimeZone? = null,
    ): SongStatsDetail? = null

    suspend fun getAlbumStatsDetail(
        albumId: String,
        period: StatsPeriod,
        totalAlbumTracks: Int? = null,
        clock: Clock? = null,
        timeZone: TimeZone? = null,
    ): AlbumStatsDetail? = null

    suspend fun getArtistStatsDetail(
        artistId: String,
        period: StatsPeriod,
        libraryTrackCount: Int = 0,
        clock: Clock? = null,
        timeZone: TimeZone? = null,
    ): ArtistStatsDetail? = null

    suspend fun getPlaylistStatsDetail(
        playlistId: String,
        period: StatsPeriod,
        currentPlaylistTracks: List<Track>? = null,
        isLocalEditable: Boolean = false,
        clock: Clock? = null,
        timeZone: TimeZone? = null,
    ): PlaylistStatsDetail? = null

    fun observePlayEventsVersion(): Flow<Long> = emptyFlow()

    suspend fun resolveArtistAvatarUrl(artistName: String): String? = null

    fun invalidateCache() = Unit
}
