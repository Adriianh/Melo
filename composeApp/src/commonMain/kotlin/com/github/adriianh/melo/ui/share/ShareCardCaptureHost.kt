@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.util.ImageExportOutcome
import com.github.adriianh.melo.util.PlatformImageExporter
import com.github.adriianh.melo.util.encodeToPng
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders the active shareable card off-screen at a fixed export pixel resolution
 * (`Density(3f, 1f)` -> `1080×1920`, `1080×1080`, or `1920×1080`), captures it via
 * [rememberGraphicsLayer], encodes to PNG off the main thread, and dispatches to [exporter].
 */
@Composable
internal fun ShareCardCaptureHost(
    request: ShareExportRequest?,
    artworksReady: Boolean,
    exporter: PlatformImageExporter,
    onCompleted: (ShareExportAction, ImageExportOutcome) -> Unit,
    cardContent: @Composable () -> Unit,
) {
    if (request == null) return

    val graphicsLayer = rememberGraphicsLayer()

    LaunchedEffect(request.id, artworksReady) {
        if (!artworksReady) return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        val outcome =
            runCatching {
                val bitmap = graphicsLayer.toImageBitmap()
                val pngBytes = withContext(Dispatchers.Default) { bitmap.encodeToPng() }
                if (pngBytes.isEmpty()) {
                    ImageExportOutcome.FAILED
                } else {
                    when (request.action) {
                        ShareExportAction.SHARE -> exporter.shareImage(pngBytes, request.fileName)
                        ShareExportAction.SAVE -> exporter.saveImageToGallery(pngBytes, request.fileName)
                        ShareExportAction.COPY -> exporter.copyImageToClipboard(pngBytes, request.fileName)
                    }
                }
            }.getOrElse { ImageExportOutcome.FAILED }
        onCompleted(request.action, outcome)
    }

    Box(modifier = Modifier.graphicsLayer { alpha = 0f }) {
        CompositionLocalProvider(LocalDensity provides Density(density = 3f, fontScale = 1f)) {
            Box(
                modifier =
                    Modifier
                        .requiredSize(
                            width = request.format.widthDp.dp,
                            height = request.format.heightDp.dp,
                        ).drawWithContent {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(graphicsLayer)
                        },
            ) {
                cardContent()
            }
        }
    }
}
