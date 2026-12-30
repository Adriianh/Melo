package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.shortcuts.DesktopOs

actual fun currentDesktopOs(): DesktopOs = DesktopOs.IOS

actual fun isWaylandSession(): Boolean = false

@Composable
actual fun rememberHasPhysicalKeyboard(): Boolean = false
