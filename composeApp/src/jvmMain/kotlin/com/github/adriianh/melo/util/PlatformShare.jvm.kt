@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.net.URI

@Composable
actual fun rememberPlatformShareHandler(onCopiedToClipboard: () -> Unit): (String) -> Unit =
    remember(onCopiedToClipboard) {
        { text ->
            runCatching {
                Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
            }
            onCopiedToClipboard()
        }
    }

@Composable
actual fun rememberPlatformTextClipboard(): (String) -> Boolean =
    remember {
        { text ->
            runCatching {
                Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
                true
            }.getOrDefault(false)
        }
    }

@Composable
actual fun rememberPlatformUrlOpener(): (String) -> Boolean =
    remember {
        { url ->
            runCatching {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(URI(url))
                    true
                } else {
                    openUrlWithOsCommand(url)
                }
            }.getOrDefault(false)
        }
    }

private fun openUrlWithOsCommand(url: String): Boolean {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    val cmd =
        when {
            os.contains("mac") -> arrayOf("open", url)
            os.contains("win") -> arrayOf("cmd", "/c", "start", "", url)
            else -> arrayOf("xdg-open", url)
        }
    return runCatching {
        ProcessBuilder(*cmd).start()
        true
    }.getOrDefault(false)
}
