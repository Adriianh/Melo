package com.github.adriianh.melo.ui.palette

import com.github.adriianh.core.domain.model.HomeSection
import com.github.adriianh.core.domain.model.HomeSectionType
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.ui.palette.providers.LibraryPaletteProvider
import com.github.adriianh.melo.ui.palette.providers.LibraryPaletteSnapshot
import com.github.adriianh.melo.ui.palette.providers.MusicPaletteCallbacks
import com.github.adriianh.melo.ui.palette.providers.OnlineMusicPaletteProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class MusicPaletteProvidersTest {
    private val sampleTrack =
        Track(
            id = "track_1",
            title = "Música Ligera",
            artist = "Soda Stereo",
            album = "Canción Animal",
            durationMs = 210_000L,
            genres = emptyList(),
            artworkUrl = null,
            sourceId = null,
        )

    private val sampleAlbum =
        SearchResult.Album(
            id = "album_1",
            title = "Canción Animal",
            author = "Soda Stereo",
            year = "1990",
            artworkUrl = null,
        )

    private val sampleArtist =
        SearchResult.Artist(
            id = "artist_1",
            name = "Soda Stereo",
            artworkUrl = null,
        )

    private val sampleRemotePlaylist =
        SearchResult.Playlist(
            id = "pl_remote_1",
            title = "Rock en Español",
            author = "Melo",
            trackCount = 20,
            artworkUrl = null,
        )

    private val sampleCustomPlaylist =
        Playlist(
            id = 42L,
            name = "Clásicos de Soda",
            trackCount = 12,
            createdAt = 1_000L,
        )

    @Test
    fun libraryProviderMatchesAllEntityTypesDeduplicatesAndRespectsScopes() =
        runTest {
            var playedTrackId: String? = null
            var openedArtistId: String? = null
            val provider =
                LibraryPaletteProvider(
                    snapshotProvider = {
                        LibraryPaletteSnapshot(
                            songs = listOf(sampleTrack, sampleTrack),
                            albums = listOf(sampleAlbum),
                            artists = listOf(sampleArtist),
                            remotePlaylists = listOf(sampleRemotePlaylist),
                            customPlaylists = listOf(sampleCustomPlaylist),
                        )
                    },
                    callbacks =
                        MusicPaletteCallbacks(
                            onPlayTrack = { playedTrackId = it.id },
                            onOpenAlbum = { _, _, _, _ -> },
                            onOpenArtist = { id, _, _ -> openedArtistId = id },
                            onOpenPlaylist = { _, _, _, _ -> },
                        ),
                )

            val allMatches = provider.query("soda", PaletteScope.ALL).first()
            assertEquals(
                setOf(ResultKind.Song, ResultKind.Album, ResultKind.Artist, ResultKind.Playlist),
                allMatches.map { it.kind }.toSet(),
            )
            assertEquals(1, allMatches.count { it.kind == ResultKind.Song })

            allMatches.first { it.kind == ResultKind.Song }.defaultAction()
            assertEquals("track_1", playedTrackId)

            val artistsOnly = provider.query("soda", PaletteScope.ARTISTS).first()
            assertEquals(listOf("artist_1"), artistsOnly.map { it.id })
            artistsOnly.single().defaultAction()
            assertEquals("artist_1", openedArtistId)

            val playlistsOnly = provider.query("espanol", PaletteScope.PLAYLISTS).first()
            assertEquals(listOf("pl_remote_1"), playlistsOnly.map { it.id })
        }

    @Test
    fun onlineProviderSkipsWhenOfflineAndUsesScopeSpecificSearch() =
        runTest {
            var offline = true
            val onlineTrack = sampleTrack.copy(id = "online_track_1", title = "De Música Ligera (En Vivo)")
            val provider =
                OnlineMusicPaletteProvider(
                    isOffline = { offline },
                    searchSummary = {
                        listOf(
                            HomeSection(
                                title = "Canciones",
                                type = HomeSectionType.SONGS,
                                items = listOf(SearchResult.Song(onlineTrack)),
                            ),
                        )
                    },
                    searchTracks = { emptyList() },
                    searchArtists = { listOf(sampleArtist) },
                    searchPlaylists = { listOf(sampleRemotePlaylist) },
                    callbacks =
                        MusicPaletteCallbacks(
                            onPlayTrack = {},
                            onOpenAlbum = { _, _, _, _ -> },
                            onOpenArtist = { _, _, _ -> },
                            onOpenPlaylist = { _, _, _, _ -> },
                        ),
                )

            assertTrue(provider.query("soda", PaletteScope.ALL).first().isEmpty())

            offline = false
            val summaryResults = provider.query("soda", PaletteScope.ALL).first()
            assertEquals(listOf("online_track_1"), summaryResults.map { it.id })
            assertTrue(summaryResults.single().isOnline)

            val artistResults = provider.query("soda", PaletteScope.ARTISTS).first()
            assertEquals(listOf("artist_1"), artistResults.map { it.id })

            val playlistResults = provider.query("rock", PaletteScope.PLAYLISTS).first()
            assertEquals(listOf("pl_remote_1"), playlistResults.map { it.id })
        }

    @Test
    fun engineDeduplicatesOnlineResultsAgainstLocalLibrary() =
        runTest {
            val callbacks =
                MusicPaletteCallbacks(
                    onPlayTrack = {},
                    onOpenAlbum = { _, _, _, _ -> },
                    onOpenArtist = { _, _, _ -> },
                    onOpenPlaylist = { _, _, _, _ -> },
                )
            val libraryProvider =
                LibraryPaletteProvider(
                    snapshotProvider = { LibraryPaletteSnapshot(songs = listOf(sampleTrack)) },
                    callbacks = callbacks,
                )
            val onlineProvider =
                OnlineMusicPaletteProvider(
                    isOffline = { false },
                    searchSummary = { emptyList() },
                    searchTracks = {
                        listOf(
                            sampleTrack,
                            sampleTrack.copy(id = "remote_unique", title = "Música Ligera Acoustic"),
                        )
                    },
                    searchArtists = { emptyList() },
                    searchPlaylists = { emptyList() },
                    callbacks = callbacks,
                )

            val engine =
                PaletteSearchEngine(
                    providers = listOf(libraryProvider, onlineProvider),
                    onlineDebounceMs = 250L,
                )
            val queryFlow = MutableStateFlow(PaletteQueryInput("musica ligera"))
            val snapshots = mutableListOf<PaletteSearchSnapshot>()

            val job = launch { engine.search(queryFlow).collect { snapshots.add(it) } }
            advanceTimeBy(300.milliseconds)
            runCurrent()

            val latest = snapshots.last()
            val onlineSection = latest.sections.last()
            assertEquals(PaletteSectionKind.ONLINE, onlineSection.kind)
            assertEquals(listOf("remote_unique"), onlineSection.items.map { it.id })
            job.cancel()
        }
}
