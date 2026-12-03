package com.github.adriianh.core.domain.usecase.stats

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
import com.github.adriianh.core.domain.repository.PlayEventRepository
import com.github.adriianh.core.domain.repository.StatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

class GetTopTracksUseCase(
    private val repository: StatsRepository,
) {
    suspend operator fun invoke(
        period: StatsPeriod,
        limit: Int = 10,
    ): List<TrackStat> = repository.getTopTracks(period, limit)
}

class GetTopArtistsUseCase(
    private val repository: StatsRepository,
) {
    suspend operator fun invoke(
        period: StatsPeriod,
        limit: Int = 10,
    ): List<ArtistStat> = repository.getTopArtists(period, limit)
}

class GetListeningStatsUseCase(
    private val repository: StatsRepository,
) {
    suspend operator fun invoke(period: StatsPeriod): ListeningStats = repository.getListeningStats(period)
}

class GetStatsSnapshotUseCase(
    private val repository: StatsRepository,
) {
    suspend operator fun invoke(
        period: StatsPeriod,
        topLimit: Int = 10,
    ): StatsSnapshot = repository.getStatsSnapshot(period, topLimit)

    fun observeUpdates(): Flow<Long> = repository.observePlayEventsVersion()

    suspend fun resolveArtistAvatar(artistName: String): String? = repository.resolveArtistAvatarUrl(artistName)
}

class GetWrappedSummaryUseCase(
    private val repository: StatsRepository,
) {
    suspend operator fun invoke(year: Int): WrappedSummary? = repository.getWrappedSummary(year)
}

class ClearListeningHistoryUseCase(
    private val playEventRepository: PlayEventRepository,
    private val statsRepository: StatsRepository,
) {
    suspend operator fun invoke() {
        playEventRepository.clearAllHistory()
        statsRepository.invalidateCache()
    }
}

class GetRankingUseCase(
    private val repository: StatsRepository,
) {
    suspend operator fun invoke(
        tab: RankingTab,
        period: StatsPeriod,
        sort: RankingSort = RankingSort.MINUTES,
        clock: Clock? = null,
        timeZone: TimeZone? = null,
    ): RankingPageData = repository.getRanking(tab, period, sort, clock, timeZone)

    fun observeUpdates(): Flow<Long> = repository.observePlayEventsVersion()

    suspend fun resolveArtistAvatar(artistName: String): String? = repository.resolveArtistAvatarUrl(artistName)
}

class GetSongStatsDetailUseCase(
    private val repository: StatsRepository,
) {
    suspend operator fun invoke(
        trackId: String,
        period: StatsPeriod,
        clock: Clock? = null,
        timeZone: TimeZone? = null,
    ): SongStatsDetail? = repository.getSongStatsDetail(trackId, period, clock, timeZone)
}

class GetAlbumStatsDetailUseCase(
    private val repository: StatsRepository,
) {
    suspend operator fun invoke(
        albumId: String,
        period: StatsPeriod,
        totalAlbumTracks: Int? = null,
        clock: Clock? = null,
        timeZone: TimeZone? = null,
    ): AlbumStatsDetail? = repository.getAlbumStatsDetail(albumId, period, totalAlbumTracks, clock, timeZone)
}

class GetArtistStatsDetailUseCase(
    private val repository: StatsRepository,
) {
    suspend operator fun invoke(
        artistId: String,
        period: StatsPeriod,
        libraryTrackCount: Int = 0,
        clock: Clock? = null,
        timeZone: TimeZone? = null,
    ): ArtistStatsDetail? = repository.getArtistStatsDetail(artistId, period, libraryTrackCount, clock, timeZone)
}

class GetPlaylistStatsDetailUseCase(
    private val repository: StatsRepository,
) {
    suspend operator fun invoke(
        playlistId: String,
        period: StatsPeriod,
        currentPlaylistTracks: List<Track>? = null,
        isLocalEditable: Boolean = false,
        clock: Clock? = null,
        timeZone: TimeZone? = null,
    ): PlaylistStatsDetail? =
        repository.getPlaylistStatsDetail(
            playlistId = playlistId,
            period = period,
            currentPlaylistTracks = currentPlaylistTracks,
            isLocalEditable = isLocalEditable,
            clock = clock,
            timeZone = timeZone,
        )
}
