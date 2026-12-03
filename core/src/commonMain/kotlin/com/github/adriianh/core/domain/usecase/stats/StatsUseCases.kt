package com.github.adriianh.core.domain.usecase.stats

import com.github.adriianh.core.domain.model.ArtistStat
import com.github.adriianh.core.domain.model.ListeningStats
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StatsSnapshot
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.core.domain.repository.PlayEventRepository
import com.github.adriianh.core.domain.repository.StatsRepository
import kotlinx.coroutines.flow.Flow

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
