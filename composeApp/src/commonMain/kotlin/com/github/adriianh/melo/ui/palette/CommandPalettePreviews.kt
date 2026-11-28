@file:Suppress("FunctionNaming", "LongMethod", "TooManyFunctions", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.palette

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.util.MeloColors

@Composable
private fun PalettePreviewHost(
    state: CommandPaletteUiState,
    isDarkTheme: Boolean = true,
) {
    MeloTheme(isDarkTheme = isDarkTheme) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(MeloColors.surface0)
                    .padding(24.dp),
        ) {
            CommandPaletteCard(
                state = state,
                safeSelectedIndex = if (state.flatResults.isEmpty()) -1 else state.selectedIndex,
                listState = rememberLazyListState(),
                focusRequester = remember { FocusRequester() },
                onQueryChange = {},
                onHoverIndex = {},
                onExecuteResult = {},
                onDismiss = {},
            )
        }
    }
}

@Preview(widthDp = 720)
@Composable
internal fun PreviewCommandPaletteEmptyState() {
    PalettePreviewHost(
        state =
            CommandPaletteUiState(
                query = "",
                selectedIndex = 0,
                sections =
                    listOf(
                        PaletteDisplaySection(
                            title = "Ir a",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "nav:home",
                                        kind = ResultKind.Navigation,
                                        title = "Inicio",
                                        icon = PaletteIcon.Vector(Icons.Default.Home),
                                        defaultAction = {},
                                    ),
                                    PaletteResult(
                                        id = "nav:search",
                                        kind = ResultKind.Navigation,
                                        title = "Explorar",
                                        icon = PaletteIcon.Vector(Icons.Default.Explore),
                                        defaultAction = {},
                                    ),
                                    PaletteResult(
                                        id = "nav:library",
                                        kind = ResultKind.Navigation,
                                        title = "Biblioteca",
                                        icon = PaletteIcon.Vector(Icons.Default.LibraryMusic),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                        PaletteDisplaySection(
                            title = "Acciones rápidas",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "cmd:play_pause",
                                        kind = ResultKind.Command,
                                        title = "Reproducir / Pausar",
                                        subtitle = "Espacio",
                                        icon = PaletteIcon.Vector(Icons.Default.PlayArrow),
                                        defaultAction = {},
                                    ),
                                    PaletteResult(
                                        id = "cmd:toggle_theme",
                                        kind = ResultKind.Command,
                                        title = "Cambiar tema claro / oscuro",
                                        icon = PaletteIcon.Vector(Icons.Default.DarkMode),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                    ),
            ),
    )
}

@Preview(widthDp = 720)
@Composable
internal fun PreviewCommandPaletteAllGroups() {
    PalettePreviewHost(
        state =
            CommandPaletteUiState(
                query = "daft",
                selectedIndex = 0,
                sections =
                    listOf(
                        PaletteDisplaySection(
                            title = "Mejor resultado",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "artist:daft",
                                        kind = ResultKind.Artist,
                                        title = "Daft Punk",
                                        subtitle = "Artista",
                                        icon = PaletteIcon.Vector(Icons.Default.Person),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                        PaletteDisplaySection(
                            title = "Canciones",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "song:1",
                                        kind = ResultKind.Song,
                                        title = "Instant Crush",
                                        subtitle = "Daft Punk · Random Access Memories",
                                        icon = PaletteIcon.Vector(Icons.Default.MusicNote),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                        PaletteDisplaySection(
                            title = "Álbumes",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "album:1",
                                        kind = ResultKind.Album,
                                        title = "Discovery",
                                        subtitle = "Daft Punk",
                                        icon = PaletteIcon.Vector(Icons.Default.Album),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                        PaletteDisplaySection(
                            title = "Playlists",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "pl:1",
                                        kind = ResultKind.Playlist,
                                        title = "Daft Punk Essentials",
                                        subtitle = "24 canciones",
                                        icon = PaletteIcon.Vector(Icons.AutoMirrored.Filled.QueueMusic),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                        PaletteDisplaySection(
                            title = "Ajustes",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "setting:theme",
                                        kind = ResultKind.Setting,
                                        title = "Modo de tema",
                                        subtitle = "Apariencia y tema",
                                        icon = PaletteIcon.Vector(Icons.Default.ColorLens),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                        PaletteDisplaySection(
                            title = "Comandos",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "cmd:settings",
                                        kind = ResultKind.Command,
                                        title = "Abrir Ajustes",
                                        icon = PaletteIcon.Vector(Icons.Default.Settings),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                    ),
            ),
    )
}

@Preview(widthDp = 720)
@Composable
internal fun PreviewCommandPaletteLoadingSkeleton() {
    PalettePreviewHost(
        state =
            CommandPaletteUiState(
                query = "radiohead",
                selectedIndex = 0,
                isLoadingOnline = true,
                sections =
                    listOf(
                        PaletteDisplaySection(
                            title = "Canciones",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "song:rh",
                                        kind = ResultKind.Song,
                                        title = "Weird Fishes/Arpeggi",
                                        subtitle = "Radiohead · In Rainbows",
                                        icon = PaletteIcon.Vector(Icons.Default.MusicNote),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                    ),
            ),
    )
}

@Preview(widthDp = 720)
@Composable
internal fun PreviewCommandPaletteNoResults() {
    PalettePreviewHost(
        state =
            CommandPaletteUiState(
                query = "zxqvbnm",
                sections = emptyList(),
            ),
    )
}

@Preview(widthDp = 720, fontScale = 1.4f)
@Composable
internal fun PreviewCommandPaletteLargeFont() {
    PreviewCommandPaletteEmptyState()
}

@Preview(widthDp = 390, heightDp = 760)
@Composable
internal fun PreviewCommandPaletteCompact() {
    MeloTheme(isDarkTheme = true) {
        CompactPaletteSearchScreen(
            query = "soda",
            selectedFilter = CompactPaletteFilter.ALL,
            isLoadingOnline = false,
            sections =
                listOf(
                    PaletteDisplaySection(
                        title = "Canciones",
                        items =
                            listOf(
                                PaletteResult(
                                    id = "song:1",
                                    kind = ResultKind.Song,
                                    title = "De Música Ligera",
                                    subtitle = "Soda Stereo · Canción Animal",
                                    icon = PaletteIcon.Vector(Icons.Default.MusicNote),
                                    defaultAction = {},
                                ),
                            ),
                    ),
                    PaletteDisplaySection(
                        title = "Ajustes",
                        items =
                            listOf(
                                PaletteResult(
                                    id = "setting:theme",
                                    kind = ResultKind.Setting,
                                    title = "Modo de tema",
                                    subtitle = "Apariencia y tema",
                                    icon = PaletteIcon.Vector(Icons.Default.ColorLens),
                                    defaultAction = {},
                                ),
                            ),
                    ),
                ),
            onQueryChange = {},
            onFilterSelected = {},
            onExecuteResult = {},
            onBack = {},
        )
    }
}

@Preview(widthDp = 720)
@Composable
internal fun PreviewCommandPaletteActionsView() {
    val songTarget =
        PaletteResult(
            id = "song:1",
            kind = ResultKind.Song,
            title = "Instant Crush",
            subtitle = "Daft Punk · Random Access Memories",
            icon = PaletteIcon.Vector(Icons.Default.MusicNote),
            defaultAction = {},
            actions =
                listOf(
                    ResultAction(
                        id = "play_now",
                        label = UiText.Dynamic("Reproducir ahora"),
                        icon = Icons.Default.PlayArrow,
                        shortcutHint = "↵",
                        run = {},
                    ),
                    ResultAction(
                        id = "play_next",
                        label = UiText.Dynamic("Reproducir siguiente"),
                        icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                        shortcutHint = "Shift+↵",
                        run = {},
                    ),
                    ResultAction(
                        id = "add_to_queue",
                        label = UiText.Dynamic("Añadir a la cola"),
                        icon = Icons.AutoMirrored.Filled.QueueMusic,
                        shortcutHint = "Ctrl+↵",
                        run = {},
                    ),
                    ResultAction(
                        id = "toggle_like",
                        label = UiText.Dynamic("Añadir a favoritos"),
                        icon = Icons.Default.FavoriteBorder,
                        run = {},
                    ),
                    ResultAction(
                        id = "download",
                        label = UiText.Dynamic("Descargar"),
                        icon = Icons.Default.Download,
                        run = {},
                    ),
                    ResultAction(
                        id = "share",
                        label = UiText.Dynamic("Compartir"),
                        icon = Icons.Default.Share,
                        run = {},
                    ),
                ),
        )
    PalettePreviewHost(
        state =
            CommandPaletteUiState(
                query = "instant",
                actionsTarget = songTarget,
                selectedActionIndex = 1,
            ),
    )
}

@Preview(widthDp = 720)
@Composable
internal fun PreviewCommandPaletteWithPrefixChip() {
    PalettePreviewHost(
        state =
            CommandPaletteUiState(
                query = "tema",
                activePrefix = PalettePrefix.COMMANDS,
                selectedIndex = 0,
                sections =
                    listOf(
                        PaletteDisplaySection(
                            title = "Ajustes",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "setting:theme",
                                        kind = ResultKind.Setting,
                                        title = "Modo de tema",
                                        subtitle = "Apariencia y tema",
                                        icon = PaletteIcon.Vector(Icons.Default.ColorLens),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                        PaletteDisplaySection(
                            title = "Comandos",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "cmd:toggle_theme",
                                        kind = ResultKind.Command,
                                        title = "Cambiar a tema claro",
                                        icon = PaletteIcon.Vector(Icons.Default.DarkMode),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                    ),
            ),
    )
}

@Preview(widthDp = 720)
@Composable
internal fun PreviewCommandPaletteLightTheme() {
    PalettePreviewHost(
        isDarkTheme = false,
        state =
            CommandPaletteUiState(
                query = "tema",
                selectedIndex = 0,
                sections =
                    listOf(
                        PaletteDisplaySection(
                            title = "Ajustes",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "setting:theme",
                                        kind = ResultKind.Setting,
                                        title = "Modo de tema",
                                        subtitle = "Apariencia y tema",
                                        icon = PaletteIcon.Vector(Icons.Default.ColorLens),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                        PaletteDisplaySection(
                            title = "Comandos",
                            items =
                                listOf(
                                    PaletteResult(
                                        id = "cmd:toggle_theme",
                                        kind = ResultKind.Command,
                                        title = "Cambiar a tema oscuro",
                                        icon = PaletteIcon.Vector(Icons.Default.DarkMode),
                                        defaultAction = {},
                                    ),
                                ),
                        ),
                    ),
            ),
    )
}
