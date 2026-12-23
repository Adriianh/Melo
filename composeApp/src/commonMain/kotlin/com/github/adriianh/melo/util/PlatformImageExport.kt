package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

enum class ImageExportOutcome {
    SHARED,
    COPIED_TO_CLIPBOARD,
    SAVED,
    CANCELLED,
    FAILED,
}

interface PlatformImageExporter {
    suspend fun shareImage(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome

    suspend fun saveImageToGallery(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome

    suspend fun copyImageToClipboard(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome
}

expect fun ImageBitmap.encodeToPng(): ByteArray

@Composable
expect fun rememberPlatformImageExporter(): PlatformImageExporter
