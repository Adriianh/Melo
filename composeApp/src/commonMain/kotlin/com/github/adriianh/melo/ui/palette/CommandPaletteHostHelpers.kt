@file:Suppress(
    "LongMethod",
    "LongParameterList",
)

package com.github.adriianh.melo.ui.palette

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SystemUpdate
import com.github.adriianh.core.domain.model.PaletteRecentEntry
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.core.domain.usecase.library.GetPlaylistTracksUseCase
import com.github.adriianh.core.domain.usecase.search.GetEntityDetailsUseCase
import com.github.adriianh.melo.ui.palette.providers.CommandsPaletteProvider
import com.github.adriianh.melo.ui.palette.providers.LibraryPaletteSnapshot
import com.github.adriianh.melo.ui.palette.providers.MusicPaletteCallbacks
import com.github.adriianh.melo.ui.palette.providers.NavigationPaletteProvider
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.util.sidebarToggleShortcutLabel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

internal data class CommandLabels(
    val playPause: String,
    val nextTrack: String,
    val prevTrack: String,
    val toggleShuffle: String,
    val toggleRepeat: String,
    val toggleMute: String,
    val toggleFavorite: String,
    val openNowPlaying: String,
    val toggleTheme: String,
    val toggleSidebar: String,
    val newPlaylist: String,
    val toggleOffline: String,
    val checkUpdates: String,
    val refreshContent: String,
    val openSettings: String,
)

internal class EntityPaletteActionRunner(
    private val scope: CoroutineScope,
    private val queueViewModel: QueueViewModel,
    private val getEntityDetailsUseCase: GetEntityDetailsUseCase,
    private val getPlaylistTracksUseCase: GetPlaylistTracksUseCase,
) {
    fun playEntity(
        entity: SearchResult,
        shuffled: Boolean,
    ) {
        scope.launch {
            val tracks = resolveTracks(entity)
            if (tracks.isEmpty()) return@launch
            if (shuffled) queueViewModel.playShuffled(tracks) else queueViewModel.playTracks(tracks)
        }
    }

    fun enqueueEntity(
        entity: SearchResult,
        playNext: Boolean,
    ) {
        scope.launch {
            val tracks = resolveTracks(entity)
            enqueueTracks(tracks, playNext)
        }
    }

    fun playPlaylist(
        id: String,
        title: String,
        author: String,
        artwork: String?,
        shuffled: Boolean,
    ) {
        scope.launch {
            val tracks = resolvePlaylistTracks(id, title, author, artwork)
            if (tracks.isEmpty()) return@launch
            if (shuffled) queueViewModel.playShuffled(tracks) else queueViewModel.playTracks(tracks)
        }
    }

    fun enqueuePlaylist(
        id: String,
        title: String,
        author: String,
        artwork: String?,
        playNext: Boolean,
    ) {
        scope.launch {
            val tracks = resolvePlaylistTracks(id, title, author, artwork)
            enqueueTracks(tracks, playNext)
        }
    }

    private fun enqueueTracks(
        tracks: List<Track>,
        playNext: Boolean,
    ) {
        if (tracks.isEmpty()) return
        if (playNext) {
            tracks.asReversed().forEach { queueViewModel.insertTrackNext(it) }
        } else {
            tracks.forEach { queueViewModel.addToQueue(it) }
        }
    }

    private suspend fun resolveTracks(entity: SearchResult): List<Track> =
        when (val resolved = runCatching { getEntityDetailsUseCase(entity) }.getOrNull()) {
            is SearchResult.Album -> resolved.songs.orEmpty()
            is SearchResult.Playlist -> resolved.songs.orEmpty()
            is SearchResult.Artist -> resolved.topSongs.orEmpty()
            else -> emptyList()
        }

    private suspend fun resolvePlaylistTracks(
        id: String,
        title: String,
        author: String,
        artwork: String?,
    ): List<Track> {
        val localId = id.removePrefix("local_playlist:").toLongOrNull()
        return if (id.startsWith("local_playlist:") && localId != null) {
            runCatching { getPlaylistTracksUseCase(localId).firstOrNull().orEmpty() }.getOrDefault(emptyList())
        } else {
            val entity = SearchResult.Playlist(id, title, author, trackCount = null, artworkUrl = artwork)
            resolveTracks(entity)
        }
    }
}

