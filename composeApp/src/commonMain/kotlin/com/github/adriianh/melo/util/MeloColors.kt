package com.github.adriianh.melo.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.SurfaceStyle

interface MeloColorScheme {
    val isDark: Boolean
    val surface0: Color
    val surface1: Color
    val surface2: Color
    val border: Color
    val borderStrong: Color
    val textPrimary: Color
    val textSecondary: Color
    val textMuted: Color
    val glassSurface: Color
    val glassFill: Color
    val glassBorder: Color
    val playerBarFill: Color
    val playerBarBorder: Color
    val chromePillFill: Color
    val chromePillBorder: Color
    val brandAccent: Color get() = Color(0xFFFF2D55)
    val reduceTransparency: Boolean get() = false
    val surfaceStyle: SurfaceStyle
        get() = if (reduceTransparency) SurfaceStyle.SOLID else SurfaceStyle.GLASS

    val surfaceBorderWidth: Dp
        get() = if (surfaceStyle == SurfaceStyle.OUTLINE) 1.5.dp else 1.dp

    val cardSurface: Color
        get() =
            when (surfaceStyle) {
                SurfaceStyle.SOLID -> surface1
                SurfaceStyle.OUTLINE -> glassFill
                SurfaceStyle.GLASS -> surface1.copy(alpha = if (isDark) 0.52f else 0.72f)
            }

    val cardBorder: Color
        get() = if (surfaceStyle == SurfaceStyle.SOLID) border else glassBorder

    val pillSurface: Color
        get() =
            when (surfaceStyle) {
                SurfaceStyle.SOLID -> surface1
                SurfaceStyle.OUTLINE -> chromePillFill
                SurfaceStyle.GLASS -> if (isDark) glassSurface.copy(alpha = 0.50f) else surface1.copy(alpha = 0.68f)
            }

    val pillElevatedSurface: Color
        get() =
            when (surfaceStyle) {
                SurfaceStyle.SOLID -> surface2
                SurfaceStyle.OUTLINE -> if (isDark) glassSurface else surface1.copy(alpha = 0.24f)
                SurfaceStyle.GLASS -> if (isDark) glassSurface.copy(alpha = 0.64f) else surface1.copy(alpha = 0.84f)
            }

    val pillBorder: Color
        get() =
            when (surfaceStyle) {
                SurfaceStyle.SOLID -> borderStrong
                SurfaceStyle.OUTLINE -> chromePillBorder
                SurfaceStyle.GLASS -> glassBorder
            }

    val popupSurface: Color
        get() =
            when (surfaceStyle) {
                SurfaceStyle.SOLID -> if (isDark) Color(0xFF2B2B2B) else surface1
                SurfaceStyle.OUTLINE -> surface1.copy(alpha = 0.80f)
                SurfaceStyle.GLASS -> glassSurface.copy(alpha = 0.86f)
            }

    val popupBorder: Color
        get() =
            when (surfaceStyle) {
                SurfaceStyle.SOLID -> if (isDark) Color(0xFF3D3D3D) else borderStrong
                SurfaceStyle.OUTLINE -> glassBorder
                SurfaceStyle.GLASS -> glassBorder
            }

    val modalSurface: Color
        get() =
            when (surfaceStyle) {
                SurfaceStyle.SOLID -> surface1
                SurfaceStyle.OUTLINE -> surface1.copy(alpha = 0.84f)
                SurfaceStyle.GLASS -> glassSurface.copy(alpha = 0.88f)
            }

    val modalBorder: Color
        get() =
            when (surfaceStyle) {
                SurfaceStyle.SOLID -> borderStrong
                SurfaceStyle.OUTLINE -> glassBorder
                SurfaceStyle.GLASS -> glassBorder
            }

    val menuLikeTint: Color get() = if (isDark) Color(0xFFFFA8C9) else Color(0xFFD81B60)
    val menuQueueTint: Color get() = if (isDark) Color(0xFF9FC9F5) else Color(0xFF1565C0)
    val menuDestructive: Color get() = if (isDark) Color(0xFFFFB4A8) else Color(0xFFC62828)
    val menuSheetSurface: Color
        get() =
            when (surfaceStyle) {
                SurfaceStyle.SOLID -> if (isDark) Color(0xFF262626) else surface1
                SurfaceStyle.OUTLINE -> surface1.copy(alpha = 0.90f)
                SurfaceStyle.GLASS -> glassSurface.copy(alpha = 0.92f)
            }
    val menuPopupSurface: Color get() = popupSurface
    val menuPopupBorder: Color get() = popupBorder
    val menuDivider: Color get() = if (isDark) Color(0xFF333333) else border
}

object DarkMeloColors : MeloColorScheme {
    override val isDark = true
    override val surface0 = Color(0xFF0D0D0E)
    override val surface1 = Color(0xFF1C1C1E)
    override val surface2 = Color(0xFF242426)
    override val border = Color(0x1AFFFFFF)
    override val borderStrong = Color(0x33FFFFFF)
    override val textPrimary = Color.White
    override val textSecondary = Color(0xBFFFFFFF)
    override val textMuted = Color(0x80FFFFFF)
    override val glassSurface = Color(0xCC1C1C1E)
    override val glassFill = Color(0x331C1C1E)
    override val glassBorder = Color(0x26FFFFFF)
    override val playerBarFill = Color(0x8A12141C)
    override val playerBarBorder = Color(0x33FFFFFF)
    override val chromePillFill = Color(0x0FFFFFFF)
    override val chromePillBorder = Color(0x1FFFFFFF)
}

object LightMeloColors : MeloColorScheme {
    override val isDark = false
    override val surface0 = Color(0xFFF2F4F7)
    override val surface1 = Color(0xFFFFFFFF)
    override val surface2 = Color(0xFFE9ECEF)
    override val border = Color(0x1A000000)
    override val borderStrong = Color(0x2E000000)
    override val textPrimary = Color(0xFF111315)
    override val textSecondary = Color(0xFF3E444C)
    override val textMuted = Color(0xFF5E6670)
    override val glassSurface = Color(0xCCFFFFFF)
    override val glassFill = Color(0xADFFFFFF)
    override val glassBorder = Color(0x24000000)
    override val playerBarFill = Color(0xB8F4F6FA)
    override val playerBarBorder = Color(0x22000000)
    override val chromePillFill = Color(0x99FFFFFF)
    override val chromePillBorder = Color(0x22000000)
}

data class AnimatedMeloColors(
    override val isDark: Boolean,
    override val surface0: Color,
    override val surface1: Color,
    override val surface2: Color,
    override val border: Color,
    override val borderStrong: Color,
    override val textPrimary: Color,
    override val textSecondary: Color,
    override val textMuted: Color,
    override val glassSurface: Color,
    override val glassFill: Color,
    override val glassBorder: Color,
    override val playerBarFill: Color,
    override val playerBarBorder: Color,
    override val chromePillFill: Color,
    override val chromePillBorder: Color,
    override val reduceTransparency: Boolean = false,
    override val surfaceStyle: SurfaceStyle =
        if (reduceTransparency) SurfaceStyle.SOLID else SurfaceStyle.GLASS,
) : MeloColorScheme

val LocalMeloColors = staticCompositionLocalOf<MeloColorScheme> { DarkMeloColors }

val MeloColors: MeloColorScheme
    @Composable
    get() = LocalMeloColors.current
