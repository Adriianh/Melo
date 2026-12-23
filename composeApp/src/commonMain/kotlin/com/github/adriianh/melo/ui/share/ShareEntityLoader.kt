package com.github.adriianh.melo.ui.share

import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.domain.usecase.library.GetAccountProfileUseCase
import com.github.adriianh.core.domain.usecase.stats.GetAlbumStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetArtistStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetPlaylistStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetSongStatsDetailUseCase
import kotlinx.coroutines.flow.firstOrNull

/**
 * Loads entity statistics details and account profile metadata for [ShareViewModel].
 */
internal class ShareEntityLoader(
    private val getSongStatsDetailUseCase: GetSongStatsDetailUseCase,
    private val getAlbumStatsDetailUseCase: GetAlbumStatsDetailUseCase,
    private val getArtistStatsDetailUseCase: GetArtistStatsDetailUseCase,
    private val getPlaylistStatsDetailUseCase: GetPlaylistStatsDetailUseCase,
    private val getAccountProfileUseCase: GetAccountProfileUseCase? = null,
    private val playlistRepository: PlaylistRepository? = null,
) {
    suspend fun loadAccountHandle(): String? {
        val profile =
            getAccountProfileUseCase?.let { useCase ->
                runCatching { useCase().getOrNull() }.getOrNull()
            }
        return profile?.channelHandle?.takeIf { it.isNotBlank() }
            ?: profile?.name?.takeIf { it.isNotBlank() }
    }

    suspend fun loadEntityDetail(request: ShareDialogRequest.Entity): ShareEntityDetail? =
        when (request.tab) {
            RankingTab.SONGS ->
                runCatching { getSongStatsDetailUseCase(request.entityId, request.period) }
                    .getOrNull()
                    ?.let { ShareEntityDetail.Song(it) }

            RankingTab.ALBUMS ->
                runCatching {
                    getAlbumStatsDetailUseCase(
                        albumId = request.entityId,
                        period = request.period,
                        totalAlbumTracks = request.totalAlbumTracks,
                    )
                }.getOrNull()?.let { ShareEntityDetail.Album(it) }

            RankingTab.ARTISTS -> loadArtistDetail(request)
            RankingTab.PLAYLISTS -> loadPlaylistDetail(request)
        }

    fun matchesRankingEntry(
        entryId: String,
        targetId: String,
        tab: RankingTab,
    ): Boolean =
        when (tab) {
            RankingTab.ARTISTS -> entryId.trim().equals(targetId.trim(), ignoreCase = true)
            else -> entryId == targetId
        }

    private suspend fun loadArtistDetail(request: ShareDialogRequest.Entity): ShareEntityDetail.Artist? {
        val detail =
            runCatching { getArtistStatsDetailUseCase(request.entityId, request.period) }
                .getOrNull()
                ?: return null
        val resolvedAvatar =
            runCatching {
                getArtistStatsDetailUseCase.resolveArtistAvatar(detail.artistName)
            }.getOrNull()
                ?.takeIf { it.isNotBlank() }
        val avatar =
            resolvedAvatar
                ?: request.artworkUrl?.takeIf { it.isNotBlank() }
                ?: detail.artworkUrl?.takeIf { it.isNotBlank() }
        return ShareEntityDetail.Artist(detail.copy(artworkUrl = avatar))
    }

    private suspend fun loadPlaylistDetail(request: ShareDialogRequest.Entity): ShareEntityDetail.Playlist? {
        val localId = request.entityId.removePrefix("local:").toLongOrNull()
        val matchedLocal: Playlist?
        val localTracks: List<Track>?
        val isLocalEditable: Boolean
        if (localId != null && playlistRepository != null) {
            val allLocal = playlistRepository.getPlaylists().firstOrNull().orEmpty()
            matchedLocal = allLocal.firstOrNull { it.id == localId }
            localTracks =
                if (matchedLocal != null) {
                    playlistRepository.getPlaylistTracks(localId).firstOrNull().orEmpty()
                } else {
                    null
                }
            isLocalEditable = matchedLocal != null
        } else {
            matchedLocal = null
            localTracks = emptyList()
            isLocalEditable = false
        }
        val detail =
            runCatching {
                getPlaylistStatsDetailUseCase(
                    playlistId = request.entityId,
                    period = request.period,
                    currentPlaylistTracks = localTracks,
                    isLocalEditable = isLocalEditable,
                )
            }.getOrNull() ?: return null
        val adjusted =
            if (detail.totalPlaylistTracks <= 0 && (request.totalPlaylistTracks ?: 0) > 0) {
                detail.copy(totalPlaylistTracks = request.totalPlaylistTracks ?: 0)
            } else {
                detail
            }
        return ShareEntityDetail.Playlist(
            detail = adjusted,
            fallbackTitle = matchedLocal?.name ?: request.title,
        )
    }
}
