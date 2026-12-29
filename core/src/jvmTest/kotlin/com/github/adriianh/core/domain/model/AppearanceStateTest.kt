package com.github.adriianh.core.domain.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AppearanceStateTest {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    @Test
    fun luminanceAndScrimGuardForPureWhiteImageEnforcesContrastAtLeast4_5() {
        val whitePixels = IntArray(64 * 64) { 0xFFFFFFFF.toInt() }
        val lum = AppearanceContrastMath.meanRelativeLuminance(whitePixels)
        assertEquals(1.0f, lum, 0.001f)

        val guard = AppearanceContrastMath.minimumScrimForContrast(lum)
        assertTrue(guard >= 0.82f, "Expected guard >= 0.82 for pure white image, got $guard")

        val contrast = AppearanceContrastMath.whiteTextContrastOverScrim(lum, guard)
        assertTrue(contrast >= MIN_WCAG_AA_CONTRAST, "Expected WCAG AA contrast >= 4.5, got $contrast")
    }

    @Test
    fun luminanceAndScrimGuardForDarkImageClampsAtMinimum35Percent() {
        val guard = AppearanceContrastMath.minimumScrimForContrast(imageLuminance = 0.05f)
        assertEquals(MIN_BACKGROUND_SCRIM, guard, 0.0001f)
    }

    @Test
    fun lightThemeScrimGuardProtectsDarkImageAndKeepsBrightImageAtMinimum() {
        val darkImageGuard = AppearanceContrastMath.minimumLightScrimForContrast(imageLuminance = 0.0f)
        assertTrue(darkImageGuard >= 0.50f, "Expected light scrim guard >= 0.50 for black image, got $darkImageGuard")
        val darkContrast = AppearanceContrastMath.darkTextContrastOverLightScrim(0.0f, darkImageGuard)
        assertTrue(darkContrast >= MIN_WCAG_AA_CONTRAST, "Expected light-mode contrast >= 4.5, got $darkContrast")

        val brightImageGuard = AppearanceContrastMath.minimumLightScrimForContrast(imageLuminance = 0.85f)
        assertEquals(MIN_BACKGROUND_SCRIM, brightImageGuard, 0.0001f)

        val darkImageState =
            AppearanceState(
                backgroundMode = BackgroundMode.OWN_IMAGE,
                backgroundImage = BackgroundImageConfig(storedPath = "dark_wide.jpg", meanLuminance = 0.02f),
                scrimAlpha = 0.20f,
            )
        assertEquals(
            AppearanceContrastMath.minimumLightScrimForContrast(0.02f),
            darkImageState.effectiveGuardedScrimAlpha(isCompact = false, isDarkTheme = false),
            0.0001f,
        )
        assertTrue(
            darkImageState.currentContrastRatio(isCompact = false, isDarkTheme = false) >= MIN_WCAG_AA_CONTRAST,
        )
    }

    @Test
    fun userPushingScrimBelowGuardIsClampedNotHidden() {
        val brightImage = BackgroundImageConfig(storedPath = "bg_wide_1.jpg", meanLuminance = 0.85f)
        val state =
            AppearanceState(
                backgroundMode = BackgroundMode.OWN_IMAGE,
                backgroundImage = brightImage,
                scrimAlpha = 0.10f,
            )
        val minGuard = AppearanceContrastMath.minimumScrimForContrast(0.85f)
        assertEquals(minGuard, state.effectiveGuardedScrimAlpha(isCompact = false), 0.0001f)
        assertTrue(state.currentContrastRatio(isCompact = false) >= MIN_WCAG_AA_CONTRAST)
        assertEquals(
            "6,8:1",
            AppearanceContrastMath.formatContrastRatio(6.81f, useCommaDecimal = true),
        )
    }

    @Test
    fun wcagContrastTableMatchesReferenceValues() {
        val whiteOnBlack = AppearanceContrastMath.contrastRatioFromArgb(0xFFFFFFFF.toInt(), 0xFF000000.toInt())
        assertEquals(21.0f, whiteOnBlack, 0.05f)

        val whiteOnMidGray = AppearanceContrastMath.contrastRatioFromArgb(0xFFFFFFFF.toInt(), 0xFF767676.toInt())
        assertTrue(whiteOnMidGray >= 4.5f && whiteOnMidGray <= 4.6f, "Expected ~4.54:1, got $whiteOnMidGray")

        val blackOnBlack = AppearanceContrastMath.contrastRatioFromArgb(0xFF000000.toInt(), 0xFF000000.toInt())
        assertEquals(1.0f, blackOnBlack, 0.001f)
    }

    @Test
    fun version1SerializationRoundTripAndLegacyMigration() {
        val legacySettings =
            Settings(
                dynamicColor = false,
                theme = ThemePreset.NORD,
                reduceTransparency = true,
                reduceMotion = true,
                appearance = null,
            )
        val migrated = legacySettings.resolvedAppearance()
        assertEquals(BackgroundMode.DYNAMIC, migrated.backgroundMode)
        assertEquals(AccentSource.FixedColor(ThemePreset.NORD.toAccentArgb()), migrated.accentSource)
        assertEquals(SurfaceStyle.SOLID, migrated.surfaceStyle)
        assertEquals(CornerShape.SOFT, migrated.cornerShape)
        assertEquals(UiDensity.NORMAL, migrated.density)
        assertEquals(MotionPreference.REDUCED, migrated.motion)

        val encoded = json.encodeToString(AppearanceState.serializer(), migrated)
        val decoded = json.decodeFromString(AppearanceState.serializer(), encoded)
        assertEquals(migrated, decoded)
    }

    @Test
    fun themeExportImportRoundTripAndSizeCapAndVersionMismatch() {
        val customState =
            AppearanceState(
                backgroundMode = BackgroundMode.FIXED_GRADIENT,
                blurPx = 14f,
                scrimAlpha = 0.60f,
                gradientStartArgb = 0xFF281A44,
                gradientEndArgb = 0xFF090B12,
                accentSource = AccentSource.FixedColor(0xFF39D98A),
                surfaceStyle = SurfaceStyle.OUTLINE,
                cornerShape = CornerShape.ROUND,
                density = UiDensity.COMPACT,
                motion = MotionPreference.REDUCED,
            )
        val exported =
            AppearanceThemeSerializer.encodeForExport(
                name = "Bosque",
                appearance = customState,
                exportedAtUtcMs = 1_781_546_400_000L,
            )
        assertFalse(exported.droppedImagesDueToSizeCap)

        val imported = AppearanceThemeSerializer.decodeFromImport(exported.json).getOrThrow()
        assertEquals("Bosque", imported.name)
        assertEquals(customState.backgroundMode, imported.appearance.backgroundMode)
        assertEquals(customState.surfaceStyle, imported.appearance.surfaceStyle)
        assertEquals(customState.cornerShape, imported.appearance.cornerShape)
        assertEquals(customState.density, imported.appearance.density)

        val hugeBase64 = "A".repeat(THEME_EXPORT_MAX_BYTES + 1024)
        val cappedExport =
            AppearanceThemeSerializer.encodeForExport(
                name = "Oversized",
                appearance = customState.copy(backgroundMode = BackgroundMode.OWN_IMAGE),
                exportedAtUtcMs = 1_781_546_400_000L,
                embeddedWideImageBase64 = hugeBase64,
            )
        assertTrue(cappedExport.droppedImagesDueToSizeCap)
        assertTrue(cappedExport.json.encodeToByteArray().size <= THEME_EXPORT_MAX_BYTES)

        val tooLargeImport = AppearanceThemeSerializer.decodeFromImport(" ".repeat(THEME_EXPORT_MAX_BYTES + 10))
        assertTrue(tooLargeImport.isFailure)
        assertIs<ThemeImportTooLargeException>(tooLargeImport.exceptionOrNull())

        val futureVersionJson = exported.json.replace("\"schemaVersion\": 1", "\"schemaVersion\": 99")
        val futureImport = AppearanceThemeSerializer.decodeFromImport(futureVersionJson)
        assertTrue(futureImport.isFailure)
        assertIs<UnsupportedThemeVersionException>(futureImport.exceptionOrNull())
    }
}
