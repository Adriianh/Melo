@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.playlist.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.adriianh.core.domain.model.MAX_PLAYLIST_TAGS
import com.github.adriianh.core.domain.model.shortcuts.ShortcutContext
import com.github.adriianh.core.domain.usecase.library.CreatePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.CreateRemotePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeletePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteRemotePlaylistIdentityUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteRemotePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteSyncedPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.RenameRemotePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.UpdatePlaylistIdentityUseCase
import com.github.adriianh.core.domain.usecase.library.UpsertRemotePlaylistIdentityUseCase
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_close_panel
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.common_action_create
import com.github.adriianh.melo.resources.common_action_save
import com.github.adriianh.melo.resources.playlist_editor_appearance_label
import com.github.adriianh.melo.resources.playlist_editor_create_title
import com.github.adriianh.melo.resources.playlist_editor_delete_action
import com.github.adriianh.melo.resources.playlist_editor_discard_confirm
import com.github.adriianh.melo.resources.playlist_editor_discard_message
import com.github.adriianh.melo.resources.playlist_editor_discard_title
import com.github.adriianh.melo.resources.playlist_editor_edit_title
import com.github.adriianh.melo.resources.playlist_editor_tags_label
import com.github.adriianh.melo.shortcuts.PushShortcutContext
import com.github.adriianh.melo.shortcuts.meloModalKeyboardNavigation
import com.github.adriianh.melo.ui.library.components.PlaylistDeleteDialog
import com.github.adriianh.melo.ui.library.components.PlaylistLocalOnlyDeleteDialog
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.isMacOsPlatform
import com.github.adriianh.melo.util.rememberCoverCameraCapture
import com.github.adriianh.melo.util.rememberCoverImagePicker
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun PlaylistEditorDialog(
    target: PlaylistEditorTarget,
    isLoggedIn: Boolean,
    isCompact: Boolean,
    reduceMotion: Boolean,
    existingNames: List<String>,
    totalPinnedCount: Int,
    pinnedPlaylists: List<PinnedPlaylistSummary> = emptyList(),
    onUnpinPlaylist: (PinnedPlaylistSummary) -> Unit = {},
    onSaved: () -> Unit,
    onDeleted: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val createPlaylistUseCase: CreatePlaylistUseCase = koinInject()
    val updatePlaylistIdentityUseCase: UpdatePlaylistIdentityUseCase = koinInject()
    val deletePlaylistUseCase: DeletePlaylistUseCase = koinInject()
    val upsertRemoteIdentityUseCase: UpsertRemotePlaylistIdentityUseCase = koinInject()
    val deleteRemoteIdentityUseCase: DeleteRemotePlaylistIdentityUseCase = koinInject()
    val createRemotePlaylistUseCase: CreateRemotePlaylistUseCase = koinInject()
    val renameRemotePlaylistUseCase: RenameRemotePlaylistUseCase = koinInject()
    val deleteRemotePlaylistUseCase: DeleteRemotePlaylistUseCase = koinInject()
    val deleteSyncedPlaylistUseCase: DeleteSyncedPlaylistUseCase = koinInject()

    val controller =
        remember(target) {
            PlaylistEditorController(
                initialState =
                    PlaylistEditorState.fromTarget(
                        target = target,
                        isLoggedIn = isLoggedIn,
                        existingNames = existingNames,
                        totalPinnedCount = totalPinnedCount,
                    ),
                scope = scope,
                createPlaylistUseCase = createPlaylistUseCase,
                updatePlaylistIdentityUseCase = updatePlaylistIdentityUseCase,
                deletePlaylistUseCase = deletePlaylistUseCase,
                upsertRemoteIdentityUseCase = upsertRemoteIdentityUseCase,
                deleteRemoteIdentityUseCase = deleteRemoteIdentityUseCase,
                createRemotePlaylistUseCase = createRemotePlaylistUseCase,
                renameRemotePlaylistUseCase = renameRemotePlaylistUseCase,
                deleteRemotePlaylistUseCase = deleteRemotePlaylistUseCase,
                deleteSyncedPlaylistUseCase = deleteSyncedPlaylistUseCase,
                onSaved = onSaved,
                onDeleted = onDeleted,
                onDismissed = onDismiss,
            )
        }

    val state by controller.state.collectAsState()
    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
    val pickImage = rememberCoverImagePicker(controller::onCoverPicked)
    val takePhoto = rememberCoverCameraCapture(controller::onCoverPicked)
    val defaultAccent = MaterialTheme.colorScheme.primary
    val resolvedAccent = resolvePlaylistAccentColor(state.accent, defaultAccent)
    val nameFocusRequester = remember { FocusRequester() }

    LaunchedEffect(totalPinnedCount) {
        controller.onTotalPinnedCountChanged(totalPinnedCount)
    }

    LaunchedEffect(state.step) {
        if (state.step is PlaylistEditorStep.Form && state.canEditName) {
            runCatching { nameFocusRequester.requestFocus() }
        }
    }

    Dialog(
        onDismissRequest = controller::requestClose,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = !isCompact,
            ),
    ) {
        val meloColors = LocalMeloColors.current
        PushShortcutContext(ShortcutContext.DIALOG_SHEET)
        val surfaceModifier =
            if (isCompact) {
                Modifier.fillMaxSize().statusBarsPadding()
            } else {
                Modifier
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .widthIn(max = 880.dp)
                    .fillMaxWidth()
                    .heightIn(max = 760.dp)
            }

        Surface(
            modifier =
                surfaceModifier
                    .meloModalKeyboardNavigation()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        val isPrimaryMod = if (isMacOsPlatform()) ev.isMetaPressed else ev.isCtrlPressed
                        when (ev.key) {
                            Key.Escape -> {
                                controller.requestClose()
                                true
                            }
                            Key.Enter if isPrimaryMod && state.step is PlaylistEditorStep.Form -> {
                                controller.save()
                                true
                            }
                            else -> false
                        }
                    },
            shape = if (isCompact) RoundedCornerShape(0.dp) else RoundedCornerShape(24.dp),
            color = if (isCompact) meloColors.surface1 else meloColors.modalSurface,
            border =
                if (isCompact) {
                    null
                } else {
                    BorderStroke(meloColors.surfaceBorderWidth, meloColors.modalBorder)
                },
            tonalElevation = 6.dp,
            shadowElevation = if (isCompact) 0.dp else 16.dp,
        ) {
            var lastCropStep by remember { mutableStateOf<PlaylistEditorStep.Crop?>(null) }
            val currentCropStep = state.step as? PlaylistEditorStep.Crop
            if (currentCropStep != null) {
                lastCropStep = currentCropStep
            }

            AnimatedContent(
                targetState = state.step is PlaylistEditorStep.Crop,
                transitionSpec = {
                    if (effectiveReduceMotion) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    }
                },
                label = "playlistEditorStep",
            ) { isCropStep ->
                if (!isCropStep) {
                    if (isCompact) {
                        CompactEditorForm(
                            state = state,
                            resolvedAccent = resolvedAccent,
                            pinnedPlaylists = pinnedPlaylists,
                            nameFocusRequester = nameFocusRequester,
                            controller = controller,
                            onUploadClick = pickImage,
                            onCameraClick = takePhoto,
                            onUnpinPlaylist = onUnpinPlaylist,
                        )
                    } else {
                        ExpandedEditorForm(
                            state = state,
                            resolvedAccent = resolvedAccent,
                            pinnedPlaylists = pinnedPlaylists,
                            nameFocusRequester = nameFocusRequester,
                            controller = controller,
                            onUploadClick = pickImage,
                            onCameraClick = takePhoto,
                            onUnpinPlaylist = onUnpinPlaylist,
                        )
                    }
                } else {
                    val cropStep = currentCropStep ?: lastCropStep
                    if (cropStep != null) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(24.dp),
                        ) {
                            PlaylistCoverCropStep(
                                step = cropStep,
                                resolvedAccent = resolvedAccent,
                                isCompact = isCompact,
                                onUpdateTransform = controller::onUpdateCropTransform,
                                onBack = controller::onCancelCrop,
                                onApply = controller::onApplyCrop,
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showDiscardConfirm) {
        DiscardChangesDialog(
            onConfirm = controller::confirmDiscard,
            onDismiss = controller::cancelDiscard,
        )
    }

    if (state.showDeleteConfirm) {
        PlaylistDeleteDialog(
            playlistName = state.trimmedName.ifBlank { state.initialName },
            onConfirm = controller::confirmDelete,
            onDismiss = controller::cancelDelete,
        )
    }

    if (state.showLocalOnlyDeleteConfirm) {
        PlaylistLocalOnlyDeleteDialog(
            playlistName = state.trimmedName.ifBlank { state.initialName },
            onConfirm = controller::confirmLocalOnlyDelete,
            onDismiss = controller::cancelLocalOnlyDelete,
        )
    }
}

@Composable
private fun ExpandedEditorForm(
    state: PlaylistEditorState,
    resolvedAccent: Color,
    pinnedPlaylists: List<PinnedPlaylistSummary>,
    nameFocusRequester: FocusRequester,
    controller: PlaylistEditorController,
    onUploadClick: () -> Unit,
    onCameraClick: (() -> Unit)?,
    onUnpinPlaylist: (PinnedPlaylistSummary) -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val titleRes =
        if (state.isEditMode) Res.string.playlist_editor_edit_title else Res.string.playlist_editor_create_title
    val primaryActionRes = if (state.isEditMode) Res.string.common_action_save else Res.string.common_action_create
    val destructiveColor = if (meloColors.isDark) meloColors.menuDestructive else MaterialTheme.colorScheme.error

    Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(titleRes),
                style = MeloType.titleLarge,
                fontWeight = FontWeight.Bold,
                color = meloColors.textPrimary,
            )
            IconButton(onClick = controller::requestClose, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.a11y_close_panel),
                    tint = meloColors.textSecondary,
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
        ) {
            PlaylistEditorCoverColumn(
                state = state,
                resolvedAccent = resolvedAccent,
                pinnedPlaylists = pinnedPlaylists,
                onUploadClick = onUploadClick,
                onCameraClick = onCameraClick,
                onUseAutoCover = controller::onUseAutoCover,
                onTogglePin = controller::onTogglePin,
                onUnpinPlaylist = onUnpinPlaylist,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (!state.isEditMode) {
                    PlaylistDestinationSelector(
                        available = state.availableDestinations,
                        selected = state.destinations,
                        resolvedAccent = resolvedAccent,
                        onToggle = controller::onToggleDestination,
                    )
                }
                PlaylistNameAndDescriptionFields(
                    state = state,
                    resolvedAccent = resolvedAccent,
                    nameFocusRequester = nameFocusRequester,
                    onNameChange = controller::onNameChange,
                    onDescriptionChange = controller::onDescriptionChange,
                )
                PlaylistTagsPicker(
                    selectedTags = state.selectedTags,
                    resolvedAccent = resolvedAccent,
                    onToggleTag = controller::onToggleTag,
                )
                PlaylistAccentAndIconPickers(
                    accent = state.accent,
                    icon = state.icon,
                    resolvedAccent = resolvedAccent,
                    isCompact = false,
                    onSelectAccent = controller::onSelectAccent,
                    onSelectIcon = controller::onSelectIcon,
                )
                state.saveError?.let { err ->
                    Text(text = err, style = MeloType.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        HorizontalDivider(color = meloColors.border, modifier = Modifier.padding(vertical = 10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (state.canDelete) {
                    TextButton(onClick = controller::requestDelete, enabled = !state.isSaving) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = destructiveColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(Res.string.playlist_editor_delete_action),
                            style = MeloType.labelMedium,
                            color = destructiveColor,
                        )
                    }
                }
                PlaylistSidebarPreviewRow(
                    state = state,
                    resolvedAccent = resolvedAccent,
                    showLabel = !state.canDelete,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = controller::requestClose, enabled = !state.isSaving) {
                    Text(
                        text = stringResource(Res.string.common_action_cancel),
                        style = MeloType.labelMedium,
                        color = meloColors.textSecondary,
                    )
                }
                Button(
                    onClick = controller::save,
                    enabled = state.canSave,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = resolvedAccent),
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text(
                        text = stringResource(primaryActionRes),
                        style = MeloType.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactEditorForm(
    state: PlaylistEditorState,
    resolvedAccent: Color,
    pinnedPlaylists: List<PinnedPlaylistSummary>,
    nameFocusRequester: FocusRequester,
    controller: PlaylistEditorController,
    onUploadClick: () -> Unit,
    onCameraClick: (() -> Unit)?,
    onUnpinPlaylist: (PinnedPlaylistSummary) -> Unit,
) {
    val meloColors = LocalMeloColors.current
    var tagsExpanded by remember { mutableStateOf(true) }
    var appearanceExpanded by remember { mutableStateOf(false) }
    val titleRes =
        if (state.isEditMode) Res.string.playlist_editor_edit_title else Res.string.playlist_editor_create_title
    val primaryActionRes = if (state.isEditMode) Res.string.common_action_save else Res.string.common_action_create
    val destructiveColor = if (meloColors.isDark) meloColors.menuDestructive else MaterialTheme.colorScheme.error

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = controller::requestClose, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.a11y_close_panel),
                        tint = meloColors.textPrimary,
                    )
                }
                Text(
                    text = stringResource(titleRes),
                    style = MeloType.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = meloColors.textPrimary,
                )
            }
            Button(
                onClick = controller::save,
                enabled = state.canSave,
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = resolvedAccent),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Text(
                    text = stringResource(primaryActionRes),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PlaylistEditorCompactCoverHeader(
                state = state,
                resolvedAccent = resolvedAccent,
                onUploadClick = onUploadClick,
                onCameraClick = onCameraClick,
                onUseAutoCover = controller::onUseAutoCover,
            )

            if (!state.isEditMode) {
                PlaylistDestinationSelector(
                    available = state.availableDestinations,
                    selected = state.destinations,
                    resolvedAccent = resolvedAccent,
                    onToggle = controller::onToggleDestination,
                )
            }

            PlaylistNameAndDescriptionFields(
                state = state,
                resolvedAccent = resolvedAccent,
                nameFocusRequester = nameFocusRequester,
                onNameChange = controller::onNameChange,
                onDescriptionChange = controller::onDescriptionChange,
            )

            HorizontalDivider(color = meloColors.border)

            CollapsibleEditorSection(
                title = stringResource(Res.string.playlist_editor_tags_label),
                summary = "${state.selectedTags.size}/$MAX_PLAYLIST_TAGS",
                expanded = tagsExpanded,
                onToggle = { tagsExpanded = !tagsExpanded },
            ) {
                PlaylistTagsPicker(
                    selectedTags = state.selectedTags,
                    resolvedAccent = resolvedAccent,
                    onToggleTag = controller::onToggleTag,
                    showHeader = false,
                )
            }

            HorizontalDivider(color = meloColors.border)

            CollapsibleEditorSection(
                title = stringResource(Res.string.playlist_editor_appearance_label),
                summary = stringResource(resolvePlaylistAccentLabelRes(state.accent)),
                expanded = appearanceExpanded,
                onToggle = { appearanceExpanded = !appearanceExpanded },
            ) {
                PlaylistAccentAndIconPickers(
                    accent = state.accent,
                    icon = state.icon,
                    resolvedAccent = resolvedAccent,
                    isCompact = true,
                    onSelectAccent = controller::onSelectAccent,
                    onSelectIcon = controller::onSelectIcon,
                )
            }

            HorizontalDivider(color = meloColors.border)

            PlaylistPinSwitchRow(
                state = state,
                resolvedAccent = resolvedAccent,
                pinnedPlaylists = pinnedPlaylists,
                onTogglePin = controller::onTogglePin,
                onUnpinPlaylist = onUnpinPlaylist,
            )

            state.saveError?.let { err ->
                Text(text = err, style = MeloType.labelSmall, color = MaterialTheme.colorScheme.error)
            }
        }

        if (state.canDelete) {
            HorizontalDivider(color = meloColors.border)
            TextButton(
                onClick = controller::requestDelete,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = null,
                    tint = destructiveColor,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.playlist_editor_delete_action),
                    style = MeloType.labelMedium,
                    color = destructiveColor,
                )
            }
        }
    }
}

@Composable
private fun CollapsibleEditorSection(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(onClick = onToggle),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MeloType.body,
                    fontWeight = FontWeight.SemiBold,
                    color = meloColors.textPrimary,
                )
                Text(text = "· $summary", style = MeloType.labelSmall, color = meloColors.textMuted)
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = meloColors.textSecondary,
            )
        }
        AnimatedVisibility(visible = expanded) {
            content()
        }
    }
}

@Composable
private fun DiscardChangesDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = meloColors.modalSurface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = stringResource(Res.string.playlist_editor_discard_title),
                style = MeloType.titleMedium,
                color = meloColors.textPrimary,
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.playlist_editor_discard_message),
                style = MeloType.body,
                color = meloColors.textSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(Res.string.playlist_editor_discard_confirm),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(Res.string.common_action_cancel),
                    color = meloColors.textSecondary,
                )
            }
        },
    )
}
