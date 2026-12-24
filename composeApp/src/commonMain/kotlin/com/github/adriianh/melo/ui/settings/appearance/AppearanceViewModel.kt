@file:Suppress("TooManyFunctions")

package com.github.adriianh.melo.ui.settings.appearance

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.AccentSource
import com.github.adriianh.core.domain.model.AppearanceContrastMath
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.AppearanceThemeSerializer
import com.github.adriianh.core.domain.model.BackgroundImageConfig
import com.github.adriianh.core.domain.model.BackgroundMode
import com.github.adriianh.core.domain.model.CornerShape
import com.github.adriianh.core.domain.model.HomeSectionType
import com.github.adriianh.core.domain.model.InvalidThemeFormatException
import com.github.adriianh.core.domain.model.MAX_BACKGROUND_BLUR_PX
import com.github.adriianh.core.domain.model.MAX_BACKGROUND_SCRIM
import com.github.adriianh.core.domain.model.MIN_BACKGROUND_SCRIM
import com.github.adriianh.core.domain.model.MotionPreference
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.core.domain.model.ThemeExportResult
import com.github.adriianh.core.domain.model.ThemeImportTooLargeException
import com.github.adriianh.core.domain.model.UiDensity
import com.github.adriianh.core.domain.model.UnsupportedThemeVersionException
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.melo.util.BACKGROUND_THUMBNAIL_SIZE_PX
import com.github.adriianh.melo.util.BackgroundImageSlot
import com.github.adriianh.melo.util.ImportedBackgroundImage
import com.github.adriianh.melo.util.deleteStoredBackgroundImage
import com.github.adriianh.melo.util.exportStoredBackgroundImageBase64
import com.github.adriianh.melo.util.importBackgroundImage
import com.github.adriianh.melo.util.importBackgroundImageBytes
import com.github.adriianh.melo.util.isThumbnailBlurCostly
import com.github.adriianh.melo.util.listStoredBackgroundImages
import com.github.adriianh.melo.util.loadStoredBackgroundBitmap
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.roundToInt
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private const val SLIDER_PERSIST_DEBOUNCE_MS = 150L
private const val HOVER_DEBOUNCE_MS = 60L
private const val MAX_BLUR_THUMB_CACHE_ENTRIES = 4
private const val LARGE_PREVIEW_MAX_PX = 512

data class BlurCacheKey(
    val sourceId: String,
    val blurBucketPx: Int,
    val accentArgb: Long,
)

sealed interface AppearanceEvent {
    data class BackgroundChanged(
        val mode: BackgroundMode,
        val canUndo: Boolean,
    ) : AppearanceEvent

    data class ThemeImported(
        val name: String,
    ) : AppearanceEvent

    data class ThemeImportFailed(
        val reason: ThemeImportFailureReason,
    ) : AppearanceEvent

    data object ImageImportFailed : AppearanceEvent
}

enum class ThemeImportFailureReason {
    TOO_LARGE,
    UNSUPPORTED_VERSION,
    INVALID_FORMAT,
}

data class AppearanceUiState(
    val appearance: AppearanceState = AppearanceState(),
    val hoveredPreview: AppearanceState? = null,
    val sharedBlurredThumb: ImageBitmap? = null,
    val largePreviewBitmap: ImageBitmap? = null,
    val isImportingImage: Boolean = false,
    val undoSnapshot: AppearanceState? = null,
    val pendingEvent: AppearanceEvent? = null,
) {
    val activePreviewState: AppearanceState
        get() = hoveredPreview ?: appearance
}

data class BackgroundImageStorageOps(
    val importFromRef: suspend (String, BackgroundImageSlot) -> Result<ImportedBackgroundImage> = { ref, slot ->
        importBackgroundImage(sourceRef = ref, slot = slot)
    },
    val importFromBytes: suspend (ByteArray, BackgroundImageSlot, String?) -> Result<ImportedBackgroundImage> =
        { bytes, slot, name ->
            importBackgroundImageBytes(bytes = bytes, slot = slot, displayName = name)
        },
    val exportBase64: suspend (String) -> String? = { fileName ->
        exportStoredBackgroundImageBase64(fileName)
    },
    val loadBitmap: suspend (String, Int, Float) -> ImageBitmap? = { fileName, maxPx, blurPx ->
        loadStoredBackgroundBitmap(fileName, maxPx, blurPx)
    },
    val deleteFile: (String?) -> Unit = { fileName -> deleteStoredBackgroundImage(fileName) },
    val listFiles: () -> List<String> = { listStoredBackgroundImages() },
    val isThumbBlurCostly: () -> Boolean = { isThumbnailBlurCostly() },
)

