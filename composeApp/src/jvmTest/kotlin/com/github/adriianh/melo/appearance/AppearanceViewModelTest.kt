package com.github.adriianh.melo.appearance

import androidx.compose.ui.graphics.ImageBitmap
import com.github.adriianh.core.domain.model.AccentSource
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.BackgroundMode
import com.github.adriianh.core.domain.model.CornerShape
import com.github.adriianh.core.domain.model.HomeSectionType
import com.github.adriianh.core.domain.model.MotionPreference
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.core.domain.model.UiDensity
import com.github.adriianh.core.domain.repository.SettingsRepository
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.melo.ui.settings.appearance.AppearanceViewModel
import com.github.adriianh.melo.ui.settings.appearance.BackgroundImageStorageOps
import com.github.adriianh.melo.util.BackgroundImageSlot
import com.github.adriianh.melo.util.ImportedBackgroundImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalTime::class)
class AppearanceViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    private class FakeSettingsRepository(
        initial: Settings = Settings(),
    ) : SettingsRepository {
        private val flow = MutableStateFlow(initial)

        override fun getSettingsFlow(): StateFlow<Settings> = flow

        override fun getSettingsSync(): Settings = flow.value

        override suspend fun getSettings(): Settings = flow.value

        override suspend fun updateSettings(settings: Settings) {
            flow.value = settings
        }
    }

    private class FakeClock(
        private val instant: Instant,
    ) : Clock {
        override fun now(): Instant = instant
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun persistenceSurvivesRestartAndMovedSourceFile() =
        runTest(testDispatcher) {
            val repo = FakeSettingsRepository()
            val storedFiles = mutableSetOf<String>()
            val ops =
                BackgroundImageStorageOps(
                    importFromRef = { _, slot ->
                        val name = "bg_${slot.prefix}_copied.jpg"
                        storedFiles += name
                        Result.success(
                            ImportedBackgroundImage(
                                fileName = name,
                                displayName = "sunset.jpg",
                                widthPx = 1920,
                                heightPx = 1080,
                                sizeBytes = 240_000L,
                                meanLuminance = 0.72f,
                            ),
                        )
                    },
                    loadBitmap = { _, _, _ -> null },
                    deleteFile = { it?.let(storedFiles::remove) },
                    listFiles = { storedFiles.toList() },
                )
            val fixedClock = FakeClock(Instant.parse("2026-06-15T18:00:00Z"))

            val vm1 =
                AppearanceViewModel(
                    getSettingsUseCase = GetSettingsUseCase(repo),
                    updateSettingsUseCase = UpdateSettingsUseCase(repo),
                    clock = fixedClock,
                    storageOps = ops,
                )
            vm1.importPickedImage("/original/moved/sunset.jpg", BackgroundImageSlot.WIDE)
            vm1.selectSurfaceStyle(SurfaceStyle.OUTLINE)
            vm1.selectCornerShape(CornerShape.ROUND)
            vm1.selectDensity(UiDensity.COMPACT)
            advanceUntilIdle()

            // Draft edits stay in memory until explicitly saved
            assertTrue(vm1.uiState.value.hasUnsavedChanges)
            assertEquals(SurfaceStyle.GLASS, repo.getSettingsSync().resolvedAppearance().surfaceStyle)

            vm1.saveChanges()
            advanceUntilIdle()
            assertFalse(vm1.uiState.value.hasUnsavedChanges)

            // Re-instantiate ViewModel simulating app restart after source file was moved/deleted
            val vm2 =
                AppearanceViewModel(
                    getSettingsUseCase = GetSettingsUseCase(repo),
                    updateSettingsUseCase = UpdateSettingsUseCase(repo),
                    clock = fixedClock,
                    storageOps = ops,
                )
            advanceUntilIdle()

            val restored = vm2.uiState.value.appearance
            assertEquals(BackgroundMode.OWN_IMAGE, restored.backgroundMode)
            assertEquals("bg_wide_copied.jpg", restored.backgroundImage.storedPath)
            assertEquals(SurfaceStyle.OUTLINE, restored.surfaceStyle)
            assertEquals(CornerShape.ROUND, restored.cornerShape)
            assertEquals(UiDensity.COMPACT, restored.density)
            assertTrue(restored.effectiveGuardedScrimAlpha() >= 0.75f)

            val export = vm2.prepareThemeExport("Mi tema")
            assertTrue(export.json.contains("1781546400000"))
            assertTrue(export.json.contains("Mi tema"))
        }

    @Test
    fun compactAndWideImagesResolveIndependently() =
        runTest(testDispatcher) {
            val repo = FakeSettingsRepository()
            val ops =
                BackgroundImageStorageOps(
                    importFromRef = { ref, slot ->
                        Result.success(
                            ImportedBackgroundImage(
                                fileName = "bg_${slot.prefix}_${ref.substringAfterLast('/')}",
                                displayName = ref.substringAfterLast('/'),
                                widthPx = 1920,
                                heightPx = 1080,
                                sizeBytes = 100_000L,
                                meanLuminance = 0.20f,
                            ),
                        )
                    },
                    loadBitmap = { _, _, _ -> null },
                    listFiles = { emptyList() },
                )
            val vm =
                AppearanceViewModel(
                    getSettingsUseCase = GetSettingsUseCase(repo),
                    updateSettingsUseCase = UpdateSettingsUseCase(repo),
                    storageOps = ops,
                )

            vm.importPickedImage("/photos/landscape.jpg", BackgroundImageSlot.WIDE)
            advanceUntilIdle()
            val afterWide = vm.uiState.value.appearance
            assertEquals("bg_wide_landscape.jpg", afterWide.activeBackgroundImage(isCompact = true).storedPath)

            vm.importPickedImage("/photos/portrait.jpg", BackgroundImageSlot.COMPACT)
            advanceUntilIdle()
            val afterCompact = vm.uiState.value.appearance
            assertEquals("bg_wide_landscape.jpg", afterCompact.activeBackgroundImage(isCompact = false).storedPath)
            assertEquals("bg_compact_portrait.jpg", afterCompact.activeBackgroundImage(isCompact = true).storedPath)

            vm.removeCustomImage(BackgroundImageSlot.COMPACT)
            advanceUntilIdle()
            val afterRemove = vm.uiState.value.appearance
            assertNull(afterRemove.compactBackgroundImage)
            assertEquals("bg_wide_landscape.jpg", afterRemove.activeBackgroundImage(isCompact = true).storedPath)
        }

    @Test
    fun undoRestoresPreviousBackgroundModeAndImage() =
        runTest(testDispatcher) {
            val repo = FakeSettingsRepository()
            val vm =
                AppearanceViewModel(
                    getSettingsUseCase = GetSettingsUseCase(repo),
                    updateSettingsUseCase = UpdateSettingsUseCase(repo),
                    storageOps = BackgroundImageStorageOps(loadBitmap = { _, _, _ -> null }, listFiles = { emptyList() }),
                )
            advanceUntilIdle()

            vm.selectBackgroundMode(BackgroundMode.FIXED_GRADIENT)
            advanceUntilIdle()
            assertEquals(BackgroundMode.FIXED_GRADIENT, vm.uiState.value.appearance.backgroundMode)
            assertNotNull(vm.uiState.value.undoSnapshot)

            vm.undoLastBackgroundChange()
            advanceUntilIdle()
            assertEquals(BackgroundMode.DYNAMIC, vm.uiState.value.appearance.backgroundMode)
            assertNull(vm.uiState.value.undoSnapshot)
        }

    @Test
    fun reduceMotionAndHomeSectionsPropagateToSettings() =
        runTest(testDispatcher) {
            val repo = FakeSettingsRepository()
            val vm =
                AppearanceViewModel(
                    getSettingsUseCase = GetSettingsUseCase(repo),
                    updateSettingsUseCase = UpdateSettingsUseCase(repo),
                    storageOps = BackgroundImageStorageOps(loadBitmap = { _, _, _ -> null }, listFiles = { emptyList() }),
                )

            vm.selectMotion(MotionPreference.REDUCED)
            vm.selectAccentSource(AccentSource.FixedColor(0xFF39D98A))
            vm.toggleHomeSection(HomeSectionType.VIDEOS, visible = false)
            vm.moveHomeSection(fromIndex = 0, toIndex = 2)
            vm.saveChanges()
            advanceUntilIdle()

            val savedSettings = repo.getSettingsSync()
            assertTrue(savedSettings.reduceMotion)
            assertFalse(savedSettings.dynamicColor)
            val resolved: AppearanceState = savedSettings.resolvedAppearance()
            assertTrue(resolved.isReducedMotion)
            assertFalse(resolved.normalizedHomeSections().first { it.type == HomeSectionType.VIDEOS }.visible)
            assertEquals(HomeSectionType.SONGS, resolved.normalizedHomeSections()[2].type)
        }

    @Test
    fun reduceMotionStopsLargePreviewAndFreezesThumbnails() =
        runTest(testDispatcher) {
            val repo = FakeSettingsRepository()
            val vm =
                AppearanceViewModel(
                    getSettingsUseCase = GetSettingsUseCase(repo),
                    updateSettingsUseCase = UpdateSettingsUseCase(repo),
                    storageOps = BackgroundImageStorageOps(loadBitmap = { _, _, _ -> null }, listFiles = { emptyList() }),
                )
            assertFalse(vm.uiState.value.activePreviewState.isReducedMotion)

            vm.selectMotion(MotionPreference.REDUCED)
            vm.saveChanges()
            advanceUntilIdle()

            assertTrue(vm.uiState.value.activePreviewState.isReducedMotion)
            assertTrue(repo.getSettingsSync().reduceMotion)
        }

    @Test
    fun discardDraftRevertsStateCleansTempImagesAndExitsPeek() =
        runTest(testDispatcher) {
            val repo = FakeSettingsRepository()
            val storedFiles = mutableSetOf<String>()
            val vm =
                AppearanceViewModel(
                    getSettingsUseCase = GetSettingsUseCase(repo),
                    updateSettingsUseCase = UpdateSettingsUseCase(repo),
                    storageOps =
                        BackgroundImageStorageOps(
                            importFromRef = { _, slot ->
                                val name = "bg_${slot.prefix}_temp.jpg"
                                storedFiles += name
                                Result.success(
                                    ImportedBackgroundImage(
                                        fileName = name,
                                        displayName = "temp.jpg",
                                        widthPx = 1280,
                                        heightPx = 720,
                                        sizeBytes = 90_000L,
                                        meanLuminance = 0.25f,
                                    ),
                                )
                            },
                            loadBitmap = { _, _, _ -> null },
                            deleteFile = { it?.let(storedFiles::remove) },
                            listFiles = { storedFiles.toList() },
                        ),
                )

            vm.importPickedImage("/tmp/temp.jpg", BackgroundImageSlot.WIDE)
            vm.selectSurfaceStyle(SurfaceStyle.OUTLINE)
            vm.setPeekingApp(true)
            advanceUntilIdle()

            assertTrue(vm.uiState.value.hasUnsavedChanges)
            assertTrue(vm.uiState.value.isPeekingApp)
            assertTrue("bg_wide_temp.jpg" in storedFiles)

            vm.discardChanges()
            advanceUntilIdle()

            assertFalse(vm.uiState.value.hasUnsavedChanges)
            assertFalse(vm.uiState.value.isPeekingApp)
            assertEquals(BackgroundMode.DYNAMIC, vm.uiState.value.appearance.backgroundMode)
            assertEquals(SurfaceStyle.GLASS, vm.uiState.value.appearance.surfaceStyle)
            assertFalse("bg_wide_temp.jpg" in storedFiles)
        }

    @Test
    fun updateImageCropUpdatesCoordinatesWithoutReloadingCachedBitmaps() =
        runTest(testDispatcher) {
            val repo = FakeSettingsRepository()
            var loadCalls = 0
            val dummyBitmap = ImageBitmap(4, 4)
            val vm =
                AppearanceViewModel(
                    getSettingsUseCase = GetSettingsUseCase(repo),
                    updateSettingsUseCase = UpdateSettingsUseCase(repo),
                    storageOps =
                        BackgroundImageStorageOps(
                            importFromRef = { _, slot ->
                                Result.success(
                                    ImportedBackgroundImage(
                                        fileName = "bg_${slot.prefix}_crop.jpg",
                                        displayName = "crop.jpg",
                                        widthPx = 1920,
                                        heightPx = 1080,
                                        sizeBytes = 120_000L,
                                        meanLuminance = 0.2f,
                                    ),
                                )
                            },
                            loadBitmap = { _, _, _ ->
                                loadCalls++
                                dummyBitmap
                            },
                            listFiles = { emptyList() },
                        ),
                )

            vm.importPickedImage("/tmp/crop.jpg", BackgroundImageSlot.WIDE)
            advanceUntilIdle()
            val loadsAfterImport = loadCalls

            vm.updateImageCrop(0.25f, 0.75f, isCompact = false)
            vm.updateImageCrop(0.8f, 0.1f, isCompact = false)
            advanceUntilIdle()

            val bg = vm.uiState.value.appearance.backgroundImage
            assertEquals(0.8f, bg.cropX)
            assertEquals(0.1f, bg.cropY)
            assertEquals(loadsAfterImport, loadCalls)
        }
}
