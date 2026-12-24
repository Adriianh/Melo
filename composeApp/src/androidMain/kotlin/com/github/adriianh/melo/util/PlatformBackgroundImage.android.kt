package com.github.adriianh.melo.util

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.github.adriianh.core.domain.model.AppearanceContrastMath
import com.github.adriianh.core.platform.AndroidAppContext
import com.github.adriianh.core.util.MeloDispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.roundToInt

private const val BG_JPEG_QUALITY = 88
private const val BG_EXPORT_JPEG_QUALITY = 80
private const val LOW_MEMORY_CLASS_MB = 192
private const val LUMINANCE_SAMPLE_PX = 64

@Composable
actual fun rememberBackgroundImagePicker(onResult: (PickedBackgroundResult) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri == null) {
                onResult(PickedBackgroundResult.Cancelled)
                return@rememberLauncherForActivityResult
            }
            onResult(inspectPickedUri(context, uri))
        }
    return remember(launcher) {
        {
            runCatching {
                launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }.onFailure {
                onResult(PickedBackgroundResult.Error(it.message ?: "Unable to open picker"))
            }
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
            val context =
                AndroidAppContext.application ?: error("Android application context not initialized")
            val uri = sourceRef.toUri()
            val decoded =
                decodeSubsampledAndroid(context, uri, maxLongSidePx)
                    ?: error("Unable to decode background image")
            val displayName = queryDisplayName(context, uri)
            saveAndroidBackground(context, decoded, slot, displayName, maxLongSidePx)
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
            val context =
                AndroidAppContext.application ?: error("Android application context not initialized")
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                error("Invalid image bytes")
            }
            val sample = computeSubsampleFactor(bounds.outWidth, bounds.outHeight, maxLongSidePx)
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded =
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    ?: error("Unable to decode image bytes")
            saveAndroidBackground(context, decoded, slot, displayName, maxLongSidePx)
        }
    }

