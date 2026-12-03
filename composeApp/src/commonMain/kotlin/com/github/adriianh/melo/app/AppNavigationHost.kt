@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_back
import com.github.adriianh.melo.resources.stats_detail_placeholder_body
import com.github.adriianh.melo.ui.components.track.LocalOnOpenTrackStats
import com.github.adriianh.melo.ui.detail.AlbumDetailScreen
import com.github.adriianh.melo.ui.detail.ArtistDetailScreen
import com.github.adriianh.melo.ui.detail.PlaylistDetailScreen
import com.github.adriianh.melo.ui.home.HomeScreen
import com.github.adriianh.melo.ui.library.LibraryScreen
import com.github.adriianh.melo.ui.navigation.ScreenRoute
import com.github.adriianh.melo.ui.search.SearchScreen
import com.github.adriianh.melo.ui.stats.StatisticsScreen
import com.github.adriianh.melo.ui.stats.rankings.RankingsScreen
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppNavigationHost(
    currentScreen: ScreenRoute,
    isCompact: Boolean,
    paddingValues: PaddingValues,
    appState: AppState,
) {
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
                    showBackButton = appState.navigationStack.size > 1,
                    paddingValues = paddingValues,
                )
            is ScreenRoute.Rankings ->
                RankingsScreen(
                    initialTab = currentScreen.initialTab,
                    initialPeriod = currentScreen.initialPeriod,
                    onBack = appState::navigateBack,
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
            is ScreenRoute.StatsDetail ->
                StatsPlaceholderRoute(
                    title = currentScreen.title,
                    body = stringResource(Res.string.stats_detail_placeholder_body),
                    onBack = appState::navigateBack,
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
private fun StatsPlaceholderRoute(
    title: String,
    body: String,
    onBack: () -> Unit,
    paddingValues: PaddingValues,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(Res.string.a11y_back),
                    tint = MeloColors.textPrimary,
                )
            }
            Text(text = title, style = MeloType.titleLarge, color = MeloColors.textPrimary)
        }
        Text(text = body, style = MeloType.body, color = MeloColors.textSecondary)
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
