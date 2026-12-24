package com.github.adriianh.melo.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.CornerShape
import com.github.adriianh.core.domain.model.UiDensity

@Immutable
data class MeloShapes(
    val cardRadius: Dp,
    val controlRadius: Dp,
    val cardShape: RoundedCornerShape,
    val controlShape: RoundedCornerShape,
) {
    companion object {
        fun from(cornerShape: CornerShape): MeloShapes {
            val card = cornerShape.cardRadiusDp.dp
            val control = cornerShape.controlRadiusDp.dp
            return MeloShapes(
                cardRadius = card,
                controlRadius = control,
                cardShape = RoundedCornerShape(card),
                controlShape = RoundedCornerShape(control),
            )
        }
    }
}

@Immutable
data class MeloDensityTokens(
    val listRowVerticalPadding: Dp,
    val sectionSpacing: Dp,
    val minTouchTarget: Dp,
) {
    companion object {
        fun from(density: UiDensity): MeloDensityTokens =
            MeloDensityTokens(
                listRowVerticalPadding = density.listRowVerticalPaddingDp.dp,
                sectionSpacing = density.sectionSpacingDp.dp,
                minTouchTarget = density.minTouchTargetDp.dp,
            )
    }
}

val LocalAppearanceState = staticCompositionLocalOf { AppearanceState() }
val LocalMeloShapes = staticCompositionLocalOf { MeloShapes.from(CornerShape.SOFT) }
val LocalMeloDensity = staticCompositionLocalOf { MeloDensityTokens.from(UiDensity.NORMAL) }
