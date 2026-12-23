package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import javax.imageio.ImageIO

actual fun ImageBitmap.encodeToPng(): ByteArray {
    val stream = ByteArrayOutputStream()
    ImageIO.write(toAwtImage(), "png", stream)
    return stream.toByteArray()
}

@Composable
actual fun rememberPlatformImageExporter(): PlatformImageExporter = remember { JvmPlatformImageExporter() }

private class JvmPlatformImageExporter : PlatformImageExporter {
    override suspend fun shareImage(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome = copyImageToClipboard(pngBytes, fileName)

    override suspend fun copyImageToClipboard(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome =
        withContext(Dispatchers.IO) {
            runCatching {
                val image = ImageIO.read(ByteArrayInputStream(pngBytes)) ?: return@runCatching ImageExportOutcome.FAILED
                Toolkit.getDefaultToolkit().systemClipboard.setContents(ImageTransferable(image), null)
                ImageExportOutcome.COPIED_TO_CLIPBOARD
            }.getOrElse { ImageExportOutcome.FAILED }
        }

    override suspend fun saveImageToGallery(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome =
        withContext(Dispatchers.IO) {
            runCatching {
                val defaultDir = File(System.getProperty("user.home"), "Pictures/Melo").apply { mkdirs() }
                val dialog =
                    FileDialog(null as Frame?, fileName, FileDialog.SAVE).apply {
                        directory = defaultDir.absolutePath
                        file = fileName
                        isVisible = true
                    }
                val chosenDir = dialog.directory
                val chosenFile = dialog.file
                dialog.dispose()
                if (chosenDir == null || chosenFile == null) {
                    return@runCatching ImageExportOutcome.CANCELLED
                }
                val finalName = if (chosenFile.endsWith(".png", ignoreCase = true)) chosenFile else "$chosenFile.png"
                File(chosenDir, finalName).writeBytes(pngBytes)
                ImageExportOutcome.SAVED
            }.getOrElse { ImageExportOutcome.FAILED }
        }
}

private class ImageTransferable(
    private val image: Image,
) : Transferable {
    override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.imageFlavor)

    override fun isDataFlavorSupported(flavor: DataFlavor?): Boolean = DataFlavor.imageFlavor == flavor

    override fun getTransferData(flavor: DataFlavor?): Any {
        if (!isDataFlavorSupported(flavor)) {
            throw UnsupportedFlavorException(flavor)
        }
        return image
    }
}
