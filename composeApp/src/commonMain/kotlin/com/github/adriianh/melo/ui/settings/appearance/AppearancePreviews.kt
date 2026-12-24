@file:Suppress("FunctionNaming", "TooManyFunctions", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.appearance

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AccentSource
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.BackgroundImageConfig
import com.github.adriianh.core.domain.model.BackgroundMode
import com.github.adriianh.core.domain.model.CornerShape
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.core.domain.model.UiDensity
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.util.PlatformType

private val LONG_SPANISH_TRACKS =
    listOf(
        MiniAppSampleTrack(
            "Canción con un título extraordinariamente largo para comprobar el recorte",
            "Orquesta Filarmónica del Atlántico Sur y Amigos",
            Color(0xFF2EC4B6),
            Color(0xFF0F4C5C),
        ),
        MiniAppSampleTrack(
            "Atardecer sobre las montañas del horizonte infinito",
            "Los Viajeros de la Madrugada",
            Color(0xFFFF9F1C),
            Color(0xFF7F2982),
        ),
    )

@Preview(widthDp = 1200, heightDp = 720)
@Composable
internal fun PreviewAppearanceDesktopWorkspace() {
    val state =
        AppearanceState(
            backgroundMode = BackgroundMode.FIXED_GRADIENT,
            accentSource = AccentSource.FixedColor(0xFF39D98A),
        )
    MeloTheme(state = state, isDarkTheme = true) {
        AppearanceSettingsScreen(
            settings = Settings().withAppearance(state),
            additionalEntries = emptyList(),
            platformType = PlatformType.DESKTOP,
            viewModel = null,
        )
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
internal fun PreviewAppearanceMobileWorkspace() {
    val state =
        AppearanceState(
            backgroundMode = BackgroundMode.OWN_IMAGE,
            backgroundImage = BackgroundImageConfig(displayName = "tu_foto.jpg", meanLuminance = 0.78f),
            scrimAlpha = 0.78f,
            accentSource = AccentSource.FixedColor(0xFF39D98A),
        )
    MeloTheme(state = state, isDarkTheme = true) {
        AppearanceSettingsScreen(
            settings = Settings().withAppearance(state),
            additionalEntries = emptyList(),
            platformType = PlatformType.ANDROID,
            viewModel = null,
        )
    }
}

@Preview(widthDp = 360, heightDp = 220)
@Composable
internal fun PreviewMiniAppWideAmoledOutline() {
    val state =
        AppearanceState(
            backgroundMode = BackgroundMode.SOLID_AMOLED,
            surfaceStyle = SurfaceStyle.OUTLINE,
            cornerShape = CornerShape.ROUND,
            density = UiDensity.COMPACT,
            accentSource = AccentSource.FixedColor(0xFFB388FF),
        )
    MeloTheme(state = state, isDarkTheme = true) {
        Box(modifier = Modifier.size(360.dp, 220.dp)) {
            MiniApp(
                isCompactLayout = false,
                contentDescription = "AMOLED outline wide preview",
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Preview(widthDp = 180, heightDp = 360, fontScale = 1.3f)
@Composable
internal fun PreviewMiniAppCompactLongSpanishLargeFont() {
    val state =
        AppearanceState(
            backgroundMode = BackgroundMode.FIXED_GRADIENT,
            surfaceStyle = SurfaceStyle.GLASS,
            cornerShape = CornerShape.SOFT,
            density = UiDensity.COMFORTABLE,
        )
    MeloTheme(state = state, isDarkTheme = true) {
        Box(modifier = Modifier.size(180.dp, 360.dp)) {
            MiniApp(
                isCompactLayout = true,
                sampleTracks = LONG_SPANISH_TRACKS,
                contentDescription = "Compact large font preview",
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
