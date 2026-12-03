@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.currentStatsDate
import com.github.adriianh.melo.ui.components.track.LocalOnOpenTrackStats
import com.github.adriianh.melo.ui.detail.AlbumDetailScreen
import com.github.adriianh.melo.ui.detail.ArtistDetailScreen
import com.github.adriianh.melo.ui.detail.PlaylistDetailScreen
import com.github.adriianh.melo.ui.home.HomeScreen
import com.github.adriianh.melo.ui.library.LibraryScreen
import com.github.adriianh.melo.ui.navigation.ScreenRoute
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.search.SearchScreen
import com.github.adriianh.melo.ui.stats.StatisticsScreen
import com.github.adriianh.melo.ui.stats.detail.StatsDetailScreen
import com.github.adriianh.melo.ui.stats.rankings.RankingsScreen
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun AppNavigationHost(
    currentScreen: ScreenRoute,
    isCompact: Boolean,
    paddingValues: PaddingValues,
    appState: AppState,
    settings: Settings = Settings(),
) {
    val queueViewModel: QueueViewModel = koinViewModel()
    CompositionLocalProvider(
        LocalOnOpenTrackStats provides { track ->
            appState.navigateFromOverlay(
                ScreenRoute.StatsDetail(
                    type = RankingTab.SONGS,
                    entityId = track.id,
                    title = track.title,
                    subtitle = track.artist,
                    artworkUrl = track.artworkUrl,
                ),
            )
        },
    ) {
        when (currentScreen) {
            ScreenRoute.Home ->
                AppHomeRoute(
                    isCompact = isCompact,
                    paddingValues = paddingValues,
                    appState = appState,
                )
            ScreenRoute.Search ->
                AppSearchRoute(
                    isCompact = isCompact,
                    paddingValues = paddingValues,
                    appState = appState,
                )
            ScreenRoute.Library -> AppLibraryRoute(paddingValues = paddingValues, appState = appState)
            ScreenRoute.Statistics ->
                StatisticsScreen(
                    onBack = appState::navigateBack,
                    onOpenWrapped = appState::openWrapped,
                    onOpenRankings = { tab, period ->
                        appState.rankingsNavSnapshot = null
                        appState.navigateTo(ScreenRoute.Rankings(initialTab = tab, initialPeriod = period))
                    },
                    onOpenDetail = { tab, entityId, title, subtitle, artworkUrl, period ->
                        appState.navigateTo(
                            ScreenRoute.StatsDetail(
                                type = tab,
                                entityId = entityId,
                                title = title,
                                subtitle = subtitle,
                                artworkUrl = artworkUrl,
                                period = period,
                            ),
                        )
                    },
                    defaultPeriod = settings.statsDefaultPeriod,
                    showBackButton = appState.navigationStack.size > 1,
                    reduceMotion = settings.reduceMotion,
                    paddingValues = paddingValues,
                )
            is ScreenRoute.Rankings ->
                AppRankingsRoute(
                    route = currentScreen,
                    paddingValues = paddingValues,
                    appState = appState,
                    settings = settings,
                )
            is ScreenRoute.StatsDetail ->
                StatsDetailScreen(
                    type = currentScreen.type,
                    entityId = currentScreen.entityId,
                    title = currentScreen.title,
                    subtitle = currentScreen.subtitle,
                    artworkUrl = currentScreen.artworkUrl,
                    initialPeriod =
                        currentScreen.period
                            ?: settings.statsDefaultPeriod.toStatsPeriod(currentStatsDate().year),
                    onBack = appState::navigateBack,
                    onPlayTrack = { track -> queueViewModel.playTrack(track) },
                    onOpenArtist = { artistName ->
                        appState.navigateTo(ScreenRoute.Artist(id = artistName, name = artistName))
                    },
                    onOpenTrackStats = { track, period ->
                        appState.navigateTo(
                            ScreenRoute.StatsDetail(
                                type = RankingTab.SONGS,
                                entityId = track.id,
                                title = track.title,
                                subtitle = track.artist,
                                artworkUrl = track.artworkUrl,
                                period = period,
                            ),
                        )
                    },
                    onOpenAlbumStats = { album, artistName, period ->
                        appState.navigateTo(
                            ScreenRoute.StatsDetail(
                                type = RankingTab.ALBUMS,
                                entityId = album.albumId,
                                title = album.title,
                                subtitle = artistName,
                                artworkUrl = album.artworkUrl,
                                period = period,
                            ),
                        )
                    },
                    onOpenAlbum = { albumTitle, artistName, artwork ->
                        appState.navigateTo(
                            ScreenRoute.Album(
                                id = albumTitle,
                                title = albumTitle,
                                artwork = artwork,
                                author = artistName,
                            ),
                        )
                    },
                    onOpenPlaylist = { playlistId, playlistTitle, artwork ->
                        appState.navigateTo(
                            ScreenRoute.Playlist(
                                id = playlistId,
                                title = playlistTitle,
                                artwork = artwork,
                            ),
                        )
                    },
                    onReviewNeverListened = { playlistId, playlistTitle, artwork, trackIds ->
                        appState.navigateTo(
                            ScreenRoute.Playlist(
                                id = playlistId,
                                title = playlistTitle,
                                artwork = artwork,
                                initialSelectedTrackIds = trackIds,
                            ),
                        )
                    },
                    onOpenRanking = { tab, period ->
                        appState.rankingsNavSnapshot = null
                        appState.navigateTo(ScreenRoute.Rankings(initialTab = tab, initialPeriod = period))
                    },
                    useDynamicColor = settings.resolvedStatsDetailDynamicColor(),
                    reduceMotion = settings.reduceMotion,
                    paddingValues = paddingValues,
                )
            is ScreenRoute.Album ->
                AlbumDetailScreen(
                    albumId = currentScreen.id,
                    initialTitle = currentScreen.title,
                    initialArtwork = currentScreen.artwork,
                    initialAuthor = currentScreen.author,
                    bottomPadding = paddingValues,
                    onBack = appState::navigateBack,
                    onArtistClick = { id -> appState.navigateTo(ScreenRoute.Artist(id = id, name = id)) },
                    onAlbumClick = { id -> appState.navigateTo(ScreenRoute.Album(id)) },
                    onViewStats = { statsAlbumId, title, artist, artwork ->
                        appState.navigateTo(
                            ScreenRoute.StatsDetail(
                                type = RankingTab.ALBUMS,
                                entityId = statsAlbumId,
                                title = title,
                                subtitle = artist,
                                artworkUrl = artwork,
                            ),
                        )
                    },
                )
            is ScreenRoute.Playlist ->
                PlaylistDetailScreen(
                    playlistId = currentScreen.id,
                    initialTitle = currentScreen.title,
                    initialArtwork = currentScreen.artwork,
                    initialAuthor = currentScreen.author,
                    initialSelectedTrackIds = currentScreen.initialSelectedTrackIds,
                    bottomPadding = paddingValues,
                    onBack = appState::navigateBack,
                    onArtistClick = { id -> appState.navigateTo(ScreenRoute.Artist(id)) },
                    onAlbumClick = { id -> appState.navigateTo(ScreenRoute.Album(id)) },
                    onAlbumWithArtistClick = { album, artist ->
                        appState.navigateTo(ScreenRoute.Album(id = album, title = album, author = artist))
                    },
                    onEditPlaylist = appState::openEditPlaylistDialog,
                    onViewStats = { statsPlaylistId, title, artwork ->
                        appState.navigateTo(
                            ScreenRoute.StatsDetail(
                                type = RankingTab.PLAYLISTS,
                                entityId = statsPlaylistId,
                                title = title,
                                artworkUrl = artwork,
                            ),
                        )
                    },
                )
            is ScreenRoute.Artist ->
                ArtistDetailScreen(
                    artistId = currentScreen.id,
                    initialName = currentScreen.name,
                    initialArtwork = currentScreen.artwork,
                    bottomPadding = paddingValues,
                    onBack = appState::navigateBack,
                    onAlbumClick = { id, title, artwork, author ->
                        appState.navigateTo(ScreenRoute.Album(id, title, artwork, author))
                    },
                    onArtistClick = { id -> appState.navigateTo(ScreenRoute.Artist(id)) },
                    onPlaylistClick = { id, title, artwork, author ->
                        appState.navigateTo(ScreenRoute.Playlist(id, title, artwork, author))
                    },
                    onViewStats = { statsArtistId, name, artwork ->
                        appState.navigateTo(
                            ScreenRoute.StatsDetail(
                                type = RankingTab.ARTISTS,
                                entityId = statsArtistId,
                                title = name,
                                artworkUrl = artwork,
                            ),
                        )
                    },
                )
        }
    }
}

