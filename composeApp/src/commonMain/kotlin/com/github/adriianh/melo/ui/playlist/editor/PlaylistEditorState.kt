package com.github.adriianh.melo.ui.playlist.editor

import com.github.adriianh.core.domain.model.MAX_PINNED_PLAYLISTS
import com.github.adriianh.core.domain.model.MAX_PLAYLIST_DESCRIPTION_LENGTH
import com.github.adriianh.core.domain.model.MAX_PLAYLIST_NAME_LENGTH
import com.github.adriianh.core.domain.model.MAX_PLAYLIST_TAGS
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.PlaylistAccent
import com.github.adriianh.core.domain.model.PlaylistCoverMode
import com.github.adriianh.core.domain.model.PlaylistDestination
import com.github.adriianh.core.domain.model.PlaylistIcon
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.util.CoverCropTransform
import com.github.adriianh.melo.util.CoverValidationError

sealed interface PlaylistEditorTarget {
    data class Create(
        val initialName: String = "",
    ) : PlaylistEditorTarget

    data class EditLocal(
        val playlist: Playlist,
    ) : PlaylistEditorTarget

    data class EditRemote(
        val playlist: SearchResult.Playlist,
        val identity: PlaylistIdentity,
    ) : PlaylistEditorTarget
}

data class PinnedPlaylistSummary(
    val id: String,
    val title: String,
    val isLocal: Boolean,
    val localId: Long? = null,
    val coverMode: PlaylistCoverMode = PlaylistCoverMode.AUTO,
    val coverUri: String? = null,
    val autoArtworks: List<String> = emptyList(),
    val accent: PlaylistAccent = PlaylistAccent.Auto,
    val icon: PlaylistIcon? = null,
) {
    val hasCustomCover: Boolean
        get() = coverMode == PlaylistCoverMode.CUSTOM && !coverUri.isNullOrBlank()
}

sealed interface PlaylistEditorStep {
    data object Form : PlaylistEditorStep

    data class Crop(
        val sourceRef: String,
        val transform: CoverCropTransform = CoverCropTransform(),
        val isApplying: Boolean = false,
    ) : PlaylistEditorStep
}

