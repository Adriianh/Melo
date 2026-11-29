@file:Suppress("MatchingDeclarationName")

package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import com.github.adriianh.core.domain.model.COVER_OUTPUT_SIZE_PX

sealed interface PickedCoverImageResult {
    data class Success(
        val sourceRef: String,
        val fileName: String?,
        val mimeType: String?,
        val sizeBytes: Long,
    ) : PickedCoverImageResult

    data class Error(
        val error: CoverValidationError,
    ) : PickedCoverImageResult

    data object Cancelled : PickedCoverImageResult
}

@Composable
expect fun rememberCoverImagePicker(onResult: (PickedCoverImageResult) -> Unit): () -> Unit

/**
 * Returns a launcher to take a photo with the device camera, or `null` on platforms
 * without camera capture (e.g. desktop).
 */
@Composable
expect fun rememberCoverCameraCapture(onResult: (PickedCoverImageResult) -> Unit): (() -> Unit)?

expect suspend fun decodeCoverPreviewBitmap(
    sourceRef: String,
    maxDimensionPx: Int = COVER_OUTPUT_SIZE_PX,
): ImageBitmap?

expect suspend fun cropAndSavePlaylistCover(
    sourceRef: String,
    transform: CoverCropTransform,
    outputSizePx: Int = COVER_OUTPUT_SIZE_PX,
): Result<String>

expect fun deletePlaylistCoverFile(coverUri: String?)
