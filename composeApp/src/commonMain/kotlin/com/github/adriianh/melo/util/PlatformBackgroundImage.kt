@file:Suppress("MatchingDeclarationName")

package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import com.github.adriianh.core.domain.model.MAX_BACKGROUND_IMAGE_LONG_SIDE_PX
import kotlin.math.max
import kotlin.math.roundToInt

const val BACKGROUND_THUMBNAIL_SIZE_PX: Int = 64
const val BACKGROUND_EXPORT_MAX_LONG_SIDE_PX: Int = 1280

enum class BackgroundImageSlot(
    val prefix: String,
) {
    WIDE("wide"),
    COMPACT("compact"),
}

sealed interface PickedBackgroundResult {
    data class Success(
        val sourceRef: String,
        val fileName: String?,
        val sizeBytes: Long,
    ) : PickedBackgroundResult

    data class Error(
        val message: String,
    ) : PickedBackgroundResult

    data object Cancelled : PickedBackgroundResult
}

data class ImportedBackgroundImage(
    val fileName: String,
    val displayName: String?,
    val widthPx: Int,
    val heightPx: Int,
    val sizeBytes: Long,
    val meanLuminance: Float,
)

internal fun computeDownsampledDimensions(
    srcWidth: Int,
    srcHeight: Int,
    maxLongSidePx: Int,
): Pair<Int, Int> =
    when {
        srcWidth <= 0 || srcHeight <= 0 || maxLongSidePx <= 0 -> 1 to 1
        max(srcWidth, srcHeight) <= maxLongSidePx -> srcWidth to srcHeight
        else -> {
            val scale = maxLongSidePx.toFloat() / max(srcWidth, srcHeight).toFloat()
            (srcWidth * scale).roundToInt().coerceAtLeast(1) to
                (srcHeight * scale).roundToInt().coerceAtLeast(1)
        }
    }

internal fun sanitizeStoredBackgroundFileName(fileName: String?): String? =
    fileName
        ?.trim()
        ?.takeIf { it.isNotEmpty() && !it.contains('/') && !it.contains('\\') && !it.contains("..") }

@Composable
expect fun rememberBackgroundImagePicker(onResult: (PickedBackgroundResult) -> Unit): () -> Unit

expect suspend fun importBackgroundImage(
    sourceRef: String,
    slot: BackgroundImageSlot,
    maxLongSidePx: Int = MAX_BACKGROUND_IMAGE_LONG_SIDE_PX,
): Result<ImportedBackgroundImage>

expect suspend fun importBackgroundImageBytes(
    bytes: ByteArray,
    slot: BackgroundImageSlot,
    displayName: String? = null,
    maxLongSidePx: Int = MAX_BACKGROUND_IMAGE_LONG_SIDE_PX,
): Result<ImportedBackgroundImage>

expect suspend fun exportStoredBackgroundImageBase64(
    fileName: String,
    maxLongSidePx: Int = BACKGROUND_EXPORT_MAX_LONG_SIDE_PX,
): String?

expect suspend fun loadStoredBackgroundBitmap(
    fileName: String,
    maxLongSidePx: Int,
    blurPx: Float,
): ImageBitmap?

expect fun deleteStoredBackgroundImage(fileName: String?)

expect fun listStoredBackgroundImages(): List<String>

expect fun isThumbnailBlurCostly(): Boolean
