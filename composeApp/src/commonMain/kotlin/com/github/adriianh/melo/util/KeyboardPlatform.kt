package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.shortcuts.DesktopOs

expect fun currentDesktopOs(): DesktopOs

expect fun isWaylandSession(): Boolean

@Composable
expect fun rememberHasPhysicalKeyboard(): Boolean
