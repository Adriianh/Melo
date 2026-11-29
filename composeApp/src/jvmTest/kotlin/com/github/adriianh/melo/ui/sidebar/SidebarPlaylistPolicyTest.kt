package com.github.adriianh.melo.ui.sidebar

import com.github.adriianh.core.domain.model.MAX_PINNED_PLAYLISTS
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.model.SidebarPlaylistSort
import com.github.adriianh.core.domain.model.search.SearchResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SidebarPlaylistPolicyTest {
    private fun local(
        id: Long,
        name: String,
        createdAt: Long = id * 100L,
        pinned: Boolean = false,
        pinOrder: Int = 0,
    ) = Playlist(
        id = id,
        name = name,
        trackCount = 0,
        createdAt = createdAt,
        pinned = pinned,
        pinOrder = pinOrder,
    )

    private fun remote(
        id: String,
        title: String,
        isEditable: Boolean = false,
    ) = SearchResult.Playlist(
        id = id,
        title = title,
        author = "YouTube",
        trackCount = 10,
        artworkUrl = null,
        isEditable = isEditable,
    )

    @Test
    fun likedMusic_hiddenWhenLoggedOutAndNoLocalLikes() {
        val sections =
            buildSidebarPlaylistSections(
                localPlaylists = listOf(local(1L, "Mix")),
                remotePlaylists = emptyList(),
                remoteIdentities = emptyMap(),
                isLoggedIn = false,
                hasLocalLikes = false,
                likedMusicTitle = "Música que me gusta",
                sort = SidebarPlaylistSort.RECENT,
                customOrderIds = emptyList(),
                filterQuery = "",
            )
        assertTrue(sections.pinned.none { it.isLikedMusic })
        assertEquals(1, sections.totalCount)
    }

    @Test
    fun likedMusic_shownWhenLocalLikesExistEvenOffline() {
        val sections =
            buildSidebarPlaylistSections(
                localPlaylists = listOf(local(1L, "Mix")),
                remotePlaylists = emptyList(),
                remoteIdentities = emptyMap(),
                isLoggedIn = false,
                hasLocalLikes = true,
                likedMusicTitle = "Música que me gusta",
                sort = SidebarPlaylistSort.RECENT,
                customOrderIds = emptyList(),
                filterQuery = "",
            )
        assertEquals(1, sections.pinned.size)
        assertTrue(sections.pinned.first().isLikedMusic)
        assertEquals(SIDEBAR_LIKED_MUSIC_ID, sections.pinned.first().id)
        assertEquals(0, sections.userPinnedCount)
    }

    @Test
    fun likedMusic_shownWhenLoggedInAndDeduplicatesRemoteLm() {
        val sections =
            buildSidebarPlaylistSections(
                localPlaylists = emptyList(),
                remotePlaylists = listOf(remote("LM", "Liked"), remote("VLLM", "Liked2"), remote("PL1", "Chill")),
                remoteIdentities = emptyMap(),
                isLoggedIn = true,
                hasLocalLikes = false,
                likedMusicTitle = "Liked Music",
                sort = SidebarPlaylistSort.RECENT,
                customOrderIds = emptyList(),
                filterQuery = "",
            )
        assertEquals(listOf(SIDEBAR_LIKED_MUSIC_ID), sections.pinned.map { it.id })
        assertEquals(listOf("PL1"), sections.unpinned.map { it.id })
    }

    @Test
    fun pinnedSection_capsUserPinsAtMaxAndOrdersByPinOrder() {
        val locals =
            (1L..6L).map { idx ->
                local(id = idx, name = "P$idx", pinned = true, pinOrder = (7 - idx).toInt())
            }
        val sections =
            buildSidebarPlaylistSections(
                localPlaylists = locals,
                remotePlaylists = emptyList(),
                remoteIdentities = emptyMap(),
                isLoggedIn = true,
                hasLocalLikes = false,
                likedMusicTitle = "Liked",
                sort = SidebarPlaylistSort.RECENT,
                customOrderIds = emptyList(),
                filterQuery = "",
            )
        assertEquals(MAX_PINNED_PLAYLISTS, sections.userPinnedCount)
        assertEquals(MAX_PINNED_PLAYLISTS + 1, sections.pinned.size)
        assertTrue(sections.pinned.first().isLikedMusic)
        assertEquals(listOf("local:6", "local:5", "local:4", "local:3", "local:2"), sections.pinned.drop(1).map { it.id })
        assertEquals(listOf("local:1"), sections.unpinned.map { it.id })
    }

    @Test
    fun sort_alphabeticalAndCustomOrderUnpinnedEntries() {
        val locals = listOf(local(1L, "Zeta", 10L), local(2L, "alpha", 30L))
        val remotes = listOf(remote("PL1", "Beta"))

        val alpha =
            buildSidebarPlaylistSections(
                localPlaylists = locals,
                remotePlaylists = remotes,
                remoteIdentities = emptyMap(),
                isLoggedIn = false,
                hasLocalLikes = false,
                likedMusicTitle = "Liked",
                sort = SidebarPlaylistSort.ALPHABETICAL,
                customOrderIds = emptyList(),
                filterQuery = "",
            )
        assertEquals(listOf("alpha", "Beta", "Zeta"), alpha.unpinned.map { it.title })

        val custom =
            buildSidebarPlaylistSections(
                localPlaylists = locals,
                remotePlaylists = remotes,
                remoteIdentities = emptyMap(),
                isLoggedIn = false,
                hasLocalLikes = false,
                likedMusicTitle = "Liked",
                sort = SidebarPlaylistSort.CUSTOM,
                customOrderIds = listOf("PL1", "local:1"),
                filterQuery = "",
            )
        assertEquals(listOf("PL1", "local:1", "local:2"), custom.unpinned.map { it.id })
    }

    @Test
    fun filterThreshold_andQueryFiltering() {
        val tenLocals = (1L..10L).map { local(it, "Playlist $it") }
        val atThreshold =
            buildSidebarPlaylistSections(
                localPlaylists = tenLocals,
                remotePlaylists = emptyList(),
                remoteIdentities = emptyMap(),
                isLoggedIn = false,
                hasLocalLikes = false,
                likedMusicTitle = "Liked",
                sort = SidebarPlaylistSort.RECENT,
                customOrderIds = emptyList(),
                filterQuery = "",
            )
        assertFalse(atThreshold.showFilter)

        val overThreshold =
            buildSidebarPlaylistSections(
                localPlaylists = tenLocals + local(11L, "Road trip", pinned = true, pinOrder = 1),
                remotePlaylists = listOf(remote("PL_ROAD", "Road Vibes")),
                remoteIdentities = mapOf("PL_ROAD" to PlaylistIdentity(pinned = false)),
                isLoggedIn = false,
                hasLocalLikes = false,
                likedMusicTitle = "Liked",
                sort = SidebarPlaylistSort.RECENT,
                customOrderIds = emptyList(),
                filterQuery = "road",
            )
        assertTrue(overThreshold.showFilter)
        assertEquals(listOf("Road trip"), overThreshold.pinned.map { it.title })
        assertEquals(listOf("Road Vibes"), overThreshold.unpinned.map { it.title })
    }
}
