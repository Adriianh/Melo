@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.util.LocalMeloColors

@Composable
private fun LocalOnlyDeleteDialogPreviewContent(
    isDarkTheme: Boolean,
    playlistName: String,
) {
    MeloTheme(isDarkTheme = isDarkTheme) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(LocalMeloColors.current.surface0),
        ) {
            PlaylistLocalOnlyDeleteDialog(
                playlistName = playlistName,
                onConfirm = {},
                onDismiss = {},
            )
        }
    }
}

@Preview(widthDp = 420, heightDp = 360)
@Composable
internal fun PreviewPlaylistLocalOnlyDeleteDialogDark() {
    LocalOnlyDeleteDialogPreviewContent(
        isDarkTheme = true,
        playlistName = "Road Trip 2026",
    )
}

@Preview(widthDp = 420, heightDp = 360)
@Composable
internal fun PreviewPlaylistLocalOnlyDeleteDialogLight() {
    LocalOnlyDeleteDialogPreviewContent(
        isDarkTheme = false,
        playlistName = "Road Trip 2026",
    )
}
