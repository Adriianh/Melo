@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import com.github.adriianh.melo.ui.detail.AlbumDetailScreen
import com.github.adriianh.melo.ui.detail.ArtistDetailScreen
import com.github.adriianh.melo.ui.detail.PlaylistDetailScreen
import com.github.adriianh.melo.ui.home.HomeScreen
import com.github.adriianh.melo.ui.library.LibraryScreen
import com.github.adriianh.melo.ui.navigation.ScreenRoute
import com.github.adriianh.melo.ui.search.SearchScreen
import com.github.adriianh.melo.ui.stats.StatisticsScreen

@Composable
internal fun AppNavigationHost(
    currentScreen: ScreenRoute,
    isCompact: Boolean,
    paddingValues: PaddingValues,
    appState: AppState,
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
            )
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
        onOpenStatistics = { appState.navigateTo(ScreenRoute.Statistics) },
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
