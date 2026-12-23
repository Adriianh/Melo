@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_action_copy
import com.github.adriianh.melo.resources.share_action_save_image
import com.github.adriianh.melo.resources.share_action_share
import com.github.adriianh.melo.resources.share_feedback_copy_failed
import com.github.adriianh.melo.resources.share_feedback_export_failed
import com.github.adriianh.melo.resources.share_feedback_image_copied
import com.github.adriianh.melo.resources.share_feedback_image_saved
import com.github.adriianh.melo.resources.share_feedback_image_shared
import com.github.adriianh.melo.resources.share_feedback_link_copied
import com.github.adriianh.melo.resources.share_feedback_link_open_failed
import com.github.adriianh.melo.resources.share_footer_local_notice
import com.github.adriianh.melo.resources.share_zero_fields_hint
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DesktopShareFooter(
    state: ShareUiState,
    onExport: (ShareExportAction) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ShareFooterStatus(
            state = state,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = { onExport(ShareExportAction.SAVE) },
                enabled = state.canExport,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, ShareDialogColors.Border),
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        contentColor = ShareDialogColors.TextPrimary,
                        disabledContentColor = ShareDialogColors.TextMuted,
                    ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.share_action_save_image),
                    style = MeloType.labelMedium,
                )
            }

            OutlinedButton(
                onClick = { onExport(ShareExportAction.COPY) },
                enabled = state.canExport,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, ShareDialogColors.Border),
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        contentColor = ShareDialogColors.TextPrimary,
                        disabledContentColor = ShareDialogColors.TextMuted,
                    ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.share_action_copy),
                    style = MeloType.labelMedium,
                )
            }

            Button(
                onClick = { onExport(ShareExportAction.SHARE) },
                enabled = state.canExport,
                shape = RoundedCornerShape(999.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = ShareDialogColors.Accent,
                        contentColor = ShareDialogColors.OnAccent,
                        disabledContainerColor = ShareDialogColors.SurfaceTrack,
                        disabledContentColor = ShareDialogColors.TextMuted,
                    ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                if (state.isExporting) {
                    CircularProgressIndicator(
                        color = ShareDialogColors.OnAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.share_action_share),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
internal fun CompactShareActionBar(
    state: ShareUiState,
    onExport: (ShareExportAction) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.isZeroFieldsSelected || state.feedback != null) {
            ShareFooterStatus(state = state)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = { onExport(ShareExportAction.SAVE) },
                enabled = state.canExport,
                shape = CircleShape,
                color = ShareDialogColors.SurfaceTrack,
                border = BorderStroke(1.dp, ShareDialogColors.Border),
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = stringResource(Res.string.share_action_save_image),
                        tint = if (state.canExport) ShareDialogColors.TextPrimary else ShareDialogColors.TextMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Surface(
                onClick = { onExport(ShareExportAction.COPY) },
                enabled = state.canExport,
                shape = CircleShape,
                color = ShareDialogColors.SurfaceTrack,
                border = BorderStroke(1.dp, ShareDialogColors.Border),
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(Res.string.share_action_copy),
                        tint = if (state.canExport) ShareDialogColors.TextPrimary else ShareDialogColors.TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Button(
                onClick = { onExport(ShareExportAction.SHARE) },
                enabled = state.canExport,
                shape = RoundedCornerShape(999.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = ShareDialogColors.Accent,
                        contentColor = ShareDialogColors.OnAccent,
                        disabledContainerColor = ShareDialogColors.SurfaceTrack,
                        disabledContentColor = ShareDialogColors.TextMuted,
                    ),
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                if (state.isExporting) {
                    CircularProgressIndicator(
                        color = ShareDialogColors.OnAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.share_action_share),
                    style = MeloType.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
internal fun ShareFooterStatus(
    state: ShareUiState,
    modifier: Modifier = Modifier,
) {
    val feedback = state.feedback
    when {
        feedback != null -> {
            Text(
                text = shareFeedbackText(feedback.message),
                style = MeloType.labelMedium,
                color =
                    if (feedback.kind == ShareFeedbackKind.ERROR) {
                        ShareDialogColors.ErrorText
                    } else {
                        ShareDialogColors.Accent
                    },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier,
            )
        }

        state.isZeroFieldsSelected -> {
            Text(
                text = stringResource(Res.string.share_zero_fields_hint),
                style = MeloType.labelMedium,
                color = ShareDialogColors.Accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier,
            )
        }

        else -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = ShareDialogColors.TextMuted,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(Res.string.share_footer_local_notice),
                    style = MeloType.body.copy(fontSize = 12.sp),
                    color = ShareDialogColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun shareFeedbackText(message: ShareFeedbackMessage): String =
    when (message) {
        ShareFeedbackMessage.IMAGE_SHARED -> stringResource(Res.string.share_feedback_image_shared)
        ShareFeedbackMessage.IMAGE_SAVED -> stringResource(Res.string.share_feedback_image_saved)
        ShareFeedbackMessage.IMAGE_COPIED -> stringResource(Res.string.share_feedback_image_copied)
        ShareFeedbackMessage.IMAGE_COPY_FAILED -> stringResource(Res.string.share_feedback_copy_failed)
        ShareFeedbackMessage.IMAGE_EXPORT_FAILED -> stringResource(Res.string.share_feedback_export_failed)
        ShareFeedbackMessage.LINK_COPIED -> stringResource(Res.string.share_feedback_link_copied)
        ShareFeedbackMessage.LINK_OPEN_FAILED -> stringResource(Res.string.share_feedback_link_open_failed)
    }
