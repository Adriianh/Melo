package com.github.adriianh.core.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val APPEARANCE_SCHEMA_VERSION: Int = 1
const val MIN_BACKGROUND_SCRIM: Float = 0.35f
const val MAX_BACKGROUND_SCRIM: Float = 0.95f
const val MAX_GUARD_SCRIM: Float = 0.92f
const val MAX_BACKGROUND_BLUR_PX: Float = 24f
const val MAX_BACKGROUND_IMAGE_LONG_SIDE_PX: Int = 1920
const val THEME_EXPORT_MAX_BYTES: Int = 2 * 1024 * 1024
const val MIN_WCAG_AA_CONTRAST: Float = 4.5f
const val THEME_EXPORT_FORMAT_ID: String = "melo-theme"

@Serializable
enum class BackgroundMode {
    DYNAMIC,
    BLURRED_COVER,
    OWN_IMAGE,
    FIXED_GRADIENT,
    SOLID_AMOLED,
}

@Serializable
data class BackgroundImageConfig(
    val storedPath: String? = null,
    val cropX: Float = 0.5f,
    val cropY: Float = 0.5f,
    val zoom: Float = 1.0f,
    val meanLuminance: Float = 0.15f,
    val displayName: String? = null,
    val widthPx: Int = 0,
    val heightPx: Int = 0,
    val sizeBytes: Long = 0L,
) {
    val hasImage: Boolean get() = !storedPath.isNullOrBlank()
    val clampedCropX: Float get() = cropX.coerceIn(0f, 1f)
    val clampedCropY: Float get() = cropY.coerceIn(0f, 1f)
    val clampedZoom: Float get() = zoom.coerceIn(1.0f, 2.5f)
}

@Serializable
sealed interface AccentSource {
    @Serializable
    data object AutoFromCover : AccentSource

    @Serializable
    data class FixedColor(
        val argb: Long,
    ) : AccentSource
}

@Serializable
enum class SurfaceStyle {
    GLASS,
    SOLID,
    OUTLINE,
}

@Serializable
enum class CornerShape(
    val cardRadiusDp: Int,
    val controlRadiusDp: Int,
) {
    STRAIGHT(cardRadiusDp = 2, controlRadiusDp = 2),
    SOFT(cardRadiusDp = 8, controlRadiusDp = 6),
    ROUND(cardRadiusDp = 16, controlRadiusDp = 12),
}

@Serializable
enum class UiDensity(
    val listRowVerticalPaddingDp: Int,
    val sectionSpacingDp: Int,
    val minTouchTargetDp: Int,
) {
    COMPACT(listRowVerticalPaddingDp = 6, sectionSpacingDp = 12, minTouchTargetDp = 44),
    NORMAL(listRowVerticalPaddingDp = 10, sectionSpacingDp = 18, minTouchTargetDp = 48),
    COMFORTABLE(listRowVerticalPaddingDp = 14, sectionSpacingDp = 24, minTouchTargetDp = 48),
}

@Serializable
enum class MotionPreference {
    FULL,
    REDUCED,
}

@Serializable
data class HomeSectionPreference(
    val type: HomeSectionType,
    val visible: Boolean = true,
)

fun defaultHomeSectionPreferences(): List<HomeSectionPreference> =
    HomeSectionType.entries.map { HomeSectionPreference(type = it, visible = true) }

fun ThemePreset.toAccentArgb(): Long =
    when (this) {
        ThemePreset.DEFAULT -> 0xFFFF2D55
        ThemePreset.CATPPUCCIN_MOCHA -> 0xFFCBA6F7
        ThemePreset.GRUVBOX -> 0xFFD3869B
        ThemePreset.NORD -> 0xFFB48EAD
        ThemePreset.TOKYO_NIGHT -> 0xFFBB9AF7
    }