internal fun resolveRecentPaletteResults(
    entries: List<PaletteRecentEntry>,
    librarySnapshot: LibraryPaletteSnapshot,
    settingEntries: List<SettingEntry>,
    navigationResults: List<PaletteResult>,
    commandResults: List<PaletteResult>,
    musicCallbacks: MusicPaletteCallbacks,
    onOpenSettings: (category: SettingsCategory?, settingId: String?) -> Unit,
): List<PaletteResult> {
    val tracksById = librarySnapshot.songs.associateBy { it.id }
    val settingsById = settingEntries.associateBy { "setting:${it.id}" }
    val navById = navigationResults.associateBy { it.id }
    val cmdById = commandResults.associateBy { it.id }
    return PaletteRecentsStore.buildRecentResults(
        entries = entries,
        resolveAction = { kind, id, entry ->
            when (kind) {
                ResultKind.Song -> tracksById[id]?.let { track -> { musicCallbacks.onPlayTrack(track) } }
                ResultKind.Album -> {
                    { musicCallbacks.onOpenAlbum(id, entry.title, entry.artworkUrl, entry.subtitle.orEmpty()) }
                }
                ResultKind.Artist -> {
                    { musicCallbacks.onOpenArtist(id, entry.title, entry.artworkUrl) }
                }
                ResultKind.Playlist -> {
                    val openPlaylist: () -> Unit = {
                        musicCallbacks.onOpenPlaylist(
                            id.removePrefix("playlist:"),
                            entry.title,
                            entry.artworkUrl,
                            entry.subtitle.orEmpty(),
                        )
                    }
                    openPlaylist
                }
                ResultKind.Setting ->
                    settingsById[id]?.let { setting -> { onOpenSettings(setting.category, setting.id) } }
                ResultKind.Navigation -> navById[id]?.defaultAction
                ResultKind.Command -> cmdById[id]?.defaultAction
            }
        },
        resolveActions = { kind, id, entry ->
            resolveRecentEntryActions(kind, id, entry, tracksById, musicCallbacks)
        },
    )
}

private fun resolveRecentEntryActions(
    kind: ResultKind,
    id: String,
    entry: PaletteRecentEntry,
    tracksById: Map<String, Track>,
    musicCallbacks: MusicPaletteCallbacks,
): List<ResultAction> =
    when (kind) {
        ResultKind.Song -> tracksById[id]?.let(musicCallbacks.trackActionsBuilder).orEmpty()
        ResultKind.Album ->
            musicCallbacks.albumActionsBuilder(
                id,
                entry.title,
                entry.artworkUrl,
                entry.subtitle.orEmpty(),
            )
        ResultKind.Artist -> musicCallbacks.artistActionsBuilder(id, entry.title, entry.artworkUrl)
        ResultKind.Playlist ->
            musicCallbacks.playlistActionsBuilder(
                id.removePrefix("playlist:"),
                entry.title,
                entry.artworkUrl,
                entry.subtitle.orEmpty(),
            )
        ResultKind.Setting, ResultKind.Navigation, ResultKind.Command -> emptyList()
    }

