package com.github.adriianh.melo.ui.palette

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import com.github.adriianh.core.domain.model.PaletteRecentEntry

private const val DEFAULT_MAX_RECENT_ENTRIES = 24
private const val EMPTY_STATE_MAX_RECENTS = 5

internal object PaletteRecentsStore {
    fun recordUsage(
        existing: List<PaletteRecentEntry>,
        result: PaletteResult,
        nowEpochMs: Long,
        maxEntries: Int = DEFAULT_MAX_RECENT_ENTRIES,
    ): List<PaletteRecentEntry> {
        val kindName = result.kind.name
        val previous = existing.firstOrNull { it.id == result.id && it.kind == kindName }
        val artworkUrl = (result.icon as? PaletteIcon.Cover)?.url ?: previous?.artworkUrl
        val updated =
            PaletteRecentEntry(
                id = result.id,
                kind = kindName,
                title = result.title,
                subtitle = result.subtitle,
                artworkUrl = artworkUrl,
                useCount = (previous?.useCount ?: 0) + 1,
                lastUsedEpochMs = nowEpochMs,
            )
        return (listOf(updated) + existing.filterNot { it.id == result.id && it.kind == kindName })
            .sortedByDescending { it.lastUsedEpochMs }
            .take(maxEntries)
    }

    fun buildFrecencyBoostMap(
        entries: List<PaletteRecentEntry>,
        nowEpochMs: Long,
    ): Map<Pair<ResultKind, String>, Float> =
        buildMap {
            entries.forEach { entry ->
                val kind = ResultKind.entries.firstOrNull { it.name == entry.kind } ?: return@forEach
                val boost =
                    PaletteMatcher.computeFrecencyBoost(
                        useCount = entry.useCount,
                        lastUsedEpochMs = entry.lastUsedEpochMs,
                        nowEpochMs = nowEpochMs,
                    )
                put(kind to entry.id, boost)
            }
        }

    fun buildRecentResults(
        entries: List<PaletteRecentEntry>,
        resolveAction: (kind: ResultKind, id: String, entry: PaletteRecentEntry) -> (() -> Unit)?,
        resolveActions: (kind: ResultKind, id: String, entry: PaletteRecentEntry) -> List<ResultAction> = { _, _, _ ->
            emptyList()
        },
        limit: Int = EMPTY_STATE_MAX_RECENTS,
    ): List<PaletteResult> =
        entries
            .sortedByDescending { it.lastUsedEpochMs }
            .mapNotNull { entry ->
                val kind = ResultKind.entries.firstOrNull { it.name == entry.kind } ?: return@mapNotNull null
                val action = resolveAction(kind, entry.id, entry) ?: return@mapNotNull null
                PaletteResult(
                    id = entry.id,
                    kind = kind,
                    title = entry.title,
                    subtitle = entry.subtitle,
                    icon = defaultIconForRecent(kind, entry.artworkUrl),
                    defaultAction = action,
                    actions = resolveActions(kind, entry.id, entry),
                )
            }.take(limit)

    private fun defaultIconForRecent(
        kind: ResultKind,
        artworkUrl: String?,
    ): PaletteIcon =
        when (kind) {
            ResultKind.Song -> PaletteIcon.Cover(artworkUrl, fallback = Icons.Default.MusicNote)
            ResultKind.Album -> PaletteIcon.Cover(artworkUrl, fallback = Icons.Default.Album)
            ResultKind.Artist -> PaletteIcon.Cover(artworkUrl, fallback = Icons.Default.Person)
            ResultKind.Playlist -> PaletteIcon.Cover(artworkUrl, fallback = Icons.AutoMirrored.Filled.QueueMusic)
            ResultKind.Setting -> PaletteIcon.Vector(Icons.Default.Settings)
            ResultKind.Navigation, ResultKind.Command -> PaletteIcon.Vector(Icons.Default.History)
        }
}
