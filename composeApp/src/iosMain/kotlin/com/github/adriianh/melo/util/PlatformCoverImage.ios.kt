package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap

@Composable
actual fun rememberCoverImagePicker(onResult: (PickedCoverImageResult) -> Unit): () -> Unit =
    remember(onResult) { { onResult(PickedCoverImageResult.Cancelled) } }

@Composable
actual fun rememberCoverCameraCapture(onResult: (PickedCoverImageResult) -> Unit): (() -> Unit)? = null

actual suspend fun decodeCoverPreviewBitmap(
    sourceRef: String,
    maxDimensionPx: Int,
): ImageBitmap? = null

actual suspend fun cropAndSavePlaylistCover(
    sourceRef: String,
    transform: CoverCropTransform,
    outputSizePx: Int,
): Result<String> = Result.failure(UnsupportedOperationException("Cover cropping not implemented on iOS"))

actual fun deletePlaylistCoverFile(coverUri: String?) = Unit
