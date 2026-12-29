package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.github.adriianh.core.domain.model.THEME_EXPORT_MAX_BYTES
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.io.FilenameFilter

@Composable
actual fun rememberThemeFileExporter(onResult: (ThemeFileExportOutcome) -> Unit): (String, String) -> Unit =
    remember(onResult) {
        { fileName, json ->
            runCatching {
                val normalized =
                    if (fileName.endsWith(".json", ignoreCase = true)) {
                        fileName
                    } else {
                        "$fileName$MELO_THEME_FILE_EXTENSION"
                    }
                val dialog = FileDialog(null as Frame?, "Exportar tema de Melo", FileDialog.SAVE)
                dialog.file = normalized
                dialog.isVisible = true
                val dir = dialog.directory
                val picked = dialog.file
                if (dir != null && picked != null) {
                    val targetName =
                        if (picked.endsWith(".json", ignoreCase = true)) {
                            picked
                        } else {
                            "$picked$MELO_THEME_FILE_EXTENSION"
                        }
                    File(dir, targetName).writeText(json, Charsets.UTF_8)
                    onResult(ThemeFileExportOutcome.Saved)
                } else {
                    onResult(ThemeFileExportOutcome.Cancelled)
                }
            }.onFailure {
                onResult(ThemeFileExportOutcome.Error(it.message ?: "Export failed"))
            }
        }
    }

@Composable
actual fun rememberThemeFileImporter(onResult: (ThemeFileImportOutcome) -> Unit): () -> Unit =
    remember(onResult) {
        {
            runCatching {
                val dialog = FileDialog(null as Frame?, "Importar tema de Melo", FileDialog.LOAD)
                dialog.filenameFilter =
                    FilenameFilter { _, name ->
                        name.endsWith(".json", ignoreCase = true)
                    }
                dialog.isVisible = true
                val dir = dialog.directory
                val picked = dialog.file
                if (dir != null && picked != null) {
                    val file = File(dir, picked)
                    if (file.length() > THEME_EXPORT_MAX_BYTES) {
                        onResult(ThemeFileImportOutcome.Error("Theme file exceeds 2 MB"))
                    } else {
                        onResult(
                            ThemeFileImportOutcome.Loaded(
                                json = file.readText(Charsets.UTF_8),
                                fileName = file.name,
                            ),
                        )
                    }
                } else {
                    onResult(ThemeFileImportOutcome.Cancelled)
                }
            }.onFailure {
                onResult(ThemeFileImportOutcome.Error(it.message ?: "Import failed"))
            }
        }
    }
