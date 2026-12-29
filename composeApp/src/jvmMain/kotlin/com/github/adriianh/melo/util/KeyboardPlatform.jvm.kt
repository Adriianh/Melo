package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.shortcuts.DesktopOs

actual fun currentDesktopOs(): DesktopOs {
    val name = System.getProperty("os.name").orEmpty().lowercase()
    return when {
        name.contains("mac") -> DesktopOs.MACOS
        name.contains("win") -> DesktopOs.WINDOWS
        name.contains("nix") || name.contains("nux") || name.contains("aix") -> DesktopOs.LINUX
        else -> DesktopOs.OTHER
    }
}

actual fun isWaylandSession(): Boolean {
    if (currentDesktopOs() != DesktopOs.LINUX) return false
    val sessionType = System.getenv("XDG_SESSION_TYPE").orEmpty()
    val waylandDisplay = System.getenv("WAYLAND_DISPLAY").orEmpty()
    return sessionType.equals("wayland", ignoreCase = true) || waylandDisplay.isNotBlank()
}

@Composable
actual fun rememberHasPhysicalKeyboard(): Boolean = true
