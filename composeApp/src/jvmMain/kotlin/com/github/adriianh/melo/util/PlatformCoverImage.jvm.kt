package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.github.adriianh.core.platform.MeloDataDirectory
import com.github.adriianh.core.platform.PlatformFileSystem
import com.github.adriianh.core.util.MeloDispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image
import java.awt.FileDialog
import java.awt.Frame
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FilenameFilter
import java.net.URI
import java.util.UUID
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import kotlin.math.roundToInt

private val SUPPORTED_DESKTOP_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
private const val JPEG_QUALITY = 0.90f

@Composable
actual fun rememberCoverImagePicker(onResult: (PickedCoverImageResult) -> Unit): () -> Unit =
    remember(onResult) {
        {
            val dialog = FileDialog(null as Frame?, "Select cover image", FileDialog.LOAD)
            dialog.filenameFilter =
                FilenameFilter { _, name ->
                    val ext = name.substringAfterLast('.', "").lowercase()
                    ext in SUPPORTED_DESKTOP_EXTENSIONS
                }
            dialog.isVisible = true
            val directory = dialog.directory
            val file = dialog.file
            if (directory != null && file != null) {
                val selected = File(directory, file)
                val error =
                    validateCoverImageInput(
                        fileName = selected.name,
                        mimeType = null,
                        sizeBytes = selected.length(),
                    )
                if (error != null) {
                    onResult(PickedCoverImageResult.Error(error))
                } else {
                    onResult(
                        PickedCoverImageResult.Success(
                            sourceRef = selected.absolutePath,
                            fileName = selected.name,
                            mimeType = null,
                            sizeBytes = selected.length(),
                        ),
                    )
                }
            } else {
                onResult(PickedCoverImageResult.Cancelled)
            }
        }
    }

@Composable
actual fun rememberCoverCameraCapture(onResult: (PickedCoverImageResult) -> Unit): (() -> Unit)? = null

actual suspend fun decodeCoverPreviewBitmap(
    sourceRef: String,
    maxDimensionPx: Int,
): ImageBitmap? =
    withContext(MeloDispatchers.IO) {
        runCatching {
            val file = resolveLocalFile(sourceRef) ?: return@withContext null
            val buffered = decodeSubsampledBufferedImage(file, maxDimensionPx) ?: return@withContext null
            val out = ByteArrayOutputStream()
            ImageIO.write(buffered, "png", out)
            Image.makeFromEncoded(out.toByteArray()).toComposeImageBitmap()
        }.getOrNull()
    }

actual suspend fun cropAndSavePlaylistCover(
    sourceRef: String,
    transform: CoverCropTransform,
    outputSizePx: Int,
): Result<String> =
    withContext(MeloDispatchers.IO) {
        runCatching {
            val file = resolveLocalFile(sourceRef) ?: error("Cover source file not found")
            val decoded =
                decodeSubsampledBufferedImage(file, outputSizePx * 2)
                    ?: error("Unable to decode image")
            val cropRect = computeSquareCropRect(decoded.width, decoded.height, transform)
            val srcX = (cropRect.left * decoded.width).roundToInt().coerceIn(0, decoded.width - 1)
            val srcY = (cropRect.top * decoded.height).roundToInt().coerceIn(0, decoded.height - 1)
            val srcW = (cropRect.width * decoded.width).roundToInt().coerceIn(1, decoded.width - srcX)
            val srcH = (cropRect.height * decoded.height).roundToInt().coerceIn(1, decoded.height - srcY)

            val output = BufferedImage(outputSizePx, outputSizePx, BufferedImage.TYPE_INT_RGB)
            val g2d = output.createGraphics()
            try {
                g2d.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC,
                )
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
                g2d.drawImage(
                    decoded,
                    0,
                    0,
                    outputSizePx,
                    outputSizePx,
                    srcX,
                    srcY,
                    srcX + srcW,
                    srcY + srcH,
                    null,
                )
            } finally {
                g2d.dispose()
            }

            val coversDir = File(MeloDataDirectory.resolve(), "covers").apply { mkdirs() }
            val destFile = File(coversDir, "playlist_cover_${UUID.randomUUID()}.jpg")
            writeJpeg(output, destFile)
            PlatformFileSystem.toFileUri(destFile.absolutePath)
        }
    }

actual fun deletePlaylistCoverFile(coverUri: String?) {
    if (coverUri.isNullOrBlank()) return
    runCatching {
        val file = resolveLocalFile(coverUri) ?: return
        val coversDir = File(MeloDataDirectory.resolve(), "covers").canonicalFile
        if (file.canonicalFile.startsWith(coversDir)) {
            file.delete()
        }
    }
}

private fun resolveLocalFile(sourceRef: String): File? =
    runCatching {
        if (sourceRef.startsWith("file:")) File(URI(sourceRef)) else File(sourceRef)
    }.getOrNull()?.takeIf { it.exists() && it.isFile }

private fun decodeSubsampledBufferedImage(
    file: File,
    maxDimensionPx: Int,
): BufferedImage? =
    ImageIO.createImageInputStream(file)?.use { stream ->
        val readers = ImageIO.getImageReaders(stream)
        if (!readers.hasNext()) return ImageIO.read(file)
        val reader = readers.next()
        try {
            reader.input = stream
            val srcW = reader.getWidth(0)
            val srcH = reader.getHeight(0)
            val subsample = computeSubsampleFactor(srcW, srcH, maxDimensionPx)
            val param =
                reader.defaultReadParam.apply {
                    if (subsample > 1) setSourceSubsampling(subsample, subsample, 0, 0)
                }
            reader.read(0, param)
        } finally {
            reader.dispose()
        }
    } ?: ImageIO.read(file)

private fun writeJpeg(
    image: BufferedImage,
    destFile: File,
) {
    val writers = ImageIO.getImageWritersByFormatName("jpg")
    if (!writers.hasNext()) {
        ImageIO.write(image, "jpg", destFile)
        return
    }
    val writer = writers.next()
    try {
        ImageIO.createImageOutputStream(destFile).use { output ->
            writer.output = output
            val param =
                writer.defaultWriteParam.apply {
                    if (canWriteCompressed()) {
                        compressionMode = ImageWriteParam.MODE_EXPLICIT
                        compressionQuality = JPEG_QUALITY
                    }
                }
            writer.write(null, IIOImage(image, null, null), param)
        }
    } finally {
        writer.dispose()
    }
}
