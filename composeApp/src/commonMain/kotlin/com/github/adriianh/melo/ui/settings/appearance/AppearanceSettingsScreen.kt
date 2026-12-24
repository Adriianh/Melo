@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.BackgroundMode
import com.github.adriianh.core.domain.model.CornerShape
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.core.domain.model.UiDensity
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.appearance_bg_changed_snackbar
import com.github.adriianh.melo.resources.appearance_image_import_error
import com.github.adriianh.melo.resources.appearance_image_picker_error
import com.github.adriianh.melo.resources.appearance_reset_action
import com.github.adriianh.melo.resources.appearance_section_background
import com.github.adriianh.melo.resources.appearance_section_background_hint
import com.github.adriianh.melo.resources.appearance_section_density
import com.github.adriianh.melo.resources.appearance_section_density_hint
import com.github.adriianh.melo.resources.appearance_section_shape
import com.github.adriianh.melo.resources.appearance_section_shape_hint
import com.github.adriianh.melo.resources.appearance_section_surface
import com.github.adriianh.melo.resources.appearance_section_surface_hint
import com.github.adriianh.melo.resources.appearance_subtitle
import com.github.adriianh.melo.resources.appearance_theme_exported
import com.github.adriianh.melo.resources.appearance_theme_exported_no_image
import com.github.adriianh.melo.resources.appearance_theme_import_invalid
import com.github.adriianh.melo.resources.appearance_theme_import_too_large
import com.github.adriianh.melo.resources.appearance_theme_import_unsupported_version
import com.github.adriianh.melo.resources.appearance_theme_imported
import com.github.adriianh.melo.resources.appearance_theme_io_error
import com.github.adriianh.melo.resources.common_action_undo
import com.github.adriianh.melo.ui.components.feedback.LocalMeloSnackbar
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingsEntriesSections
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
    viewModel: AppearanceViewModel? = koinViewModel(),
) {
    val fallbackState = remember(settings) { AppearanceUiState(appearance = settings.resolvedAppearance()) }
    val uiState = viewModel?.uiState?.collectAsState()?.value ?: fallbackState
    val state = uiState.appearance
    val scope = rememberCoroutineScope()
    val snackbar = if (viewModel != null) LocalMeloSnackbar.current else null
    val isCompact = rememberMeloWindowSizeClass().isCompact

    var activePickSlot by remember { mutableStateOf(BackgroundImageSlot.WIDE) }
    var lastExportDroppedImages by remember { mutableStateOf(false) }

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

    AppearanceOptionsColumn(
        state = state,
        isCompact = isCompact,
        additionalEntries = additionalEntries,
        platformType = platformType,
        onSelectBackgroundMode = { viewModel?.selectBackgroundMode(it) },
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
        modifier = modifier,
    )
}

@Composable
private fun AppearanceEventEffect(
    pendingEvent: AppearanceEvent?,
    snackbar: com.github.adriianh.melo.ui.components.feedback.MeloSnackbarState?,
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
    isCompact: Boolean,
    additionalEntries: List<SettingEntry>,
    platformType: PlatformType,
    onSelectBackgroundMode: (BackgroundMode) -> Unit,
    onPickWideImage: () -> Unit,
    onRemoveWideImage: () -> Unit,
    onPickCompactImage: () -> Unit,
    onRemoveCompactImage: () -> Unit,
    onBlurChange: (Float) -> Unit,
    onScrimChange: (Float) -> Unit,
    onZoomChange: (Float) -> Unit,
    onOrbsToggle: (Boolean) -> Unit,
    onGradientColorsChange: (Long, Long) -> Unit,
    onSelectAccent: (com.github.adriianh.core.domain.model.AccentSource) -> Unit,
    onSelectSurfaceStyle: (SurfaceStyle) -> Unit,
    onSelectCornerShape: (CornerShape) -> Unit,
    onSelectDensity: (UiDensity) -> Unit,
    onSelectMotion: (com.github.adriianh.core.domain.model.MotionPreference) -> Unit,
    onToggleHomeSection: (com.github.adriianh.core.domain.model.HomeSectionType, Boolean) -> Unit,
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

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppearanceSectionHeader(
                title = stringResource(Res.string.appearance_section_background),
                hint = stringResource(Res.string.appearance_section_background_hint),
            )
            SimpleOptionChipGroup(
                options = BackgroundMode.entries,
                selected = state.backgroundMode,
                label = { it.uiLabel() },
                onSelect = onSelectBackgroundMode,
            )
        }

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

        if (state.backgroundMode != BackgroundMode.DYNAMIC && state.backgroundMode != BackgroundMode.SOLID_AMOLED) {
            BackgroundSlidersBlock(
                state = state,
                isCompact = isCompact,
                onBlurChange = onBlurChange,
                onScrimChange = onScrimChange,
                onZoomChange = onZoomChange,
                onOrbsToggle = onOrbsToggle,
            )
            LegibilityContrastBadge(contrastRatio = state.currentContrastRatio(isCompact))
        }

        AccentColorSection(
            accentSource = state.accentSource,
            onSelectAccent = onSelectAccent,
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppearanceSectionHeader(
                title = stringResource(Res.string.appearance_section_surface),
                hint = stringResource(Res.string.appearance_section_surface_hint),
            )
            SimpleOptionChipGroup(
                options = SurfaceStyle.entries,
                selected = state.surfaceStyle,
                label = { it.uiLabel() },
                onSelect = onSelectSurfaceStyle,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppearanceSectionHeader(
                title = stringResource(Res.string.appearance_section_shape),
                hint = stringResource(Res.string.appearance_section_shape_hint),
            )
            SimpleOptionChipGroup(
                options = CornerShape.entries,
                selected = state.cornerShape,
                label = { "${it.uiLabel()} · ${it.cardRadiusDp} dp" },
                onSelect = onSelectCornerShape,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppearanceSectionHeader(
                title = stringResource(Res.string.appearance_section_density),
                hint = stringResource(Res.string.appearance_section_density_hint),
            )
            SimpleOptionChipGroup(
                options = UiDensity.entries,
                selected = state.density,
                label = { it.uiLabel() },
                onSelect = onSelectDensity,
            )
        }

        MotionPreferenceSection(
            motion = state.motion,
            onSelectMotion = onSelectMotion,
        )

        HomeSectionsOrderControl(
            sections = state.normalizedHomeSections(),
            onToggleSection = onToggleHomeSection,
            onMoveSection = onMoveHomeSection,
        )

        ThemeImportExportSection(
            onExport = onExportTheme,
            onImport = onImportTheme,
        )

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> SimpleOptionChipGroup(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().selectableGroup(),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val text = label(option)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) primary.copy(alpha = 0.16f) else MeloColors.surface2.copy(alpha = 0.6f),
                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) primary else MeloColors.border),
                modifier =
                    Modifier
                        .heightIn(min = 44.dp)
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelect(option) },
                        ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = text,
                        style = MeloType.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) primary else MeloColors.textPrimary,
                    )
                }
            }
        }
    }
}
