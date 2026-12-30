@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AccountProfile
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.shortcuts.ShortcutContext
import com.github.adriianh.core.domain.model.update.UpdateState
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.settings_title
import com.github.adriianh.melo.shortcuts.LocalCaptureModeTracker
import com.github.adriianh.melo.shortcuts.PushShortcutContext
import com.github.adriianh.melo.shortcuts.meloModalKeyboardNavigation
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.getPlatform
import com.github.adriianh.melo.util.rememberHasPhysicalKeyboard
import com.github.adriianh.melo.util.rememberMeloWindowSizeClass
import org.jetbrains.compose.resources.stringResource

private val MODAL_DIALOG_MIN_WIDTH = 600.dp
private val MODAL_DIALOG_MIN_HEIGHT = 480.dp
private val MODAL_DIALOG_MAX_HEIGHT = 680.dp

@Composable
internal fun SettingsModal(
    settings: Settings,
    isLoggedIn: Boolean,
    profiles: List<AccountProfile>,
    activePageId: String?,
    isLoadingProfiles: Boolean,
    isSwitchingProfile: Boolean,
    profilesError: UiText?,
    actions: SettingsActions,
    onDismiss: () -> Unit,
    visible: Boolean = true,
    initialCategory: SettingsCategory? = null,
    highlightedSettingId: String? = null,
) {
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val windowWidth = with(density) { windowInfo.containerSize.width.toDp() }
    val windowHeight = with(density) { windowInfo.containerSize.height.toDp() }
    val isExpandedDialog = windowWidth >= MODAL_DIALOG_MIN_WIDTH && windowHeight >= MODAL_DIALOG_MIN_HEIGHT
    PushShortcutContext(ShortcutContext.DIALOG_SHEET, enabled = visible)
    val platform = remember { getPlatform() }
    val sizeClass = rememberMeloWindowSizeClass()
    val hasPhysicalKeyboard = rememberHasPhysicalKeyboard()
    val firstCategory =
        remember(platform.type, sizeClass.isCompact, hasPhysicalKeyboard) {
            SettingsCategory
                .visibleFor(
                    platformType = platform.type,
                    isCompact = sizeClass.isCompact,
                    hasPhysicalKeyboard = hasPhysicalKeyboard,
                ).firstOrNull()
        }

    var selectedCategoryName by rememberSaveable {
        mutableStateOf(
            initialCategory?.name ?: if (isExpandedDialog) firstCategory?.name else null,
        )
    }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isCompactSearchOpen by rememberSaveable { mutableStateOf(false) }

    if (isExpandedDialog) {
        val dialogHeight = minOf(windowHeight * 0.85f, MODAL_DIALOG_MAX_HEIGHT)
        SettingsDialog(
            settings = settings,
            isLoggedIn = isLoggedIn,
            profiles = profiles,
            activePageId = activePageId,
            isLoadingProfiles = isLoadingProfiles,
            isSwitchingProfile = isSwitchingProfile,
            profilesError = profilesError,
            actions = actions,
            onDismiss = onDismiss,
            visible = visible,
            dialogHeight = dialogHeight,
            initialCategory = initialCategory,
            selectedCategoryName = selectedCategoryName,
            onSelectedCategoryChange = { selectedCategoryName = it },
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            isCompactSearchOpen = isCompactSearchOpen,
            onCompactSearchOpenChange = { isCompactSearchOpen = it },
            highlightedSettingId = highlightedSettingId,
        )
    } else {
        SettingsFullScreenSurface(
            settings = settings,
            isLoggedIn = isLoggedIn,
            profiles = profiles,
            activePageId = activePageId,
            isLoadingProfiles = isLoadingProfiles,
            isSwitchingProfile = isSwitchingProfile,
            profilesError = profilesError,
            actions = actions,
            onDismiss = onDismiss,
            visible = visible,
            initialCategory = initialCategory,
            selectedCategoryName = selectedCategoryName,
            onSelectedCategoryChange = { selectedCategoryName = it },
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            isCompactSearchOpen = isCompactSearchOpen,
            onCompactSearchOpenChange = { isCompactSearchOpen = it },
            highlightedSettingId = highlightedSettingId,
        )
    }
}

