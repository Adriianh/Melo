@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share.cards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.ShareCardLinkOverlay
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.ic_melo_mark
import com.github.adriianh.melo.resources.share_card_qr_caption
import com.github.adriianh.melo.ui.share.ShareCardTheme
import com.github.adriianh.melo.ui.share.qr.QrCodeCanvas
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * Shared 3-stop gradient backdrop with an atmospheric radial glow and a subtle collectible inner
 * frame (editorial hairline border in light/minimal themes).
 */
@Composable
internal fun ShareCardAtmosphereBackground(
    theme: ShareCardTheme,
    glowCenterXFraction: Float = 0.78f,
    glowCenterYFraction: Float = 0.16f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to theme.gradientTop,
                        0.48f to theme.gradientMid,
                        1.0f to theme.gradientBottom,
                    ),
                ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center =
                Offset(
                    x = size.width * glowCenterXFraction,
                    y = size.height * glowCenterYFraction,
                )
            val radius = maxOf(size.width, size.height) * 0.62f
            drawRect(
                brush =
                    Brush.radialGradient(
                        colors = listOf(theme.glowColor, Color.Transparent),
                        center = center,
                        radius = radius,
                    ),
            )
            if (theme.isLight) {
                val inset = 10.dp.toPx()
                val frameRadius = 14.dp.toPx()
                drawRoundRect(
                    color = theme.border,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(frameRadius, frameRadius),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
        content()
    }
}

@Composable
internal fun ShareCardHairlineDivider(
    theme: ShareCardTheme,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(theme.border.copy(alpha = if (theme.isLight) 0.9f else 0.55f)),
    )
}

private const val CIRCLE_OPTICAL_SCALE = 1.12f

@Composable
internal fun ShareCardArtworkTile(
    bitmap: ImageBitmap?,
    title: String,
    theme: ShareCardTheme,
    size: Dp,
    shape: Shape = RoundedCornerShape(12.dp),
    showGlow: Boolean = false,
    opticalCircleBoost: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val resolvedSize =
        if (opticalCircleBoost && shape == CircleShape) {
            size * CIRCLE_OPTICAL_SCALE
        } else {
            size
        }

    Box(
        modifier =
            modifier
                .size(resolvedSize)
                .then(
                    if (showGlow) {
                        Modifier.drawBehind {
                            val glowRadius = this.size.maxDimension * 0.68f
                            drawCircle(
                                brush =
                                    Brush.radialGradient(
                                        colors = listOf(theme.accent.copy(alpha = 0.34f), Color.Transparent),
                                        center = center,
                                        radius = glowRadius,
                                    ),
                                radius = glowRadius,
                                center = center,
                            )
                        }
                    } else {
                        Modifier
                    },
                ).clip(shape)
                .background(
                    Brush.linearGradient(
                        colors =
                            listOf(
                                theme.accent.copy(alpha = 0.72f),
                                theme.gradientTop.copy(alpha = 0.92f),
                            ),
                    ),
                ).border(1.dp, theme.border, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val initial = title.trim().firstOrNull()?.uppercaseChar()
            if (initial != null && initial.isLetterOrDigit()) {
                Text(
                    text = initial.toString(),
                    style =
                        MeloType.titleLarge.copy(
                            fontSize = (resolvedSize.value * 0.36f).coerceIn(14f, 44f).sp,
                        ),
                    fontWeight = FontWeight.Black,
                    color = theme.onAccent.copy(alpha = 0.85f),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = theme.onAccent.copy(alpha = 0.85f),
                    modifier = Modifier.size(resolvedSize * 0.42f),
                )
            }
        }
    }
}

internal data class ShareCardLinkBadge(
    val url: String,
    val mode: ShareCardLinkOverlay,
)

internal fun formatCompactShareUrl(url: String): String =
    url
        .trim()
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .trimEnd('/')