data class PlaylistEditorState(
    val target: PlaylistEditorTarget = PlaylistEditorTarget.Create(),
    val name: String = "",
    val description: String = "",
    val selectedTags: List<String> = emptyList(),
    val coverMode: PlaylistCoverMode = PlaylistCoverMode.AUTO,
    val coverUri: String? = null,
    val autoArtworks: List<String> = emptyList(),
    val accent: PlaylistAccent = PlaylistAccent.Auto,
    val icon: PlaylistIcon? = null,
    val pinned: Boolean = false,
    val destinations: Set<PlaylistDestination> = setOf(PlaylistDestination.LOCAL),
    val availableDestinations: List<PlaylistDestination> = listOf(PlaylistDestination.LOCAL),
    val existingPlaylistNames: List<String> = emptyList(),
    val totalPinnedCount: Int = 0,
    val initialName: String = "",
    val initialIdentity: PlaylistIdentity = PlaylistIdentity(),
    val initialDestinations: Set<PlaylistDestination> = setOf(PlaylistDestination.LOCAL),
    val step: PlaylistEditorStep = PlaylistEditorStep.Form,
    val coverError: CoverValidationError? = null,
    val saveError: String? = null,
    val isSaving: Boolean = false,
    val showDiscardConfirm: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val showLocalOnlyDeleteConfirm: Boolean = false,
) {
    val isEditMode: Boolean get() = target !is PlaylistEditorTarget.Create

    val canEditName: Boolean
        get() =
            when (target) {
                is PlaylistEditorTarget.Create -> true
                is PlaylistEditorTarget.EditLocal -> true
                is PlaylistEditorTarget.EditRemote -> target.playlist.isEditable
            }

    val canDelete: Boolean
        get() =
            when (target) {
                is PlaylistEditorTarget.Create -> false
                is PlaylistEditorTarget.EditLocal -> true
                is PlaylistEditorTarget.EditRemote -> target.playlist.isEditable
            }

    val trimmedName: String get() = name.trim()

    val isDuplicateName: Boolean
        get() {
            if (trimmedName.isBlank()) return false
            val originalNormalized = initialName.trim().lowercase()
            val candidate = trimmedName.lowercase()
            if (isEditMode && candidate == originalNormalized) return false
            return existingPlaylistNames.any { it.trim().lowercase() == candidate }
        }

    val isPinLimitReached: Boolean
        get() = totalPinnedCount >= MAX_PINNED_PLAYLISTS && !initialIdentity.pinned

    val canTogglePin: Boolean
        get() = pinned || !isPinLimitReached

    val displayedPinnedCount: Int
        get() {
            val delta =
                when {
                    pinned && !initialIdentity.pinned -> 1
                    !pinned && initialIdentity.pinned -> -1
                    else -> 0
                }
            return (totalPinnedCount + delta).coerceIn(0, MAX_PINNED_PLAYLISTS)
        }

    val canSave: Boolean
        get() =
            !isSaving &&
                trimmedName.isNotEmpty() &&
                (isEditMode || destinations.isNotEmpty())

    val isDirty: Boolean
        get() =
            name != initialName ||
                toIdentity() != initialIdentity ||
                (!isEditMode && destinations != initialDestinations)

    fun toIdentity(): PlaylistIdentity =
        PlaylistIdentity(
            description = description.trim(),
            tags = selectedTags,
            coverMode = coverMode,
            coverUri = if (coverMode == PlaylistCoverMode.CUSTOM) coverUri else null,
            accent = accent,
            icon = icon,
            pinned = pinned,
            pinOrder =
                if (pinned) {
                    if (initialIdentity.pinned) initialIdentity.pinOrder else totalPinnedCount + 1
                } else {
                    0
                },
        )

    companion object {
        @Suppress("LongMethod")
        fun fromTarget(
            target: PlaylistEditorTarget,
            isLoggedIn: Boolean,
            existingNames: List<String>,
            totalPinnedCount: Int,
        ): PlaylistEditorState {
            val available =
                if (isLoggedIn) {
                    listOf(PlaylistDestination.LOCAL, PlaylistDestination.YOUTUBE_MUSIC)
                } else {
                    listOf(PlaylistDestination.LOCAL)
                }
            return when (target) {
                is PlaylistEditorTarget.Create ->
                    PlaylistEditorState(
                        target = target,
                        name = target.initialName.take(MAX_PLAYLIST_NAME_LENGTH),
                        initialName = target.initialName.take(MAX_PLAYLIST_NAME_LENGTH),
                        destinations = setOf(PlaylistDestination.LOCAL),
                        initialDestinations = setOf(PlaylistDestination.LOCAL),
                        availableDestinations = available,
                        existingPlaylistNames = existingNames,
                        totalPinnedCount = totalPinnedCount,
                    )

                is PlaylistEditorTarget.EditLocal -> {
                    val p = target.playlist
                    val identity = p.identity
                    PlaylistEditorState(
                        target = target,
                        name = p.name,
                        description = identity.description,
                        selectedTags = identity.tags.take(MAX_PLAYLIST_TAGS),
                        coverMode = identity.coverMode,
                        coverUri = identity.coverUri,
                        autoArtworks = p.artworks,
                        accent = identity.accent,
                        icon = identity.icon,
                        pinned = identity.pinned,
                        availableDestinations = available,
                        existingPlaylistNames = existingNames,
                        totalPinnedCount = totalPinnedCount,
                        initialName = p.name,
                        initialIdentity = identity,
                    )
                }

                is PlaylistEditorTarget.EditRemote -> {
                    val p = target.playlist
                    val identity = target.identity
                    PlaylistEditorState(
                        target = target,
                        name = p.title,
                        description = identity.description,
                        selectedTags = identity.tags.take(MAX_PLAYLIST_TAGS),
                        coverMode = identity.coverMode,
                        coverUri = identity.coverUri,
                        autoArtworks = listOfNotNull(p.artworkUrl),
                        accent = identity.accent,
                        icon = identity.icon,
                        pinned = identity.pinned,
                        availableDestinations = available,
                        existingPlaylistNames = existingNames,
                        totalPinnedCount = totalPinnedCount,
                        initialName = p.title,
                        initialIdentity = identity,
                    )
                }
            }
        }
    }
}

internal fun PlaylistEditorState.withUpdatedName(value: String): PlaylistEditorState =
    copy(name = value.take(MAX_PLAYLIST_NAME_LENGTH), saveError = null)

internal fun PlaylistEditorState.withUpdatedDescription(value: String): PlaylistEditorState =
    copy(description = value.take(MAX_PLAYLIST_DESCRIPTION_LENGTH), saveError = null)

internal fun PlaylistEditorState.withToggledTag(tagId: String): PlaylistEditorState {
    val updated =
        if (tagId in selectedTags) {
            selectedTags - tagId
        } else if (selectedTags.size < MAX_PLAYLIST_TAGS) {
            selectedTags + tagId
        } else {
            selectedTags
        }
    return copy(selectedTags = updated)
}

internal fun PlaylistEditorState.withToggledPin(enabled: Boolean): PlaylistEditorState =
    if (enabled && isPinLimitReached) {
        this
    } else {
        copy(pinned = enabled)
    }

internal fun PlaylistEditorState.withToggledDestination(destination: PlaylistDestination): PlaylistEditorState {
    if (isEditMode || destination !in availableDestinations) return this
    val updated =
        if (destination in destinations) {
            destinations - destination
        } else {
            destinations + destination
        }
    return copy(destinations = updated)
}
