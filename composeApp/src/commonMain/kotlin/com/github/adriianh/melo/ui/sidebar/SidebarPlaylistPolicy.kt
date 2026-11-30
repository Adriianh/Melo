package com.github.adriianh.melo.ui.sidebar

import com.github.adriianh.core.domain.model.MAX_PINNED_PLAYLISTS
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.PlaylistAccent
import com.github.adriianh.core.domain.model.PlaylistCoverMode
import com.github.adriianh.core.domain.model.PlaylistIcon
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.model.SidebarPlaylistSort
import com.github.adriianh.core.domain.model.search.SearchResult

const val SIDEBAR_LIKED_MUSIC_ID = "LM"
const val SIDEBAR_FILTER_THRESHOLD = 10

data class SidebarPlaylistEntry(
    val id: String,
    val title: String,
    val author: String = "",
    val coverMode: PlaylistCoverMode = PlaylistCoverMode.AUTO,
    val coverUri: String? = null,
    val autoArtworks: List<String> = emptyList(),
    val accent: PlaylistAccent = PlaylistAccent.Auto,
    val icon: PlaylistIcon? = null,
    val isLocal: Boolean = false,
    val localId: Long? = null,
    val isEditable: Boolean = false,
    val isLikedMusic: Boolean = false,
    val isPinned: Boolean = false,
    val pinOrder: Int = 0,
    val createdAt: Long = 0L,
    val localPlaylist: Playlist? = null,
    val remotePlaylist: SearchResult.Playlist? = null,
    val remoteIdentity: PlaylistIdentity? = null,
) {
    val hasCustomCover: Boolean
        get() = coverMode == PlaylistCoverMode.CUSTOM && !coverUri.isNullOrBlank()
}

data class SidebarPlaylistSections(
    val pinned: List<SidebarPlaylistEntry>,
    val unpinned: List<SidebarPlaylistEntry>,
    val totalCount: Int,
    val userPinnedCount: Int,
) {
    val showFilter: Boolean get() = totalCount > SIDEBAR_FILTER_THRESHOLD
    val allOrdered: List<SidebarPlaylistEntry> get() = pinned + unpinned
}

internal fun buildSidebarPlaylistSections(
    localPlaylists: List<Playlist>,
    remotePlaylists: List<SearchResult.Playlist>,
    remoteIdentities: Map<String, PlaylistIdentity>,
    isLoggedIn: Boolean,
    hasLocalLikes: Boolean,
    likedMusicTitle: String,
    sort: SidebarPlaylistSort,
    customOrderIds: List<String>,
    filterQuery: String,
): SidebarPlaylistSections {
    val combined =
        localPlaylists.map(::toLocalSidebarEntry) +
            remotePlaylists
                .filterNot { it.id == SIDEBAR_LIKED_MUSIC_ID || it.id == "VLLM" }
                .map { toRemoteSidebarEntry(it, remoteIdentities[it.id] ?: PlaylistIdentity()) }

    val userPinned =
        combined
            .filter { it.isPinned }
            .sortedWith(compareBy<SidebarPlaylistEntry> { it.pinOrder }.thenBy { it.title.lowercase() })
            .take(MAX_PINNED_PLAYLISTS)
    val userPinnedIds = userPinned.map { it.id }.toSet()

    val likedEntry =
        if (isLoggedIn || hasLocalLikes) {
            listOf(
                SidebarPlaylistEntry(
                    id = SIDEBAR_LIKED_MUSIC_ID,
                    title = likedMusicTitle,
                    isLikedMusic = true,
                    isPinned = true,
                    pinOrder = Int.MIN_VALUE,
                ),
            )
        } else {
            emptyList()
        }

    val allPinned = likedEntry + userPinned
    val unpinnedSorted = sortUnpinnedEntries(combined.filterNot { it.id in userPinnedIds }, sort, customOrderIds)
    val trimmedQuery = filterQuery.trim()
    val filter: (List<SidebarPlaylistEntry>) -> List<SidebarPlaylistEntry> = { list ->
        if (trimmedQuery.isEmpty()) list else list.filter { it.title.contains(trimmedQuery, ignoreCase = true) }
    }

    return SidebarPlaylistSections(
        pinned = filter(allPinned),
        unpinned = filter(unpinnedSorted),
        totalCount = combined.size + likedEntry.size,
        userPinnedCount = userPinned.size,
    )
}

private fun toLocalSidebarEntry(playlist: Playlist): SidebarPlaylistEntry =
    SidebarPlaylistEntry(
        id = "local:${playlist.id}",
        title = playlist.name,
        author = "",
        coverMode = playlist.coverMode,
        coverUri = playlist.coverUri,
        autoArtworks = playlist.artworks,
        accent = playlist.accent,
        icon = playlist.icon,
        isLocal = true,
        localId = playlist.id,
        isEditable = true,
        isPinned = playlist.pinned,
        pinOrder = playlist.pinOrder,
        createdAt = playlist.createdAt,
        localPlaylist = playlist,
    )

private fun toRemoteSidebarEntry(
    remote: SearchResult.Playlist,
    identity: PlaylistIdentity,
): SidebarPlaylistEntry =
    SidebarPlaylistEntry(
        id = remote.id,
        title = remote.title,
        author = remote.author,
        coverMode = identity.coverMode,
        coverUri = identity.coverUri,
        autoArtworks = listOfNotNull(remote.artworkUrl),
        accent = identity.accent,
        icon = identity.icon,
        isLocal = false,
        localId = null,
        isEditable = remote.isEditable,
        isPinned = identity.pinned,
        pinOrder = identity.pinOrder,
        remotePlaylist = remote,
        remoteIdentity = identity,
    )

private fun sortUnpinnedEntries(
    entries: List<SidebarPlaylistEntry>,
    sort: SidebarPlaylistSort,
    customOrderIds: List<String>,
): List<SidebarPlaylistEntry> =
    when (sort) {
        SidebarPlaylistSort.RECENT ->
            entries.sortedWith(
                compareByDescending<SidebarPlaylistEntry> { it.isLocal }
                    .thenByDescending { it.createdAt },
            )

        SidebarPlaylistSort.ALPHABETICAL ->
            entries.sortedBy { it.title.lowercase() }

        SidebarPlaylistSort.CUSTOM -> {
            val rank = customOrderIds.withIndex().associate { it.value to it.index }
            entries.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
        }
    }
