@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share.cards

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.ic_melo_mark
import com.github.adriianh.melo.ui.share.ShareCardTheme
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun ShareCardArtworkTile(
    bitmap: ImageBitmap?,
    title: String,
    theme: ShareCardTheme,
    size: Dp,
    shape: Shape = RoundedCornerShape(12.dp),
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .size(size)
                .clip(shape)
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
                            fontSize = (size.value * 0.36f).coerceIn(14f, 44f).sp,
                        ),
                    fontWeight = FontWeight.Black,
                    color = theme.onAccent.copy(alpha = 0.85f),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = theme.onAccent.copy(alpha = 0.85f),
                    modifier = Modifier.size(size * 0.42f),
                )
            }
        }
    }
}

@Composable
internal fun ShareCardMeloFooter(
    theme: ShareCardTheme,
    username: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false),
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
        if (trailing != null) {
            Spacer(modifier = Modifier.size(8.dp))
            trailing()
        }
    }
}

internal fun rankingCategoryShape(tab: RankingTab): Shape =
    when (tab) {
        RankingTab.ARTISTS -> CircleShape
        else -> RoundedCornerShape(10.dp)
    }
