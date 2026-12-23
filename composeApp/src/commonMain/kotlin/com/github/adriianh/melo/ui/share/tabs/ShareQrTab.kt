@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_preview_caption
import com.github.adriianh.melo.resources.share_qr_ecc_note
import com.github.adriianh.melo.resources.share_qr_include_logo
import com.github.adriianh.melo.resources.share_qr_subtitle
import com.github.adriianh.melo.ui.share.ShareDialogColors
import com.github.adriianh.melo.ui.share.ShareSectionLabel
import com.github.adriianh.melo.ui.share.ShareToggleChip
import com.github.adriianh.melo.ui.share.ShareUiState
import com.github.adriianh.melo.ui.share.qr.QrCodeCanvas
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ShareQrTab(
    state: ShareUiState,
    compact: Boolean,
    onToggleIncludeLogo: () -> Unit,
    onSwitchToCard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val url = state.publicUrl
    if (url.isNullOrBlank()) {
        SharePrivateItemEmptyState(
            onSwitchToCard = onSwitchToCard,
            modifier = modifier,
        )
        return
    }

    if (compact) {
        Column(
            modifier = modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(ShareDialogColors.SurfacePreviewWell)
                        .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QrCodeCanvas(
                    url = url,
                    title = state.displayTitle,
                    includeLogo = state.qrIncludeLogo,
                    modifier = Modifier.size(210.dp),
                )
                Text(
                    text = stringResource(Res.string.share_preview_caption, 1080, 1080),
                    style = MeloType.labelSmall.copy(fontSize = 11.sp),
                    color = ShareDialogColors.TextMuted,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareToggleChip(
                    label = stringResource(Res.string.share_qr_include_logo),
                    checked = state.qrIncludeLogo,
                    onToggle = onToggleIncludeLogo,
                    minHeight = 48.dp,
                )
                Text(
                    text = stringResource(Res.string.share_qr_ecc_note),
                    style = MeloType.labelSmall,
                    color = ShareDialogColors.TextMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier =
                    Modifier
                        .width(340.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(ShareDialogColors.SurfacePreviewWell)
                        .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QrCodeCanvas(
                    url = url,
                    title = state.displayTitle,
                    includeLogo = state.qrIncludeLogo,
                    modifier = Modifier.size(240.dp),
                )
                Text(
                    text = stringResource(Res.string.share_preview_caption, 1080, 1080),
                    style = MeloType.labelSmall.copy(fontSize = 11.sp),
                    color = ShareDialogColors.TextMuted,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = state.displayTitle,
                    style = MeloType.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = ShareDialogColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.share_qr_subtitle),
                    style = MeloType.body,
                    color = ShareDialogColors.TextSecondary,
                )
                ShareSectionLabel(text = stringResource(Res.string.share_qr_include_logo))
                ShareToggleChip(
                    label = stringResource(Res.string.share_qr_include_logo),
                    checked = state.qrIncludeLogo,
                    onToggle = onToggleIncludeLogo,
                    minHeight = 44.dp,
                )
                Text(
                    text = stringResource(Res.string.share_qr_ecc_note),
                    style = MeloType.labelSmall,
                    color = ShareDialogColors.TextMuted,
                )
            }
        }
    }
}