@OptIn(ExperimentalTime::class)
class AppearanceViewModel(
    private val getSettingsUseCase: GetSettingsUseCase,
    private val updateSettingsUseCase: UpdateSettingsUseCase,
    private val clock: Clock = Clock.System,
    private val storageOps: BackgroundImageStorageOps = BackgroundImageStorageOps(),
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            AppearanceUiState(appearance = getSettingsUseCase.getInitial().resolvedAppearance()),
        )
    val uiState: StateFlow<AppearanceUiState> = _uiState.asStateFlow()

    private val thumbCache = LinkedHashMap<BlurCacheKey, ImageBitmap>()
    private var persistJob: Job? = null
    private var hoverDebounceJob: Job? = null
    private var bitmapLoadJob: Job? = null

    init {
        observeSettings()
        sweepOrphanedBackgrounds()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            getSettingsUseCase().drop(1).collect { settings ->
                val resolved = settings.resolvedAppearance()
                if (persistJob?.isActive != true) {
                    _uiState.update { it.copy(appearance = resolved) }
                }
                refreshPreviewBitmaps(resolved)
            }
        }
    }

    private fun sweepOrphanedBackgrounds() {
        viewModelScope.launch {
            val current = _uiState.value.appearance
            val referenced =
                setOfNotNull(
                    current.backgroundImage.storedPath,
                    current.compactBackgroundImage?.storedPath,
                )
            storageOps.listFiles().forEach { fileName ->
                if (fileName !in referenced) {
                    storageOps.deleteFile(fileName)
                }
            }
        }
    }

    fun selectBackgroundMode(mode: BackgroundMode) {
        val previous = _uiState.value.appearance
        if (previous.backgroundMode == mode) return
        val updated =
            previous.copy(
                backgroundMode = mode,
                scrimAlpha = previous.copy(backgroundMode = mode).effectiveGuardedScrimAlpha(isCompact = false),
            )
        applyImmediate(
            updated = updated,
            undoSnapshot = previous,
            event = AppearanceEvent.BackgroundChanged(mode = mode, canUndo = true),
        )
    }

    fun importPickedImage(
        sourceRef: String,
        slot: BackgroundImageSlot,
    ) {
        _uiState.update { it.copy(isImportingImage = true) }
        viewModelScope.launch {
            storageOps.importFromRef(sourceRef, slot).fold(
                onSuccess = { imported -> applyImportedBackground(imported, slot) },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            isImportingImage = false,
                            pendingEvent = AppearanceEvent.ImageImportFailed,
                        )
                    }
                },
            )
        }
    }

    private fun applyImportedBackground(
        imported: ImportedBackgroundImage,
        slot: BackgroundImageSlot,
    ) {
        val latest = _uiState.value.appearance
        val oldPath =
            when (slot) {
                BackgroundImageSlot.WIDE -> latest.backgroundImage.storedPath
                BackgroundImageSlot.COMPACT -> latest.compactBackgroundImage?.storedPath
            }
        if (oldPath != null && oldPath != imported.fileName) {
            storageOps.deleteFile(oldPath)
        }
        val newConfig =
            BackgroundImageConfig(
                storedPath = imported.fileName,
                cropX = 0.5f,
                cropY = 0.5f,
                zoom = 1.0f,
                meanLuminance = imported.meanLuminance,
                displayName = imported.displayName,
                widthPx = imported.widthPx,
                heightPx = imported.heightPx,
                sizeBytes = imported.sizeBytes,
            )
        val guardScrim = AppearanceContrastMath.minimumScrimForContrast(imported.meanLuminance)
        val updated =
            when (slot) {
                BackgroundImageSlot.WIDE ->
                    latest.copy(
                        backgroundMode = BackgroundMode.OWN_IMAGE,
                        backgroundImage = newConfig,
                        scrimAlpha = maxOf(latest.effectiveScrimAlpha, guardScrim),
                    )
                BackgroundImageSlot.COMPACT ->
                    latest.copy(
                        compactBackgroundImage = newConfig,
                        scrimAlpha = maxOf(latest.effectiveScrimAlpha, guardScrim),
                    )
            }
        _uiState.update { it.copy(isImportingImage = false) }
        applyImmediate(
            updated = updated,
            undoSnapshot = latest,
            event = AppearanceEvent.BackgroundChanged(BackgroundMode.OWN_IMAGE, canUndo = true),
        )
    }

    fun removeCustomImage(slot: BackgroundImageSlot) {
        val previous = _uiState.value.appearance
        val updated =
            when (slot) {
                BackgroundImageSlot.WIDE -> {
                    storageOps.deleteFile(previous.backgroundImage.storedPath)
                    previous.copy(
                        backgroundMode = BackgroundMode.DYNAMIC,
                        backgroundImage = BackgroundImageConfig(),
                    )
                }
                BackgroundImageSlot.COMPACT -> {
                    storageOps.deleteFile(previous.compactBackgroundImage?.storedPath)
                    previous.copy(compactBackgroundImage = null)
                }
            }
        applyImmediate(
            updated = updated,
            undoSnapshot = previous,
            event = AppearanceEvent.BackgroundChanged(updated.backgroundMode, canUndo = true),
        )
    }

    fun updateBlurPx(blurPx: Float) {
        val clamped = blurPx.coerceIn(0f, MAX_BACKGROUND_BLUR_PX)
        applyDebounced { it.copy(blurPx = clamped) }
    }

    fun updateScrimAlpha(
        scrimAlpha: Float,
        isCompact: Boolean = false,
    ) {
        val current = _uiState.value.appearance
        val minRequired = current.minimumRequiredScrim(isCompact)
        val clamped = scrimAlpha.coerceIn(maxOf(MIN_BACKGROUND_SCRIM, minRequired), MAX_BACKGROUND_SCRIM)
        applyDebounced { it.copy(scrimAlpha = clamped) }
    }

    fun updateImageCrop(
        cropX: Float,
        cropY: Float,
        isCompact: Boolean = false,
    ) {
        val x = cropX.coerceIn(0f, 1f)
        val y = cropY.coerceIn(0f, 1f)
        applyDebounced { current ->
            val compact = current.compactBackgroundImage
            if (isCompact && compact?.hasImage == true) {
                current.copy(compactBackgroundImage = compact.copy(cropX = x, cropY = y))
            } else {
                current.copy(backgroundImage = current.backgroundImage.copy(cropX = x, cropY = y))
            }
        }
    }

    fun updateImageZoom(
        zoom: Float,
        isCompact: Boolean = false,
    ) {
        val clamped = zoom.coerceIn(1.0f, 2.5f)
        applyDebounced { current ->
            val compact = current.compactBackgroundImage
            if (isCompact && compact?.hasImage == true) {
                current.copy(compactBackgroundImage = compact.copy(zoom = clamped))
            } else {
                current.copy(backgroundImage = current.backgroundImage.copy(zoom = clamped))
            }
        }
    }

    fun setOrbsOverBackground(enabled: Boolean) {
        applyImmediate(_uiState.value.appearance.copy(orbsOverBackground = enabled))
    }

    fun setGradientColors(
        startArgb: Long,
        endArgb: Long,
    ) {
        applyImmediate(
            _uiState.value.appearance.copy(
                gradientStartArgb = startArgb,
                gradientEndArgb = endArgb,
            ),
        )
    }

    fun selectAccentSource(source: AccentSource) {
        applyImmediate(_uiState.value.appearance.copy(accentSource = source))
    }

    fun selectSurfaceStyle(style: SurfaceStyle) {
        applyImmediate(_uiState.value.appearance.copy(surfaceStyle = style))
    }

    fun selectCornerShape(shape: CornerShape) {
        applyImmediate(_uiState.value.appearance.copy(cornerShape = shape))
    }

    fun selectDensity(density: UiDensity) {
        applyImmediate(_uiState.value.appearance.copy(density = density))
    }

    fun selectMotion(motion: MotionPreference) {
        applyImmediate(_uiState.value.appearance.copy(motion = motion))
    }

    fun toggleHomeSection(
        type: HomeSectionType,
        visible: Boolean,
    ) {
        val sections =
            _uiState.value.appearance
                .normalizedHomeSections()
                .map { pref ->
                    if (pref.type == type) pref.copy(visible = visible) else pref
                }
        applyImmediate(_uiState.value.appearance.copy(homeSections = sections))
    }

    fun moveHomeSection(
        fromIndex: Int,
        toIndex: Int,
    ) {
        val mutable =
            _uiState.value.appearance
                .normalizedHomeSections()
                .toMutableList()
        if (fromIndex !in mutable.indices || toIndex !in mutable.indices || fromIndex == toIndex) return
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        applyImmediate(_uiState.value.appearance.copy(homeSections = mutable))
    }

    fun setHoveredPreview(preview: AppearanceState?) {
        hoverDebounceJob?.cancel()
        if (preview == null) {
            _uiState.update { it.copy(hoveredPreview = null) }
            return
        }
        hoverDebounceJob =
            viewModelScope.launch {
                delay(HOVER_DEBOUNCE_MS)
                _uiState.update { it.copy(hoveredPreview = preview) }
            }
    }

    fun undoLastBackgroundChange() {
        val snapshot = _uiState.value.undoSnapshot ?: return
        applyImmediate(updated = snapshot, undoSnapshot = null, event = null)
    }

    fun consumePendingEvent() {
        _uiState.update { it.copy(pendingEvent = null) }
    }

    fun resetAppearance() {
        val previous = _uiState.value.appearance
        storageOps.deleteFile(previous.backgroundImage.storedPath)
        storageOps.deleteFile(previous.compactBackgroundImage?.storedPath)
        applyImmediate(
            updated = AppearanceState(),
            undoSnapshot = previous,
            event = AppearanceEvent.BackgroundChanged(BackgroundMode.DYNAMIC, canUndo = true),
        )
    }

    suspend fun prepareThemeExport(name: String = "Melo Theme"): ThemeExportResult {
        val current = _uiState.value.appearance
        val wideBase64 =
            current.backgroundImage.storedPath?.let { storageOps.exportBase64(it) }
        val compactBase64 =
            current.compactBackgroundImage?.storedPath?.let { storageOps.exportBase64(it) }
        return AppearanceThemeSerializer.encodeForExport(
            name = name,
            appearance = current,
            exportedAtUtcMs = clock.now().toEpochMilliseconds(),
            embeddedWideImageBase64 = wideBase64,
            embeddedCompactImageBase64 = compactBase64,
        )
    }

    fun importThemeJson(rawJson: String) {
        val decoded = AppearanceThemeSerializer.decodeFromImport(rawJson)
        decoded.fold(
            onSuccess = { envelope ->
                viewModelScope.launch {
                    val previous = _uiState.value.appearance
                    var nextAppearance = envelope.appearance
                    nextAppearance =
                        importEmbeddedThemeImage(
                            base64 = envelope.embeddedWideImageBase64,
                            slot = BackgroundImageSlot.WIDE,
                            name = envelope.name,
                            current = nextAppearance,
                        )
                    nextAppearance =
                        importEmbeddedThemeImage(
                            base64 = envelope.embeddedCompactImageBase64,
                            slot = BackgroundImageSlot.COMPACT,
                            name = envelope.name,
                            current = nextAppearance,
                        )
                    applyImmediate(
                        updated = nextAppearance,
                        undoSnapshot = previous,
                        event = AppearanceEvent.ThemeImported(envelope.name),
                    )
                }
            },
            onFailure = { err ->
                val reason =
                    when (err) {
                        is ThemeImportTooLargeException -> ThemeImportFailureReason.TOO_LARGE
                        is UnsupportedThemeVersionException -> ThemeImportFailureReason.UNSUPPORTED_VERSION
                        is InvalidThemeFormatException -> ThemeImportFailureReason.INVALID_FORMAT
                        else -> ThemeImportFailureReason.INVALID_FORMAT
                    }
                _uiState.update { it.copy(pendingEvent = AppearanceEvent.ThemeImportFailed(reason)) }
            },
        )
    }

    @OptIn(ExperimentalEncodingApi::class)
    private suspend fun importEmbeddedThemeImage(
        base64: String?,
        slot: BackgroundImageSlot,
        name: String,
        current: AppearanceState,
    ): AppearanceState {
        val bytes =
            base64
                ?.takeIf { it.isNotBlank() }
                ?.let { runCatching { Base64.decode(it) }.getOrNull() }
        val imported = bytes?.let { storageOps.importFromBytes(it, slot, name).getOrNull() }
        return if (imported == null) {
            current
        } else {
            val guard = AppearanceContrastMath.minimumScrimForContrast(imported.meanLuminance)
            val newScrim = maxOf(current.effectiveScrimAlpha, guard)
            when (slot) {
                BackgroundImageSlot.WIDE ->
                    current.copy(
                        backgroundImage =
                            current.backgroundImage.copy(
                                storedPath = imported.fileName,
                                meanLuminance = imported.meanLuminance,
                                displayName = imported.displayName,
                                widthPx = imported.widthPx,
                                heightPx = imported.heightPx,
                                sizeBytes = imported.sizeBytes,
                            ),
                        scrimAlpha = newScrim,
                    )
                BackgroundImageSlot.COMPACT -> {
                    val base = current.compactBackgroundImage ?: BackgroundImageConfig()
                    current.copy(
                        compactBackgroundImage =
                            base.copy(
                                storedPath = imported.fileName,
                                meanLuminance = imported.meanLuminance,
                                displayName = imported.displayName,
                                widthPx = imported.widthPx,
                                heightPx = imported.heightPx,
                                sizeBytes = imported.sizeBytes,
                            ),
                        scrimAlpha = newScrim,
                    )
                }
            }
        }
    }

    private fun applyImmediate(
        updated: AppearanceState,
        undoSnapshot: AppearanceState? = _uiState.value.undoSnapshot,
        event: AppearanceEvent? = _uiState.value.pendingEvent,
    ) {
        _uiState.update {
            it.copy(
                appearance = updated,
                undoSnapshot = undoSnapshot,
                pendingEvent = event,
            )
        }
        refreshPreviewBitmaps(updated)
        persistJob?.cancel()
        persistJob =
            viewModelScope.launch {
                val latest = _uiState.value.appearance
                updateSettingsUseCase { current -> current.withAppearance(latest) }
            }
    }

    private fun applyDebounced(transform: (AppearanceState) -> AppearanceState) {
        val updated = transform(_uiState.value.appearance)
        _uiState.update { it.copy(appearance = updated) }
        refreshPreviewBitmaps(updated)
        persistJob?.cancel()
        persistJob =
            viewModelScope.launch {
                delay(SLIDER_PERSIST_DEBOUNCE_MS)
                val latest = _uiState.value.appearance
                updateSettingsUseCase { current -> current.withAppearance(latest) }
            }
    }

    private fun refreshPreviewBitmaps(state: AppearanceState) {
        val fileName = state.backgroundImage.storedPath
        if (fileName.isNullOrBlank()) {
            _uiState.update { it.copy(sharedBlurredThumb = null, largePreviewBitmap = null) }
            return
        }
        val blurBucket = state.effectiveBlurPx.roundToInt()
        val accentArgb =
            when (val src = state.accentSource) {
                AccentSource.AutoFromCover -> 0L
                is AccentSource.FixedColor -> src.argb
            }
        val thumbBlur = if (storageOps.isThumbBlurCostly()) 0 else blurBucket
        val key = BlurCacheKey(sourceId = fileName, blurBucketPx = thumbBlur, accentArgb = accentArgb)

        bitmapLoadJob?.cancel()
        bitmapLoadJob =
            viewModelScope.launch {
                val cachedThumb = thumbCache[key]
                val thumb =
                    cachedThumb
                        ?: storageOps
                            .loadBitmap(
                                fileName,
                                BACKGROUND_THUMBNAIL_SIZE_PX,
                                thumbBlur.toFloat(),
                            )?.also { loaded ->
                                if (thumbCache.size >= MAX_BLUR_THUMB_CACHE_ENTRIES) {
                                    thumbCache.keys.firstOrNull()?.let { thumbCache.remove(it) }
                                }
                                thumbCache[key] = loaded
                            }
                val large =
                    storageOps.loadBitmap(
                        fileName,
                        LARGE_PREVIEW_MAX_PX,
                        blurBucket.toFloat(),
                    )
                _uiState.update {
                    it.copy(
                        sharedBlurredThumb = thumb,
                        largePreviewBitmap = large,
                    )
                }
            }
    }
}
