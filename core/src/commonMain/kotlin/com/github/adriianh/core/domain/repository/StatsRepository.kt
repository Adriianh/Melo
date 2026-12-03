package com.github.adriianh.core.domain.repository

import com.github.adriianh.core.domain.model.ArtistStat
import com.github.adriianh.core.domain.model.ListeningStats
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StatsSnapshot
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.core.domain.model.WrappedSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** Provides aggregated listening statistics derived from play events. */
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

    fun observePlayEventsVersion(): Flow<Long> = emptyFlow()

    suspend fun resolveArtistAvatarUrl(artistName: String): String? = null

    fun invalidateCache() = Unit
}
