package com.github.adriianh.melo.shortcuts

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Translate
import androidx.compose.ui.graphics.vector.ImageVector
import com.github.adriianh.core.domain.shortcuts.ActionIds

object ActionIcons {
    private val icons: Map<String, ImageVector> =
        mapOf(
            ActionIds.PLAYER_PLAY_PAUSE to Icons.Default.PlayArrow,
            ActionIds.PLAYER_NEXT to Icons.Default.SkipNext,
            ActionIds.PLAYER_PREVIOUS to Icons.Default.SkipPrevious,
            ActionIds.PLAYER_SEEK_FORWARD to Icons.Default.Forward10,
            ActionIds.PLAYER_SEEK_BACKWARD to Icons.Default.Replay10,
            ActionIds.PLAYER_VOLUME_UP to Icons.AutoMirrored.Filled.VolumeUp,
            ActionIds.PLAYER_VOLUME_DOWN to Icons.AutoMirrored.Filled.VolumeDown,
            ActionIds.PLAYER_MUTE to Icons.AutoMirrored.Filled.VolumeOff,
            ActionIds.PLAYER_SHUFFLE to Icons.Default.Shuffle,
            ActionIds.PLAYER_REPEAT to Icons.Default.Repeat,
            ActionIds.PLAYER_TOGGLE_FAVORITE to Icons.Default.Favorite,
            ActionIds.PLAYER_OPEN_NOW_PLAYING to Icons.Default.OpenInFull,
            ActionIds.PLAYER_TOGGLE_LYRICS to Icons.Default.Lyrics,
            ActionIds.PLAYER_TOGGLE_LYRICS_TRANSLATION to Icons.Default.Translate,
            ActionIds.PLAYER_START_RADIO to Icons.Default.Radio,
            ActionIds.NAV_COMMAND_PALETTE to Icons.Default.Terminal,
            ActionIds.NAV_HOME to Icons.Default.Home,
            ActionIds.NAV_EXPLORE to Icons.Default.Explore,
            ActionIds.NAV_LIBRARY to Icons.Default.LibraryMusic,
            ActionIds.NAV_STATISTICS to Icons.Default.BarChart,
            ActionIds.NAV_BACK to Icons.AutoMirrored.Filled.ArrowBack,
            ActionIds.NAV_FOCUS_SEARCH to Icons.Default.Search,
            ActionIds.NAV_LIKED_MUSIC to Icons.Default.Favorite,
            ActionIds.LIBRARY_NEW_PLAYLIST to Icons.AutoMirrored.Filled.PlaylistAdd,
            ActionIds.LIBRARY_TOGGLE_OFFLINE to Icons.Default.CloudOff,
            ActionIds.LIBRARY_SHARE_CURRENT to Icons.Default.Share,
            ActionIds.LIBRARY_ADD_TO_PLAYLIST to Icons.AutoMirrored.Filled.PlaylistAdd,
            ActionIds.LIBRARY_DOWNLOAD_TRACK to Icons.Default.Download,
            ActionIds.COLLECTION_PLAY to Icons.Default.PlayArrow,
            ActionIds.COLLECTION_PLAY_SHUFFLED to Icons.Default.Shuffle,
            ActionIds.COLLECTION_PLAY_NEXT to Icons.AutoMirrored.Filled.PlaylistPlay,
            ActionIds.COLLECTION_ADD_TO_QUEUE to Icons.Default.Queue,
            ActionIds.COLLECTION_ADD_TO_PLAYLIST to Icons.AutoMirrored.Filled.PlaylistAdd,
            ActionIds.COLLECTION_SELECT_FOR_MERGE to Icons.Default.Checklist,
            ActionIds.QUEUE_TOGGLE to Icons.AutoMirrored.Filled.QueueMusic,
            ActionIds.QUEUE_PLAY_NEXT to Icons.AutoMirrored.Filled.PlaylistPlay,
            ActionIds.QUEUE_ADD_TO_QUEUE to Icons.Default.Queue,
            ActionIds.QUEUE_CLEAR to Icons.Default.ClearAll,
            ActionIds.WINDOW_TOGGLE_SIDEBAR to Icons.AutoMirrored.Outlined.ViewSidebar,
            ActionIds.WINDOW_SETTINGS to Icons.Default.Settings,
            ActionIds.WINDOW_SHORTCUTS_HELP to Icons.Default.Keyboard,
            ActionIds.WINDOW_FULLSCREEN to Icons.Default.Fullscreen,
            ActionIds.WINDOW_TOGGLE_THEME to Icons.Default.DarkMode,
            ActionIds.WINDOW_CHECK_UPDATES to Icons.Default.SystemUpdate,
            ActionIds.WINDOW_REFRESH to Icons.Default.Refresh,
        )

    fun iconFor(actionId: String): ImageVector = icons[actionId] ?: Icons.Default.Keyboard
}
