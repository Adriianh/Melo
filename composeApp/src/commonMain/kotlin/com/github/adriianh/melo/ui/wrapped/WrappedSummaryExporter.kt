@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.ui.wrapped.cards.WrappedSummaryVisualCard
import com.github.adriianh.melo.util.ImageExportOutcome
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformImageExporter
import com.github.adriianh.melo.util.encodeToPng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class WrappedExportMode {
    SHARE,
    SAVE,
}

internal data class WrappedExportRequest(
    val summary: WrappedSummary,
    val theme: WrappedCardTheme,
    val config: WrappedSummaryConfig,
    val mode: WrappedExportMode,
)

/**
 * Renders [WrappedSummaryVisualCard] off-screen at fixed 1080×1920 px (360×640 dp at density 3f),
 * captures it via [rememberGraphicsLayer], encodes to PNG, and delegates to [exporter].
 */
@Composable
internal fun WrappedSummaryCaptureHost(
    request: WrappedExportRequest?,
    exporter: PlatformImageExporter,
    onCompleted: (ImageExportOutcome) -> Unit,
) {
    if (request == null) return

    val graphicsLayer = rememberGraphicsLayer()

    LaunchedEffect(request) {
        withFrameNanos { }
        withFrameNanos { }
        val outcome =
            runCatching {
                val bitmap = graphicsLayer.toImageBitmap()
                val pngBytes = withContext(Dispatchers.Default) { bitmap.encodeToPng() }
                if (pngBytes.isEmpty()) {
                    ImageExportOutcome.FAILED
                } else {
                    val fileName = "melo-wrapped-${request.summary.year}.png"
                    when (request.mode) {
                        WrappedExportMode.SHARE -> exporter.shareImage(pngBytes, fileName)
                        WrappedExportMode.SAVE -> exporter.saveImageToGallery(pngBytes, fileName)
                    }
                }
            }.getOrElse { ImageExportOutcome.FAILED }
        onCompleted(outcome)
    }

    Box(modifier = Modifier.graphicsLayer { alpha = 0f }) {
        CompositionLocalProvider(LocalDensity provides Density(density = 3f, fontScale = 1f)) {
            Box(
                modifier =
                    Modifier
                        .requiredSize(width = 360.dp, height = 640.dp)
                        .drawWithContent {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(graphicsLayer)
                        }.background(
                            Brush.verticalGradient(
                                colors =
                                    listOf(
                                        Color(0xFF141416),
                                        request.theme.gradientBottom.copy(alpha = 0.24f),
                                        Color(0xFF0E0E10),
                                    ),
                            ),
                        ).padding(horizontal = 24.dp, vertical = 32.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "MELO WRAPPED ${request.summary.year}",
                        style = MeloType.labelMedium.copy(letterSpacing = 2.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.64f),
                    )
                    WrappedSummaryVisualCard(
                        summary = request.summary,
                        theme = request.theme,
                        config = request.config,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Melo",
                        style = MeloType.titleSmall.copy(letterSpacing = 1.sp),
                        fontWeight = FontWeight.Black,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                }
            }
        }
    }
}
