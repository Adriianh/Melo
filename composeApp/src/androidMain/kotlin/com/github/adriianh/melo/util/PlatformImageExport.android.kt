package com.github.adriianh.melo.util

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

actual fun ImageBitmap.encodeToPng(): ByteArray {
    val stream = ByteArrayOutputStream()
    asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, stream)
    return stream.toByteArray()
}

@Composable
actual fun rememberPlatformImageExporter(): PlatformImageExporter {
    val context = LocalContext.current
    return remember(context) { AndroidPlatformImageExporter(context) }
}

private class AndroidPlatformImageExporter(
    private val context: Context,
) : PlatformImageExporter {
    override suspend fun shareImage(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome =
        runCatching {
            val uri =
                withContext(Dispatchers.IO) {
                    val dir = File(context.cacheDir, "share").apply { mkdirs() }
                    val file = File(dir, fileName)
                    file.writeBytes(pngBytes)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }
            withContext(Dispatchers.Main) {
                val sendIntent =
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                val chooser =
                    Intent.createChooser(sendIntent, null).apply {
                        if (context !is Activity) {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    }
                context.startActivity(chooser)
            }
            ImageExportOutcome.SHARED
        }.getOrElse { ImageExportOutcome.FAILED }

    override suspend fun saveImageToGallery(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome =
        withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    saveWithMediaStore(pngBytes, fileName)
                } else {
                    saveLegacyPictures(pngBytes, fileName)
                }
            }.getOrElse { ImageExportOutcome.FAILED }
        }

    override suspend fun copyImageToClipboard(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome =
        runCatching {
            val uri =
                withContext(Dispatchers.IO) {
                    val dir = File(context.cacheDir, "share").apply { mkdirs() }
                    val file = File(dir, fileName)
                    file.writeBytes(pngBytes)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }
            withContext(Dispatchers.Main) {
                val clipboard =
                    context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        ?: return@withContext ImageExportOutcome.FAILED
                val clip = ClipData.newUri(context.contentResolver, "Melo", uri)
                clipboard.setPrimaryClip(clip)
                ImageExportOutcome.COPIED_TO_CLIPBOARD
            }
        }.getOrElse { ImageExportOutcome.FAILED }

    private fun saveWithMediaStore(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome {
        val resolver = context.contentResolver
        val values =
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Melo")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        val uri =
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return ImageExportOutcome.FAILED
        return try {
            resolver.openOutputStream(uri)?.use { out ->
                out.write(pngBytes)
            } ?: return ImageExportOutcome.FAILED
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            ImageExportOutcome.SAVED
        } catch (_: Exception) {
            resolver.delete(uri, null, null)
            ImageExportOutcome.FAILED
        }
    }

    @Suppress("DEPRECATION")
    private fun saveLegacyPictures(
        pngBytes: ByteArray,
        fileName: String,
    ): ImageExportOutcome {
        val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val meloDir = File(picturesDir, "Melo").apply { mkdirs() }
        val target = File(meloDir, fileName)
        target.writeBytes(pngBytes)
        MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf("image/png"), null)
        return ImageExportOutcome.SAVED
    }
}
