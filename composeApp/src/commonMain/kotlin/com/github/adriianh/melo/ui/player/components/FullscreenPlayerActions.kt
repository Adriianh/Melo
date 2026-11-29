package com.github.adriianh.melo.ui.player.components

import com.github.adriianh.melo.ui.components.track.SongMenuAnchor

internal data class FullscreenPlayerActions(
    val onCollapse: () -> Unit,
    val onMoreClick: ((SongMenuAnchor?) -> Unit)? = null,
    val onArtistClick: () -> Unit = {},
    val onAlbumClick: () -> Unit = {},
    val onToggleFavorite: () -> Unit = {},
    val onSeekTo: (Long) -> Unit = {},
    val onTogglePlayPause: () -> Unit = {},
    val onPlayNext: () -> Unit = {},
    val onPlayPrevious: () -> Unit = {},
    val onToggleShuffle: () -> Unit = {},
    val onToggleRepeat: () -> Unit = {},
    val onVolumeChange: (Float) -> Unit = {},
    val onToggleMute: () -> Unit = {},
    val onToggleLyrics: () -> Unit = {},
    val onToggleQueue: () -> Unit = {},
    val onCloseQueue: () -> Unit = {},
    val onToggleTranslation: () -> Unit = {},
    val onSelectLanguage: (String) -> Unit = {},
    val onToggleShowRemainingTime: () -> Unit = {},
    val onRefreshAudioOutputs: () -> Unit = {},
    val onSelectAudioOutput: (String?) -> Unit = {},
    val onAudioOutputMenuOpenChanged: (Boolean) -> Unit = {},
)
