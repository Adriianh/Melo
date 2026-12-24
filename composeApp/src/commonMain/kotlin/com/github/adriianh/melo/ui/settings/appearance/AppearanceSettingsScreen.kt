@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.appearance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AccentSource
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.BackgroundMode
import com.github.adriianh.core.domain.model.CornerShape
import com.github.adriianh.core.domain.model.HomeSectionType
import com.github.adriianh.core.domain.model.MotionPreference
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.SidebarStartupBehavior
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.core.domain.model.UiDensity
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.appearance_bg_changed_snackbar
import com.github.adriianh.melo.resources.appearance_draft_discard
import com.github.adriianh.melo.resources.appearance_draft_peek
import com.github.adriianh.melo.resources.appearance_draft_save
import com.github.adriianh.melo.resources.appearance_draft_saved_snackbar
import com.github.adriianh.melo.resources.appearance_image_import_error
import com.github.adriianh.melo.resources.appearance_image_picker_error
import com.github.adriianh.melo.resources.appearance_preview_return
import com.github.adriianh.melo.resources.appearance_reset_action
import com.github.adriianh.melo.resources.appearance_section_accent
import com.github.adriianh.melo.resources.appearance_section_background
import com.github.adriianh.melo.resources.appearance_section_background_hint
import com.github.adriianh.melo.resources.appearance_section_density
import com.github.adriianh.melo.resources.appearance_section_density_hint
import com.github.adriianh.melo.resources.appearance_section_design
import com.github.adriianh.melo.resources.appearance_section_shape
import com.github.adriianh.melo.resources.appearance_section_shape_hint
import com.github.adriianh.melo.resources.appearance_section_surface
import com.github.adriianh.melo.resources.appearance_section_surface_hint
import com.github.adriianh.melo.resources.appearance_section_themes
import com.github.adriianh.melo.resources.appearance_subtitle
import com.github.adriianh.melo.resources.appearance_theme_exported
import com.github.adriianh.melo.resources.appearance_theme_exported_no_image
import com.github.adriianh.melo.resources.appearance_theme_import_invalid
import com.github.adriianh.melo.resources.appearance_theme_import_too_large
import com.github.adriianh.melo.resources.appearance_theme_import_unsupported_version
import com.github.adriianh.melo.resources.appearance_theme_imported
import com.github.adriianh.melo.resources.appearance_theme_io_error
import com.github.adriianh.melo.resources.common_action_undo
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.ui.components.feedback.LocalMeloSnackbar
import com.github.adriianh.melo.ui.components.feedback.MeloSnackbarState
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingsEntriesSections
import com.github.adriianh.melo.ui.settings.SettingsRowDivider
import com.github.adriianh.melo.ui.settings.SettingsSection
import com.github.adriianh.melo.ui.settings.preview.SettingsLivePreviewFrame
import com.github.adriianh.melo.util.BackgroundImageSlot
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PickedBackgroundResult
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.ThemeFileExportOutcome
import com.github.adriianh.melo.util.ThemeFileImportOutcome
import com.github.adriianh.melo.util.rememberBackgroundImagePicker
import com.github.adriianh.melo.util.rememberMeloWindowSizeClass
import com.github.adriianh.melo.util.rememberThemeFileExporter
import com.github.adriianh.melo.util.rememberThemeFileImporter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun AppearanceSettingsScreen(
    settings: Settings,
    additionalEntries: List<SettingEntry>,
    platformType: PlatformType,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp,
    viewModel: AppearanceViewModel? = koinViewModel(),
) {
    val fallbackState = remember(settings) { AppearanceUiState(appearance = settings.resolvedAppearance()) }
    val uiState = viewModel?.uiState?.collectAsState()?.value ?: fallbackState
    val state = uiState.appearance
    val previewState = uiState.activePreviewState
    val scope = rememberCoroutineScope()
    val snackbar = if (viewModel != null) LocalMeloSnackbar.current else null
    val isCompact = rememberMeloWindowSizeClass().isCompact
    val isDarkTheme = MeloColors.isDark
    val runtimeAccent = MaterialTheme.colorScheme.primary
    val optionsScrollState = rememberScrollState()

    var activePickSlot by remember { mutableStateOf(BackgroundImageSlot.WIDE) }
    var lastExportDroppedImages by remember { mutableStateOf(false) }
    var previewCollapsed by rememberSaveable { mutableStateOf(false) }
    var showFullscreenDraft by rememberSaveable { mutableStateOf(false) }

    val sidebarConfig =
        remember(
            settings.sidebarStartupBehavior,
            settings.sidebarCollapsed,
            settings.sidebarShowPlaylistsWhenCollapsed,
            settings.sidebarAtmosphericGlow,
        ) {
            val isCollapsed =
                when (settings.sidebarStartupBehavior) {
                    SidebarStartupBehavior.COLLAPSED -> true
                    SidebarStartupBehavior.EXPANDED -> false
                    SidebarStartupBehavior.REMEMBER_LAST -> settings.sidebarCollapsed
                }
            MiniSidebarConfig(
                collapsed = isCollapsed,
                showPlaylistsWhenCollapsed = settings.sidebarShowPlaylistsWhenCollapsed,
                atmosphericGlow = settings.sidebarAtmosphericGlow,
            )
        }

    val imagePicker =
        rememberBackgroundImagePicker { result ->
            when (result) {
                is PickedBackgroundResult.Success -> viewModel?.importPickedImage(result.sourceRef, activePickSlot)
                is PickedBackgroundResult.Error ->
                    snackbar?.show(UiText.Resource(Res.string.appearance_image_picker_error))
                PickedBackgroundResult.Cancelled -> Unit
            }
        }

    val themeExporter =
        rememberThemeFileExporter { outcome ->
            val msgRes =
                when (outcome) {
                    ThemeFileExportOutcome.Saved ->
                        if (lastExportDroppedImages) {
                            Res.string.appearance_theme_exported_no_image
                        } else {
                            Res.string.appearance_theme_exported
                        }
                    is ThemeFileExportOutcome.Error -> Res.string.appearance_theme_io_error
                    ThemeFileExportOutcome.Cancelled -> null
                }
            msgRes?.let { snackbar?.show(UiText.Resource(it)) }
        }

    val themeImporter =
        rememberThemeFileImporter { outcome ->
            when (outcome) {
                is ThemeFileImportOutcome.Loaded -> viewModel?.importThemeJson(outcome.json)
                is ThemeFileImportOutcome.Error -> {
                    val res =
                        if (outcome.message.contains("2 MB")) {
                            Res.string.appearance_theme_import_too_large
                        } else {
                            Res.string.appearance_theme_io_error
                        }
                    snackbar?.show(UiText.Resource(res))
                }
                ThemeFileImportOutcome.Cancelled -> Unit
            }
        }

    AppearanceEventEffect(
        pendingEvent = uiState.pendingEvent,
        snackbar = snackbar,
        onUndo = { viewModel?.undoLastBackgroundChange() },
        onConsumed = { viewModel?.consumePendingEvent() },
    )

    Box(modifier = modifier.fillMaxSize()) {
        SettingsLivePreviewFrame(
            previewCollapsed = previewCollapsed,
            onToggleCollapsed = { previewCollapsed = !previewCollapsed },
            stickyColumnWidth = 300.dp,
            optionsScrollState = optionsScrollState,
            horizontalPadding = horizontalPadding,
            bottomSpacerHeight = if (uiState.hasUnsavedChanges) 88.dp else 24.dp,
            modifier = Modifier.fillMaxSize(),
            previewContent = {
                AppearanceLivePreview(
                    previewState = previewState,
                    runtimeAccent = runtimeAccent,
                    isDarkTheme = isDarkTheme,
                    isCompact = isCompact,
                    largeBitmap = uiState.largePreviewBitmap ?: uiState.sharedBlurredThumb,
                    sidebarConfig = sidebarConfig,
                    onCropChange = { x, y -> viewModel?.updateImageCrop(x, y, isCompact) },
                    onOpenFullscreen = { showFullscreenDraft = true },
                )
            },
        ) {
            AppearanceOptionsColumn(
                state = state,
                runtimeAccent = runtimeAccent,
                isDarkTheme = isDarkTheme,
                isCompact = isCompact,
                sharedThumbBitmap = uiState.sharedBlurredThumb,
                sidebarConfig = sidebarConfig,
                additionalEntries = additionalEntries,
                platformType = platformType,
                onSelectBackgroundMode = { viewModel?.selectBackgroundMode(it) },
                onHoverPreview = { viewModel?.setHoveredPreview(it) },
                onPickWideImage = {
                    activePickSlot = BackgroundImageSlot.WIDE
                    imagePicker()
                },
                onRemoveWideImage = { viewModel?.removeCustomImage(BackgroundImageSlot.WIDE) },
                onPickCompactImage = {
                    activePickSlot = BackgroundImageSlot.COMPACT
                    imagePicker()
                },
                onRemoveCompactImage = { viewModel?.removeCustomImage(BackgroundImageSlot.COMPACT) },
                onBlurChange = { viewModel?.updateBlurPx(it) },
                onScrimChange = { viewModel?.updateScrimAlpha(it, isCompact) },
                onZoomChange = { viewModel?.updateImageZoom(it, isCompact) },
                onOrbsToggle = { viewModel?.setOrbsOverBackground(it) },
                onGradientColorsChange = { start, end -> viewModel?.setGradientColors(start, end) },
                onSelectAccent = { viewModel?.selectAccentSource(it) },
                onSelectSurfaceStyle = { viewModel?.selectSurfaceStyle(it) },
                onSelectCornerShape = { viewModel?.selectCornerShape(it) },
                onSelectDensity = { viewModel?.selectDensity(it) },
                onSelectMotion = { viewModel?.selectMotion(it) },
                onToggleHomeSection = { type, visible -> viewModel?.toggleHomeSection(type, visible) },
                onMoveHomeSection = { from, to -> viewModel?.moveHomeSection(from, to) },
                onExportTheme = {
                    scope.launch {
                        val exported = viewModel?.prepareThemeExport("melo-theme") ?: return@launch
                        lastExportDroppedImages = exported.droppedImagesDueToSizeCap
                        themeExporter("melo-theme", exported.json)
                    }
                },
                onImportTheme = themeImporter,
                onReset = { viewModel?.resetAppearance() },
            )
        }

        AppearanceFloatingDraftBar(
            visible = uiState.hasUnsavedChanges && !optionsScrollState.isScrollInProgress,
            onPeekApp = { viewModel?.setPeekingApp(true) },
            onDiscard = { viewModel?.discardChanges() },
            onSave = { viewModel?.saveChanges() },
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp, start = 16.dp, end = 16.dp),
        )
    }

    if (showFullscreenDraft) {
        FullscreenAppearanceDraftOverlay(
            draftState = previewState,
            runtimeAccent = runtimeAccent,
            isDarkTheme = isDarkTheme,
            isCompact = isCompact,
            largeBitmap = uiState.largePreviewBitmap ?: uiState.sharedBlurredThumb,
            sidebarConfig = sidebarConfig,
            onDismiss = { showFullscreenDraft = false },
        )
    }
}

