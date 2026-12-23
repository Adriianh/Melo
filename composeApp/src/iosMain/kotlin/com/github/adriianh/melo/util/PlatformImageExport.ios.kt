@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import platform.Foundation.NSData
import platform.Foundation.dataWithBytes
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageWriteToSavedPhotosAlbum
import platform.UIKit.UIPasteboard
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.popoverPresentationController

actual fun ImageBitmap.encodeToPng(): ByteArray {
    val skiaImage = Image.makeFromBitmap(asSkiaBitmap())
    return skiaImage.encodeToData(EncodedImageFormat.PNG)?.bytes ?: ByteArray(0)
}

@Composable
actual fun rememberPlatformImageExporter(): PlatformImageExporter = remember { IosPlatformImageExporter() }

private class IosPlatformImageExporter : PlatformImageExporter {
    override suspend fun shareImage(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome =
        withContext(Dispatchers.Main) {
            runCatching {
                val image = pngBytes.toUiImage() ?: return@runCatching ImageExportOutcome.FAILED
                val presenter = findTopViewController() ?: return@runCatching ImageExportOutcome.FAILED
                val controller =
                    UIActivityViewController(
                        activityItems = listOf(image),
                        applicationActivities = null,
                    )
                controller.popoverPresentationController?.sourceView = presenter.view
                presenter.presentViewController(controller, animated = true, completion = null)
                ImageExportOutcome.SHARED
            }.getOrElse { ImageExportOutcome.FAILED }
        }

    override suspend fun saveImageToGallery(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome =
        withContext(Dispatchers.Main) {
            runCatching {
                val image = pngBytes.toUiImage() ?: return@runCatching ImageExportOutcome.FAILED
                UIImageWriteToSavedPhotosAlbum(image, null, null, null)
                ImageExportOutcome.SAVED
            }.getOrElse { ImageExportOutcome.FAILED }
        }

    override suspend fun copyImageToClipboard(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome =
        withContext(Dispatchers.Main) {
            runCatching {
                val image = pngBytes.toUiImage() ?: return@runCatching ImageExportOutcome.FAILED
                UIPasteboard.generalPasteboard.image = image
                ImageExportOutcome.COPIED_TO_CLIPBOARD
            }.getOrElse { ImageExportOutcome.FAILED }
        }

    private fun ByteArray.toUiImage(): UIImage? {
        if (isEmpty()) return null
        val nsData =
            usePinned { pinned ->
                NSData.dataWithBytes(pinned.addressOf(0), size.toULong())
            }
        return UIImage.imageWithData(nsData)
    }

    @Suppress("DEPRECATION")
    private fun findTopViewController(): UIViewController? {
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
}