@Composable
private fun AppHomeRoute(
    isCompact: Boolean,
    paddingValues: PaddingValues,
    appState: AppState,
) {
    HomeScreen(
        onAlbumClick = { id, title, artwork, author ->
            appState.navigateTo(ScreenRoute.Album(id, title, artwork, author))
        },
        onPlaylistClick = { id, title, artwork, author ->
            appState.navigateTo(ScreenRoute.Playlist(id, title, artwork, author))
        },
        onArtistClick = { id -> appState.navigateTo(ScreenRoute.Artist(id)) },
        onOpenSettings = { appState.showSettingsSheet = true },
        showAccountButtonInSearchBar = isCompact,
        paddingValues = paddingValues,
    )
}

@Composable
private fun AppSearchRoute(
    isCompact: Boolean,
    paddingValues: PaddingValues,
    appState: AppState,
) {
    SearchScreen(
        onAlbumClick = { id -> appState.navigateTo(ScreenRoute.Album(id)) },
        onAlbumWithArtistClick = { album, artist ->
            appState.navigateTo(ScreenRoute.Album(id = album, title = album, author = artist))
        },
        onPlaylistClick = { id, title, artwork, author ->
            appState.navigateTo(ScreenRoute.Playlist(id, title, artwork, author))
        },
        onArtistClick = { id -> appState.navigateTo(ScreenRoute.Artist(id)) },
        onOpenSettings = { appState.showSettingsSheet = true },
        showAccountButtonInSearchBar = isCompact,
        paddingValues = paddingValues,
    )
}

