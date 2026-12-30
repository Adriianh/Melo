@file:Suppress("FunctionNaming", "LongMethod", "LongParameterList", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.shortcuts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.ShortcutCategory
import com.github.adriianh.core.domain.model.shortcuts.ShortcutContext
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.core.domain.shortcuts.ActionRegistry
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_close
import com.github.adriianh.melo.resources.shortcuts_help_customize
import com.github.adriianh.melo.resources.shortcuts_help_footer
import com.github.adriianh.melo.resources.shortcuts_help_nav_hint
import com.github.adriianh.melo.resources.shortcuts_screen_title
import com.github.adriianh.melo.shortcuts.ActionIcons
import com.github.adriianh.melo.shortcuts.ActionStrings
import com.github.adriianh.melo.shortcuts.KeyLabelFormatter
import com.github.adriianh.melo.shortcuts.KeyLabels
import com.github.adriianh.melo.shortcuts.LocalKeymap
import com.github.adriianh.melo.shortcuts.PushShortcutContext
import com.github.adriianh.melo.shortcuts.meloModalKeyboardNavigation
import com.github.adriianh.melo.shortcuts.rememberKeyLabels
import com.github.adriianh.melo.ui.components.meloFocusRing
import com.github.adriianh.melo.ui.settings.shortcuts.KeyCapSequence
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.getPlatform
import com.github.adriianh.melo.util.isMacOsPlatform
import com.github.adriianh.melo.util.rememberHasPhysicalKeyboard
import org.jetbrains.compose.resources.stringResource

private val HELP_DIALOG_MAX_WIDTH = 1120.dp
private val HELP_DIALOG_MAX_HEIGHT = 780.dp
private val HELP_DIALOG_RADIUS = 20.dp
private val THREE_COLUMN_BREAKPOINT = 840.dp

private val COL1_CATEGORIES = listOf(ShortcutCategory.PLAYBACK)
private val COL2_CATEGORIES = listOf(ShortcutCategory.NAVIGATION, ShortcutCategory.LIBRARY)
private val COL3_CATEGORIES = listOf(ShortcutCategory.QUEUE, ShortcutCategory.WINDOW)

private val TWO_COL_LEFT = listOf(ShortcutCategory.PLAYBACK, ShortcutCategory.QUEUE)
private val TWO_COL_RIGHT = listOf(ShortcutCategory.NAVIGATION, ShortcutCategory.WINDOW, ShortcutCategory.LIBRARY)

@Composable
fun ShortcutsHelpSheet(
    isCompact: Boolean,
    onCustomize: () -> Unit,
    onDismiss: () -> Unit,
) {
    val keymap = LocalKeymap.current
    val isMacOs = remember { isMacOsPlatform() }
    val keyLabels = rememberKeyLabels()
    val platform = remember { getPlatform() }
    val hasPhysicalKeyboard = rememberHasPhysicalKeyboard()
    val canCustomize = platform.type != PlatformType.IOS && (!isCompact || hasPhysicalKeyboard)
    val rootFocusRequester = remember { FocusRequester() }

    PushShortcutContext(ShortcutContext.DIALOG_SHEET)

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { rootFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = true,
            ),
    ) {
        ShortcutsHelpSheetBody(
            keymap = keymap,
            isCompact = isCompact,
            isMacOs = isMacOs,
            keyLabels = keyLabels,
            canCustomize = canCustomize,
            onCustomize = {
                onDismiss()
                onCustomize()
            },
            onDismiss = onDismiss,
            modifier =
                Modifier
                    .padding(horizontal = 20.dp, vertical = 20.dp)
                    .meloModalKeyboardNavigation()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) {
                            onDismiss()
                            true
                        } else {
                            false
                        }
                    }.focusRequester(rootFocusRequester)
                    .focusable(),
        )
    }
}

