package com.github.adriianh.melo.ui.palette

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class PaletteEngineTest {
    @Test
    fun scoreMatchSupportsAccentFoldingAndTokenAndMatching() {
        val matched =
            PaletteMatcher.scoreMatch(
                query = "limite cache",
                title = "Límite de caché",
                keywords = listOf("storage", "disco"),
            )
        assertNotNull(matched)

        val missingToken =
            PaletteMatcher.scoreMatch(
                query = "limite discord",
                title = "Límite de caché",
                keywords = listOf("storage"),
            )
        assertNull(missingToken)
    }

    @Test
    fun scoreMatchRanksExactAbovePrefixAboveSubstringAboveKeyword() {
        val exact = PaletteMatcher.scoreMatch(query = "tema", title = "Tema")!!
        val prefix = PaletteMatcher.scoreMatch(query = "tema", title = "Tema oscuro")!!
        val substring = PaletteMatcher.scoreMatch(query = "tema", title = "Sistema de color")!!
        val keywordOnly =
            PaletteMatcher.scoreMatch(
                query = "tema",
                title = "Apariencia",
                keywords = listOf("tema"),
            )!!

        assertTrue(exact > prefix)
        assertTrue(prefix > substring)
        assertTrue(substring > keywordOnly)
    }

    @Test
    fun frecencyBoostRewardsRecentAndFrequentUsage() {
        val now = 10_000_000_000L
        val recentFrequent =
            PaletteMatcher.computeFrecencyBoost(
                useCount = 10,
                lastUsedEpochMs = now - 60_000L,
                nowEpochMs = now,
            )
        val oldRare =
            PaletteMatcher.computeFrecencyBoost(
                useCount = 1,
                lastUsedEpochMs = now - 30L * 24 * 3_600_000L,
                nowEpochMs = now,
            )

        assertTrue(recentFrequent > oldRare)
    }

    @Test
    fun engineEmitsLocalInstantlyDebouncesOnlineAndCancelsStaleQueries() =
        runTest {
            val remoteQueriesStarted = mutableListOf<String>()
            val localProvider =
                object : PaletteProvider {
                    override val id: String = "local"

                    override fun query(
                        text: String,
                        scope: PaletteScope,
                    ): Flow<List<PaletteResult>> =
                        flowOf(
                            listOf(
                                sampleResult(
                                    id = "local:$text",
                                    kind = ResultKind.Song,
                                    title = "Local $text",
                                    score = 100f,
                                ),
                                sampleResult(
                                    id = "local2:$text",
                                    kind = ResultKind.Song,
                                    title = "Local 2 $text",
                                    score = 60f,
                                ),
                            ),
                        )
                }
            val remoteProvider =
                object : PaletteProvider {
                    override val id: String = "online"
                    override val isRemote: Boolean = true

                    override fun query(
                        text: String,
                        scope: PaletteScope,
                    ): Flow<List<PaletteResult>> =
                        flow {
                            remoteQueriesStarted.add(text)
                            delay(100.milliseconds)
                            emit(
                                listOf(
                                    sampleResult(
                                        id = "remote:$text",
                                        kind = ResultKind.Song,
                                        title = "Online $text",
                                        score = 95f,
                                    ),
                                ),
                            )
                        }
                }

            val engine =
                PaletteSearchEngine(
                    providers = listOf(localProvider, remoteProvider),
                    onlineDebounceMs = 250L,
                )
            val queryFlow = MutableStateFlow(PaletteQueryInput(""))
            val snapshots = mutableListOf<PaletteSearchSnapshot>()

            val job = launch { engine.search(queryFlow).collect { snapshots.add(it) } }
            runCurrent()

            queryFlow.value = PaletteQueryInput("daft")
            runCurrent()

            val afterFirstKeystroke = snapshots.last()
            assertTrue(afterFirstKeystroke.isLoadingOnline)
            assertEquals(
                listOf(PaletteSectionKind.BEST_MATCH, PaletteSectionKind.SONGS),
                afterFirstKeystroke.sections.map { it.kind },
            )
            assertEquals(listOf("local:daft", "local2:daft"), afterFirstKeystroke.flatResults.map { it.id })

            // Rapid second keystroke before debounce expires cancels first online query
            advanceTimeBy(150.milliseconds)
            queryFlow.value = PaletteQueryInput("daft punk")
            runCurrent()
            assertEquals(emptyList(), remoteQueriesStarted)

            // Let debounce + remote delay complete
            advanceTimeBy(351.milliseconds)
            runCurrent()

            assertEquals(listOf("daft punk"), remoteQueriesStarted)
            val finalSnapshot = snapshots.last()
            assertFalse(finalSnapshot.isLoadingOnline)
            assertEquals(
                listOf(PaletteSectionKind.BEST_MATCH, PaletteSectionKind.SONGS, PaletteSectionKind.ONLINE),
                finalSnapshot.sections.map { it.kind },
            )
            val onlineSection = finalSnapshot.sections.last()
            assertEquals("remote:daft punk", onlineSection.items.single().id)

            job.cancel()
        }

    @Test
    fun engineSkipsRemoteProvidersForCommandsAndSettingsScope() =
        runTest {
            var remoteCalled = false
            val remoteProvider =
                object : PaletteProvider {
                    override val id: String = "online"
                    override val isRemote: Boolean = true

                    override fun query(
                        text: String,
                        scope: PaletteScope,
                    ): Flow<List<PaletteResult>> =
                        flow {
                            remoteCalled = true
                            emit(emptyList())
                        }
                }
            val engine = PaletteSearchEngine(providers = listOf(remoteProvider), onlineDebounceMs = 250L)
            val queryFlow = MutableStateFlow(PaletteQueryInput("tema", PaletteScope.COMMANDS_AND_SETTINGS))
            val snapshots = mutableListOf<PaletteSearchSnapshot>()

            val job = launch { engine.search(queryFlow).collect { snapshots.add(it) } }
            advanceTimeBy(500.milliseconds)
            runCurrent()

            assertFalse(remoteCalled)
            assertFalse(snapshots.last().isLoadingOnline)
            job.cancel()
        }

    private fun sampleResult(
        id: String,
        kind: ResultKind,
        title: String,
        score: Float,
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
