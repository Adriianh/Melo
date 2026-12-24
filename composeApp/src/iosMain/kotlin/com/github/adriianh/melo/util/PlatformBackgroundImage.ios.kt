@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import com.github.adriianh.core.domain.model.AppearanceContrastMath
import com.github.adriianh.core.util.MeloDispatchers
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.ImageInfo
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDomainMask
import platform.Foundation.base64EncodedStringWithOptions
import platform.Foundation.dataWithBytes
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy

private const val IOS_JPEG_QUALITY = 0.88
private const val IOS_EXPORT_JPEG_QUALITY = 0.80
private const val IOS_LUMINANCE_SAMPLE_PX = 64

private var activeBackgroundPickerDelegate: IosBackgroundPickerDelegate? = null

private class IosBackgroundPickerDelegate(
    private val onResult: (PickedBackgroundResult) -> Unit,
) : NSObject(),
    PHPickerViewControllerDelegateProtocol {
    override fun picker(
        picker: PHPickerViewController,
        didFinishPicking: List<*>,
    ) {
        picker.dismissViewControllerAnimated(true, completion = null)
        val first = didFinishPicking.firstOrNull() as? PHPickerResult
        if (first == null) {
            activeBackgroundPickerDelegate = null
            onResult(PickedBackgroundResult.Cancelled)
            return
        }
        val provider = first.itemProvider
        val typeId = UTTypeImage.identifier
        provider.loadDataRepresentationForTypeIdentifier(typeId) { data, error ->
            dispatch_async(dispatch_get_main_queue()) {
                activeBackgroundPickerDelegate = null
                if (data == null || error != null) {
                    onResult(PickedBackgroundResult.Error(error?.localizedDescription ?: "Unable to read image"))
                } else {
                    val tempName = "picked_${NSUUID().UUIDString}.img"
                    val tempPath = "${NSTemporaryDirectory()}$tempName"
                    val written = data.writeToFile(tempPath, atomically = true)
                    if (written) {
                        onResult(
                            PickedBackgroundResult.Success(
                                sourceRef = tempPath,
                                fileName = provider.suggestedName ?: tempName,
                                sizeBytes = data.length.toLong(),
                            ),
                        )
                    } else {
                        onResult(PickedBackgroundResult.Error("Unable to stage picked image"))
                    }
                }
            }
        }
    }
}

@Composable
actual fun rememberBackgroundImagePicker(onResult: (PickedBackgroundResult) -> Unit): () -> Unit =
    remember(onResult) {
        {
            runCatching {
                val presenter = findIosTopViewController() ?: error("No presenting view controller")
                val config =
                    PHPickerConfiguration().apply {
                        selectionLimit = 1
                        filter = PHPickerFilter.imagesFilter
                    }
                val picker = PHPickerViewController(configuration = config)
                val delegate = IosBackgroundPickerDelegate(onResult)
                activeBackgroundPickerDelegate = delegate
                picker.delegate = delegate
                presenter.presentViewController(picker, animated = true, completion = null)
            }.onFailure {
                activeBackgroundPickerDelegate = null
                onResult(PickedBackgroundResult.Error(it.message ?: "Unable to open photo picker"))
            }
        }
    }

actual suspend fun importBackgroundImage(
    sourceRef: String,
    slot: BackgroundImageSlot,
    maxLongSidePx: Int,
): Result<ImportedBackgroundImage> =
    withContext(MeloDispatchers.IO) {
        runCatching {
            val cleanPath = sourceRef.removePrefix("file://")
            val data = NSData.dataWithContentsOfFile(cleanPath) ?: error("Unable to read source image")
            val image = UIImage.imageWithData(data) ?: error("Invalid UIImage data")
            val displayName = cleanPath.substringAfterLast('/')
            saveIosBackground(image, slot, displayName, maxLongSidePx)
        }
    }

actual suspend fun importBackgroundImageBytes(
    bytes: ByteArray,
    slot: BackgroundImageSlot,
    displayName: String?,
    maxLongSidePx: Int,
): Result<ImportedBackgroundImage> =
    withContext(MeloDispatchers.IO) {
        runCatching {
            val data = bytes.toNsData() ?: error("Empty image bytes")
            val image = UIImage.imageWithData(data) ?: error("Invalid UIImage bytes")
            saveIosBackground(image, slot, displayName, maxLongSidePx)
        }
    }

