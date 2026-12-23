package com.github.adriianh.melo.share

import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.util.buildAlbumShareUrl
import com.github.adriianh.melo.util.buildArtistShareUrl
import com.github.adriianh.melo.util.buildPlaylistShareUrl
import com.github.adriianh.melo.util.buildSongShareUrl
import com.github.adriianh.melo.util.buildTrackShareUrl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShareUrlBuilderTest {
    @Test
    fun buildsTrackUrlForRemoteIdAndReturnsNullForLocal() {
        val remoteTrack =
            Track(
                id = "yt:abc123",
                title = "Song",
                artist = "Artist",
                album = "Album",
                durationMs = 180_000L,
                genres = emptyList(),
                artworkUrl = null,
                sourceId = "abc123",
            )
        val localTrack =
            Track(
                id = "local:123",
                title = "Local",
                artist = "Artist",
                album = "Album",
                durationMs = 180_000L,
                genres = emptyList(),
                artworkUrl = null,
                sourceId = null,
            )

        assertEquals("https://music.youtube.com/watch?v=abc123", buildTrackShareUrl(remoteTrack))
        assertNull(buildTrackShareUrl(localTrack))
        assertNull(buildSongShareUrl("file:///music/test.mp3"))
    }

    @Test
    fun rejectsSyntheticAlbumStatsKey() {
        assertNull(buildAlbumShareUrl("costa norte::dos veranos"))
        assertNull(buildAlbumShareUrl("local:42"))
        assertNull(buildAlbumShareUrl("piped:abc"))
        assertNull(buildAlbumShareUrl("itunes:999"))
        assertNull(buildAlbumShareUrl("Dos veranos"))
        assertEquals(
            "https://music.youtube.com/browse/MPREb_12345",
            buildAlbumShareUrl("MPREb_12345"),
        )
        assertEquals(
            "https://music.youtube.com/playlist?list=OLAK5uy_xyz",
            buildAlbumShareUrl("OLAK5uy_xyz"),
        )
    }

    @Test
    fun rejectsLowercaseArtistNameKeyAndAcceptsChannelId() {
        assertNull(buildArtistShareUrl("costa norte"))
        assertNull(buildArtistShareUrl("costa"))
        assertNull(buildArtistShareUrl("local:artist"))
        assertEquals(
            "https://music.youtube.com/channel/UC12345",
            buildArtistShareUrl("UC12345"),
        )
        assertEquals(
            "https://music.youtube.com/browse/MPAD_999",
            buildArtistShareUrl("MPAD_999"),
        )
    }

    @Test
    fun resolvesLocalPlaylistWithRemoteIdAndRejectsLocalOnly() {
        assertEquals(
            "https://music.youtube.com/playlist?list=PLabc123",
            buildPlaylistShareUrl(id = "local:4", remoteId = "PLabc123"),
        )
        assertEquals(
            "https://music.youtube.com/playlist?list=PLabc123",
            buildPlaylistShareUrl(id = "VLPLabc123"),
        )
        assertNull(buildPlaylistShareUrl(id = "local:4", remoteId = null))
        assertNull(buildPlaylistShareUrl(id = "local:4", remoteId = ""))
    }
}