@Composable
internal fun ShareCardMeloFooter(
    theme: ShareCardTheme,
    username: String? = null,
    periodBadge: String? = null,
    linkBadge: ShareCardLinkBadge? = null,
    qrSize: Dp = 56.dp,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    when (linkBadge?.mode) {
        ShareCardLinkOverlay.QR ->
            ShareCardQrFooter(
                theme = theme,
                username = username,
                periodBadge = periodBadge,
                url = linkBadge.url,
                qrSize = qrSize,
                trailing = trailing,
                modifier = modifier,
            )

        ShareCardLinkOverlay.URL ->
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                ShareCardUrlStrip(url = linkBadge.url, theme = theme)
                ShareCardStandardFooterRow(
                    theme = theme,
                    username = username,
                    periodBadge = periodBadge,
                    trailing = trailing,
                )
            }

        else ->
            ShareCardStandardFooterRow(
                theme = theme,
                username = username,
                periodBadge = periodBadge,
                trailing = trailing,
                modifier = modifier,
            )
    }
}

@Composable
private fun ShareCardStandardFooterRow(
    theme: ShareCardTheme,
    username: String?,
    periodBadge: String?,
    trailing: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ShareCardMeloIdentity(
            theme = theme,
            username = username,
            modifier = Modifier.weight(1f, fill = false),
        )
        when {
            trailing != null -> {
                Spacer(modifier = Modifier.size(8.dp))
                trailing()
            }

            !periodBadge.isNullOrBlank() -> {
                Spacer(modifier = Modifier.size(8.dp))
                ShareCardPeriodPill(text = periodBadge, theme = theme)
            }
        }
    }
}

@Composable
private fun ShareCardQrFooter(
    theme: ShareCardTheme,
    username: String?,
    periodBadge: String?,
    url: String,
    qrSize: Dp,
    trailing: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scanCaption = stringResource(Res.string.share_card_qr_caption)
    val subLine =
        if (!periodBadge.isNullOrBlank()) {
            "$periodBadge · $scanCaption"
        } else {
            scanCaption
        }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (trailing != null) {
                trailing()
            }
            ShareCardMeloIdentity(theme = theme, username = username)
            Text(
                text = subLine,
                style = MeloType.labelSmall.copy(fontSize = 9.5.sp),
                color = theme.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.size(10.dp))
        QrCodeCanvas(
            url = url,
            title = "",
            includeLogo = false,
            cornerRadius = 8.dp,
            modifier =
                Modifier
                    .size(qrSize)
                    .border(1.dp, theme.border, RoundedCornerShape(8.dp)),
        )
    }
}

@Composable
private fun ShareCardUrlStrip(
    url: String,
    theme: ShareCardTheme,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(theme.cardSurface)
                .border(1.dp, theme.border, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Link,
            contentDescription = null,
            tint = theme.accent,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = formatCompactShareUrl(url),
            style = MeloType.labelSmall.copy(fontSize = 9.5.sp),
            fontWeight = FontWeight.Medium,
            color = theme.onSurfaceSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ShareCardMeloIdentity(
    theme: ShareCardTheme,
    username: String?,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        Box(
            modifier =
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(theme.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_melo_mark),
                contentDescription = null,
                tint = theme.onAccent,
                modifier = Modifier.size(13.dp),
            )
        }
        Text(
            text = "Melo",
            style = MeloType.labelMedium.copy(fontSize = 13.sp),
            fontWeight = FontWeight.Bold,
            color = theme.onSurface,
            maxLines = 1,
        )
        if (!username.isNullOrBlank()) {
            Text(
                text = "· $username",
                style = MeloType.labelMedium.copy(fontSize = 11.sp),
                color = theme.onSurfaceSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ShareCardPeriodPill(
    text: String,
    theme: ShareCardTheme,
) {
    Box(
        modifier =
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(theme.cardSurface)
                .border(1.dp, theme.border, RoundedCornerShape(999.dp))
                .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MeloType.labelSmall.copy(fontSize = 10.sp),
            fontWeight = FontWeight.SemiBold,
            color = theme.onSurfaceSecondary,
            maxLines = 1,
        )
    }
}

internal fun rankingCategoryShape(tab: RankingTab): Shape =
    when (tab) {
        RankingTab.ARTISTS -> CircleShape
        else -> RoundedCornerShape(10.dp)
    }
