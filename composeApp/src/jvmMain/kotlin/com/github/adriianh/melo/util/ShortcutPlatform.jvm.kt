package com.github.adriianh.melo.util

actual fun isMacOsPlatform(): Boolean =
    System
        .getProperty("os.name")
        .orEmpty()
        .contains("mac", ignoreCase = true)
