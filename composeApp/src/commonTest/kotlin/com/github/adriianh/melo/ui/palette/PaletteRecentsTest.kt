package com.github.adriianh.melo.ui.palette

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import com.github.adriianh.melo.ui.i18n.UiText
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PaletteRecentsTest {
    @Test
    fun recordUsageIncrementsCountUpdatesTimestampAndCapsList() {
        val now = 1_000_000L
        val first = sampleResult(id = "song_1", title = "Song One")
        val second = sampleResult(id = "song_2", title = "Song Two")
        val third = sampleResult(id = "song_3", title = "Song Three")

        var recents = PaletteRecentsStore.recordUsage(emptyList(), first, nowEpochMs = now, maxEntries = 2)
        recents = PaletteRecentsStore.recordUsage(recents, second, nowEpochMs = now + 1000, maxEntries = 2)
        recents = PaletteRecentsStore.recordUsage(recents, first, nowEpochMs = now + 2000, maxEntries = 2)

        assertEquals(listOf("song_1", "song_2"), recents.map { it.id })
        assertEquals(2, recents.first().useCount)
        assertEquals(now + 2000, recents.first().lastUsedEpochMs)

        recents = PaletteRecentsStore.recordUsage(recents, third, nowEpochMs = now + 3000, maxEntries = 2)
        assertEquals(listOf("song_3", "song_1"), recents.map { it.id })
    }

    @Test
    fun frecencyBoostPromotesFrequentlyUsedItemInSearchEngine() =
        runTest {
            val now = 10_000_000L
            val frequent = sampleResult(id = "cmd:theme", kind = ResultKind.Command, title = "Tema claro", score = 70f)
            val other = sampleResult(id = "cmd:other", kind = ResultKind.Command, title = "Tema sistema", score = 72f)
            val recents =
                PaletteRecentsStore.recordUsage(
                    existing = emptyList(),
                    result = frequent,
                    nowEpochMs = now - 30_000L,
                )
            val boostMap = PaletteRecentsStore.buildFrecencyBoostMap(recents, nowEpochMs = now)

            val provider =
                object : PaletteProvider {
                    override val id: String = "test"

                    override fun query(
                        text: String,
                        scope: PaletteScope,
                    ): Flow<List<PaletteResult>> = flowOf(listOf(other, frequent))
                }
            val engine =
                PaletteSearchEngine(
                    providers = listOf(provider),
                    frecencyBoost = { kind, id -> boostMap[kind to id] ?: 0f },
                )

            val queryFlow = MutableStateFlow(PaletteQueryInput("tema"))
            val snapshots = mutableListOf<PaletteSearchSnapshot>()
            val job = launch { engine.search(queryFlow).collect { snapshots.add(it) } }
            runCurrent()

            val firstResult = snapshots.last().flatResults.first()
            assertEquals("cmd:theme", firstResult.id)
            assertTrue(firstResult.score > other.score)
            job.cancel()
        }

    @Test
    fun buildRecentResultsAttachesResolvedRowActions() {
        val recents =
            PaletteRecentsStore.recordUsage(
                existing = emptyList(),
                result = sampleResult(id = "song_1", title = "Song One"),
                nowEpochMs = 1_000L,
            )
        val expectedAction =
            ResultAction(
                id = "play_next",
                label = UiText.Dynamic("Play next"),
                icon = Icons.Default.MusicNote,
                run = {},
            )
        val built =
            PaletteRecentsStore.buildRecentResults(
                entries = recents,
                resolveAction = { _, _, _ -> {} },
                resolveActions = { _, _, _ -> listOf(expectedAction) },
            )
        assertEquals(listOf("play_next"), built.single().actions.map { it.id })
    }

    private fun sampleResult(
        id: String,
        kind: ResultKind = ResultKind.Song,
        title: String,
        score: Float = 50f,
    ): PaletteResult =
        PaletteResult(
            id = id,
            kind = kind,
            title = title,
            icon = PaletteIcon.Vector(Icons.Default.MusicNote),
            defaultAction = {},
            score = score,
        )
}
