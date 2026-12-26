package com.github.adriianh.melo.ui.playlist.editor

import com.github.adriianh.core.domain.model.PlaylistAccent
import com.github.adriianh.core.domain.model.PlaylistCoverMode
import com.github.adriianh.core.domain.model.PlaylistDestination
import com.github.adriianh.core.domain.model.PlaylistIcon
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.usecase.library.CreatePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.CreateRemotePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteLocalPlaylistResult
import com.github.adriianh.core.domain.usecase.library.DeletePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteRemotePlaylistIdentityUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteRemotePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteSyncedPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.RenameRemotePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.UpdatePlaylistIdentityUseCase
import com.github.adriianh.core.domain.usecase.library.UpsertRemotePlaylistIdentityUseCase
import com.github.adriianh.melo.util.CoverCropTransform
import com.github.adriianh.melo.util.CoverValidationError
import com.github.adriianh.melo.util.PickedCoverImageResult
import com.github.adriianh.melo.util.cropAndSavePlaylistCover
import com.github.adriianh.melo.util.deletePlaylistCoverFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Suppress("LongParameterList", "TooManyFunctions")
internal class PlaylistEditorController(
    initialState: PlaylistEditorState,
    private val scope: CoroutineScope,
    private val createPlaylistUseCase: CreatePlaylistUseCase,
    private val updatePlaylistIdentityUseCase: UpdatePlaylistIdentityUseCase,
    private val deletePlaylistUseCase: DeletePlaylistUseCase,
    private val upsertRemoteIdentityUseCase: UpsertRemotePlaylistIdentityUseCase,
    private val deleteRemoteIdentityUseCase: DeleteRemotePlaylistIdentityUseCase,
    private val createRemotePlaylistUseCase: CreateRemotePlaylistUseCase? = null,
    private val renameRemotePlaylistUseCase: RenameRemotePlaylistUseCase? = null,
    private val deleteRemotePlaylistUseCase: DeleteRemotePlaylistUseCase? = null,
    private val deleteSyncedPlaylistUseCase: DeleteSyncedPlaylistUseCase? = null,
    private val saveCover: suspend (String, CoverCropTransform) -> Result<String> = { ref, transform ->
        cropAndSavePlaylistCover(ref, transform)
    },
    private val deleteCover: (String?) -> Unit = ::deletePlaylistCoverFile,
    private val onSaved: () -> Unit = {},
    private val onDeleted: () -> Unit = {},
    private val onDismissed: () -> Unit = {},
) {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<PlaylistEditorState> = _state.asStateFlow()

    /** Cover files created during this editing session that must be cleaned up on discard/failure. */
    private val sessionCreatedCovers = mutableListOf<String>()

    fun onNameChange(value: String) = _state.update { it.withUpdatedName(value) }

    fun onDescriptionChange(value: String) = _state.update { it.withUpdatedDescription(value) }

    fun onToggleTag(tagId: String) = _state.update { it.withToggledTag(tagId) }

    fun onSelectAccent(accent: PlaylistAccent) = _state.update { it.copy(accent = accent) }

    fun onSelectIcon(icon: PlaylistIcon?) =
        _state.update { current ->
            if (icon != null && current.coverMode == PlaylistCoverMode.CUSTOM) {
                current.copy(
                    coverMode = PlaylistCoverMode.AUTO,
                    coverUri = null,
                    icon = icon,
                    coverError = null,
                )
            } else {
                current.copy(icon = icon)
            }
        }

    fun onTogglePin(enabled: Boolean) = _state.update { it.withToggledPin(enabled) }

    fun onToggleDestination(destination: PlaylistDestination) = _state.update { it.withToggledDestination(destination) }

    fun onUseAutoCover() =
        _state.update {
            it.copy(
                coverMode = PlaylistCoverMode.AUTO,
                coverUri = null,
                icon = null,
                coverError = null,
            )
        }

    fun onCoverPicked(result: PickedCoverImageResult) {
        when (result) {
            is PickedCoverImageResult.Success ->
                _state.update {
                    it.copy(
                        step = PlaylistEditorStep.Crop(sourceRef = result.sourceRef),
                        coverError = null,
                    )
                }

            is PickedCoverImageResult.Error ->
                _state.update { it.copy(coverError = result.error) }

            PickedCoverImageResult.Cancelled -> Unit
        }
    }

    fun onUpdateCropTransform(transform: CoverCropTransform) {
        _state.update { current ->
            val crop = current.step as? PlaylistEditorStep.Crop ?: return@update current
            current.copy(step = crop.copy(transform = transform.normalized()))
        }
    }

    fun onCancelCrop() = _state.update { it.copy(step = PlaylistEditorStep.Form) }

    fun onTotalPinnedCountChanged(count: Int) {
        _state.update { it.copy(totalPinnedCount = count) }
    }

    fun onApplyCrop() {
        val crop = _state.value.step as? PlaylistEditorStep.Crop ?: return
        if (crop.isApplying) return
        _state.update { it.copy(step = crop.copy(isApplying = true), coverError = null) }
        scope.launch {
            val result = saveCover(crop.sourceRef, crop.transform)
            result
                .onSuccess { newUri ->
                    sessionCreatedCovers += newUri
                    _state.update {
                        it.copy(
                            coverMode = PlaylistCoverMode.CUSTOM,
                            coverUri = newUri,
                            icon = null,
                            step = PlaylistEditorStep.Form,
                            coverError = null,
                        )
                    }
                }.onFailure {
                    _state.update {
                        it.copy(
                            step = crop.copy(isApplying = false),
                            coverError = CoverValidationError.UNREADABLE,
                        )
                    }
                }
        }
    }

    fun requestClose() {
        val current = _state.value
        if (current.step is PlaylistEditorStep.Crop) {
            onCancelCrop()
            return
        }
        if (current.isDirty && !current.isSaving) {
            _state.update { it.copy(showDiscardConfirm = true) }
        } else if (!current.isSaving) {
            cleanupSessionCovers(keepUri = null)
            onDismissed()
        }
    }

    fun cancelDiscard() = _state.update { it.copy(showDiscardConfirm = false) }

    fun confirmDiscard() {
        _state.update { it.copy(showDiscardConfirm = false) }
        cleanupSessionCovers(keepUri = null)
        onDismissed()
    }

    fun requestDelete() {
        if (_state.value.canDelete) {
            _state.update { it.copy(showDeleteConfirm = true) }
        }
    }

    fun cancelDelete() = _state.update { it.copy(showDeleteConfirm = false) }

    fun cancelLocalOnlyDelete() = _state.update { it.copy(showLocalOnlyDeleteConfirm = false) }

    fun confirmLocalOnlyDelete() {
        val current = _state.value
        val target = current.target as? PlaylistEditorTarget.EditLocal ?: return
        if (current.isSaving) return
        _state.update { it.copy(isSaving = true, showLocalOnlyDeleteConfirm = false, saveError = null) }
        scope.launch {
            val result =
                runCatching {
                    if (deleteSyncedPlaylistUseCase != null) {
                        deleteSyncedPlaylistUseCase(target.playlist.id, forceLocalOnly = true)
                    } else {
                        deletePlaylistUseCase(target.playlist.id)
                    }
                    deleteCover(target.playlist.coverUri)
                }
            result
                .onSuccess {
                    cleanupSessionCovers(keepUri = null)
                    _state.update { it.copy(isSaving = false) }
                    onDeleted()
                }.onFailure { err ->
                    _state.update {
                        it.copy(isSaving = false, saveError = err.message ?: "Delete failed")
                    }
                }
        }
    }

    fun confirmDelete() {
        val current = _state.value
        if (!current.canDelete || current.isSaving) return
        _state.update { it.copy(isSaving = true, showDeleteConfirm = false, saveError = null) }
        scope.launch {
            var remoteFailed = false
            val result =
                runCatching {
                    when (val target = current.target) {
                        is PlaylistEditorTarget.EditLocal -> {
                            val deleteResult =
                                deleteSyncedPlaylistUseCase?.invoke(target.playlist.id)
                                    ?: run {
                                        deletePlaylistUseCase(target.playlist.id)
                                        DeleteLocalPlaylistResult.Deleted
                                    }
                            when (deleteResult) {
                                DeleteLocalPlaylistResult.Deleted -> deleteCover(target.playlist.coverUri)
                                is DeleteLocalPlaylistResult.RemoteDeleteFailed -> remoteFailed = true
                            }
                        }

                        is PlaylistEditorTarget.EditRemote -> {
                            deleteRemotePlaylistUseCase?.invoke(target.playlist.id)?.getOrThrow()
                            deleteRemoteIdentityUseCase(target.playlist.id)
                            deleteCover(target.identity.coverUri)
                        }

                        is PlaylistEditorTarget.Create -> Unit
                    }
                }
            result
                .onSuccess {
                    if (remoteFailed) {
                        _state.update { it.copy(isSaving = false, showLocalOnlyDeleteConfirm = true) }
                    } else {
                        cleanupSessionCovers(keepUri = null)
                        _state.update { it.copy(isSaving = false) }
                        onDeleted()
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(isSaving = false, saveError = err.message ?: "Delete failed")
                    }
                }
        }
    }

    fun save() {
        val current = _state.value
        if (!current.canSave) return
        _state.update { it.copy(isSaving = true, saveError = null) }
        val identity = current.toIdentity()
        val finalName = current.trimmedName

        scope.launch {
            val result =
                runCatching {
                    persistTarget(current, finalName, identity)
                }
            result
                .onSuccess {
                    val persistedUri = identity.coverUri
                    val previousUri = current.initialIdentity.coverUri
                    if (previousUri != null && previousUri != persistedUri) {
                        deleteCover(previousUri)
                    }
                    cleanupSessionCovers(keepUri = persistedUri)
                    _state.update { it.copy(isSaving = false) }
                    onSaved()
                }.onFailure { err ->
                    cleanupSessionCovers(keepUri = null)
                    _state.update {
                        it.copy(
                            isSaving = false,
                            saveError = err.message ?: "Save failed",
                        )
                    }
                }
        }
    }

    private suspend fun persistTarget(
        current: PlaylistEditorState,
        finalName: String,
        identity: PlaylistIdentity,
    ) {
        when (val target = current.target) {
            is PlaylistEditorTarget.Create -> {
                val remoteId =
                    if (PlaylistDestination.YOUTUBE_MUSIC in current.destinations) {
                        val createdId = createRemotePlaylistUseCase?.invoke(finalName)?.getOrThrow()
                        if (createdId != null && identity != PlaylistIdentity()) {
                            upsertRemoteIdentityUseCase(createdId, identity)
                        }
                        createdId
                    } else {
                        null
                    }
                if (PlaylistDestination.LOCAL in current.destinations) {
                    createPlaylistUseCase(finalName, identity, remoteId = remoteId)
                }
            }

            is PlaylistEditorTarget.EditLocal -> {
                updatePlaylistIdentityUseCase(target.playlist.id, finalName, identity)
            }

            is PlaylistEditorTarget.EditRemote -> {
                if (target.playlist.isEditable && finalName != target.playlist.title) {
                    renameRemotePlaylistUseCase?.invoke(target.playlist.id, finalName)?.getOrThrow()
                }
                upsertRemoteIdentityUseCase(target.playlist.id, identity)
            }
        }
    }

    private fun cleanupSessionCovers(keepUri: String?) {
        sessionCreatedCovers
            .filter { it != keepUri }
            .forEach { deleteCover(it) }
        sessionCreatedCovers.clear()
    }
}
