@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIAccessibilityIsVoiceOverRunning

@Composable
actual fun rememberIsScreenReaderEnabled(): Boolean = remember { UIAccessibilityIsVoiceOverRunning() }