actual suspend fun exportStoredBackgroundImageBase64(
    fileName: String,
    maxLongSidePx: Int,
): String? =
    withContext(MeloDispatchers.IO) {
        val safeName = sanitizeStoredBackgroundFileName(fileName) ?: return@withContext null
        runCatching {
            val path = "${iosBackgroundsDir()}/$safeName"
            val data = NSData.dataWithContentsOfFile(path) ?: return@withContext null
            val image = UIImage.imageWithData(data) ?: return@withContext null
            val resized = resizeIosImage(image, maxLongSidePx)
            val jpegData = UIImageJPEGRepresentation(resized, IOS_EXPORT_JPEG_QUALITY) ?: return@withContext null
            jpegData.base64EncodedStringWithOptions(0u)
        }.getOrNull()
    }

actual suspend fun loadStoredBackgroundBitmap(
    fileName: String,
    maxLongSidePx: Int,
    blurPx: Float,
): ImageBitmap? =
    withContext(MeloDispatchers.IO) {
        val safeName = sanitizeStoredBackgroundFileName(fileName) ?: return@withContext null
        runCatching {
            val path = "${iosBackgroundsDir()}/$safeName"
            val data = NSData.dataWithContentsOfFile(path) ?: return@withContext null
            val bytes = data.toByteArray()
            val skiaImage = Image.makeFromEncoded(bytes)
            try {
                renderIosSkiaBackground(skiaImage, maxLongSidePx, blurPx)
            } finally {
                skiaImage.close()
            }
        }.getOrNull()
    }

actual fun deleteStoredBackgroundImage(fileName: String?) {
    val safeName = sanitizeStoredBackgroundFileName(fileName) ?: return
    runCatching {
        val path = "${iosBackgroundsDir()}/$safeName"
        NSFileManager.defaultManager.removeItemAtPath(path, error = null)
    }
}

actual fun listStoredBackgroundImages(): List<String> =
    runCatching {
        val dir = iosBackgroundsDir()
        NSFileManager.defaultManager
            .contentsOfDirectoryAtPath(dir, error = null)
            ?.filterIsInstance<String>()
            ?.filter { it.startsWith("bg_") }
            .orEmpty()
    }.getOrDefault(emptyList())

actual fun isThumbnailBlurCostly(): Boolean = false

