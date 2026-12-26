@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.util

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import java.io.File
import java.net.URI

/**
 * Resolves local `file:` URIs to a [File] on JVM so Coil uses `FileMapper` instead of parsing
 * `file:/C:/...` via `FileUriFetcher`, which fails on Windows due to the leading slash before the
 * drive letter (and percent-encoded spaces).
 */
internal fun resolveJvmImageModel(url: String): Any =
    if (!url.startsWith("file:", ignoreCase = true)) {
        url
    } else {
        runCatching {
            val normalized =
                if (url.startsWith("file://", ignoreCase = true) && !url.startsWith("file:///", ignoreCase = true)) {
                    "file:///" + url.substring("file://".length)
                } else {
                    url
                }
            File(URI(normalized))
        }.getOrElse {
            val rawPath =
                if (url.startsWith("file://", ignoreCase = true)) {
                    url.substring("file://".length)
                } else {
                    url.substring("file:".length)
                }
            val cleaned =
                if (rawPath.length >= 3 && rawPath[0] == '/' && rawPath[2] == ':') {
                    rawPath.substring(1)
                } else {
                    rawPath
                }
            File(cleaned)
        }
    }

@Composable
actual fun PlatformAsyncImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier,
    size: Dp?,
    shape: Shape,
    filterQuality: FilterQuality,
    decodeSizePx: Int?,
) {
    val sizeMod = if (size != null) Modifier.size(size) else Modifier
    val context = LocalPlatformContext.current
    val density = LocalDensity.current

    val model =
        remember(url, size, density, decodeSizePx) {
            if (url == null) {
                null
            } else {
                val builder =
                    ImageRequest
                        .Builder(context)
                        .data(resolveJvmImageModel(url))
                        .crossfade(150)
                val targetPx = decodeSizePx ?: size?.let { with(density) { it.roundToPx() } }
                if (targetPx != null && targetPx > 0) {
                    builder.size(targetPx, targetPx)
                }
                builder.build()
            }
        }

    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        modifier = modifier.then(sizeMod).clip(shape),
        contentScale = ContentScale.Crop,
        filterQuality = filterQuality,
    )
}