@Composable
internal fun AppearanceFloatingDraftBar(
    visible: Boolean,
    onPeekApp: () -> Unit,
    onDiscard: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalAppearanceState.current.isReducedMotion || rememberPrefersReducedMotion()

    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) EnterTransition.None else slideInVertically { it } + fadeIn(),
        exit = if (reduceMotion) ExitTransition.None else slideOutVertically { it } + fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MeloColors.surface2.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MeloColors.borderStrong),
            shadowElevation = 10.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = onPeekApp,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = stringResource(Res.string.appearance_draft_peek),
                        tint = MeloColors.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                TextButton(
                    onClick = onDiscard,
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.appearance_draft_discard),
                        color = MeloColors.textSecondary,
                    )
                }

                Button(
                    onClick = onSave,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.appearance_draft_save))
                }
            }
        }
    }
}

@Composable
internal fun AppearancePeekOverlayBar(
    visible: Boolean = true,
    onReturnToSettings: () -> Unit,
    onDiscard: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalAppearanceState.current.isReducedMotion || rememberPrefersReducedMotion()

    AnimatedVisibility(
        visible = visible,
        enter =
            if (reduceMotion) {
                EnterTransition.None
            } else {
                slideInVertically(
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                ) { it } + fadeIn(tween(220))
            },
        exit =
            if (reduceMotion) {
                ExitTransition.None
            } else {
                slideOutVertically(
                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                ) { it } + fadeOut(tween(180))
            },
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MeloColors.surface2.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            shadowElevation = 12.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = onReturnToSettings,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, MeloColors.borderStrong),
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.appearance_preview_return))
                }

                IconButton(
                    onClick = onDiscard,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.appearance_draft_discard),
                        tint = MeloColors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Button(
                    onClick = onSave,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(Res.string.appearance_draft_save))
                }
            }
        }
    }
}

