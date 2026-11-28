package com.github.adriianh.melo.ui.palette

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import com.github.adriianh.melo.ui.palette.providers.CommandsPaletteProvider
import com.github.adriianh.melo.ui.palette.providers.NavigationDestination
import com.github.adriianh.melo.ui.palette.providers.NavigationPaletteProvider
import com.github.adriianh.melo.ui.palette.providers.NavigationPlaylistItem
import com.github.adriianh.melo.ui.palette.providers.SettingsPaletteProvider
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingsCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LocalPaletteProvidersTest {
    @Test
    fun navigationProviderMatchesDestinationsAndPlaylistsAndRespectsPlaylistScope() =
        runTest {
            var openedPlaylistId: String? = null
            val provider =
                NavigationPaletteProvider(
                    destinations = {
                        listOf(
                            NavigationDestination(
                                id = "home",
                                title = "Inicio",
                                keywords = listOf("home"),
                                icon = Icons.Default.Home,
                                onOpen = {},
                            ),
                            NavigationDestination(
                                id = "library",
                                title = "Biblioteca",
                                keywords = listOf("library"),
                                icon = Icons.Default.LibraryMusic,
                                onOpen = {},
                            ),
                        )
                    },
                    playlists = {
                        listOf(
                            NavigationPlaylistItem(
                                id = "pl_1",
                                title = "Música de enfoque",
                                subtitle = "12 canciones",
                                onOpen = { openedPlaylistId = "pl_1" },
                            ),
                        )
                    },
                )

            val allMatches = provider.query("musica", PaletteScope.ALL).first()
            assertEquals(listOf("playlist:pl_1"), allMatches.map { it.id })
            allMatches.single().defaultAction()
            assertEquals("pl_1", openedPlaylistId)

            val playlistsOnly = provider.query("inicio", PaletteScope.PLAYLISTS).first()
            assertTrue(playlistsOnly.isEmpty())

            assertEquals(3, provider.emptyStateDestinations().size)
        }

    @Test
    fun commandsProviderFiltersInvisibleCommandsAndSupportsQuickActions() =
        runTest {
            var ranPlay = false
            val provider =
                CommandsPaletteProvider(
                    commands = {
                        listOf(
                            Command(
                                id = "play_pause",
                                title = "Reproducir / Pausar",
                                keywords = listOf("play", "pause"),
                                icon = Icons.Default.PlayArrow,
                                run = { ranPlay = true },
                            ),
                            Command(
                                id = "hidden_shuffle",
                                title = "Aleatorio oculto",
                                keywords = listOf("shuffle"),
                                icon = Icons.Default.Shuffle,
                                visible = { false },
                                run = {},
                            ),
                        )
                    },
                    quickActionIds = listOf("play_pause", "hidden_shuffle"),
                )

            val matches = provider.query("pause", PaletteScope.COMMANDS_AND_SETTINGS).first()
            assertEquals(listOf("cmd:play_pause"), matches.map { it.id })
            matches.single().defaultAction()
            assertTrue(ranPlay)

            val hiddenMatches = provider.query("shuffle", PaletteScope.ALL).first()
            assertTrue(hiddenMatches.isEmpty())

            assertEquals(listOf("cmd:play_pause"), provider.emptyStateQuickActions().map { it.id })
        }

    @Test
    fun settingsProviderReusesSettingEntryAndNavigatesWithCategoryAndId() =
        runTest {
            var navigatedTarget: Pair<SettingsCategory, String>? = null
            val entries =
                listOf(
                    SettingEntry(
                        id = "cache_limit",
                        category = SettingsCategory.LIBRARY,
                        section = "Almacenamiento y caché",
                        title = "Límite de caché",
                        keywords = listOf("storage", "disco"),
                        categoryTitle = "Biblioteca",
                        content = {},
                    ),
                    SettingEntry(
                        id = "hidden_entry",
                        category = SettingsCategory.INTEGRATIONS,
                        section = "Discord",
                        title = "Discord RPC",
                        visible = false,
                        content = {},
                    ),
                )
            val provider =
                SettingsPaletteProvider(
                    entries = { entries },
                    onOpenSetting = { category, id -> navigatedTarget = category to id },
                )

            val matches = provider.query("limite disco", PaletteScope.ALL).first()
            assertEquals(listOf("setting:cache_limit"), matches.map { it.id })
            matches.single().defaultAction()
            assertEquals(SettingsCategory.LIBRARY to "cache_limit", navigatedTarget)

            val hiddenMatches = provider.query("discord", PaletteScope.SETTINGS).first()
            assertTrue(hiddenMatches.isEmpty())
        }
}
