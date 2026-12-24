@file:Suppress("TooManyFunctions")

package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import com.github.adriianh.core.domain.model.AppearanceContrastMath
import com.github.adriianh.core.platform.MeloDataDirectory
import com.github.adriianh.core.util.MeloDispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import java.awt.FileDialog
import java.awt.Frame
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FilenameFilter
import java.net.URI
import java.util.Base64
import java.util.UUID
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

private val BG_DESKTOP_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
private const val BG_JVM_JPEG_QUALITY = 0.88f
private const val BG_JVM_EXPORT_JPEG_QUALITY = 0.80f
private const val JVM_LUMINANCE_SAMPLE_PX = 64

@Composable
actual fun rememberBackgroundImagePicker(onResult: (PickedBackgroundResult) -> Unit): () -> Unit =
    remember(onResult) {
        {
            runCatching {
                val dialog = FileDialog(null as Frame?, "Seleccionar imagen de fondo", FileDialog.LOAD)
                dialog.filenameFilter =
                    FilenameFilter { _, name ->
                        val ext = name.substringAfterLast('.', "").lowercase()
                        ext in BG_DESKTOP_EXTENSIONS
                    }
                dialog.isVisible = true
                val directory = dialog.directory
                val file = dialog.file
                if (directory != null && file != null) {
                    val selected = File(directory, file)
                    onResult(
                        PickedBackgroundResult.Success(
                            sourceRef = selected.absolutePath,
                            fileName = selected.name,
                            sizeBytes = selected.length(),
                        ),
                    )
                } else {
                    onResult(PickedBackgroundResult.Cancelled)
                }
            }.onFailure {
                onResult(PickedBackgroundResult.Error(it.message ?: "Unable to open image picker"))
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
            val file = resolveBackgroundSourceFile(sourceRef) ?: error("Background source file not found")
            val decoded =
                decodeSubsampledJvmImage(file, maxLongSidePx)
                    ?: error("Unable to decode background image")
            saveJvmBackground(decoded, slot, file.name, maxLongSidePx)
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
            val decoded =
                ImageIO.read(ByteArrayInputStream(bytes))
                    ?: error("Unable to decode background image bytes")
            saveJvmBackground(decoded, slot, displayName, maxLongSidePx)
        }
    }

actual suspend fun exportStoredBackgroundImageBase64(
    fileName: String,
    maxLongSidePx: Int,
): String? =
    withContext(MeloDispatchers.IO) {
        val safeName = sanitizeStoredBackgroundFileName(fileName) ?: return@withContext null
        runCatching {
            val file = File(jvmBackgroundsDir(), safeName)
            if (!file.exists()) return@withContext null
            val decoded = decodeSubsampledJvmImage(file, maxLongSidePx) ?: return@withContext null
            val (targetW, targetH) = computeDownsampledDimensions(decoded.width, decoded.height, maxLongSidePx)
            val scaled = scaleBufferedImage(decoded, targetW, targetH)
            val bytes = encodeJvmJpegBytes(scaled, BG_JVM_EXPORT_JPEG_QUALITY)
            Base64.getEncoder().encodeToString(bytes)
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
            val file = File(jvmBackgroundsDir(), safeName)
            if (!file.exists()) return@withContext null
            val skiaSource = Image.makeFromEncoded(file.readBytes())
            try {
                renderSkiaBackground(skiaSource, maxLongSidePx, blurPx)
            } finally {
                skiaSource.close()
            }
        }.getOrNull()
    }

actual fun deleteStoredBackgroundImage(fileName: String?) {
    val safeName = sanitizeStoredBackgroundFileName(fileName) ?: return
    runCatching {
        val dir = jvmBackgroundsDir().canonicalFile
        val target = File(dir, safeName).canonicalFile
        if (target.startsWith(dir) && target.isFile) {
            target.delete()
        }
    }
}

actual fun listStoredBackgroundImages(): List<String> =
    runCatching {
        jvmBackgroundsDir()
            .listFiles()
            ?.filter { it.isFile && it.name.startsWith("bg_") }
            ?.map { it.name }
            .orEmpty()
    }.getOrDefault(emptyList())

actual fun isThumbnailBlurCostly(): Boolean = false

private fun jvmBackgroundsDir(): File = File(MeloDataDirectory.resolve(), "backgrounds").apply { mkdirs() }

private fun resolveBackgroundSourceFile(sourceRef: String): File? =
    runCatching {
        if (sourceRef.startsWith("file:")) File(URI(sourceRef)) else File(sourceRef)
    }.getOrNull()?.takeIf { it.exists() && it.isFile }

private fun saveJvmBackground(
    decoded: BufferedImage,
    slot: BackgroundImageSlot,
    displayName: String?,
    maxLongSidePx: Int,
): ImportedBackgroundImage {
    val (targetW, targetH) = computeDownsampledDimensions(decoded.width, decoded.height, maxLongSidePx)
    val scaled = scaleBufferedImage(decoded, targetW, targetH)
    val sample = scaleBufferedImage(scaled, JVM_LUMINANCE_SAMPLE_PX, JVM_LUMINANCE_SAMPLE_PX)
    val pixels = IntArray(JVM_LUMINANCE_SAMPLE_PX * JVM_LUMINANCE_SAMPLE_PX)
    sample.getRGB(0, 0, JVM_LUMINANCE_SAMPLE_PX, JVM_LUMINANCE_SAMPLE_PX, pixels, 0, JVM_LUMINANCE_SAMPLE_PX)
    val meanLuminance = AppearanceContrastMath.meanRelativeLuminance(pixels)

    val fileName = "bg_${slot.prefix}_${UUID.randomUUID()}.jpg"
    val destFile = File(jvmBackgroundsDir(), fileName)
    val jpegBytes = encodeJvmJpegBytes(scaled, BG_JVM_JPEG_QUALITY)
    destFile.writeBytes(jpegBytes)

    return ImportedBackgroundImage(
        fileName = fileName,
        displayName = displayName,
        widthPx = scaled.width,
        heightPx = scaled.height,
        sizeBytes = destFile.length(),
        meanLuminance = meanLuminance,
    )
}

private fun decodeSubsampledJvmImage(
    file: File,
    maxLongSidePx: Int,
): BufferedImage? =
    ImageIO.createImageInputStream(file)?.use { stream ->
        val readers = ImageIO.getImageReaders(stream)
        if (!readers.hasNext()) return ImageIO.read(file)
        val reader = readers.next()
        try {
            reader.input = stream
            val srcW = reader.getWidth(0)
            val srcH = reader.getHeight(0)
            val subsample = computeSubsampleFactor(srcW, srcH, maxLongSidePx)
            val param =
                reader.defaultReadParam.apply {
                    if (subsample > 1) setSourceSubsampling(subsample, subsample, 0, 0)
                }
            reader.read(0, param)
        } finally {
            reader.dispose()
        }
    } ?: ImageIO.read(file)

private fun scaleBufferedImage(
    source: BufferedImage,
    targetW: Int,
    targetH: Int,
): BufferedImage {
    if (source.width == targetW && source.height == targetH && source.type == BufferedImage.TYPE_INT_RGB) {
        return source
    }
    val output = BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB)
    val g2d = output.createGraphics()
    try {
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g2d.drawImage(source, 0, 0, targetW, targetH, null)
    } finally {
        g2d.dispose()
    }
    return output
}

