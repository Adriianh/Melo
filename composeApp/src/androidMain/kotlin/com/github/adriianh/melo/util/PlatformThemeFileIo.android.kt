package com.github.adriianh.melo.util

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.github.adriianh.core.domain.model.THEME_EXPORT_MAX_BYTES

@Composable
actual fun rememberThemeFileExporter(onResult: (ThemeFileExportOutcome) -> Unit): (String, String) -> Unit {
    val context = LocalContext.current
    var pendingJson by remember { mutableStateOf<String?>(null) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val payload = pendingJson
            pendingJson = null
            if (uri == null || payload == null) {
                onResult(ThemeFileExportOutcome.Cancelled)
                return@rememberLauncherForActivityResult
            }
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(payload.encodeToByteArray())
                } ?: error("Unable to open output stream")
                onResult(ThemeFileExportOutcome.Saved)
            }.onFailure {
                onResult(ThemeFileExportOutcome.Error(it.message ?: "Export failed"))
            }
        }
    return remember(launcher) {
        { fileName, json ->
            pendingJson = json
            val normalized =
                if (fileName.endsWith(".json", ignoreCase = true)) {
                    fileName
                } else {
                    "$fileName$MELO_THEME_FILE_EXTENSION"
                }
            runCatching {
                launcher.launch(normalized)
            }.onFailure {
                pendingJson = null
                onResult(ThemeFileExportOutcome.Error(it.message ?: "Unable to launch export picker"))
            }
        }
    }
}

@Composable
actual fun rememberThemeFileImporter(onResult: (ThemeFileImportOutcome) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) {
                onResult(ThemeFileImportOutcome.Cancelled)
                return@rememberLauncherForActivityResult
            }
            runCatching {
                var displayName: String? = null
                var reportedSize = 0L
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
                        if (sizeIdx >= 0) reportedSize = cursor.getLong(sizeIdx)
                    }
                }
                if (reportedSize > THEME_EXPORT_MAX_BYTES) {
                    error("Theme file exceeds 2 MB")
                }
                val bytes =
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readNBytes(THEME_EXPORT_MAX_BYTES + 1)
                    } ?: error("Unable to open theme file")
                if (bytes.size > THEME_EXPORT_MAX_BYTES) {
                    error("Theme file exceeds 2 MB")
                }
                onResult(ThemeFileImportOutcome.Loaded(bytes.decodeToString(), displayName))
            }.onFailure {
                onResult(ThemeFileImportOutcome.Error(it.message ?: "Import failed"))
            }
        }
    return remember(launcher) {
        {
            runCatching {
                launcher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }.onFailure {
                onResult(ThemeFileImportOutcome.Error(it.message ?: "Unable to open theme picker"))
            }
        }
    }
}
