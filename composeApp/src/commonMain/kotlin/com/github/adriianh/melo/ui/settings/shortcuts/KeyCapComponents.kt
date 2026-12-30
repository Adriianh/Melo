@file:Suppress("FunctionNaming", "TooManyFunctions", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.shortcuts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.shortcuts_assign_button
import com.github.adriianh.melo.resources.shortcuts_badge_custom
import com.github.adriianh.melo.resources.shortcuts_wayland_phase2_title
import com.github.adriianh.melo.shortcuts.KeyLabelFormatter
import com.github.adriianh.melo.shortcuts.KeyLabels
import com.github.adriianh.melo.ui.components.meloFocusRing
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private val KEY_CAP_SHAPE = RoundedCornerShape(6.dp)
private val PILL_SHAPE = RoundedCornerShape(999.dp)

internal val ShortcutWarningColorDark = Color(0xFFF59E0B)
internal val ShortcutWarningColorLight = Color(0xFFB45309)

@Composable
internal fun shortcutWarningColor(): Color =
    if (MeloColors.isDark) {
        ShortcutWarningColorDark
    } else {
        ShortcutWarningColorLight
    }

@Composable
fun KeyCap(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    compact: Boolean = false,
    highlightTone: Color? = null,
) {
    val tone = highlightTone ?: MaterialTheme.colorScheme.primary
    val bgColor = if (highlighted) tone.copy(alpha = 0.14f) else MeloColors.surface2
    val borderColor = if (highlighted) tone.copy(alpha = 0.8f) else MeloColors.borderStrong
    val textColor = if (highlighted) tone else MeloColors.textPrimary
    val horizontalPad = if (compact) 6.dp else 8.dp
    val verticalPad = if (compact) 2.dp else 4.dp
    val fontSize = if (compact) 11.sp else 12.sp

    val minKeySize = if (compact) 22.dp else 26.dp

    Surface(
        modifier = modifier.defaultMinSize(minWidth = minKeySize, minHeight = minKeySize),
        shape = KEY_CAP_SHAPE,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (highlighted) 0.dp else 1.dp,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = horizontalPad, vertical = verticalPad),
        ) {
            Text(
                text = text,
                fontSize = fontSize,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun DashedKeySlot(
    modifier: Modifier = Modifier,
    placeholder: String = "…",
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 28.dp)
                .drawBehind {
                    val stroke =
                        Stroke(
                            width = 1.25.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f),
                        )
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.85f),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = stroke,
                    )
                }.padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        if (placeholder.isNotEmpty()) {
            Text(
                text = placeholder,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = accentColor.copy(alpha = 0.85f),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun KeyCapSequence(
    binding: KeyBinding,
    isMacOs: Boolean,
    labels: KeyLabels,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    compact: Boolean = false,
    highlightTone: Color? = null,
) {
    val tokens = KeyLabelFormatter.keyCapTokens(binding, isMacOs = isMacOs, labels = labels)
    val spoken = KeyLabelFormatter.spokenDescription(binding, isMacOs = isMacOs, labels = labels)

    Row(
        modifier =
            modifier.semantics(mergeDescendants = true) {
                contentDescription = spoken
            },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tokens.forEach { token ->
            KeyCap(
                text = token,
                highlighted = highlighted,
                compact = compact,
                highlightTone = highlightTone,
            )
        }
    }
}

@Composable
fun CustomizedShortcutBadge(modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier,
        shape = PILL_SHAPE,
        color = MeloColors.surface2,
        border = BorderStroke(1.dp, MeloColors.borderStrong),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent),
            )
            Text(
                text = stringResource(Res.string.shortcuts_badge_custom),
                style = MeloType.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MeloColors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun AssignShortcutPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier =
            modifier
                .heightIn(min = 38.dp)
                .meloFocusRing(PILL_SHAPE)
                .clip(PILL_SHAPE)
                .clickable(role = Role.Button, onClick = onClick),
        shape = PILL_SHAPE,
        color = MeloColors.surface2.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MeloColors.borderStrong),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = MeloColors.textSecondary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = stringResource(Res.string.shortcuts_assign_button),
                style = MeloType.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MeloColors.textPrimary,
                maxLines = 1,
            )
        }
    }
}

/**
 * Phase-2 Linux/Wayland informational note. Hidden in v1 (`visible = false`) until global OS
 * shortcuts are added.
 */
@Composable
fun WaylandGlobalShortcutsNoteCard(
    visible: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MeloColors.surface2.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MeloColors.border),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MeloColors.textSecondary,
                    modifier = Modifier.padding(top = 2.dp).size(18.dp),
                )
                Text(
                    text = stringResource(Res.string.shortcuts_wayland_phase2_title),
                    style = MeloType.labelMedium,
                    color = MeloColors.textSecondary,
                )
            }
            Row(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MeloColors.surface0.copy(alpha = 0.7f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = null,
                    tint = MeloColors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "melo --play-pause",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = MeloColors.textPrimary,
                )
            }
        }
    }
}
