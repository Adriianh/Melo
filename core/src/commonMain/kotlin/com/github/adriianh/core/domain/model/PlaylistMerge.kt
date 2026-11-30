package com.github.adriianh.core.domain.model

data class PlaylistTrackEntry(
    val track: Track,
    val addedAt: Long,
)

enum class MergeOrder {
    SEQUENTIAL,
    INTERLEAVE,
    BY_DATE_ADDED,
    SHUFFLE,
}

enum class MergeDurationFilter(
    val minMs: Long?,
    val maxMs: Long?,
) {
    ANY(minMs = null, maxMs = null),
    UNDER_3_MIN(minMs = null, maxMs = 180_000L),
    BETWEEN_3_AND_5_MIN(minMs = 180_000L, maxMs = 300_000L),
    OVER_5_MIN(minMs = 300_000L, maxMs = null),
    ;

    fun matches(durationMs: Long): Boolean =
        when {
            this == ANY -> true
            durationMs <= 0L -> false
            else -> (minMs == null || durationMs >= minMs) && (maxMs == null || durationMs <= maxMs)
        }
}

data class MergeSourcePlaylist(
    val id: String,
    val name: String,
    val isLocal: Boolean,
    val localPlaylistId: Long? = null,
    val isEditable: Boolean = isLocal,
    val colorIndex: Int = 0,
    val tags: List<String> = emptyList(),
    val entries: List<PlaylistTrackEntry> = emptyList(),
) {
    val trackCount: Int get() = entries.size
}

data class MergeTrackEntry(
    val rowKey: String,
    val track: Track,
    val sourcePlaylistId: String,
    val sourcePlaylistName: String,
    val sourceColorIndex: Int,
    val sourceTags: List<String>,
    val addedAt: Long,
    val originalIndex: Int,
    val duplicateKey: String,
    val isDuplicate: Boolean,
    val isFirstOccurrence: Boolean,
    val isDownloaded: Boolean,
)

data class MergeFilters(
    val query: String = "",
    val onlyDuplicates: Boolean = false,
    val onlyDownloaded: Boolean = false,
    val artist: String? = null,
    val genreOrTag: String? = null,
    val duration: MergeDurationFilter = MergeDurationFilter.ANY,
    val sourceIds: Set<String> = emptySet(),
) {
    val activeFilterCount: Int
        get() =
            listOf(
                onlyDuplicates,
                onlyDownloaded,
                !artist.isNullOrBlank(),
                !genreOrTag.isNullOrBlank(),
                duration != MergeDurationFilter.ANY,
                sourceIds.isNotEmpty(),
            ).count { it }
}

sealed interface MergeUndoAction {
    data class DeleteCreatedLocalPlaylist(
        val playlistId: Long,
    ) : MergeUndoAction

    data class DeleteCreatedRemotePlaylist(
        val playlistId: String,
    ) : MergeUndoAction

    data class RemoveAddedLocalTracks(
        val playlistId: Long,
        val trackIds: List<String>,
    ) : MergeUndoAction

    data class RemoveAddedRemoteTracks(
        val playlistId: String,
        val addedItems: List<Pair<String, String>>,
    ) : MergeUndoAction
}

data class MergeExecutionResult(
    val addedCount: Int,
    val skippedLocalOnlyCount: Int = 0,
    val createdPlaylistId: String? = null,
    val undoAction: MergeUndoAction? = null,
)