private fun encodeJvmJpegBytes(
    image: BufferedImage,
    quality: Float,
): ByteArray {
    val out = ByteArrayOutputStream()
    val writers = ImageIO.getImageWritersByFormatName("jpg")
    if (!writers.hasNext()) {
        ImageIO.write(image, "jpg", out)
        return out.toByteArray()
    }
    val writer = writers.next()
    try {
        ImageIO.createImageOutputStream(out).use { ios ->
            writer.output = ios
            val param =
                writer.defaultWriteParam.apply {
                    if (canWriteCompressed()) {
                        compressionMode = ImageWriteParam.MODE_EXPLICIT
                        compressionQuality = quality
                    }
                }
            writer.write(null, IIOImage(image, null, null), param)
        }
    } finally {
        writer.dispose()
    }
    return out.toByteArray()
}

private fun renderSkiaBackground(
    source: Image,
    maxLongSidePx: Int,
    blurPx: Float,
): ImageBitmap {
    val (targetW, targetH) = computeDownsampledDimensions(source.width, source.height, maxLongSidePx)
    val scaledBitmap = Bitmap().apply { allocN32Pixels(targetW, targetH, true) }
    val dstRect = Rect.makeWH(targetW.toFloat(), targetH.toFloat())
    val srcRect = Rect.makeWH(source.width.toFloat(), source.height.toFloat())
    Canvas(scaledBitmap).use { canvas ->
        canvas.drawImageRect(source, srcRect, dstRect)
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
