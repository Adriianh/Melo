@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.library.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_delete
import com.github.adriianh.melo.resources.entity_menu_merge_playlist
import com.github.adriianh.melo.resources.playlist_batch_deselect
import com.github.adriianh.melo.resources.playlist_batch_select_for_merge
import com.github.adriianh.melo.resources.sidebar_playlist_action_edit
import com.github.adriianh.melo.ui.components.menu.MeloContextMenu
import com.github.adriianh.melo.ui.components.menu.MeloContextMenuDivider
import com.github.adriianh.melo.ui.components.menu.MeloContextMenuItem
import org.jetbrains.compose.resources.stringResource

@Composable
fun PlaylistOptionsMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    isSelectedForMerge: Boolean = false,
    onToggleSelectForMerge: (() -> Unit)? = null,
    onMergeWith: (() -> Unit)? = null,
) {
    val accent = MaterialTheme.colorScheme.primary
    MeloContextMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        if (onToggleSelectForMerge != null) {
            MeloContextMenuItem(
                text =
                    stringResource(
                        if (isSelectedForMerge) {
                            Res.string.playlist_batch_deselect
                        } else {
                            Res.string.playlist_batch_select_for_merge
                        },
                    ),
                icon = Icons.Default.Checklist,
                iconTint = accent,
                onClick = {
                    onDismiss()
                    onToggleSelectForMerge()
                },
            )
        }
        if (onMergeWith != null) {
            MeloContextMenuItem(
                text = stringResource(Res.string.entity_menu_merge_playlist),
                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                iconTint = accent,
                onClick = {
                    onDismiss()
                    onMergeWith()
                },
            )
        }
        if (onToggleSelectForMerge != null || onMergeWith != null) {
            MeloContextMenuDivider()
        }
        MeloContextMenuItem(
            text = stringResource(Res.string.sidebar_playlist_action_edit),
            icon = Icons.Default.Edit,
            onClick = {
                onDismiss()
                onRename()
            },
        )
        MeloContextMenuDivider()
        MeloContextMenuItem(
            text = stringResource(Res.string.common_action_delete),
            icon = Icons.Default.DeleteOutline,
            destructive = true,
            onClick = {
                onDismiss()
                onDelete()
            },
        )
    }
}
