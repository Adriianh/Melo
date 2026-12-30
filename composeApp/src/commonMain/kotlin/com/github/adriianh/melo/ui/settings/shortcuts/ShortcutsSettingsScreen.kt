@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.shortcuts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.shortcuts.ShortcutCategory
import com.github.adriianh.core.domain.shortcuts.ActionRegistry
import com.github.adriianh.core.domain.shortcuts.KeymapResolver
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_undo
import com.github.adriianh.melo.resources.shortcuts_conflict_moved_snackbar
import com.github.adriianh.melo.resources.shortcuts_empty_search
import com.github.adriianh.melo.resources.shortcuts_export_error
import com.github.adriianh.melo.resources.shortcuts_export_success
import com.github.adriianh.melo.resources.shortcuts_import_applied_snackbar
import com.github.adriianh.melo.resources.shortcuts_import_invalid
import com.github.adriianh.melo.resources.shortcuts_reset_all_confirm
import com.github.adriianh.melo.resources.shortcuts_reset_all_message
import com.github.adriianh.melo.resources.shortcuts_reset_all_title
import com.github.adriianh.melo.shortcuts.ActionStrings
import com.github.adriianh.melo.shortcuts.KeyLabelFormatter
import com.github.adriianh.melo.shortcuts.LocalCaptureModeTracker
import com.github.adriianh.melo.shortcuts.rememberKeyLabels
import com.github.adriianh.melo.ui.components.feedback.LocalMeloSnackbar
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.settings.SettingsConfirmDialog
import com.github.adriianh.melo.ui.settings.foldForSearch
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.ThemeFileExportOutcome
import com.github.adriianh.melo.util.ThemeFileImportOutcome
import com.github.adriianh.melo.util.currentDesktopOs
import com.github.adriianh.melo.util.isMacOsPlatform
import com.github.adriianh.melo.util.rememberHasPhysicalKeyboard
import com.github.adriianh.melo.util.rememberThemeFileExporter
import com.github.adriianh.melo.util.rememberThemeFileImporter
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun ShortcutsSettingsScreen(
    platformType: PlatformType,
    isCompactLayout: Boolean,
    horizontalPadding: Dp = 20.dp,
    highlightedActionId: String? = null,
    onRequestExport: (() -> Unit)? = null,
    onRequestImport: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: ShortcutsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val captureModeTracker = LocalCaptureModeTracker.current
    val snackbar = LocalMeloSnackbar.current
    val accent = MaterialTheme.colorScheme.primary
    val isMacOs = remember { isMacOsPlatform() }
    val desktopOs = remember { currentDesktopOs() }
    val keyLabels = rememberKeyLabels()
    val hasPhysicalKeyboard = rememberHasPhysicalKeyboard()

    val fileExporter =
        rememberThemeFileExporter { outcome ->
            when (outcome) {
                ThemeFileExportOutcome.Saved ->
                    snackbar.show(msg = UiText.Resource(Res.string.shortcuts_export_success))
                is ThemeFileExportOutcome.Error ->
                    snackbar.show(msg = UiText.Resource(Res.string.shortcuts_export_error))
                ThemeFileExportOutcome.Cancelled -> Unit
            }
        }
    val fileImporter =
        rememberThemeFileImporter { outcome ->
            when (outcome) {
                is ThemeFileImportOutcome.Loaded -> viewModel.prepareImport(outcome.json, desktopOs)
                is ThemeFileImportOutcome.Error ->
                    snackbar.show(msg = UiText.Resource(Res.string.shortcuts_import_invalid))
                ThemeFileImportOutcome.Cancelled -> Unit
            }
        }
    val resolvedExport = onRequestExport ?: { fileExporter("melo-keybinds.json", viewModel.exportKeybindsJson()) }
    val resolvedImport = onRequestImport ?: { fileImporter() }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ShortcutCategory?>(null) }
    var captureState by remember { mutableStateOf<CaptureState>(CaptureState.Idle) }
    var lastCapturedActionId by remember { mutableStateOf<String?>(null) }
    var showResetAllConfirm by remember { mutableStateOf(false) }
    val rowFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }

    val isCaptureActive = captureState != CaptureState.Idle
    DisposableEffect(captureModeTracker, isCaptureActive) {
        captureModeTracker.isCapturing = isCaptureActive
        onDispose { captureModeTracker.isCapturing = false }
    }

    // When capture ends (applied, cleared, or cancelled via Esc), restore focus back to the edited row
    // so keyboard navigation and Esc-to-close-Settings continue working immediately.
    LaunchedEffect(captureState) {
        val activeId = captureState.activeActionIdOrNull()
        if (activeId != null) {
            lastCapturedActionId = activeId
        } else if (lastCapturedActionId != null && !isCompactLayout) {
            val targetId = lastCapturedActionId
            lastCapturedActionId = null
            targetId?.let { id -> runCatching { rowFocusRequesters[id]?.requestFocus() } }
        }
    }

    LaunchedEffect(highlightedActionId) {
        if (highlightedActionId != null) {
            selectedCategory = null
            searchQuery = ""
            runCatching { rowFocusRequesters[highlightedActionId]?.requestFocus() }
        }
    }

    LaunchedEffect(hasPhysicalKeyboard) {
        if (!hasPhysicalKeyboard && captureState != CaptureState.Idle) {
            captureState = CaptureState.Idle
        }
    }

    LaunchedEffect(uiState.pendingEvent) {
        when (val event = uiState.pendingEvent) {
            is ShortcutsUiEvent.ConflictMoved -> {
                val fromName = getString(ActionStrings.resourcesFor(event.fromActionId).title)
                val toName = getString(ActionStrings.resourcesFor(event.toActionId).title)
                snackbar.show(
                    msg = UiText.Resource(Res.string.shortcuts_conflict_moved_snackbar, listOf(fromName, toName)),
                    action = UiText.Resource(Res.string.common_action_undo),
                    actionColor = accent,
                    onAction = { viewModel.undoLastConflictMove() },
                )
                viewModel.consumeEvent()
            }
            is ShortcutsUiEvent.ImportApplied -> {
                snackbar.show(
                    msg = UiText.Resource(Res.string.shortcuts_import_applied_snackbar, listOf(event.count)),
                )
                viewModel.consumeEvent()
            }
            ShortcutsUiEvent.ImportInvalid -> {
                snackbar.show(msg = UiText.Resource(Res.string.shortcuts_import_invalid))
                viewModel.consumeEvent()
            }
            null -> Unit
        }
    }

    fun applyEffect(effect: CaptureEffect) {
        when (effect) {
            CaptureEffect.None -> Unit
            is CaptureEffect.ApplyBinding ->
                viewModel.assignBinding(effect.actionId, effect.slotIndex, effect.binding)
            is CaptureEffect.ClearSlot ->
                viewModel.clearBinding(effect.actionId, effect.slotIndex)
            is CaptureEffect.ReplaceConflict ->
                viewModel.replaceConflict(
                    actionId = effect.actionId,
                    slotIndex = effect.slotIndex,
                    binding = effect.binding,
                    conflictingActionId = effect.conflictingActionId,
                )
        }
    }

    fun handleCaptureKeyEvent(event: KeyEvent): Boolean {
        val transition =
            processCaptureKeyEvent(
                event = event,
                state = captureState,
                resolvedKeymap = uiState.resolvedKeymap,
                isMacOs = isMacOs,
                os = desktopOs,
            )
        captureState = transition.nextState
        applyEffect(transition.effect)
        return transition.consumed
    }

    val visibleActions =
        remember(platformType) {
            ActionRegistry.actions.filter { action ->
                !action.gestureOnly && (platformType == PlatformType.DESKTOP || !action.desktopOnly)
            }
        }

    val resolvedTitles =
        visibleActions.associate { action ->
            val res = ActionStrings.resourcesFor(action.id)
            action.id to (stringResource(res.title) to stringResource(res.description))
        }

    val filteredActions =
        remember(visibleActions, selectedCategory, searchQuery, resolvedTitles, uiState.resolvedKeymap, keyLabels) {
            val foldedQuery = foldForSearch(searchQuery.trim())
            visibleActions.filter { action ->
                val matchesCategory = selectedCategory == null || action.category == selectedCategory
                if (!matchesCategory) {
                    false
                } else if (foldedQuery.isEmpty()) {
                    true
                } else {
                    val (title, desc) = resolvedTitles[action.id] ?: ("" to "")
                    val bindingsText =
                        uiState.resolvedKeymap[action.id]
                            .orEmpty()
                            .joinToString(" ") { KeyLabelFormatter.searchableText(it, isMacOs, keyLabels) }
                    foldForSearch("$title $desc $bindingsText").contains(foldedQuery)
                }
            }
        }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (isCompactLayout && platformType == PlatformType.ANDROID) {
            AndroidPhysicalKeyboardBanner(connected = hasPhysicalKeyboard)
        } else {
            ShortcutsDesktopHeader(
                onImport = resolvedImport,
                onExport = resolvedExport,
                onResetAll = { showResetAllConfirm = true },
            )
        }

        ShortcutsSearchAndFilterBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            selectedCategory = selectedCategory,
            onSelectCategory = { selectedCategory = it },
            isCompactLayout = isCompactLayout,
        )

        if (filteredActions.isEmpty()) {
            Text(
                text = stringResource(Res.string.shortcuts_empty_search, searchQuery),
                style = MeloType.body,
                color = MeloColors.textSecondary,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        } else {
            val grouped =
                ShortcutCategory.entries.mapNotNull { category ->
                    val items = filteredActions.filter { it.category == category }
                    if (items.isEmpty()) null else category to items
                }

            grouped.forEach { (category, items) ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(ActionStrings.categoryTitle(category)).uppercase(),
                        style = MeloType.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = MeloColors.textMuted,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                    )
                    if (isCompactLayout) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items.forEach { action ->
                                val (title, _) = resolvedTitles[action.id] ?: (action.id to "")
                                val bindings = uiState.resolvedKeymap[action.id].orEmpty()
                                val isCustom = KeymapResolver.isCustomized(action.id, uiState.overrides)
                                CompactShortcutCard(
                                    actionId = action.id,
                                    title = title,
                                    bindings = bindings,
                                    isCustomized = isCustom,
                                    isMacOs = isMacOs,
                                    keyLabels = keyLabels,
                                    onEdit = {
                                        if (hasPhysicalKeyboard) {
                                            captureState = ShortcutCaptureStateMachine.startCapture(action.id, 0)
                                        }
                                    },
                                )
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MeloColors.surface1.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MeloColors.border),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                items.forEachIndexed { index, action ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            color = MeloColors.border.copy(alpha = 0.55f),
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                        )
                                    }
                                    val (title, description) = resolvedTitles[action.id] ?: (action.id to "")
                                    val bindings = uiState.resolvedKeymap[action.id].orEmpty()
                                    val isCustom = KeymapResolver.isCustomized(action.id, uiState.overrides)
                                    val requester =
                                        remember(action.id) {
                                            rowFocusRequesters.getOrPut(action.id) { FocusRequester() }
                                        }
                                    DesktopShortcutRow(
                                        action = action,
                                        title = title,
                                        description = description,
                                        bindings = bindings,
                                        isCustomized = isCustom,
                                        isHighlighted = highlightedActionId == action.id,
                                        rowFocusRequester = requester,
                                        captureState = captureState.forAction(action.id),
                                        isMacOs = isMacOs,
                                        keyLabels = keyLabels,
                                        onStartCapture = { slot ->
                                            captureState = ShortcutCaptureStateMachine.startCapture(action.id, slot)
                                        },
                                        onReset = { viewModel.resetAction(action.id) },
                                        onCaptureKeyEvent = ::handleCaptureKeyEvent,
                                        onConfirmReplace = {
                                            val transition = ShortcutCaptureStateMachine.confirmReplace(captureState)
                                            captureState = transition.nextState
                                            applyEffect(transition.effect)
                                        },
                                        onCancelCapture = { captureState = CaptureState.Idle },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Phase-2 Wayland global-shortcuts note (hidden in v1 per spec).
        WaylandGlobalShortcutsNoteCard(visible = false)

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (isCompactLayout && captureState != CaptureState.Idle) {
        val activeActionId = captureState.activeActionIdOrNull()
        if (activeActionId != null) {
            val activeTitle = resolvedTitles[activeActionId]?.first ?: activeActionId
            ShortcutCaptureBottomSheet(
                captureState = captureState,
                actionTitle = activeTitle,
                isMacOs = isMacOs,
                keyLabels = keyLabels,
                onKeyEvent = ::handleCaptureKeyEvent,
                onRemove = {
                    val slot = captureState.activeSlotIndexOrNull() ?: 0
                    viewModel.clearBinding(activeActionId, slot)
                    captureState = CaptureState.Idle
                },
                onConfirmReplace = {
                    val transition = ShortcutCaptureStateMachine.confirmReplace(captureState)
                    captureState = transition.nextState
                    applyEffect(transition.effect)
                },
                onDismiss = { captureState = CaptureState.Idle },
            )
        }
    }

    uiState.pendingImportPreview?.let { preview ->
        KeybindImportSummaryDialog(
            preview = preview,
            onConfirm = { viewModel.confirmImport() },
            onDismiss = { viewModel.dismissImportPreview() },
        )
    }

    if (showResetAllConfirm) {
        SettingsConfirmDialog(
            title = stringResource(Res.string.shortcuts_reset_all_title),
            message = stringResource(Res.string.shortcuts_reset_all_message),
            confirmText = stringResource(Res.string.shortcuts_reset_all_confirm),
            icon = Icons.Default.RestartAlt,
            onConfirm = {
                showResetAllConfirm = false
                captureState = CaptureState.Idle
                viewModel.resetAllShortcuts()
            },
            onDismiss = { showResetAllConfirm = false },
        )
    }
}

private fun CaptureState.forAction(id: String): CaptureState? = takeIf { activeActionIdOrNull() == id }

private fun CaptureState.activeActionIdOrNull(): String? =
    when (this) {
        CaptureState.Idle -> null
        is CaptureState.Capturing -> actionId
        is CaptureState.Conflict -> actionId
        is CaptureState.Reserved -> actionId
    }

private fun CaptureState.activeSlotIndexOrNull(): Int? =
    when (this) {
        CaptureState.Idle -> null
        is CaptureState.Capturing -> slotIndex
        is CaptureState.Conflict -> slotIndex
        is CaptureState.Reserved -> slotIndex
    }