@Composable
internal fun SettingsFullScreenSurface(
    settings: Settings,
    isLoggedIn: Boolean,
    profiles: List<AccountProfile>,
    activePageId: String?,
    isLoadingProfiles: Boolean,
    isSwitchingProfile: Boolean,
    profilesError: UiText?,
    actions: SettingsActions,
    onDismiss: () -> Unit,
    visible: Boolean = true,
    initialCategory: SettingsCategory? = null,
    selectedCategoryName: String? = null,
    onSelectedCategoryChange: ((String?) -> Unit)? = null,
    searchQuery: String? = null,
    onSearchQueryChange: ((String) -> Unit)? = null,
    isCompactSearchOpen: Boolean? = null,
    onCompactSearchOpenChange: ((Boolean) -> Unit)? = null,
    updateState: UpdateState? = null,
    highlightedSettingId: String? = null,
) {
    val settingsTitle = stringResource(Res.string.settings_title)
    val reduceMotion = LocalAppearanceState.current.isReducedMotion || rememberPrefersReducedMotion()
    AnimatedVisibility(
        visible = visible,
        enter =
            if (reduceMotion) {
                EnterTransition.None
            } else {
                slideInVertically(
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                ) { it / 6 } + fadeIn(tween(220))
            },
        exit =
            if (reduceMotion) {
                ExitTransition.None
            } else {
                slideOutVertically(
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                ) { it / 6 } + fadeOut(tween(180))
            },
        modifier = Modifier.fillMaxSize(),
    ) {
        Surface(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(MeloColors.surface1)
                    .meloModalKeyboardNavigation()
                    .pointerInput(Unit) {}
                    .semantics { paneTitle = settingsTitle },
            color = MeloColors.surface1,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding(),
            ) {
                SettingsContent(
                    settings = settings,
                    isLoggedIn = isLoggedIn,
                    profiles = profiles,
                    activePageId = activePageId,
                    isLoadingProfiles = isLoadingProfiles,
                    isSwitchingProfile = isSwitchingProfile,
                    profilesError = profilesError,
                    actions = actions,
                    modifier = Modifier.fillMaxSize(),
                    initialCategory = initialCategory,
                    selectedCategoryName = selectedCategoryName,
                    onSelectedCategoryChange = onSelectedCategoryChange,
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    isCompactSearchOpen = isCompactSearchOpen,
                    onCompactSearchOpenChange = onCompactSearchOpenChange,
                    onClose = onDismiss,
                    updateState = updateState,
                    highlightedSettingId = highlightedSettingId,
                )
            }
        }
    }
}

@Composable
internal fun SettingsDialog(
    settings: Settings,
    isLoggedIn: Boolean,
    profiles: List<AccountProfile>,
    activePageId: String?,
    isLoadingProfiles: Boolean,
    isSwitchingProfile: Boolean,
    profilesError: UiText?,
    actions: SettingsActions,
    onDismiss: () -> Unit,
    visible: Boolean = true,
    dialogHeight: Dp = MODAL_DIALOG_MAX_HEIGHT,
    initialCategory: SettingsCategory? = null,
    selectedCategoryName: String? = null,
    onSelectedCategoryChange: ((String?) -> Unit)? = null,
    searchQuery: String? = null,
    onSearchQueryChange: ((String) -> Unit)? = null,
    isCompactSearchOpen: Boolean? = null,
    onCompactSearchOpenChange: ((Boolean) -> Unit)? = null,
    highlightedSettingId: String? = null,
) {
    val reduceMotion = LocalAppearanceState.current.isReducedMotion || rememberPrefersReducedMotion()
    val captureModeTracker = LocalCaptureModeTracker.current
    val dismissAction = {
        if (!searchQuery.isNullOrEmpty() && onSearchQueryChange != null) {
            onSearchQueryChange("")
        } else {
            onDismiss()
        }
    }
    val focusRequester = remember { FocusRequester() }
    var wasCapturing by remember { mutableStateOf(false) }

    LaunchedEffect(captureModeTracker.isCapturing) {
        if (wasCapturing && !captureModeTracker.isCapturing) {
            // Ensure focus stays inside the Settings dialog after a capture row unmounts.
            runCatching { focusRequester.requestFocus() }
        }
        wasCapturing = captureModeTracker.isCapturing
    }

    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(220, easing = FastOutSlowInEasing)),
        exit = if (reduceMotion) ExitTransition.None else fadeOut(tween(200, easing = FastOutSlowInEasing)),
        modifier = Modifier.fillMaxSize(),
    ) {
        LaunchedEffect(visible) {
            if (visible) {
                withFrameNanos { }
                runCatching { focusRequester.requestFocus() }
            }
        }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .pointerInput(dismissAction) {
                        detectTapGestures { dismissAction() }
                    },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier
                        .animateEnterExit(
                            enter =
                                if (reduceMotion) {
                                    EnterTransition.None
                                } else {
                                    scaleIn(
                                        initialScale = 0.95f,
                                        animationSpec = tween(240, easing = FastOutSlowInEasing),
                                    )
                                },
                            exit =
                                if (reduceMotion) {
                                    ExitTransition.None
                                } else {
                                    scaleOut(
                                        targetScale = 0.95f,
                                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                                    )
                                },
                        ).pointerInput(Unit) {
                            detectTapGestures { }
                        },
            ) {
                SettingsDialogSurface(
                    settings = settings,
                    isLoggedIn = isLoggedIn,
                    profiles = profiles,
                    activePageId = activePageId,
                    isLoadingProfiles = isLoadingProfiles,
                    isSwitchingProfile = isSwitchingProfile,
                    profilesError = profilesError,
                    actions = actions,
                    onDismiss = onDismiss,
                    dialogHeight = dialogHeight,
                    initialCategory = initialCategory,
                    selectedCategoryName = selectedCategoryName,
                    onSelectedCategoryChange = onSelectedCategoryChange,
                    searchQuery = searchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    isCompactSearchOpen = isCompactSearchOpen,
                    onCompactSearchOpenChange = onCompactSearchOpenChange,
                    highlightedSettingId = highlightedSettingId,
                    surfaceFocusRequester = focusRequester,
                )
            }
        }
    }
}