@Composable
private fun AppearanceEventEffect(
    pendingEvent: AppearanceEvent?,
    snackbar: MeloSnackbarState?,
    onUndo: () -> Unit,
    onConsumed: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val bgLabelMap = BackgroundMode.entries.associateWith { it.uiLabel() }
    val undoLabel = stringResource(Res.string.common_action_undo)

    LaunchedEffect(pendingEvent) {
        val event = pendingEvent ?: return@LaunchedEffect
        when (event) {
            is AppearanceEvent.BackgroundChanged -> {
                val modeName = bgLabelMap[event.mode] ?: event.mode.name
                snackbar?.show(
                    msg = UiText.Resource(Res.string.appearance_bg_changed_snackbar, listOf(modeName)),
                    action = if (event.canUndo) UiText.Dynamic(undoLabel) else null,
                    actionColor = primary,
                    onAction = if (event.canUndo) onUndo else null,
                )
            }
            AppearanceEvent.ChangesSaved ->
                snackbar?.show(
                    msg = UiText.Resource(Res.string.appearance_draft_saved_snackbar),
                    vector = Icons.Default.Check,
                )
            is AppearanceEvent.ThemeImported ->
                snackbar?.show(UiText.Resource(Res.string.appearance_theme_imported, listOf(event.name)))
            is AppearanceEvent.ThemeImportFailed -> {
                val res =
                    when (event.reason) {
                        ThemeImportFailureReason.TOO_LARGE -> Res.string.appearance_theme_import_too_large
                        ThemeImportFailureReason.UNSUPPORTED_VERSION ->
                            Res.string.appearance_theme_import_unsupported_version
                        ThemeImportFailureReason.INVALID_FORMAT -> Res.string.appearance_theme_import_invalid
                    }
                snackbar?.show(UiText.Resource(res))
            }
            AppearanceEvent.ImageImportFailed ->
                snackbar?.show(UiText.Resource(Res.string.appearance_image_import_error))
        }
        onConsumed()
    }
}

