@file:Suppress("MatchingDeclarationName")

package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable

const val MELO_THEME_FILE_EXTENSION: String = ".melo-theme.json"

sealed interface ThemeFileExportOutcome {
    data object Saved : ThemeFileExportOutcome

    data object Cancelled : ThemeFileExportOutcome

    data class Error(
        val message: String,
    ) : ThemeFileExportOutcome
}

sealed interface ThemeFileImportOutcome {
    data class Loaded(
        val json: String,
        val fileName: String?,
    ) : ThemeFileImportOutcome

    data object Cancelled : ThemeFileImportOutcome

    data class Error(
        val message: String,
    ) : ThemeFileImportOutcome
}

@Composable
expect fun rememberThemeFileExporter(onResult: (ThemeFileExportOutcome) -> Unit): (String, String) -> Unit

@Composable
expect fun rememberThemeFileImporter(onResult: (ThemeFileImportOutcome) -> Unit): () -> Unit
