package com.github.adriianh.melo.ui.palette

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.milliseconds

private const val DEFAULT_ONLINE_DEBOUNCE_MS = 250L
private const val DEFAULT_MAX_ITEMS_PER_GROUP = 6
private const val BEST_MATCH_MIN_SCORE = 75f

enum class PaletteSectionKind {
    BEST_MATCH,
    SONGS,
    ALBUMS,
    ARTISTS,
    PLAYLISTS,
    SETTINGS,
    COMMANDS,
    ONLINE,
}

data class PaletteSection(
    val kind: PaletteSectionKind,
    val items: List<PaletteResult>,
)

data class PaletteQueryInput(
    val text: String,
    val scope: PaletteScope = PaletteScope.ALL,
)

data class PaletteSearchSnapshot(
    val sections: List<PaletteSection> = emptyList(),
    val flatResults: List<PaletteResult> = emptyList(),
    val isLoadingOnline: Boolean = false,
)

private data class RemoteBatchState(
    val items: List<PaletteResult> = emptyList(),
    val isLoading: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class PaletteSearchEngine(
    providers: List<PaletteProvider>,
    private val onlineDebounceMs: Long = DEFAULT_ONLINE_DEBOUNCE_MS,
    private val maxItemsPerGroup: Int = DEFAULT_MAX_ITEMS_PER_GROUP,
    private val frecencyBoost: (ResultKind, String) -> Float = { _, _ -> 0f },
) {
    private val localProviders: List<PaletteProvider> = providers.filterNot { it.isRemote }
    private val remoteProviders: List<PaletteProvider> = providers.filter { it.isRemote }

    fun search(inputs: Flow<PaletteQueryInput>): Flow<PaletteSearchSnapshot> {
        val normalizedInputs =
            inputs
                .map { input -> input.copy(text = input.text.trim()) }
                .distinctUntilChanged()

        val localFlow: Flow<List<PaletteResult>> =
            normalizedInputs.flatMapLatest { input ->
                if (input.text.isEmpty() || localProviders.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combineProviders(localProviders, input)
                }
            }

        val remoteFlow: Flow<RemoteBatchState> =
            normalizedInputs.flatMapLatest { input ->
                if (input.text.isEmpty() || !input.scope.allowsRemote() || remoteProviders.isEmpty()) {
                    flowOf(RemoteBatchState(items = emptyList(), isLoading = false))
                } else {
                    flow {
                        emit(RemoteBatchState(items = emptyList(), isLoading = true))
                        delay(onlineDebounceMs.milliseconds)
                        emitAll(
                            combineProviders(remoteProviders, input)
                                .map { results ->
                                    RemoteBatchState(
                                        items = results.map { it.copy(isOnline = true) },
                                        isLoading = false,
                                    )
                                },
                        )
                    }
                }
            }

        return combine(localFlow, remoteFlow) { localResults, remoteState ->
            assembleSnapshot(
                localResults = localResults,
                remoteState = remoteState,
            )
        }
    }

    private fun combineProviders(
        targetProviders: List<PaletteProvider>,
        input: PaletteQueryInput,
    ): Flow<List<PaletteResult>> {
        val streams =
            targetProviders.map { provider ->
                provider
                    .query(input.text, input.scope)
                    .map { results -> results.filter { input.scope.allows(it.kind) } }
                    .catch { emit(emptyList()) }
            }
        return combine(streams) { batches ->
            batches.flatMap { it }
        }
    }

    private fun assembleSnapshot(
        localResults: List<PaletteResult>,
        remoteState: RemoteBatchState,
    ): PaletteSearchSnapshot {
        val dedupedLocal =
            localResults
                .map { result ->
                    val boost = frecencyBoost(result.kind, result.id)
                    if (boost > 0f) result.copy(score = result.score + boost) else result
                }.sortedByDescending { it.score }
                .distinctBy { it.kind to it.id }

        val bestMatch =
            dedupedLocal
                .firstOrNull()
                ?.takeIf { it.score >= BEST_MATCH_MIN_SCORE }

        val remainingLocal =
            if (bestMatch != null) {
                dedupedLocal.filterNot { it.kind == bestMatch.kind && it.id == bestMatch.id }
            } else {
                dedupedLocal
            }

        val localKeys = dedupedLocal.map { it.kind to it.id }.toSet()
        val onlineItems =
            remoteState.items
                .sortedByDescending { it.score }
                .distinctBy { it.kind to it.id }
                .filterNot { (it.kind to it.id) in localKeys }
                .take(maxItemsPerGroup)

        val sections =
            buildList {
                if (bestMatch != null) {
                    add(PaletteSection(PaletteSectionKind.BEST_MATCH, listOf(bestMatch)))
                }
                addGroup(remainingLocal, ResultKind.Song, PaletteSectionKind.SONGS)
                addGroup(remainingLocal, ResultKind.Album, PaletteSectionKind.ALBUMS)
                addGroup(remainingLocal, ResultKind.Artist, PaletteSectionKind.ARTISTS)
                addGroup(remainingLocal, ResultKind.Playlist, PaletteSectionKind.PLAYLISTS)
                addGroup(remainingLocal, ResultKind.Setting, PaletteSectionKind.SETTINGS)
                addGroup(remainingLocal, ResultKind.Command, PaletteSectionKind.COMMANDS)
                addGroup(remainingLocal, ResultKind.Navigation, PaletteSectionKind.COMMANDS)
                if (onlineItems.isNotEmpty()) {
                    add(PaletteSection(PaletteSectionKind.ONLINE, onlineItems))
                }
            }

        return PaletteSearchSnapshot(
            sections = sections,
            flatResults = sections.flatMap { it.items },
            isLoadingOnline = remoteState.isLoading,
        )
    }

    private fun MutableList<PaletteSection>.addGroup(
        source: List<PaletteResult>,
        kind: ResultKind,
        sectionKind: PaletteSectionKind,
    ) {
        val items = source.filter { it.kind == kind }.take(maxItemsPerGroup)
        if (items.isEmpty()) return
        val existingIndex = indexOfFirst { it.kind == sectionKind }
        if (existingIndex >= 0) {
            val merged = (this[existingIndex].items + items).take(maxItemsPerGroup)
            this[existingIndex] = PaletteSection(sectionKind, merged)
        } else {
            add(PaletteSection(sectionKind, items))
        }
    }
}