@Composable
internal fun AppearanceOptionsColumn(
    state: AppearanceState,
    runtimeAccent: Color?,
    isDarkTheme: Boolean,
    isCompact: Boolean,
    sharedThumbBitmap: ImageBitmap?,
    sidebarConfig: MiniSidebarConfig,
    additionalEntries: List<SettingEntry>,
    platformType: PlatformType,
    onSelectBackgroundMode: (BackgroundMode) -> Unit,
    onHoverPreview: (AppearanceState?) -> Unit,
    onPickWideImage: () -> Unit,
    onRemoveWideImage: () -> Unit,
    onPickCompactImage: () -> Unit,
    onRemoveCompactImage: () -> Unit,
    onBlurChange: (Float) -> Unit,
    onScrimChange: (Float) -> Unit,
    onZoomChange: (Float) -> Unit,
    onOrbsToggle: (Boolean) -> Unit,
    onGradientColorsChange: (Long, Long) -> Unit,
    onSelectAccent: (AccentSource) -> Unit,
    onSelectSurfaceStyle: (SurfaceStyle) -> Unit,
    onSelectCornerShape: (CornerShape) -> Unit,
    onSelectDensity: (UiDensity) -> Unit,
    onSelectMotion: (MotionPreference) -> Unit,
    onToggleHomeSection: (HomeSectionType, Boolean) -> Unit,
    onMoveHomeSection: (Int, Int) -> Unit,
    onExportTheme: () -> Unit,
    onImportTheme: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.appearance_subtitle),
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.heightIn(min = 44.dp),
                border = BorderStroke(1.dp, MeloColors.borderStrong),
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.appearance_reset_action))
            }
        }

        SettingsSection(caption = stringResource(Res.string.appearance_section_background)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(Res.string.appearance_section_background_hint),
                    style = MeloType.labelSmall,
                    color = MeloColors.textMuted,
                )
                BackgroundModeThumbnailGrid(
                    state = state,
                    runtimeAccent = runtimeAccent,
                    isDarkTheme = isDarkTheme,
                    isCompactLayout = isCompact,
                    sharedThumbBitmap = sharedThumbBitmap,
                    sidebarConfig = sidebarConfig,
                    onSelect = onSelectBackgroundMode,
                    onHoverPreview = onHoverPreview,
                )
                if (state.backgroundMode == BackgroundMode.OWN_IMAGE) {
                    OwnImageManagementCard(
                        state = state,
                        onPickWideImage = onPickWideImage,
                        onRemoveWideImage = onRemoveWideImage,
                        onPickCompactImage = onPickCompactImage,
                        onRemoveCompactImage = onRemoveCompactImage,
                    )
                }
                if (state.backgroundMode == BackgroundMode.FIXED_GRADIENT) {
                    FixedGradientSelector(
                        startArgb = state.gradientStartArgb,
                        endArgb = state.gradientEndArgb,
                        onSelectPair = onGradientColorsChange,
                    )
                }
                if (state.backgroundMode != BackgroundMode.DYNAMIC &&
                    state.backgroundMode != BackgroundMode.SOLID_AMOLED
                ) {
                    BackgroundSlidersBlock(
                        state = state,
                        isCompact = isCompact,
                        onBlurChange = onBlurChange,
                        onScrimChange = onScrimChange,
                        onZoomChange = onZoomChange,
                        onOrbsToggle = onOrbsToggle,
                    )
                }
            }
        }

        SettingsSection(caption = stringResource(Res.string.appearance_section_accent)) {
            AccentColorSection(
                accentSource = state.accentSource,
                onSelectAccent = onSelectAccent,
                modifier = Modifier.padding(16.dp),
            )
        }

        SettingsSection(caption = stringResource(Res.string.appearance_section_design)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppearanceSectionHeader(
                    title = stringResource(Res.string.appearance_section_surface),
                    hint = stringResource(Res.string.appearance_section_surface_hint),
                )
                SurfaceStyleThumbnailRow(
                    state = state,
                    runtimeAccent = runtimeAccent,
                    isDarkTheme = isDarkTheme,
                    sharedThumbBitmap = sharedThumbBitmap,
                    sidebarConfig = sidebarConfig,
                    onSelect = onSelectSurfaceStyle,
                    onHoverPreview = onHoverPreview,
                )
            }
            SettingsRowDivider()
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppearanceSectionHeader(
                    title = stringResource(Res.string.appearance_section_shape),
                    hint = stringResource(Res.string.appearance_section_shape_hint),
                )
                CornerShapeThumbnailRow(
                    state = state,
                    runtimeAccent = runtimeAccent,
                    isDarkTheme = isDarkTheme,
                    sharedThumbBitmap = sharedThumbBitmap,
                    sidebarConfig = sidebarConfig,
                    onSelect = onSelectCornerShape,
                    onHoverPreview = onHoverPreview,
                )
            }
            SettingsRowDivider()
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppearanceSectionHeader(
                    title = stringResource(Res.string.appearance_section_density),
                    hint = stringResource(Res.string.appearance_section_density_hint),
                )
                DensityThumbnailRow(
                    state = state,
                    runtimeAccent = runtimeAccent,
                    isDarkTheme = isDarkTheme,
                    sharedThumbBitmap = sharedThumbBitmap,
                    sidebarConfig = sidebarConfig,
                    onSelect = onSelectDensity,
                    onHoverPreview = onHoverPreview,
                )
            }
            SettingsRowDivider()
            MotionPreferenceSection(
                motion = state.motion,
                onSelectMotion = onSelectMotion,
                modifier = Modifier.padding(16.dp),
            )
        }

        HomeSectionsOrderControl(
            sections = state.normalizedHomeSections(),
            onToggleSection = onToggleHomeSection,
            onMoveSection = onMoveHomeSection,
        )

        SettingsSection(caption = stringResource(Res.string.appearance_section_themes)) {
            ThemeImportExportSection(
                onExport = onExportTheme,
                onImport = onImportTheme,
                modifier = Modifier.padding(16.dp),
            )
        }

        val sidebarAndExtra =
            remember(additionalEntries, platformType) {
                additionalEntries.filter { entry ->
                    entry.visible &&
                        (
                            entry.id.startsWith("sidebar_") ||
                                entry.id == "appearance_theme_mode" ||
                                entry.id == "appearance_stats_detail_dynamic_color" ||
                                entry.id == "appearance_rankings_pane_dynamic_color" ||
                                entry.id == "compact_dock_unified"
                        )
                }
            }
        if (sidebarAndExtra.isNotEmpty()) {
            SettingsEntriesSections(entries = sidebarAndExtra)
        }
    }
}
