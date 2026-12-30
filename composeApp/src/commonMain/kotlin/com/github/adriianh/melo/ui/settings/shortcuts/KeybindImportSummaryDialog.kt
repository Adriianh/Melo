@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.shortcuts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.shortcuts.KeybindImportPreview
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.shortcuts_import_applied_count
import com.github.adriianh.melo.resources.shortcuts_import_confirm
import com.github.adriianh.melo.resources.shortcuts_import_conflicts_count
import com.github.adriianh.melo.resources.shortcuts_import_reserved_count
import com.github.adriianh.melo.resources.shortcuts_import_title
import com.github.adriianh.melo.resources.shortcuts_import_unknown_count
import com.github.adriianh.melo.shortcuts.meloModalKeyboardNavigation
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun KeybindImportSummaryDialog(
    preview: KeybindImportPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.meloModalKeyboardNavigation(),
        containerColor = MeloColors.modalSurface,
        title = {
            Text(
                text = stringResource(Res.string.shortcuts_import_title),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ImportSummaryRow(
                    icon = Icons.Default.Check,
                    tint = accent,
                    text = stringResource(Res.string.shortcuts_import_applied_count, preview.appliedCount),
                )
                if (preview.overwrittenConflictsCount > 0) {
                    ImportSummaryRow(
                        icon = Icons.Default.WarningAmber,
                        tint = accent,
                        text =
                            stringResource(
                                Res.string.shortcuts_import_conflicts_count,
                                preview.overwrittenConflictsCount,
                            ),
                    )
                }
                if (preview.droppedReservedCount > 0) {
                    ImportSummaryRow(
                        icon = Icons.Default.Info,
                        tint = MeloColors.textSecondary,
                        text =
                            stringResource(
                                Res.string.shortcuts_import_reserved_count,
                                preview.droppedReservedCount,
                            ),
                    )
                }
                if (preview.ignoredUnknownIds.isNotEmpty()) {
                    ImportSummaryRow(
                        icon = Icons.Default.Info,
                        tint = MeloColors.textSecondary,
                        text =
                            stringResource(
                                Res.string.shortcuts_import_unknown_count,
                                preview.ignoredUnknownIds.size,
                            ),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = preview.appliedCount > 0,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
            ) {
                Text(text = stringResource(Res.string.shortcuts_import_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(Res.string.common_action_cancel),
                    color = MeloColors.textSecondary,
                )
            }
        },
    )
}

@Composable
private fun ImportSummaryRow(
    icon: ImageVector,
    tint: Color,
    text: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MeloType.body,
            color = MeloColors.textPrimary,
        )
    }
}