@Composable
internal fun ShortcutsHelpSheetBody(
    keymap: Map<String, List<KeyBinding>>,
    isCompact: Boolean,
    isMacOs: Boolean,
    keyLabels: KeyLabels,
    canCustomize: Boolean,
    onCustomize: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val helpBindings = keymap[ActionIds.WINDOW_SHORTCUTS_HELP].orEmpty()
    val modSlashBinding =
        helpBindings.firstOrNull { it.hasPrimaryOrAltModifier }
            ?: KeyBinding.char("/", mod = true)
    val footerCombo = KeyLabelFormatter.keyCapTokens(modSlashBinding, isMacOs, keyLabels).joinToString(" ")

    Surface(
        modifier =
            modifier
                .fillMaxWidth(if (isCompact) 0.96f else 0.94f)
                .widthIn(max = HELP_DIALOG_MAX_WIDTH)
                .heightIn(max = HELP_DIALOG_MAX_HEIGHT),
        shape = RoundedCornerShape(HELP_DIALOG_RADIUS),
        color = MeloColors.modalSurface,
        border = BorderStroke(1.dp, MeloColors.borderStrong),
        shadowElevation = 20.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 14.dp, top = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.shortcuts_screen_title),
                    style = MeloType.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MeloColors.textPrimary,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KeyCapSequence(binding = modSlashBinding, isMacOs = isMacOs, labels = keyLabels, compact = true)
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp).meloFocusRing(CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(Res.string.common_action_close),
                            tint = MeloColors.textSecondary,
                        )
                    }
                }
            }

            HorizontalDivider(color = MeloColors.border)

            // Body: 3 balanced columns on wide screens so every shortcut fits in one glance
            BoxWithConstraints(
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 16.dp),
            ) {
                when {
                    isCompact -> {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            ShortcutCategory.entries.forEach { category ->
                                HelpCategoryBlock(category, keymap, isMacOs, keyLabels)
                            }
                        }
                    }
                    maxWidth >= THREE_COLUMN_BREAKPOINT -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            HelpColumn(COL1_CATEGORIES, keymap, isMacOs, keyLabels, Modifier.weight(1.08f))
                            HelpColumn(COL2_CATEGORIES, keymap, isMacOs, keyLabels, Modifier.weight(1f))
                            HelpColumn(COL3_CATEGORIES, keymap, isMacOs, keyLabels, Modifier.weight(0.95f))
                        }
                    }
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            HelpColumn(TWO_COL_LEFT, keymap, isMacOs, keyLabels, Modifier.weight(1f))
                            HelpColumn(TWO_COL_RIGHT, keymap, isMacOs, keyLabels, Modifier.weight(1f))
                        }
                    }
                }
            }

            HorizontalDivider(color = MeloColors.border)

            // Footer
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.shortcuts_help_footer, footerCombo),
                        style = MeloType.labelMedium,
                        color = MeloColors.textSecondary,
                    )
                    Text(
                        text = stringResource(Res.string.shortcuts_help_nav_hint),
                        style = MeloType.labelSmall,
                        color = MeloColors.textMuted,
                    )
                }
                if (canCustomize) {
                    Surface(
                        modifier =
                            Modifier
                                .heightIn(min = 40.dp)
                                .meloFocusRing(RoundedCornerShape(999.dp))
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(role = Role.Button, onClick = onCustomize),
                        shape = RoundedCornerShape(999.dp),
                        color = MeloColors.surface2,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = stringResource(Res.string.shortcuts_help_customize),
                                style = MeloType.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MeloColors.textPrimary,
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(1.dp))
                }
            }
        }
    }
}

@Composable
private fun HelpColumn(
    categories: List<ShortcutCategory>,
    keymap: Map<String, List<KeyBinding>>,
    isMacOs: Boolean,
    keyLabels: KeyLabels,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        categories.forEach { category ->
            HelpCategoryBlock(category, keymap, isMacOs, keyLabels)
        }
    }
}

@Composable
private fun HelpCategoryBlock(
    category: ShortcutCategory,
    keymap: Map<String, List<KeyBinding>>,
    isMacOs: Boolean,
    keyLabels: KeyLabels,
) {
    val actions =
        remember(category, keymap) {
            ActionRegistry.byCategory(category).filter { !it.gestureOnly && keymap[it.id].orEmpty().isNotEmpty() }
        }
    if (actions.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = stringResource(ActionStrings.categoryTitle(category)).uppercase(),
            style = MeloType.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = MeloColors.textMuted,
        )
        actions.forEach { action ->
            val binding = keymap[action.id]?.firstOrNull() ?: return@forEach
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = ActionIcons.iconFor(action.id),
                        contentDescription = null,
                        tint = MeloColors.textSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(ActionStrings.resourcesFor(action.id).title),
                        style = MeloType.labelMedium,
                        color = MeloColors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                KeyCapSequence(binding = binding, isMacOs = isMacOs, labels = keyLabels, compact = true)
            }
        }
    }
}
