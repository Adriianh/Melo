@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.feedback

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.ui.dock.LocalDockInsets
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.i18n.resolve
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.getPlatform
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

class MeloSnackbarState {
    var isVisible = mutableStateOf(false)
        private set
    var message = mutableStateOf<UiText>(UiText.Dynamic(""))
        private set
    var icon = mutableStateOf<ImageVector?>(null)
        private set

    var actionLabel = mutableStateOf<UiText?>(null)
        private set
    var actionColor = mutableStateOf<Color?>(null)
        private set
    var onActionClick = mutableStateOf<(() -> Unit)?>(null)
        private set

    var showCount = mutableStateOf(0)
        private set

    fun show(
        msg: String,
        vector: ImageVector? = null,
        action: String? = null,
        actionColor: Color? = null,
        onAction: (() -> Unit)? = null,
    ) {
        show(
            msg = UiText.Dynamic(msg),
            vector = vector,
            action = action?.let { UiText.Dynamic(it) },
            actionColor = actionColor,
            onAction = onAction,
        )
    }

    fun show(
        msg: UiText,
        vector: ImageVector? = null,
        action: UiText? = null,
        actionColor: Color? = null,
        onAction: (() -> Unit)? = null,
    ) {
        message.value = msg
        icon.value = vector
        actionLabel.value = action
        this.actionColor.value = actionColor
        onActionClick.value = onAction
        isVisible.value = true
        showCount.value++
    }

    fun dismiss() {
        isVisible.value = false
    }
}

val LocalMeloSnackbar = compositionLocalOf<MeloSnackbarState> { error("No Snackbar provided") }

@Composable
fun MeloSnackbarHost(
    state: MeloSnackbarState,
    modifier: Modifier = Modifier,
    bottomPadding: Dp? = null,
) {
    val platform = remember { getPlatform() }

    LaunchedEffect(state.showCount.value, state.isVisible.value) {
        if (state.isVisible.value) {
            val durationMs = if (state.actionLabel.value != null) 5500 else 3500
            delay(durationMs.milliseconds)
            state.dismiss()
        }
    }

    AnimatedVisibility(
        visible = state.isVisible.value,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier,
    ) {
        val colors = LocalMeloColors.current
        val accentColor = state.actionColor.value ?: MaterialTheme.colorScheme.primary
        val borderColor =
            if (colors.reduceTransparency) {
                colors.border
            } else {
                accentColor.copy(alpha = if (colors.isDark) 0.35f else 0.28f)
            }
        val dockInsets = LocalDockInsets.current
        val actualBottomPadding =
            bottomPadding
                ?: if (dockInsets.totalBottomInset > 0.dp) {
                    dockInsets.totalBottomInset + 12.dp
                } else if (platform.type == PlatformType.DESKTOP) {
                    120.dp
                } else {
                    16.dp
                }

        Row(
            modifier =
                Modifier
                    .padding(bottom = actualBottomPadding, start = 24.dp, end = 24.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(colors.surface2.copy(alpha = 0.95f))
                    .border(1.dp, borderColor, RoundedCornerShape(32.dp))
                    .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val vector = state.icon.value
            if (vector != null) {
                Icon(
                    imageVector = vector,
                    contentDescription = null,
                    tint = accentColor,
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Text(
                text = state.message.value.resolve(),
                style = MeloType.labelMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f, fill = false),
            )

            val actionLabel = state.actionLabel.value
            val onActionClick = state.onActionClick.value
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = actionLabel.resolve(),
                    style = MeloType.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onActionClick()
                                state.dismiss()
                            }.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}
