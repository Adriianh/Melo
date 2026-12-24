@file:Suppress("FunctionNaming", "LongMethod", "LongParameterList", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.preview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.appearance_preview_hide
import com.github.adriianh.melo.resources.appearance_preview_live_hint
import com.github.adriianh.melo.resources.appearance_preview_show
import com.github.adriianh.melo.resources.appearance_preview_title
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.theme.LocalMeloDensity
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private val SPLIT_PREVIEW_MIN_WIDTH = 600.dp

/**
 * Removes descendants from focus traversal and collapses accessibility semantics into a single
 * descriptive node. When [consumePointerEvents] is true, pointer input is also consumed at the
 * initial pass so nothing inside can be clicked; set it to false inside clickable thumbnails.
 */
fun Modifier.nonInteractivePreview(
    contentDescription: String,
    consumePointerEvents: Boolean = true,
): Modifier =
    this
        .then(
            if (consumePointerEvents) {
                Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                        }
                    }
                }
            } else {
                Modifier
            },
        ).focusProperties { canFocus = false }
        .clearAndSetSemantics { this.contentDescription = contentDescription }

@Composable
internal fun SettingsLivePreviewFrame(
    previewCollapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    previewContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    previewTitle: String = stringResource(Res.string.appearance_preview_title),
    previewSubtitle: String = stringResource(Res.string.appearance_preview_live_hint),
    stickyColumnWidth: Dp = 300.dp,
    optionsScrollState: ScrollState = rememberScrollState(),
    horizontalPadding: Dp = 0.dp,
    bottomSpacerHeight: Dp = 24.dp,
    optionsContent: @Composable ColumnScope.() -> Unit,
) {
    val effectiveReduceMotion = LocalAppearanceState.current.isReducedMotion || rememberPrefersReducedMotion()
    val minTouchTarget = LocalMeloDensity.current.minTouchTarget

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useSideBySide = maxWidth >= SPLIT_PREVIEW_MIN_WIDTH
        val maxViewportHeight = maxHeight

        if (useSideBySide) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(optionsScrollState),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    optionsContent()
                    Spacer(Modifier.height(bottomSpacerHeight))
                }

                Box(
                    modifier =
                        Modifier
                            .width(stickyColumnWidth)
                            .fillMaxHeight()
                            .padding(bottom = 16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Surface(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .heightIn(max = maxViewportHeight - 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MeloColors.surface2.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MeloColors.border),
                    ) {
                        val previewScroll = rememberScrollState()
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(previewScroll)
                                    .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = previewTitle,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MeloColors.textPrimary,
                                )
                                Text(
                                    text = previewSubtitle,
                                    style = MeloType.labelSmall,
                                    color = MeloColors.textMuted,
                                )
                            }
                            previewContent()
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MeloColors.surface2.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MeloColors.border),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = previewTitle,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MeloColors.textPrimary,
                            )
                            TextButton(
                                onClick = onToggleCollapsed,
                                modifier = Modifier.heightIn(min = minTouchTarget),
                            ) {
                                Text(
                                    text =
                                        stringResource(
                                            if (previewCollapsed) {
                                                Res.string.appearance_preview_show
                                            } else {
                                                Res.string.appearance_preview_hide
                                            },
                                        ),
                                    style = MeloType.labelSmall,
                                    color = MeloColors.textSecondary,
                                )
                                Icon(
                                    imageVector =
                                        if (previewCollapsed) {
                                            Icons.Default.KeyboardArrowDown
                                        } else {
                                            Icons.Default.KeyboardArrowUp
                                        },
                                    contentDescription = null,
                                    tint = MeloColors.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = !previewCollapsed,
                            enter = if (effectiveReduceMotion) EnterTransition.None else expandVertically() + fadeIn(),
                            exit = if (effectiveReduceMotion) ExitTransition.None else shrinkVertically() + fadeOut(),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                                previewContent()
                            }
                        }
                    }
                }

                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(optionsScrollState),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    optionsContent()
                    Spacer(Modifier.height(bottomSpacerHeight))
                }
            }
        }
    }
}