@Serializable
data class AppearanceState(
    val schemaVersion: Int = APPEARANCE_SCHEMA_VERSION,
    val backgroundMode: BackgroundMode = BackgroundMode.DYNAMIC,
    val backgroundImage: BackgroundImageConfig = BackgroundImageConfig(),
    val compactBackgroundImage: BackgroundImageConfig? = null,
    val blurPx: Float = 8f,
    val scrimAlpha: Float = 0.50f,
    val orbsOverBackground: Boolean = true,
    val gradientStartArgb: Long = 0xFF1F1633,
    val gradientEndArgb: Long = 0xFF0D0D0E,
    val accentSource: AccentSource = AccentSource.AutoFromCover,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.GLASS,
    val cornerShape: CornerShape = CornerShape.SOFT,
    val density: UiDensity = UiDensity.NORMAL,
    val motion: MotionPreference = MotionPreference.FULL,
    val homeSections: List<HomeSectionPreference> = defaultHomeSectionPreferences(),
) {
    val isReducedMotion: Boolean get() = motion == MotionPreference.REDUCED

    val effectiveScrimAlpha: Float get() = scrimAlpha.coerceIn(MIN_BACKGROUND_SCRIM, MAX_BACKGROUND_SCRIM)

    val effectiveBlurPx: Float get() = blurPx.coerceIn(0f, MAX_BACKGROUND_BLUR_PX)

    fun activeBackgroundImage(isCompact: Boolean): BackgroundImageConfig =
        if (isCompact && compactBackgroundImage?.hasImage == true) {
            compactBackgroundImage
        } else {
            backgroundImage
        }

    fun minimumRequiredScrim(
        isCompact: Boolean = false,
        isDarkTheme: Boolean = true,
    ): Float {
        val luminance =
            when (backgroundMode) {
                BackgroundMode.OWN_IMAGE -> activeBackgroundImage(isCompact).meanLuminance
                BackgroundMode.FIXED_GRADIENT ->
                    (
                        AppearanceContrastMath.relativeLuminanceFromArgb(gradientStartArgb.toInt()) +
                            AppearanceContrastMath.relativeLuminanceFromArgb(gradientEndArgb.toInt())
                    ) * 0.5f
                BackgroundMode.BLURRED_COVER -> 0.25f
                BackgroundMode.DYNAMIC -> if (isDarkTheme) 0.08f else 0.90f
                BackgroundMode.SOLID_AMOLED -> if (isDarkTheme) 0f else 0.90f
            }
        return AppearanceContrastMath.minimumScrimForTheme(
            imageLuminance = luminance,
            isDarkTheme = isDarkTheme,
        )
    }

    fun effectiveGuardedScrimAlpha(
        isCompact: Boolean = false,
        isDarkTheme: Boolean = true,
    ): Float {
        val required = minimumRequiredScrim(isCompact = isCompact, isDarkTheme = isDarkTheme)
        return maxOf(effectiveScrimAlpha, required)
    }

    fun currentContrastRatio(
        isCompact: Boolean = false,
        isDarkTheme: Boolean = true,
    ): Float =
        when (backgroundMode) {
            BackgroundMode.OWN_IMAGE ->
                AppearanceContrastMath.textContrastOverScrim(
                    imageLuminance = activeBackgroundImage(isCompact).meanLuminance,
                    scrimAlpha = effectiveGuardedScrimAlpha(isCompact = isCompact, isDarkTheme = isDarkTheme),
                    isDarkTheme = isDarkTheme,
                )
            BackgroundMode.FIXED_GRADIENT -> {
                val avgLum =
                    (
                        AppearanceContrastMath.relativeLuminanceFromArgb(gradientStartArgb.toInt()) +
                            AppearanceContrastMath.relativeLuminanceFromArgb(gradientEndArgb.toInt())
                    ) * 0.5f
                AppearanceContrastMath.textContrastOverScrim(
                    imageLuminance = avgLum,
                    scrimAlpha = effectiveGuardedScrimAlpha(isCompact = isCompact, isDarkTheme = isDarkTheme),
                    isDarkTheme = isDarkTheme,
                )
            }
            BackgroundMode.BLURRED_COVER ->
                AppearanceContrastMath.textContrastOverScrim(
                    imageLuminance = 0.25f,
                    scrimAlpha = effectiveGuardedScrimAlpha(isCompact = isCompact, isDarkTheme = isDarkTheme),
                    isDarkTheme = isDarkTheme,
                )
            BackgroundMode.DYNAMIC ->
                if (isDarkTheme) {
                    AppearanceContrastMath.whiteTextContrastOverScrim(0.08f, MIN_BACKGROUND_SCRIM)
                } else {
                    AppearanceContrastMath.darkTextContrastOverLightScrim(0.90f, MIN_BACKGROUND_SCRIM)
                }
            BackgroundMode.SOLID_AMOLED ->
                if (isDarkTheme) {
                    21.0f
                } else {
                    AppearanceContrastMath.contrastRatioFromArgb(0xFF111315.toInt(), 0xFFF2F4F7.toInt())
                }
        }

    fun normalizedHomeSections(): List<HomeSectionPreference> {
        val seen = LinkedHashMap<HomeSectionType, HomeSectionPreference>()
        for (pref in homeSections) {
            if (pref.type !in seen) {
                seen[pref.type] = pref
            }
        }
        for (type in HomeSectionType.entries) {
            if (type !in seen) {
                seen[type] = HomeSectionPreference(type = type, visible = true)
            }
        }
        return seen.values.toList()
    }
}

fun migrateLegacyAppearance(settings: Settings): AppearanceState =
    AppearanceState(
        schemaVersion = APPEARANCE_SCHEMA_VERSION,
        backgroundMode = BackgroundMode.DYNAMIC,
        orbsOverBackground = true,
        accentSource =
            if (settings.dynamicColor) {
                AccentSource.AutoFromCover
            } else {
                AccentSource.FixedColor(settings.theme.toAccentArgb())
            },
        surfaceStyle = if (settings.reduceTransparency) SurfaceStyle.SOLID else SurfaceStyle.GLASS,
        cornerShape = CornerShape.SOFT,
        density = UiDensity.NORMAL,
        motion = if (settings.reduceMotion) MotionPreference.REDUCED else MotionPreference.FULL,
        homeSections = defaultHomeSectionPreferences(),
    )

