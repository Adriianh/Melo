@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.shortcuts

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureOverrides

@Composable
actual fun MobileSensorGesturesEffect(
    overrides: MobileGestureOverrides?,
    hasTrack: Boolean,
    onAction: (actionId: String) -> Unit,
) = Unit
