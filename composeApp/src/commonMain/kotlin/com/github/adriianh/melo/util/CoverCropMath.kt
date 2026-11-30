package com.github.adriianh.melo.util

import com.github.adriianh.core.domain.model.MAX_COVER_FILE_BYTES
import kotlin.math.max
import kotlin.math.min

const val MIN_COVER_ZOOM = 1f
const val MAX_COVER_ZOOM = 4f
const val KEYBOARD_PAN_STEP = 0.08f
const val KEYBOARD_ZOOM_STEP = 0.2f

enum class CoverValidationError {
    UNSUPPORTED_TYPE,
    FILE_TOO_LARGE,
    UNREADABLE,
}

data class CoverCropTransform(
    val zoom: Float = MIN_COVER_ZOOM,
    val panX: Float = 0f,
    val panY: Float = 0f,
) {
    fun normalized(): CoverCropTransform =
        CoverCropTransform(
            zoom = zoom.coerceIn(MIN_COVER_ZOOM, MAX_COVER_ZOOM),
            panX = panX.coerceIn(-1f, 1f),
            panY = panY.coerceIn(-1f, 1f),
        )
}

data class NormalizedCropRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
)

private val SUPPORTED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif")
private val SUPPORTED_MIME_TYPES =
    setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
        "image/heic",
        "image/heif",
    )

fun validateCoverImageInput(
    fileName: String?,
    mimeType: String?,
    sizeBytes: Long,
): CoverValidationError? =
    when {
        sizeBytes <= 0L -> CoverValidationError.UNREADABLE
        sizeBytes > MAX_COVER_FILE_BYTES -> CoverValidationError.FILE_TOO_LARGE
        else -> {
            val normalizedMime = mimeType?.lowercase()?.substringBefore(';')?.trim()
            val extension = fileName?.substringAfterLast('.', "")?.lowercase()?.trim()
            val typeAllowed =
                when {
                    !normalizedMime.isNullOrBlank() -> normalizedMime in SUPPORTED_MIME_TYPES
                    !extension.isNullOrBlank() -> extension in SUPPORTED_EXTENSIONS
                    else -> false
                }
            if (typeAllowed) null else CoverValidationError.UNSUPPORTED_TYPE
        }
    }

fun computeSubsampleFactor(
    srcWidth: Int,
    srcHeight: Int,
    maxDimPx: Int,
): Int {
    if (srcWidth <= 0 || srcHeight <= 0 || maxDimPx <= 0) return 1
    var sample = 1
    val largest = max(srcWidth, srcHeight)
    while (largest / (sample * 2) >= maxDimPx) {
        sample *= 2
    }
    return sample
}

/**
 * Computes the normalized [0..1] crop rectangle inside an image of dimensions [imageWidth]x[imageHeight]
 * for a square viewport with [transform]. Guarantees the resulting crop never exceeds image bounds.
 */
fun computeSquareCropRect(
    imageWidth: Int,
    imageHeight: Int,
    transform: CoverCropTransform,
): NormalizedCropRect {
    require(imageWidth > 0 && imageHeight > 0) { "Image dimensions must be positive" }
    val clamped = transform.normalized()
    val minSide = min(imageWidth, imageHeight).toFloat()
    val cropSidePx = minSide / clamped.zoom

    val normWidth = (cropSidePx / imageWidth.toFloat()).coerceIn(0f, 1f)
    val normHeight = (cropSidePx / imageHeight.toFloat()).coerceIn(0f, 1f)

    val maxOffsetX = ((1f - normWidth) / 2f).coerceAtLeast(0f)
    val maxOffsetY = ((1f - normHeight) / 2f).coerceAtLeast(0f)

    // Pan moves the image under the fixed crop mask: positive panX shifts image right,
    // which moves the crop window left in image coordinates.
    val centerX = 0.5f - clamped.panX * maxOffsetX
    val centerY = 0.5f - clamped.panY * maxOffsetY

    val left = (centerX - normWidth / 2f).coerceIn(0f, (1f - normWidth).coerceAtLeast(0f))
    val top = (centerY - normHeight / 2f).coerceIn(0f, (1f - normHeight).coerceAtLeast(0f))

    return NormalizedCropRect(
        left = left,
        top = top,
        width = normWidth,
        height = normHeight,
    )
}
