package com.github.adriianh.melo.ui.playlist.editor

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.toBitmap
import com.github.adriianh.core.domain.model.MAX_PINNED_PLAYLISTS
import com.github.adriianh.core.domain.model.MAX_PLAYLIST_NAME_LENGTH
import com.github.adriianh.core.domain.model.MAX_PLAYLIST_TAGS
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.PlaylistAccent
import com.github.adriianh.core.domain.model.PlaylistCoverMode
import com.github.adriianh.core.domain.model.PlaylistDestination
import com.github.adriianh.core.domain.model.PlaylistIcon
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.model.PlaylistTrackEntry
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.domain.usecase.library.CreatePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeletePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteRemotePlaylistIdentityUseCase
import com.github.adriianh.core.domain.usecase.library.UpdatePlaylistIdentityUseCase
import com.github.adriianh.core.domain.usecase.library.UpsertRemotePlaylistIdentityUseCase
import com.github.adriianh.core.platform.PlatformFileSystem
import com.github.adriianh.melo.util.CoverCropTransform
import com.github.adriianh.melo.util.PickedCoverImageResult
import com.github.adriianh.melo.util.resolveJvmImageModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO

@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistEditorStateTest {
    @Test
    fun `name validation enforces non-blank, max length, and non-blocking duplicate warning`() {
        val state =
            PlaylistEditorState.fromTarget(
                target = PlaylistEditorTarget.Create(),
                isLoggedIn = false,
                existingNames = listOf("Road trip"),
                totalPinnedCount = 0,
            )
        assertFalse(state.canSave)

        val duplicate = state.withUpdatedName("  road trip  ")
        assertTrue(duplicate.isDuplicateName)
        assertTrue(duplicate.canSave)

        val overLimit = state.withUpdatedName("a".repeat(MAX_PLAYLIST_NAME_LENGTH + 20))
        assertEquals(MAX_PLAYLIST_NAME_LENGTH, overLimit.name.length)
    }

    @Test
    fun `tags enforce max 5 limit and allow deselecting`() {
        var state = PlaylistEditorState()
        val tags = listOf("mood_energy", "mood_relax", "mood_focus", "mood_party", "mood_travel", "genre_pop")
        tags.forEach { state = state.withToggledTag(it) }

        assertEquals(MAX_PLAYLIST_TAGS, state.selectedTags.size)
        assertFalse("genre_pop" in state.selectedTags)

        state = state.withToggledTag("mood_energy")
        assertEquals(MAX_PLAYLIST_TAGS - 1, state.selectedTags.size)
        state = state.withToggledTag("genre_pop")
        assertTrue("genre_pop" in state.selectedTags)
    }

    @Test
    fun `pin limit blocks pinning new playlist at 5 but allows unpinning already pinned playlist`() {
        val unpinnedAtLimit =
            PlaylistEditorState.fromTarget(
                target = PlaylistEditorTarget.Create(),
                isLoggedIn = false,
                existingNames = emptyList(),
                totalPinnedCount = MAX_PINNED_PLAYLISTS,
            )
        assertTrue(unpinnedAtLimit.isPinLimitReached)
        assertFalse(unpinnedAtLimit.canTogglePin)
        assertFalse(unpinnedAtLimit.withToggledPin(true).pinned)

        val alreadyPinned =
            PlaylistEditorState.fromTarget(
                target =
                    PlaylistEditorTarget.EditLocal(
                        Playlist(id = 1L, name = "Favs", trackCount = 3, createdAt = 1L, pinned = true, pinOrder = 1),
                    ),
                isLoggedIn = false,
                existingNames = listOf("Favs"),
                totalPinnedCount = MAX_PINNED_PLAYLISTS,
            )
        assertFalse(alreadyPinned.isPinLimitReached)
        assertTrue(alreadyPinned.canTogglePin)
        assertFalse(alreadyPinned.withToggledPin(false).pinned)
    }

    @Test
    fun `multi-provider destinations support local, youtube, both, and block empty`() {
        var state =
            PlaylistEditorState.fromTarget(
                target = PlaylistEditorTarget.Create("My Mix"),
                isLoggedIn = true,
                existingNames = emptyList(),
                totalPinnedCount = 0,
            )
        assertEquals(setOf(PlaylistDestination.LOCAL), state.destinations)

        state = state.withToggledDestination(PlaylistDestination.YOUTUBE_MUSIC)
        assertEquals(setOf(PlaylistDestination.LOCAL, PlaylistDestination.YOUTUBE_MUSIC), state.destinations)
        assertTrue(state.canSave)

        state =
            state
                .withToggledDestination(PlaylistDestination.LOCAL)
                .withToggledDestination(PlaylistDestination.YOUTUBE_MUSIC)
        assertTrue(state.destinations.isEmpty())
        assertFalse(state.canSave)
    }

    @Test
    fun `controller prompts discard when dirty and rolls back cover file on save failure`() =
        runTest {
            val deletedCovers = mutableListOf<String?>()
            val fakeRepo = FakePlaylistRepository(failCreate = true)
            var dismissed = false
            val controller =
                PlaylistEditorController(
                    initialState =
                        PlaylistEditorState.fromTarget(
                            target = PlaylistEditorTarget.Create(),
                            isLoggedIn = false,
                            existingNames = emptyList(),
                            totalPinnedCount = 0,
                        ),
                    scope = this,
                    createPlaylistUseCase = CreatePlaylistUseCase(fakeRepo),
                    updatePlaylistIdentityUseCase = UpdatePlaylistIdentityUseCase(fakeRepo),
                    deletePlaylistUseCase = DeletePlaylistUseCase(fakeRepo),
                    upsertRemoteIdentityUseCase = UpsertRemotePlaylistIdentityUseCase(fakeRepo),
                    deleteRemoteIdentityUseCase = DeleteRemotePlaylistIdentityUseCase(fakeRepo),
                    saveCover = { _, _ -> Result.success("file:///covers/new_cover.jpg") },
                    deleteCover = { deletedCovers += it },
                    onDismissed = { dismissed = true },
                )

            controller.onNameChange("Workout")
            controller.requestClose()
            assertTrue(controller.state.value.showDiscardConfirm)
            assertFalse(dismissed)
            controller.cancelDiscard()
            assertFalse(controller.state.value.showDiscardConfirm)

            controller.onCoverPicked(
                PickedCoverImageResult.Success("src.png", "src.png", "image/png", 1024L),
            )
            controller.onUpdateCropTransform(CoverCropTransform(zoom = 2f))
            controller.onApplyCrop()
            advanceUntilIdle()
            assertEquals(PlaylistCoverMode.CUSTOM, controller.state.value.coverMode)

            controller.save()
            advanceUntilIdle()
            assertTrue(controller.state.value.saveError != null)
            assertTrue("file:///covers/new_cover.jpg" in deletedCovers)
        }

    @Test
    fun `useAutoCover clears selected icon while preserving accent and selectIcon overrides custom cover`() =
        runTest {
            val fakeRepo = FakePlaylistRepository()
            val controller =
                PlaylistEditorController(
                    initialState =
                        PlaylistEditorState.fromTarget(
                            target = PlaylistEditorTarget.Create("Mix"),
                            isLoggedIn = false,
                            existingNames = emptyList(),
                            totalPinnedCount = 0,
                        ),
                    scope = this,
                    createPlaylistUseCase = CreatePlaylistUseCase(fakeRepo),
                    updatePlaylistIdentityUseCase = UpdatePlaylistIdentityUseCase(fakeRepo),
                    deletePlaylistUseCase = DeletePlaylistUseCase(fakeRepo),
                    upsertRemoteIdentityUseCase = UpsertRemotePlaylistIdentityUseCase(fakeRepo),
                    deleteRemoteIdentityUseCase = DeleteRemotePlaylistIdentityUseCase(fakeRepo),
                    saveCover = { _, _ -> Result.success("file:///covers/custom.jpg") },
                )

            val presetAccent = PlaylistAccent.Preset("emerald")
            val icon = PlaylistIcon.Vector("music_note")
            controller.onSelectAccent(presetAccent)
            controller.onSelectIcon(icon)
            assertEquals(icon, controller.state.value.icon)
            assertEquals(presetAccent, controller.state.value.accent)

            controller.onUseAutoCover()
            assertEquals(PlaylistCoverMode.AUTO, controller.state.value.coverMode)
            assertNull(controller.state.value.coverUri)
            assertNull(controller.state.value.icon)
            assertEquals(presetAccent, controller.state.value.accent)

            controller.onCoverPicked(
                PickedCoverImageResult.Success("src.png", "src.png", "image/png", 1024L),
            )
            controller.onApplyCrop()
            advanceUntilIdle()
            assertEquals(PlaylistCoverMode.CUSTOM, controller.state.value.coverMode)
            assertNull(controller.state.value.icon)

            controller.onSelectIcon(icon)
            assertEquals(PlaylistCoverMode.AUTO, controller.state.value.coverMode)
            assertNull(controller.state.value.coverUri)
            assertEquals(icon, controller.state.value.icon)
        }

    @Test
    fun `resolveJvmImageModel lets Coil load local file URI produced by PlatformFileSystem`() =
        runTest {
            val tempDir = Files.createTempDirectory("melo cover test ").toFile()
            val tempFile = File(tempDir, "cover_sample.jpg")
            try {
                val img = BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB)
                val g = img.createGraphics()
                g.color = Color(220, 40, 80)
                g.fillRect(0, 0, 32, 32)
                g.dispose()
                ImageIO.write(img, "jpg", tempFile)

                val fileUri = PlatformFileSystem.toFileUri(tempFile.absolutePath)
                val resolved = resolveJvmImageModel(fileUri)
                assertTrue(resolved is File)
                assertEquals(tempFile.canonicalFile, (resolved as File).canonicalFile)

                val loader = ImageLoader.Builder(PlatformContext.INSTANCE).build()
                val request =
                    ImageRequest
                        .Builder(PlatformContext.INSTANCE)
                        .data(resolved)
                        .build()
                val result = loader.execute(request)
                assertTrue("Expected Coil SuccessResult but got $result", result is SuccessResult)
                val bitmap = (result as SuccessResult).image.toBitmap()
                assertEquals(32, bitmap.width)
                assertEquals(32, bitmap.height)
            } finally {
                tempFile.delete()
                tempDir.delete()
            }
        }
}