@Composable
private fun AppLibraryRoute(
    paddingValues: PaddingValues,
    appState: AppState,
) {
    LibraryScreen(
        onOpenSettings = { appState.showSettingsSheet = true },
        onAlbumClick = { id, title, artwork, author ->
            appState.navigateTo(ScreenRoute.Album(id, title, artwork, author))
        },
        onPlaylistClick = { id, title, artwork, author ->
            appState.navigateTo(ScreenRoute.Playlist(id, title, artwork, author))
        },
        onArtistClick = { id, name, artwork ->
            appState.navigateTo(ScreenRoute.Artist(id = id, name = name, artwork = artwork))
        },
        onOpenCreatePlaylist = { appState.openCreatePlaylistDialog() },
        onOpenEditPlaylist = appState::openEditPlaylistDialog,
        paddingValues = paddingValues,
    )
}

@Composable
private fun AppRankingsRoute(
    route: ScreenRoute.Rankings,
    paddingValues: PaddingValues,
    appState: AppState,
    settings: Settings,
) {
    val snapshot = appState.rankingsNavSnapshot
    val fallbackPeriod = settings.statsDefaultPeriod.toStatsPeriod(currentStatsDate().year)
    RankingsScreen(
        initialTab = snapshot?.tab ?: route.initialTab,
        initialPeriod = snapshot?.period ?: route.initialPeriod ?: fallbackPeriod,
        initialSort = snapshot?.sort ?: settings.rankingsDefaultSort,
        initialSearchQuery = snapshot?.searchQuery.orEmpty(),
        initialSelectedEntityId = snapshot?.selectedEntityId,
        initialFirstVisibleIndex = snapshot?.firstVisibleItemIndex ?: 0,
        initialFirstVisibleOffset = snapshot?.firstVisibleItemScrollOffset ?: 0,
        openDetailByDefault = settings.rankingsOpenDetailByDefault,
        useDynamicPaneColor = settings.resolvedRankingsPaneDynamicColor(),
        reduceMotion = settings.reduceMotion,
        onSaveSnapshot = { tab, period, sort, query, index, offset, selectedId ->
            appState.rankingsNavSnapshot =
                RankingsNavSnapshot(
                    tab = tab,
                    period = period,
                    sort = sort,
                    searchQuery = query,
                    firstVisibleItemIndex = index,
                    firstVisibleItemScrollOffset = offset,
                    selectedEntityId = selectedId,
                )
        },
        onBack = {
            appState.rankingsNavSnapshot = null
            appState.navigateBack()
        },
        onOpenDetail = { tab, entry, period ->
            appState.navigateTo(
                ScreenRoute.StatsDetail(
                    type = tab,
                    entityId = entry.entityId,
                    title = entry.title,
                    subtitle = entry.subtitle,
                    artworkUrl = entry.artworkUrl,
                    period = period,
                ),
            )
        },
        paddingValues = paddingValues,
    )
}
