package com.github.adriianh.melo.ui.share

import androidx.compose.ui.graphics.ImageBitmap
import com.github.adriianh.melo.util.AccentColorExtractor
import com.github.adriianh.melo.util.AccentPalette
import com.github.adriianh.melo.util.loadCachedArtworkBitmap
import com.github.adriianh.melo.util.normalizeArtworkUrl
import com.kmpalette.loader.ByteArrayLoader
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

private const val ARTWORK_PRELOAD_TIMEOUT_MS = 2_500L
private const val ARTWORK_DECODE_SIZE_PX = 544

internal data class PreloadedShareAssets(
    val artworks: Map<String, ImageBitmap>,
    val coverPalette: AccentPalette,
)

/**
 * Deterministically pre-decodes artwork [ImageBitmap]s and extracts [AccentPalette] within a
 * bounded timeout so off-screen PNG captures never render blank covers.
 */
internal class ShareAssetPreloader(
    private val httpClient: HttpClient? = null,
    private val artworkLoader: (suspend (String) -> ImageBitmap?)? = null,
    private val paletteExtractor: (suspend (String) -> AccentPalette)? = null,
) {
    fun collectArtworkUrls(state: ShareUiState): List<String> =
        buildList {
            state.entityDetail
                ?.artworkUrl
                ?.takeIf { it.isNotBlank() }
                ?.let(::add)
            state.entityRequest
                ?.artworkUrl
                ?.takeIf { it.isNotBlank() }
                ?.let(::add)
            state.rankingPage
                ?.entries
                ?.take(5)
                ?.mapNotNull { it.artworkUrl?.takeIf { u -> u.isNotBlank() } }
                ?.forEach(::add)
        }.distinct()

    suspend fun preload(
        urls: List<String>,
        heroUrl: String?,
    ): PreloadedShareAssets {
        val loadedMap =
            withTimeoutOrNull(ARTWORK_PRELOAD_TIMEOUT_MS) {
                coroutineScope {
                    urls
                        .map { rawUrl ->
                            async { rawUrl to loadArtworkBitmap(rawUrl) }
                        }.awaitAll()
                }
            }.orEmpty()
                .mapNotNull { (url, bitmap) -> bitmap?.let { url to it } }
                .toMap()

        val palette =
            if (!heroUrl.isNullOrBlank()) {
                withTimeoutOrNull(ARTWORK_PRELOAD_TIMEOUT_MS) {
                    extractPalette(heroUrl)
                } ?: AccentColorExtractor.fallback
            } else {
                AccentColorExtractor.fallback
            }

        return PreloadedShareAssets(
            artworks = loadedMap,
            coverPalette = palette,
        )
    }

    private suspend fun loadArtworkBitmap(rawUrl: String): ImageBitmap? {
        val customLoader = artworkLoader
        if (customLoader != null) {
            return runCatching { customLoader(rawUrl) }.getOrNull()
        }
        val normalized = normalizeArtworkUrl(rawUrl, ARTWORK_DECODE_SIZE_PX) ?: rawUrl
        val cached = runCatching { loadCachedArtworkBitmap(normalized, ARTWORK_DECODE_SIZE_PX) }.getOrNull()
        return cached
            ?: httpClient?.let { client ->
                runCatching {
                    val bytes = client.get(normalized).body<ByteArray>()
                    ByteArrayLoader.load(bytes)
                }.getOrNull()
            }
    }

    private suspend fun extractPalette(rawUrl: String): AccentPalette {
        val customExtractor = paletteExtractor
        val client = httpClient
        return when {
            customExtractor != null ->
                runCatching { customExtractor(rawUrl) }.getOrElse { AccentColorExtractor.fallback }

            client != null ->
                runCatching {
                    AccentColorExtractor.fromImageUrl(url = rawUrl, httpClient = client, isDarkMode = true)
                }.getOrElse { AccentColorExtractor.fallback }

            else -> AccentColorExtractor.fallback
        }
    }
}