@Serializable
data class MeloThemeExportEnvelope(
    val format: String = THEME_EXPORT_FORMAT_ID,
    val schemaVersion: Int = APPEARANCE_SCHEMA_VERSION,
    val exportedAtUtcMs: Long,
    val name: String,
    val appearance: AppearanceState,
    val embeddedWideImageBase64: String? = null,
    val embeddedCompactImageBase64: String? = null,
)

class UnsupportedThemeVersionException(
    val foundVersion: Int,
) : IllegalArgumentException("Unsupported Melo theme schema version: $foundVersion")

class ThemeImportTooLargeException(
    val sizeBytes: Int,
) : IllegalArgumentException("Theme file exceeds maximum allowed size of $THEME_EXPORT_MAX_BYTES bytes: $sizeBytes")

class InvalidThemeFormatException(
    message: String,
) : IllegalArgumentException(message)

data class ThemeExportResult(
    val json: String,
    val droppedImagesDueToSizeCap: Boolean,
)

object AppearanceThemeSerializer {
    private val json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = true
            encodeDefaults = true
        }

    fun encodeForExport(
        name: String,
        appearance: AppearanceState,
        exportedAtUtcMs: Long,
        embeddedWideImageBase64: String? = null,
        embeddedCompactImageBase64: String? = null,
    ): ThemeExportResult {
        val sanitizedAppearance =
            appearance.copy(
                schemaVersion = APPEARANCE_SCHEMA_VERSION,
                scrimAlpha = appearance.effectiveGuardedScrimAlpha(isCompact = false),
                blurPx = appearance.effectiveBlurPx,
                homeSections = appearance.normalizedHomeSections(),
            )
        val fullEnvelope =
            MeloThemeExportEnvelope(
                format = THEME_EXPORT_FORMAT_ID,
                schemaVersion = APPEARANCE_SCHEMA_VERSION,
                exportedAtUtcMs = exportedAtUtcMs,
                name = name.ifBlank { "Melo Theme" },
                appearance = sanitizedAppearance,
                embeddedWideImageBase64 = embeddedWideImageBase64,
                embeddedCompactImageBase64 = embeddedCompactImageBase64,
            )
        val fullJson = json.encodeToString(MeloThemeExportEnvelope.serializer(), fullEnvelope)
        if (fullJson.encodeToByteArray().size <= THEME_EXPORT_MAX_BYTES) {
            return ThemeExportResult(json = fullJson, droppedImagesDueToSizeCap = false)
        }

        val strippedAppearance =
            sanitizedAppearance.copy(
                backgroundImage = sanitizedAppearance.backgroundImage.copy(storedPath = null),
                compactBackgroundImage = sanitizedAppearance.compactBackgroundImage?.copy(storedPath = null),
            )
        val strippedEnvelope =
            fullEnvelope.copy(
                appearance = strippedAppearance,
                embeddedWideImageBase64 = null,
                embeddedCompactImageBase64 = null,
            )
        val strippedJson = json.encodeToString(MeloThemeExportEnvelope.serializer(), strippedEnvelope)
        return ThemeExportResult(json = strippedJson, droppedImagesDueToSizeCap = true)
    }

    fun decodeFromImport(rawJson: String): Result<MeloThemeExportEnvelope> =
        runCatching {
            val byteSize = rawJson.encodeToByteArray().size
            if (byteSize > THEME_EXPORT_MAX_BYTES) {
                throw ThemeImportTooLargeException(byteSize)
            }
            val envelope = json.decodeFromString(MeloThemeExportEnvelope.serializer(), rawJson)
            if (envelope.format != THEME_EXPORT_FORMAT_ID) {
                throw InvalidThemeFormatException("Unexpected theme format: ${envelope.format}")
            }
            if (envelope.schemaVersion > APPEARANCE_SCHEMA_VERSION ||
                envelope.appearance.schemaVersion > APPEARANCE_SCHEMA_VERSION
            ) {
                val version = maxOf(envelope.schemaVersion, envelope.appearance.schemaVersion)
                throw UnsupportedThemeVersionException(version)
            }
            val clampedAppearance =
                envelope.appearance.copy(
                    schemaVersion = APPEARANCE_SCHEMA_VERSION,
                    blurPx = envelope.appearance.effectiveBlurPx,
                    scrimAlpha = envelope.appearance.effectiveGuardedScrimAlpha(isCompact = false),
                    backgroundImage =
                        envelope.appearance.backgroundImage.copy(
                            cropX = envelope.appearance.backgroundImage.clampedCropX,
                            cropY = envelope.appearance.backgroundImage.clampedCropY,
                            zoom = envelope.appearance.backgroundImage.clampedZoom,
                        ),
                    compactBackgroundImage =
                        envelope.appearance.compactBackgroundImage?.let { compact ->
                            compact.copy(
                                cropX = compact.clampedCropX,
                                cropY = compact.clampedCropY,
                                zoom = compact.clampedZoom,
                            )
                        },
                    homeSections = envelope.appearance.normalizedHomeSections(),
                )
            envelope.copy(appearance = clampedAppearance)
        }
}