private fun iosBackgroundsDir(): String {
    val base =
        NSSearchPathForDirectoriesInDomains(
            NSApplicationSupportDirectory,
            NSUserDomainMask,
            true,
        ).firstOrNull() as? String ?: NSTemporaryDirectory()
    val dir = "$base/Melo/backgrounds"
    NSFileManager.defaultManager.createDirectoryAtPath(
        dir,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    return dir
}

private fun saveIosBackground(
    image: UIImage,
    slot: BackgroundImageSlot,
    displayName: String?,
    maxLongSidePx: Int,
): ImportedBackgroundImage {
    val resized = resizeIosImage(image, maxLongSidePx)
    val jpegData = UIImageJPEGRepresentation(resized, IOS_JPEG_QUALITY) ?: error("Unable to encode JPEG")
    val bytes = jpegData.toByteArray()
    val meanLuminance = computeSkiaMeanLuminance(bytes)

    val fileName = "bg_${slot.prefix}_${NSUUID().UUIDString}.jpg"
    val destPath = "${iosBackgroundsDir()}/$fileName"
    if (!jpegData.writeToFile(destPath, atomically = true)) {
        error("Failed to write background image")
    }
    val (widthPx, heightPx) =
        resized.size.useContents {
            (width * resized.scale).toInt() to (height * resized.scale).toInt()
        }
    return ImportedBackgroundImage(
        fileName = fileName,
        displayName = displayName,
        widthPx = widthPx,
        heightPx = heightPx,
        sizeBytes = jpegData.length.toLong(),
        meanLuminance = meanLuminance,
    )
}

private fun resizeIosImage(
    image: UIImage,
    maxLongSidePx: Int,
): UIImage {
    val (srcW, srcH) =
        image.size.useContents {
            (width * image.scale).toInt() to (height * image.scale).toInt()
        }
    val (targetW, targetH) = computeDownsampledDimensions(srcW, srcH, maxLongSidePx)
    if (targetW == srcW && targetH == srcH) return image
    val renderer = UIGraphicsImageRenderer(size = CGSizeMake(targetW.toDouble(), targetH.toDouble()))
    return renderer.imageWithActions {
        image.drawInRect(CGRectMake(0.0, 0.0, targetW.toDouble(), targetH.toDouble()))
    }
}

private fun computeSkiaMeanLuminance(encodedBytes: ByteArray): Float {
    val image = Image.makeFromEncoded(encodedBytes)
    val sampleBitmap = Bitmap()
    val info = ImageInfo(IOS_LUMINANCE_SAMPLE_PX, IOS_LUMINANCE_SAMPLE_PX, ColorType.BGRA_8888, ColorAlphaType.PREMUL)
    sampleBitmap.allocPixels(info)
    try {
        Canvas(sampleBitmap).use { canvas ->
            canvas.drawImageRect(
                image,
                Rect.makeWH(image.width.toFloat(), image.height.toFloat()),
                Rect.makeWH(IOS_LUMINANCE_SAMPLE_PX.toFloat(), IOS_LUMINANCE_SAMPLE_PX.toFloat()),
            )
        }
        val raw = sampleBitmap.readPixels(info, info.minRowBytes, 0, 0) ?: return 0.15f
        val argb = IntArray(IOS_LUMINANCE_SAMPLE_PX * IOS_LUMINANCE_SAMPLE_PX)
        var i = 0
        var p = 0
        while (i + 3 < raw.size && p < argb.size) {
            val b = raw[i].toInt() and 0xFF
            val g = raw[i + 1].toInt() and 0xFF
            val r = raw[i + 2].toInt() and 0xFF
            val a = raw[i + 3].toInt() and 0xFF
            argb[p] = (a shl 24) or (r shl 16) or (g shl 8) or b
            i += 4
            p++
        }
        return AppearanceContrastMath.meanRelativeLuminance(argb)
    } finally {
        sampleBitmap.close()
        image.close()
    }
}

private fun renderIosSkiaBackground(
    source: Image,
    maxLongSidePx: Int,
    blurPx: Float,
): ImageBitmap {
    val (targetW, targetH) = computeDownsampledDimensions(source.width, source.height, maxLongSidePx)
    val scaledBitmap = Bitmap().apply { allocN32Pixels(targetW, targetH, true) }
    Canvas(scaledBitmap).use { canvas ->
        canvas.drawImageRect(
            source,
            Rect.makeWH(source.width.toFloat(), source.height.toFloat()),
            Rect.makeWH(targetW.toFloat(), targetH.toFloat()),
        )
    }
    if (blurPx <= 0.1f) {
        scaledBitmap.setImmutable()
        return scaledBitmap.asComposeImageBitmap()
    }
    val outBitmap = Bitmap().apply { allocN32Pixels(targetW, targetH, true) }
    val blurFilter = ImageFilter.makeBlur(blurPx, blurPx, FilterTileMode.CLAMP)
    val paint = Paint().apply { imageFilter = blurFilter }
    val scaledImage = Image.makeFromBitmap(scaledBitmap)
    val outCanvas = Canvas(outBitmap)
    try {
        outCanvas.drawImage(scaledImage, 0f, 0f, paint)
    } finally {
        outCanvas.close()
        scaledImage.close()
        paint.close()
        blurFilter.close()
        scaledBitmap.close()
    }
    outBitmap.setImmutable()
    return outBitmap.asComposeImageBitmap()
}

private fun ByteArray.toNsData(): NSData? {
    if (isEmpty()) return null
    return usePinned { pinned ->
        NSData.dataWithBytes(pinned.addressOf(0), size.toULong())
    }
}

private fun NSData.toByteArray(): ByteArray {
    val len = length.toInt()
    if (len <= 0) return ByteArray(0)
    val result = ByteArray(len)
    result.usePinned { pinned ->
        memcpy(pinned.addressOf(0), bytes, length)
    }
    return result
}

@Suppress("DEPRECATION")
private fun findIosTopViewController(): UIViewController? {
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