private class FakePlaylistRepository(
    private val failCreate: Boolean = false,
) : PlaylistRepository {
    override fun getPlaylists(): Flow<List<Playlist>> = flowOf(emptyList())

    override fun getPlaylistTracks(playlistId: Long): Flow<List<Track>> = flowOf(emptyList())

    override fun getPlaylistTrackEntries(playlistId: Long): Flow<List<PlaylistTrackEntry>> = flowOf(emptyList())

    override suspend fun createPlaylist(
        name: String,
        identity: PlaylistIdentity,
    ): Long {
        if (failCreate) error("DB write error")
        return 1L
    }

    override suspend fun createPlaylistWithTracks(
        name: String,
        tracks: List<Track>,
        identity: PlaylistIdentity,
    ): Long = createPlaylist(name, identity)

    override suspend fun renamePlaylist(
        id: Long,
        name: String,
    ) = Unit

    override suspend fun updatePlaylistIdentity(
        id: Long,
        name: String,
        identity: PlaylistIdentity,
    ) = Unit

    override suspend fun deletePlaylist(id: Long) = Unit

    override suspend fun addTrackToPlaylist(
        playlistId: Long,
        track: Track,
    ) = Unit

    override suspend fun addTracksToPlaylist(
        playlistId: Long,
        tracks: List<Track>,
        skipDuplicates: Boolean,
    ): Int = 0

    override suspend fun removeTrackFromPlaylist(
        playlistId: Long,
        trackId: String,
    ) = Unit

    override suspend fun reorderPlaylistTracks(
        playlistId: Long,
        trackIds: List<String>,
    ) = Unit

    override fun getPlaylistIdsForTrack(trackId: String): Flow<Set<Long>> = flowOf(emptySet())

    override fun getRemotePlaylistIdentities(): Flow<Map<String, PlaylistIdentity>> = flowOf(emptyMap())

    override suspend fun upsertRemotePlaylistIdentity(
        playlistId: String,
        identity: PlaylistIdentity,
    ) = Unit

    override suspend fun deleteRemotePlaylistIdentity(playlistId: String) = Unit

    override suspend fun getDismissedSuggestionIds(playlistId: String): Set<String> = emptySet()

    override suspend fun dismissSuggestion(
        playlistId: String,
        trackId: String,
    ) = Unit

    override suspend fun clearDismissedSuggestions(playlistId: String) = Unit
}
