@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIPasteboard

@Composable
actual fun rememberPlatformShareHandler(onCopiedToClipboard: () -> Unit): (String) -> Unit =
    remember(onCopiedToClipboard) {
        { text ->
            val rootController = UIApplication.sharedApplication.keyWindow?.rootViewController
            if (rootController != null) {
                val activityController =
                    UIActivityViewController(
                        activityItems = listOf(text),
                        applicationActivities = null,
                    )
                rootController.presentViewController(activityController, animated = true, completion = null)
            } else {
                UIPasteboard.generalPasteboard.string = text
                onCopiedToClipboard()
            }
        }
    }

@Composable
actual fun rememberPlatformTextClipboard(): (String) -> Boolean =
    remember {
        { text ->
            runCatching {
                UIPasteboard.generalPasteboard.string = text
                true
            }.getOrDefault(false)
        }
    }

@Composable
actual fun rememberPlatformUrlOpener(): (String) -> Boolean =
    remember {
        { url ->
            runCatching {
                val nsUrl = NSURL(string = url) ?: return@runCatching false
                UIApplication.sharedApplication.openURL(nsUrl)
                true
            }.getOrDefault(false)
        }
    }