internal fun resolveDisplaySections(
    query: String,
    activeScope: PaletteScope,
    searchSnapshot: PaletteSearchSnapshot,
    recentResults: List<PaletteResult>,
    navigationProvider: NavigationPaletteProvider,
    commandsProvider: CommandsPaletteProvider,
    recentsSectionTitle: String,
    recentsClearLabel: String,
    onClearRecents: () -> Unit,
    goToSectionTitle: String,
    quickActionsSectionTitle: String,
    sectionTitles: Map<PaletteSectionKind, String>,
): List<PaletteDisplaySection> {
    if (query.isNotBlank()) {
        return searchSnapshot.sections.map { section ->
            PaletteDisplaySection(
                title = sectionTitles.getValue(section.kind),
                items = section.items,
            )
        }
    }
    val showNav =
        activeScope == PaletteScope.ALL ||
            activeScope == PaletteScope.MUSIC ||
            activeScope == PaletteScope.PLAYLISTS
    val showQuick =
        activeScope == PaletteScope.ALL ||
            activeScope == PaletteScope.COMMANDS ||
            activeScope == PaletteScope.COMMANDS_AND_SETTINGS
    return buildList {
        val scopedRecents = recentResults.filter { activeScope.allows(it.kind) }
        if (scopedRecents.isNotEmpty()) {
            add(
                PaletteDisplaySection(
                    title = recentsSectionTitle,
                    items = scopedRecents,
                    actionLabel = recentsClearLabel,
                    onAction = onClearRecents,
                ),
            )
        }
        if (showNav) {
            val navItems = navigationProvider.emptyStateDestinations().filter { activeScope.allows(it.kind) }
            if (navItems.isNotEmpty()) {
                add(PaletteDisplaySection(title = goToSectionTitle, items = navItems))
            }
        }
        if (showQuick) {
            val quickActions = commandsProvider.emptyStateQuickActions()
            if (quickActions.isNotEmpty()) {
                add(PaletteDisplaySection(title = quickActionsSectionTitle, items = quickActions))
            }
        }
    }
}

internal fun resolveActiveScope(
    isCompact: Boolean,
    compactFilter: CompactPaletteFilter,
    activePrefix: PalettePrefix?,
): PaletteScope =
    when {
        isCompact -> compactFilter.scope
        activePrefix != null -> activePrefix.scope
        else -> PaletteScope.ALL
    }

internal fun parsePrefixInput(
    currentPrefix: PalettePrefix?,
    input: String,
): Pair<PalettePrefix?, String> {
    val detected = if (currentPrefix == null && input.isNotEmpty()) PalettePrefix.fromChar(input.first()) else null
    return if (detected != null) {
        detected to input.drop(1).trimStart()
    } else {
        currentPrefix to input
    }
}

