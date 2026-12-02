package com.github.adriianh.data.provider.music.innertube

import com.github.adriianh.data.provider.discovery.ItunesDiscoveryProvider
import com.github.adriianh.innertube.models.BrowseEndpoint
import com.github.adriianh.innertube.models.NavigationEndpoint
import com.github.adriianh.innertube.models.Run
import com.github.adriianh.innertube.models.extractArtists
import kotlin.test.Test
import kotlin.test.assertEquals

class ArtistParsingTest {
    private fun artistRun(
        name: String,
        browseId: String? = null,
    ): Run =
        Run(
            text = name,
            navigationEndpoint = browseId?.let { NavigationEndpoint(browseEndpoint = BrowseEndpoint(browseId = it)) },
        )

    @Test
    fun spanishConjunctionSeparatesTwoArtistsCleanly() {
        val runs =
            listOf(
                artistRun("Kanye West", "UC_kanye"),
                artistRun(" y "),
                artistRun("The Weeknd", "UC_weeknd"),
            )
        val artists = runs.extractArtists()
        assertEquals(listOf("Kanye West", "The Weeknd"), artists.map { it.name })
        assertEquals("Kanye West, The Weeknd", formatArtists(artists))
    }

    @Test
    fun spanishConjunctionForKendrickAndSzaDropsTrailingConjunction() {
        val runs =
            listOf(
                artistRun("Kendrick Lamar", "UC_kendrick"),
                artistRun(" y "),
                artistRun("SZA", "UC_sza"),
            )
        val artists = runs.extractArtists()
        assertEquals(listOf("Kendrick Lamar", "SZA"), artists.map { it.name })
        assertEquals("Kendrick Lamar, SZA", formatArtists(artists))
    }

    @Test
    fun commaAndLocalizedConjunctionSeparatesThreeArtists() {
        val runs =
            listOf(
                artistRun("Kanye West", "UC_1"),
                artistRun(", "),
                artistRun("The Weeknd", "UC_2"),
                artistRun(" y "),
                artistRun("Lil Baby", "UC_3"),
            )
        val artists = runs.extractArtists()
        assertEquals(listOf("Kanye West", "The Weeknd", "Lil Baby"), artists.map { it.name })
        assertEquals("Kanye West, The Weeknd, Lil Baby", formatArtists(artists))
    }

    @Test
    fun singleArtistNameContainingConjunctionWithBrowseIdIsNotSplit() {
        val runs = listOf(artistRun("Wisin y Yandel", "UC_wisin_y_yandel"))
        val artists = runs.extractArtists()
        assertEquals(listOf("Wisin y Yandel"), artists.map { it.name })
        assertEquals("Wisin y Yandel", formatArtists(artists))
    }

    @Test
    fun englishAndFeaturingSeparatorsSplitAllArtists() {
        val runs =
            listOf(
                artistRun("Artist A", "UC_a"),
                artistRun(" & "),
                artistRun("Artist B", "UC_b"),
                artistRun(" feat. "),
                artistRun("Artist C", "UC_c"),
            )
        val artists = runs.extractArtists()
        assertEquals(listOf("Artist A", "Artist B", "Artist C"), artists.map { it.name })
    }

    @Test
    fun itunesPrimaryArtistExtractsFirstNameFromMultiArtistString() {
        assertEquals("Kendrick Lamar", ItunesDiscoveryProvider.extractPrimaryArtist("Kendrick Lamar, SZA"))
        assertEquals("Kanye West", ItunesDiscoveryProvider.extractPrimaryArtist("Kanye West & The Weeknd"))
        assertEquals("Artist A", ItunesDiscoveryProvider.extractPrimaryArtist("Artist A feat. Artist B"))
    }
}