@Composable
internal fun SettingsDialogSurface(
    settings: Settings,
    isLoggedIn: Boolean,
    profiles: List<AccountProfile>,
    activePageId: String?,
    isLoadingProfiles: Boolean,
    isSwitchingProfile: Boolean,
    profilesError: UiText?,
    actions: SettingsActions,
    onDismiss: () -> Unit,
    dialogHeight: Dp = MODAL_DIALOG_MAX_HEIGHT,
    initialCategory: SettingsCategory? = null,
    selectedCategoryName: String? = null,
    onSelectedCategoryChange: ((String?) -> Unit)? = null,
    searchQuery: String? = null,
    onSearchQueryChange: ((String) -> Unit)? = null,
    isCompactSearchOpen: Boolean? = null,
    onCompactSearchOpenChange: ((Boolean) -> Unit)? = null,
    updateState: UpdateState? = null,
    highlightedSettingId: String? = null,
    surfaceFocusRequester: FocusRequester? = null,
) {
    val dialogShape = RoundedCornerShape(24.dp)
    val captureModeTracker = LocalCaptureModeTracker.current
    Surface(
        modifier =
            Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 980.dp)
                .height(dialogHeight)
                .clip(dialogShape)
                .meloModalKeyboardNavigation()
                .onPreviewKeyEvent { event ->
                    if (captureModeTracker.isCapturing) {
                        false
                    } else if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        if (!searchQuery.isNullOrEmpty() && onSearchQueryChange != null) {
                            onSearchQueryChange("")
                            true
                        } else {
                            onDismiss()
                            true
                        }
                    } else {
                        false
                    }
                }.then(
                    if (surfaceFocusRequester != null) {
                        Modifier.focusRequester(surfaceFocusRequester).focusable()
                    } else {
                        Modifier
                    },
                ).semantics { paneTitle = "Ajustes" },
        shape = dialogShape,
        color = MeloColors.modalSurface,
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.modalBorder),
    ) {
        SettingsContent(
            settings = settings,
            isLoggedIn = isLoggedIn,
            profiles = profiles,
            activePageId = activePageId,
            isLoadingProfiles = isLoadingProfiles,
            isSwitchingProfile = isSwitchingProfile,
            profilesError = profilesError,
            actions = actions,
            modifier = Modifier.fillMaxSize(),
            initialCategory = initialCategory,
            selectedCategoryName = selectedCategoryName,
            onSelectedCategoryChange = onSelectedCategoryChange,
            searchQuery = searchQuery,
            onSearchQueryChange = onSearchQueryChange,
            isCompactSearchOpen = isCompactSearchOpen,
            onCompactSearchOpenChange = onCompactSearchOpenChange,
            onClose = onDismiss,
            updateState = updateState,
            highlightedSettingId = highlightedSettingId,
        )
    }
}
