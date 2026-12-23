@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share.qr

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.ic_melo_mark
import com.github.adriianh.melo.resources.share_a11y_qr_code
import com.github.adriianh.melo.resources.share_qr_scan_caption
import com.github.adriianh.melo.ui.share.ShareCardTheme
import com.github.adriianh.melo.ui.share.cards.ShareCardArtworkTile
import com.github.adriianh.melo.ui.share.cards.ShareCardAtmosphereBackground
import com.github.adriianh.melo.ui.share.cards.rankingCategoryShape
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.floor

internal const val QR_QUIET_ZONE_MODULES = 4
internal const val QR_LOGO_MAX_WIDTH_FRACTION = 0.18f

private val QrDarkInk = Color(0xFF1A1917)
private val QrLightBg = Color(0xFFFFFFFF)

/**
 * Renders a scannable dark-on-light QR code with a strict 4-module white quiet zone
 * and an optional centered Melo mark (<= 18% of QR matrix width, EC auto-upgraded to H).
 */
@Composable
internal fun QrCodeCanvas(
    url: String,
    title: String,
    includeLogo: Boolean,
    cornerRadius: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    val ecc = if (includeLogo) QrEcc.HIGH else QrEcc.QUARTILE
    val matrix = remember(url, ecc) { runCatching { QrCodeEncoder.encodeText(url, ecc) }.getOrNull() }
    val description = stringResource(Res.string.share_a11y_qr_code, title)

    BoxWithConstraints(
        modifier =
            modifier
                .clip(RoundedCornerShape(cornerRadius))
                .background(QrLightBg)
                .semantics(mergeDescendants = true) {
                    contentDescription = description
                },
        contentAlignment = Alignment.Center,
    ) {
        if (matrix != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(color = QrLightBg)
                val totalModules = matrix.size + QR_QUIET_ZONE_MODULES * 2
                val canvasMin = minOf(size.width, size.height)
                val modulePx = floor(canvasMin / totalModules.toFloat()).coerceAtLeast(1f)
                val totalDrawnPx = modulePx * totalModules
                val originX = floor((size.width - totalDrawnPx) / 2f)
                val originY = floor((size.height - totalDrawnPx) / 2f)
                val quietOffset = QR_QUIET_ZONE_MODULES * modulePx

                for (y in 0 until matrix.size) {
                    for (x in 0 until matrix.size) {
                        if (matrix.getModule(x, y)) {
                            drawRect(
                                color = QrDarkInk,
                                topLeft =
                                    Offset(
                                        x = originX + quietOffset + x * modulePx,
                                        y = originY + quietOffset + y * modulePx,
                                    ),
                                size = Size(width = modulePx + 0.35f, height = modulePx + 0.35f),
                            )
                        }
                    }
                }
            }

            if (includeLogo) {
                val matrixFraction =
                    matrix.size.toFloat() / (matrix.size + QR_QUIET_ZONE_MODULES * 2).toFloat()
                val badgeSide = minOf(maxWidth, maxHeight) * matrixFraction * QR_LOGO_MAX_WIDTH_FRACTION
                Box(
                    modifier =
                        Modifier
                            .size(badgeSide)
                            .clip(RoundedCornerShape(badgeSide * 0.26f))
                            .background(QrLightBg)
                            .border(1.5.dp, QrDarkInk.copy(alpha = 0.14f), RoundedCornerShape(badgeSide * 0.26f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_melo_mark),
                        contentDescription = null,
                        tint = QrDarkInk,
                        modifier = Modifier.size(badgeSide * 0.62f),
                    )
                }
            }
        }
    }
}

/**
 * Clean 1:1 (360×360 dp at Density 3f -> 1080×1080 px) shareable QR poster card for PNG export.
 */
@Composable
internal fun QrSharePosterCard(
    url: String,
    title: String,
    subtitle: String,
    includeLogo: Boolean,
    theme: ShareCardTheme,
    artwork: ImageBitmap? = null,
    tab: RankingTab = RankingTab.SONGS,
    modifier: Modifier = Modifier,
) {
    ShareCardAtmosphereBackground(
        theme = theme,
        glowCenterXFraction = 0.50f,
        glowCenterYFraction = 0.16f,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            ) {
                ShareCardArtworkTile(
                    bitmap = artwork,
                    title = title,
                    theme = theme,
                    size = 42.dp,
                    shape = rankingCategoryShape(tab),
                )
                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = MeloType.titleMedium.copy(fontSize = 17.sp),
                        fontWeight = FontWeight.Black,
                        color = theme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MeloType.body.copy(fontSize = 11.5.sp),
                            color = theme.onSurfaceSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            QrCodeCanvas(
                url = url,
                title = title,
                includeLogo = includeLogo,
                modifier = Modifier.size(214.dp),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(theme.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_melo_mark),
                        contentDescription = null,
                        tint = theme.onAccent,
                        modifier = Modifier.size(12.dp),
                    )
                }
                Text(
                    text = "Melo · ${stringResource(Res.string.share_qr_scan_caption)}",
                    style = MeloType.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = theme.onSurfaceSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
