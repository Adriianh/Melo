package com.github.adriianh.melo.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.github.adriianh.core.platform.AndroidAppContext
import com.github.adriianh.core.platform.PlatformFileSystem
import com.github.adriianh.core.util.MeloDispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.roundToInt

private const val ANDROID_JPEG_QUALITY = 90

@Composable
actual fun rememberCoverImagePicker(onResult: (PickedCoverImageResult) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri == null) {
                onResult(PickedCoverImageResult.Cancelled)
                return@rememberLauncherForActivityResult
            }
            onResult(inspectAndroidUri(context, uri))
        }
    return remember(launcher) {
        { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    }
}

@Composable
actual fun rememberCoverCameraCapture(onResult: (PickedCoverImageResult) -> Unit): (() -> Unit)? {
    val context = LocalContext.current
    var pendingFile by remember { mutableStateOf<File?>(null) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
            val file = pendingFile
            pendingFile = null
            if (!saved || file == null || !file.exists()) {
                file?.delete()
                onResult(PickedCoverImageResult.Cancelled)
                return@rememberLauncherForActivityResult
            }
            val error =
                validateCoverImageInput(
                    fileName = file.name,
                    mimeType = "image/jpeg",
                    sizeBytes = file.length(),
                )
            if (error != null) {
                file.delete()
                onResult(PickedCoverImageResult.Error(error))
            } else {
                onResult(
                    PickedCoverImageResult.Success(
                        sourceRef = PlatformFileSystem.toFileUri(file.absolutePath),
                        fileName = file.name,
                        mimeType = "image/jpeg",
                        sizeBytes = file.length(),
                    ),
                )
            }
        }
    return remember(context, launcher) {
        {
            val tempDir = File(context.cacheDir, "camera_covers").apply { mkdirs() }
            val tempFile = File(tempDir, "capture_${UUID.randomUUID()}.jpg")
            pendingFile = tempFile
            val authority = "${context.packageName}.fileprovider"
            val photoUri = FileProvider.getUriForFile(context, authority, tempFile)
            launcher.launch(photoUri)
        }
    }
}

actual suspend fun decodeCoverPreviewBitmap(
    sourceRef: String,
    maxDimensionPx: Int,
): ImageBitmap? =
    withContext(MeloDispatchers.IO) {
        val context = AndroidAppContext.application ?: return@withContext null
        runCatching {
            decodeSubsampledBitmap(context, sourceRef, maxDimensionPx)?.asImageBitmap()
        }.getOrNull()
    }

actual suspend fun cropAndSavePlaylistCover(
    sourceRef: String,
    transform: CoverCropTransform,
    outputSizePx: Int,
): Result<String> =
    withContext(MeloDispatchers.IO) {
        runCatching {
            val context =
                AndroidAppContext.application ?: error("Android application context not initialized")
            val decoded =
                decodeSubsampledBitmap(context, sourceRef, outputSizePx * 2)
                    ?: error("Unable to decode image")
            val cropRect = computeSquareCropRect(decoded.width, decoded.height, transform)
            val srcX = (cropRect.left * decoded.width).roundToInt().coerceIn(0, decoded.width - 1)
            val srcY = (cropRect.top * decoded.height).roundToInt().coerceIn(0, decoded.height - 1)
            val srcW = (cropRect.width * decoded.width).roundToInt().coerceIn(1, decoded.width - srcX)
            val srcH = (cropRect.height * decoded.height).roundToInt().coerceIn(1, decoded.height - srcY)

            val cropped = Bitmap.createBitmap(decoded, srcX, srcY, srcW, srcH)
            val scaled = cropped.scale(outputSizePx, outputSizePx)

            val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
            val destFile = File(coversDir, "playlist_cover_${UUID.randomUUID()}.jpg")
            FileOutputStream(destFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, ANDROID_JPEG_QUALITY, out)
            }
            if (scaled !== cropped) scaled.recycle()
            if (cropped !== decoded) cropped.recycle()
            decoded.recycle()

            PlatformFileSystem.toFileUri(destFile.absolutePath)
        }
    }

actual fun deletePlaylistCoverFile(coverUri: String?) {
    if (coverUri.isNullOrBlank()) return
    runCatching {
        val context = AndroidAppContext.application ?: return
        val coversDir = File(context.filesDir, "covers").canonicalFile
        val parsed = coverUri.toUri()
        val path = parsed.path ?: return
        val file = File(path)
        if (file.canonicalFile.startsWith(coversDir)) {
            file.delete()
        }
    }
}

private fun inspectAndroidUri(
    context: Context,
    uri: Uri,
): PickedCoverImageResult {
    var fileName: String? = null
    var sizeBytes = 0L
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (nameIdx >= 0) fileName = cursor.getString(nameIdx)
            if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
        }
    }
    val mimeType = context.contentResolver.getType(uri)
    val error = validateCoverImageInput(fileName, mimeType, sizeBytes)
    return if (error != null) {
        PickedCoverImageResult.Error(error)
    } else {
        PickedCoverImageResult.Success(
            sourceRef = uri.toString(),
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
        )
    }
}

private fun decodeSubsampledBitmap(
    context: Context,
    sourceRef: String,
    maxDimensionPx: Int,
): Bitmap? {
    val uri = sourceRef.toUri()
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openInputStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val sample = computeSubsampleFactor(bounds.outWidth, bounds.outHeight, maxDimensionPx)
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    return openInputStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
}

private fun openInputStream(
    context: Context,
    uri: Uri,
) = if (uri.scheme == "file" && uri.path != null) {
    File(uri.path!!).inputStream()
} else {
    context.contentResolver.openInputStream(uri)
}