actual suspend fun exportStoredBackgroundImageBase64(
    fileName: String,
    maxLongSidePx: Int,
): String? =
    withContext(MeloDispatchers.IO) {
        val safeName = sanitizeStoredBackgroundFileName(fileName) ?: return@withContext null
        val context = AndroidAppContext.application ?: return@withContext null
        runCatching {
            val file = File(backgroundsDir(context), safeName)
            if (!file.exists()) return@withContext null
            val decoded = decodeSubsampledFile(file, maxLongSidePx) ?: return@withContext null
            val (targetW, targetH) = computeDownsampledDimensions(decoded.width, decoded.height, maxLongSidePx)
            val scaled = if (targetW != decoded.width || targetH != decoded.height) decoded.scale(targetW, targetH) else decoded
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, BG_EXPORT_JPEG_QUALITY, out)
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

actual suspend fun loadStoredBackgroundBitmap(
    fileName: String,
    maxLongSidePx: Int,
    blurPx: Float,
): ImageBitmap? =
    withContext(MeloDispatchers.IO) {
        val safeName = sanitizeStoredBackgroundFileName(fileName) ?: return@withContext null
        val context = AndroidAppContext.application ?: return@withContext null
        runCatching {
            val file = File(backgroundsDir(context), safeName)
            if (!file.exists()) return@withContext null
            val decoded = decodeSubsampledFile(file, maxLongSidePx) ?: return@withContext null
            val (targetW, targetH) = computeDownsampledDimensions(decoded.width, decoded.height, maxLongSidePx)
            val scaled =
                if (targetW != decoded.width || targetH != decoded.height) {
                    decoded.scale(targetW, targetH).also { decoded.recycle() }
                } else {
                    decoded
                }
            val mutable =
                if (scaled.config == Bitmap.Config.ARGB_8888 && scaled.isMutable) {
                    scaled
                } else {
                    scaled.copy(Bitmap.Config.ARGB_8888, true).also { scaled.recycle() }
                }
            val radius = blurPx.roundToInt().coerceAtLeast(0)
            if (radius > 0) {
                val pixels = IntArray(mutable.width * mutable.height)
                mutable.getPixels(pixels, 0, mutable.width, 0, 0, mutable.width, mutable.height)
                blurArgbPixelsInPlace(pixels, mutable.width, mutable.height, radius)
                mutable.setPixels(pixels, 0, mutable.width, 0, 0, mutable.width, mutable.height)
            }
            mutable.asImageBitmap()
        }.getOrNull()
    }

actual fun deleteStoredBackgroundImage(fileName: String?) {
    val safeName = sanitizeStoredBackgroundFileName(fileName) ?: return
    val context = AndroidAppContext.application ?: return
    runCatching {
        val dir = backgroundsDir(context).canonicalFile
        val target = File(dir, safeName).canonicalFile
        if (target.startsWith(dir) && target.isFile) {
            target.delete()
        }
    }
}

actual fun listStoredBackgroundImages(): List<String> {
    val context = AndroidAppContext.application ?: return emptyList()
    return runCatching {
        backgroundsDir(context)
            .listFiles()
            ?.filter { it.isFile && it.name.startsWith("bg_") }
            ?.map { it.name }
            .orEmpty()
    }.getOrDefault(emptyList())
}

actual fun isThumbnailBlurCostly(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val context = AndroidAppContext.application ?: return false
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
    return am.isLowRamDevice || am.memoryClass < LOW_MEMORY_CLASS_MB
}

private fun backgroundsDir(context: Context): File = File(context.filesDir, "backgrounds").apply { mkdirs() }

private fun saveAndroidBackground(
    context: Context,
    decoded: Bitmap,
    slot: BackgroundImageSlot,
    displayName: String?,
    maxLongSidePx: Int,
): ImportedBackgroundImage {
    val (targetW, targetH) = computeDownsampledDimensions(decoded.width, decoded.height, maxLongSidePx)
    val scaled =
        if (targetW != decoded.width || targetH != decoded.height) {
            decoded.scale(targetW, targetH).also { decoded.recycle() }
        } else {
            decoded
        }
    val sampleBitmap = scaled.scale(LUMINANCE_SAMPLE_PX, LUMINANCE_SAMPLE_PX)
    val samplePixels = IntArray(LUMINANCE_SAMPLE_PX * LUMINANCE_SAMPLE_PX)
    sampleBitmap.getPixels(samplePixels, 0, LUMINANCE_SAMPLE_PX, 0, 0, LUMINANCE_SAMPLE_PX, LUMINANCE_SAMPLE_PX)
    val meanLuminance = AppearanceContrastMath.meanRelativeLuminance(samplePixels)
    if (sampleBitmap !== scaled) sampleBitmap.recycle()

    val fileName = "bg_${slot.prefix}_${UUID.randomUUID()}.jpg"
    val destFile = File(backgroundsDir(context), fileName)
    FileOutputStream(destFile).use { out ->
        scaled.compress(Bitmap.CompressFormat.JPEG, BG_JPEG_QUALITY, out)
    }
    val finalW = scaled.width
    val finalH = scaled.height
    scaled.recycle()

    return ImportedBackgroundImage(
        fileName = fileName,
        displayName = displayName,
        widthPx = finalW,
        heightPx = finalH,
        sizeBytes = destFile.length(),
        meanLuminance = meanLuminance,
    )
}

private fun inspectPickedUri(
    context: Context,
    uri: Uri,
): PickedBackgroundResult {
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
    return PickedBackgroundResult.Success(
        sourceRef = uri.toString(),
        fileName = fileName,
        sizeBytes = sizeBytes,
    )
}

private fun queryDisplayName(
    context: Context,
    uri: Uri,
): String? {
    if (uri.scheme == "file") return uri.path?.let { File(it).name }
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull()
}

private fun decodeSubsampledAndroid(
    context: Context,
    uri: Uri,
    maxLongSidePx: Int,
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openBgInputStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val sample = computeSubsampleFactor(bounds.outWidth, bounds.outHeight, maxLongSidePx)
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return openBgInputStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}

private fun decodeSubsampledFile(
    file: File,
    maxLongSidePx: Int,
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val sample = computeSubsampleFactor(bounds.outWidth, bounds.outHeight, maxLongSidePx)
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(file.absolutePath, opts)
}

private fun openBgInputStream(
    context: Context,
    uri: Uri,
) = if (uri.scheme == "file" && uri.path != null) {
    File(uri.path!!).inputStream()
} else {
    context.contentResolver.openInputStream(uri)
}