internal fun buildAppCommands(
    labels: CommandLabels,
    isPlaying: Boolean,
    hasTrack: Boolean,
    isDarkTheme: Boolean,
    playerViewModel: PlayerViewModel,
    onOpenNowPlaying: () -> Unit,
    onToggleTheme: () -> Unit,
    canToggleSidebar: Boolean,
    onToggleSidebar: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onToggleOfflineMode: () -> Unit,
    onCheckUpdates: () -> Unit,
    canRefresh: Boolean,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
): List<Command> =
    listOf(
        Command(
            id = "play_pause",
            title = labels.playPause,
            keywords = listOf("play", "pause", "reproducir", "pausar", "musica"),
            icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            actionId = ActionIds.PLAYER_PLAY_PAUSE,
            visible = { hasTrack },
            run = { playerViewModel.togglePlayPause() },
        ),
        Command(
            id = "next_track",
            title = labels.nextTrack,
            keywords = listOf("next", "skip", "siguiente", "saltar"),
            icon = Icons.Default.SkipNext,
            actionId = ActionIds.PLAYER_NEXT,
            visible = { hasTrack },
            run = { playerViewModel.playNext() },
        ),
        Command(
            id = "prev_track",
            title = labels.prevTrack,
            keywords = listOf("previous", "prev", "anterior"),
            icon = Icons.Default.SkipPrevious,
            actionId = ActionIds.PLAYER_PREVIOUS,
            visible = { hasTrack },
            run = { playerViewModel.playPrevious() },
        ),
        Command(
            id = "toggle_shuffle",
            title = labels.toggleShuffle,
            keywords = listOf("shuffle", "aleatorio", "mezclar"),
            icon = Icons.Default.Shuffle,
            actionId = ActionIds.PLAYER_SHUFFLE,
            run = { playerViewModel.toggleShuffle() },
        ),
        Command(
            id = "toggle_repeat",
            title = labels.toggleRepeat,
            keywords = listOf("repeat", "repetir", "loop"),
            icon = Icons.Default.Repeat,
            actionId = ActionIds.PLAYER_REPEAT,
            run = { playerViewModel.toggleRepeat() },
        ),
        Command(
            id = "toggle_mute",
            title = labels.toggleMute,
            keywords = listOf("mute", "silenciar", "volumen", "sonido"),
            icon = Icons.AutoMirrored.Filled.VolumeOff,
            actionId = ActionIds.PLAYER_MUTE,
            run = { playerViewModel.toggleMute() },
        ),
        Command(
            id = "toggle_favorite",
            title = labels.toggleFavorite,
            keywords = listOf("like", "favorite", "favorito", "corazon"),
            icon = Icons.Default.Favorite,
            actionId = ActionIds.PLAYER_TOGGLE_FAVORITE,
            visible = { hasTrack },
            run = { playerViewModel.toggleFavorite() },
        ),
        Command(
            id = "open_now_playing",
            title = labels.openNowPlaying,
            keywords = listOf("now playing", "reproductor", "pantalla completa", "letras"),
            icon = Icons.Default.OpenInFull,
            actionId = ActionIds.PLAYER_OPEN_NOW_PLAYING,
            visible = { hasTrack },
            run = onOpenNowPlaying,
        ),
        Command(
            id = "toggle_theme",
            title = labels.toggleTheme,
            keywords = listOf("theme", "dark", "light", "tema", "oscuro", "claro"),
            icon = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
            actionId = ActionIds.WINDOW_TOGGLE_THEME,
            run = onToggleTheme,
        ),
        Command(
            id = "toggle_sidebar",
            title = labels.toggleSidebar,
            shortcut = sidebarToggleShortcutLabel(),
            actionId = ActionIds.WINDOW_TOGGLE_SIDEBAR,
            keywords = listOf("sidebar", "barra lateral", "panel", "collapse", "colapsar", "rail"),
            icon = Icons.AutoMirrored.Outlined.ViewSidebar,
            visible = { canToggleSidebar },
            run = onToggleSidebar,
        ),
        Command(
            id = "new_playlist",
            title = labels.newPlaylist,
            keywords = listOf("playlist", "new", "nueva", "crear", "lista"),
            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
            actionId = ActionIds.LIBRARY_NEW_PLAYLIST,
            run = onCreatePlaylist,
        ),
        Command(
            id = "toggle_offline",
            title = labels.toggleOffline,
            keywords = listOf("offline", "sin conexion", "desconectado", "red"),
            icon = Icons.Default.CloudOff,
            actionId = ActionIds.LIBRARY_TOGGLE_OFFLINE,
            run = onToggleOfflineMode,
        ),
        Command(
            id = "check_updates",
            title = labels.checkUpdates,
            keywords = listOf("update", "updates", "actualizar", "version"),
            icon = Icons.Default.SystemUpdate,
            actionId = ActionIds.WINDOW_CHECK_UPDATES,
            run = onCheckUpdates,
        ),
        Command(
            id = "refresh_content",
            title = labels.refreshContent,
            keywords = listOf("refresh", "reload", "recargar", "actualizar", "refrescar"),
            icon = Icons.Default.Refresh,
            actionId = ActionIds.WINDOW_REFRESH,
            visible = { canRefresh },
            run = onRefresh,
        ),
        Command(
            id = "open_settings",
            title = labels.openSettings,
            keywords = listOf("settings", "ajustes", "preferencias", "configuracion"),
            icon = Icons.Default.Settings,
            actionId = ActionIds.WINDOW_SETTINGS,
            run = onOpenSettings,
        ),
    )
