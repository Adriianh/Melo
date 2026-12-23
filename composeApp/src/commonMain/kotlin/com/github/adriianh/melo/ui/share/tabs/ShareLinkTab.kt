@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_action_share
import com.github.adriianh.melo.resources.share_entity_type_album
import com.github.adriianh.melo.resources.share_entity_type_artist
import com.github.adriianh.melo.resources.share_entity_type_playlist
import com.github.adriianh.melo.resources.share_entity_type_song
import com.github.adriianh.melo.resources.share_link_action_copy
import com.github.adriianh.melo.resources.share_link_action_open
import com.github.adriianh.melo.resources.share_private_body
import com.github.adriianh.melo.resources.share_private_cta_card
import com.github.adriianh.melo.resources.share_private_title
import com.github.adriianh.melo.ui.share.ShareDialogColors
import com.github.adriianh.melo.ui.share.ShareUiState
import com.github.adriianh.melo.ui.share.cards.ShareCardArtworkTile
import com.github.adriianh.melo.ui.share.cards.rankingCategoryShape
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ShareLinkTab(
    state: ShareUiState,
    compact: Boolean,
    onCopyLink: (String) -> Unit,
    onOpenLink: (String) -> Unit,
    onShareLink: (String) -> Unit,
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

    val minTouch = if (compact) 48.dp else 44.dp
    val artworkBitmap = state.heroArtworkUrl?.let { state.preloadedArtworks[it] }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ShareDialogColors.SurfaceCard,
            border = BorderStroke(1.dp, ShareDialogColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ShareCardArtworkTile(
                    bitmap = artworkBitmap,
                    title = state.displayTitle,
                    theme = state.cardTheme,
                    size = 64.dp,
                    shape = rankingCategoryShape(state.selectedTab),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(ShareDialogColors.ChipSelectedBg)
                                .border(1.dp, ShareDialogColors.ChipSelectedBorder, RoundedCornerShape(999.dp))
                                .padding(horizontal = 9.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = shareEntityTypeLabel(state.selectedTab),
                            style = MeloType.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = ShareDialogColors.ChipSelectedText,
                        )
                    }
                    Text(
                        text = state.displayTitle,
                        style = MeloType.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ShareDialogColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.displaySubtitle.isNotBlank()) {
                        Text(
                            text = state.displaySubtitle,
                            style = MeloType.body,
                            color = ShareDialogColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ShareDialogColors.SurfacePreviewWell,
            border = BorderStroke(1.dp, ShareDialogColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SelectionContainer(modifier = Modifier.weight(1f)) {
                    Text(
                        text = url,
                        style = MeloType.body.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                        color = ShareDialogColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { onCopyLink(url) },
                    modifier = Modifier.size(minTouch),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(Res.string.share_link_action_copy),
                        tint = ShareDialogColors.Accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (compact) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onCopyLink(url) },
                    shape = RoundedCornerShape(999.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = ShareDialogColors.Accent,
                            contentColor = ShareDialogColors.OnAccent,
                        ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.share_link_action_copy),
                        style = MeloType.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { onOpenLink(url) },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, ShareDialogColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ShareDialogColors.TextPrimary),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(Res.string.share_link_action_open),
                            style = MeloType.labelMedium,
                        )
                    }
                    OutlinedButton(
                        onClick = { onShareLink(url) },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, ShareDialogColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ShareDialogColors.TextPrimary),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(Res.string.share_action_share),
                            style = MeloType.labelMedium,
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                OutlinedButton(
                    onClick = { onOpenLink(url) },
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, ShareDialogColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ShareDialogColors.TextPrimary),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = minTouch),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.share_link_action_open),
                        style = MeloType.labelMedium,
                    )
                }
                OutlinedButton(
                    onClick = { onShareLink(url) },
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, ShareDialogColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ShareDialogColors.TextPrimary),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = minTouch),
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.share_action_share),
                        style = MeloType.labelMedium,
                    )
                }
                Button(
                    onClick = { onCopyLink(url) },
                    shape = RoundedCornerShape(999.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = ShareDialogColors.Accent,
                            contentColor = ShareDialogColors.OnAccent,
                        ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    modifier = Modifier.heightIn(min = minTouch),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.share_link_action_copy),
                        style = MeloType.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SharePrivateItemEmptyState(
    onSwitchToCard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ShareDialogColors.SurfaceCard,
        border = BorderStroke(1.dp, ShareDialogColors.Border),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(ShareDialogColors.SurfaceTrack)
                        .border(1.dp, ShareDialogColors.Border, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = ShareDialogColors.Accent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = stringResource(Res.string.share_private_title),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ShareDialogColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.share_private_body),
                style = MeloType.body,
                color = ShareDialogColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onSwitchToCard,
                shape = RoundedCornerShape(999.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = ShareDialogColors.Accent,
                        contentColor = ShareDialogColors.OnAccent,
                    ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier.padding(top = 4.dp).heightIn(min = 48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Style,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.share_private_cta_card),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
internal fun shareEntityTypeLabel(tab: RankingTab): String =
    when (tab) {
        RankingTab.SONGS -> stringResource(Res.string.share_entity_type_song)
        RankingTab.ALBUMS -> stringResource(Res.string.share_entity_type_album)
        RankingTab.ARTISTS -> stringResource(Res.string.share_entity_type_artist)
        RankingTab.PLAYLISTS -> stringResource(Res.string.share_entity_type_playlist)
    }
