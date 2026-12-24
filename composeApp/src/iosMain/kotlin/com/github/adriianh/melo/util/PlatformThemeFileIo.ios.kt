@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.github.adriianh.core.domain.model.THEME_EXPORT_MAX_BYTES
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.stringWithContentsOfURL
import platform.Foundation.writeToFile
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.darwin.NSObject

private var activeThemeDocDelegate: NSObject? = null

private class IosThemeExportDelegate(
    private val onResult: (ThemeFileExportOutcome) -> Unit,
) : NSObject(),
    UIDocumentPickerDelegateProtocol {
    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) {
        activeThemeDocDelegate = null
        onResult(ThemeFileExportOutcome.Saved)
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        activeThemeDocDelegate = null
        onResult(ThemeFileExportOutcome.Cancelled)
    }
}

private class IosThemeImportDelegate(
    private val onResult: (ThemeFileImportOutcome) -> Unit,
) : NSObject(),
    UIDocumentPickerDelegateProtocol {
    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) {
        activeThemeDocDelegate = null
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
        if (url == null) {
            onResult(ThemeFileImportOutcome.Cancelled)
            return
        }
        val scoped = url.startAccessingSecurityScopedResource()
        try {
            val data = NSData.dataWithContentsOfURL(url)
            if (data == null) {
                onResult(ThemeFileImportOutcome.Error("Unable to read theme file"))
                return
            }
            if (data.length.toLong() > THEME_EXPORT_MAX_BYTES) {
                onResult(ThemeFileImportOutcome.Error("Theme file exceeds 2 MB"))
                return
            }
            val text = NSString.stringWithContentsOfURL(url, NSUTF8StringEncoding, null)
            if (text == null) {
                onResult(ThemeFileImportOutcome.Error("Invalid UTF-8 theme file"))
            } else {
                onResult(ThemeFileImportOutcome.Loaded(text, url.lastPathComponent))
            }
        } finally {
            if (scoped) url.stopAccessingSecurityScopedResource()
        }
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        activeThemeDocDelegate = null
        onResult(ThemeFileImportOutcome.Cancelled)
    }
}

@Composable
actual fun rememberThemeFileExporter(onResult: (ThemeFileExportOutcome) -> Unit): (String, String) -> Unit =
    remember(onResult) {
        { fileName, json ->
            runCatching {
                val presenter = findThemeTopViewController() ?: error("No presenting view controller")
                val normalized =
                    if (fileName.endsWith(MELO_THEME_FILE_EXTENSION)) {
                        fileName
                    } else {
                        "$fileName$MELO_THEME_FILE_EXTENSION"
                    }
                val tempPath = "${NSTemporaryDirectory()}$normalized"
                val ok = NSString.create(string = json).writeToFile(tempPath, true, NSUTF8StringEncoding, null)
                if (!ok) error("Unable to write temp theme file")
                val url = NSURL.fileURLWithPath(tempPath)
                val picker = UIDocumentPickerViewController(forExportingURLs = listOf(url), asCopy = true)
                val delegate = IosThemeExportDelegate(onResult)
                activeThemeDocDelegate = delegate
                picker.delegate = delegate
                presenter.presentViewController(picker, animated = true, completion = null)
            }.onFailure {
                activeThemeDocDelegate = null
                onResult(ThemeFileExportOutcome.Error(it.message ?: "Export failed"))
            }
        }
    }

@Composable
actual fun rememberThemeFileImporter(onResult: (ThemeFileImportOutcome) -> Unit): () -> Unit =
    remember(onResult) {
        {
            runCatching {
                val presenter = findThemeTopViewController() ?: error("No presenting view controller")
                val picker =
                    UIDocumentPickerViewController(
                        forOpeningContentTypes = listOf(UTTypeJSON),
                        asCopy = true,
                    )
                val delegate = IosThemeImportDelegate(onResult)
                activeThemeDocDelegate = delegate
                picker.delegate = delegate
                presenter.presentViewController(picker, animated = true, completion = null)
            }.onFailure {
                activeThemeDocDelegate = null
                onResult(ThemeFileImportOutcome.Error(it.message ?: "Import failed"))
            }
        }
    }

@Suppress("DEPRECATION")
private fun findThemeTopViewController(): UIViewController? {
    val keyWindow =
        UIApplication.sharedApplication.windows
            .filterIsInstance<UIWindow>()
            .firstOrNull { it.isKeyWindow() }
            ?: UIApplication.sharedApplication.keyWindow
    var top = keyWindow?.rootViewController ?: return null
    while (top.presentedViewController != null) {
        top = top.presentedViewController ?: break
    }
    return top
}
