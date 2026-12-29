@file:Suppress("FunctionNaming", "LongMethod", "LongParameterList", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.layout

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.BackgroundImageConfig
import com.github.adriianh.core.domain.model.BackgroundMode
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.LocalWindowActivity
import com.github.adriianh.melo.util.getCachedBlurredArtwork
import com.github.adriianh.melo.util.getOrLoadBlurredArtworkBitmap
import com.github.adriianh.melo.util.isThumbnailBlurCostly
import com.github.adriianh.melo.util.loadStoredBackgroundBitmap
import com.github.adriianh.melo.util.normalizeArtworkUrl
import com.github.adriianh.melo.util.rememberMeloWindowSizeClass
import com.github.adriianh.melo.util.rememberSharedAnimationTime
import kotlin.math.max
import kotlin.math.roundToInt

private const val ACCENT_TINT_ALPHA = 0.08f
private const val BACKGROUND_ACCENT_ANIM_MS = 850
private const val LIVE_BG_DECODE_MAX_PX = 512
private const val COVER_BG_URL_SIZE_PX = 544

val LocalCurrentArtworkUrl = compositionLocalOf<String?> { null }

/**
 * Unified 5-layer background renderer:
 * 1. Base surface / user image / blurred cover / fixed gradient / AMOLED solid
 * 2. Blur (pre-baked into bitmap off the main thread; thumbnail fallback when blur is costly)
 * 3. Scrim (clamped to >= 0.35 and >= WCAG AA contrast guard)
 * 4. Subtle accent tint (8% radial wash, omitted in SOLID_AMOLED)
 * 5. Optional ambient orbs (animated only when enabled and reduce-motion is off)
 */
@Composable
fun BackgroundLayerHost(
    accentColor: Color,
    modifier: Modifier = Modifier,
    appearance: AppearanceState = LocalAppearanceState.current,
    artworkUrl: String? = null,
    enabled: Boolean = true,
    animateOrbs: Boolean = false,
    isCompactOverride: Boolean? = null,
    preloadedBitmap: ImageBitmap? = null,
    isThumbnail: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val systemReduceMotion = rememberPrefersReducedMotion()
    val effectiveReduceMotion = appearance.isReducedMotion || systemReduceMotion
    val allowAnimation = animateOrbs && !effectiveReduceMotion
    val isDarkTheme = LocalMeloColors.current.isDark
    val isCompact = isCompactOverride ?: rememberMeloWindowSizeClass().isCompact
    val activeImage = appearance.activeBackgroundImage(isCompact)
    val guardedScrim = appearance.effectiveGuardedScrimAlpha(isCompact = isCompact, isDarkTheme = isDarkTheme)
    val isWindowVisible = LocalWindowActivity.current.isVisible
    val shouldAnimateOrbs = allowAnimation && isWindowVisible && appearance.orbsOverBackground
    val instantTransition = effectiveReduceMotion || isThumbnail

    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec =
            if (instantTransition) {
                snap()
            } else {
                tween(BACKGROUND_ACCENT_ANIM_MS, easing = FastOutSlowInEasing)
            },
        label = "BackgroundLayerAccent",
    )
    val animatedScrim by animateFloatAsState(
        targetValue = guardedScrim,
        animationSpec = if (instantTransition) snap() else tween(280, easing = FastOutSlowInEasing),
        label = "BackgroundLayerScrim",
    )

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .clipToBounds(),
    ) {
        Crossfade(
            targetState = appearance.backgroundMode,
            animationSpec = if (instantTransition) snap() else tween(360, easing = FastOutSlowInEasing),
            modifier = Modifier.fillMaxSize(),
            label = "BackgroundModeCrossfade",
        ) { mode ->
            if (mode == BackgroundMode.DYNAMIC) {
                AmbientCanvas(
                    accentColor = accentColor,
                    modifier = Modifier.fillMaxSize(),
                    enabled = enabled,
                    animate = allowAnimation,
                ) {}
            } else {
                NonDynamicBackgroundLayer(
                    mode = mode,
                    appearance = appearance,
                    activeImage = activeImage,
                    artworkUrl = artworkUrl,
                    preloadedBitmap = preloadedBitmap,
                    animatedAccent = animatedAccent,
                    animatedScrim = animatedScrim,
                    enabled = enabled,
                    shouldAnimateOrbs = shouldAnimateOrbs,
                    isThumbnail = isThumbnail,
                    instantTransition = instantTransition,
                )
            }
        }

        content()
    }
}

@Composable
private fun NonDynamicBackgroundLayer(
    mode: BackgroundMode,
    appearance: AppearanceState,
    activeImage: BackgroundImageConfig,
    artworkUrl: String?,
    preloadedBitmap: ImageBitmap?,
    animatedAccent: Color,
    animatedScrim: Float,
    enabled: Boolean,
    shouldAnimateOrbs: Boolean,
    isThumbnail: Boolean,
    instantTransition: Boolean,
) {
    val meloColors = LocalMeloColors.current
    val isDarkTheme = meloColors.isDark
    val resolvedBitmap =
        rememberBackgroundBitmap(
            mode = mode,
            appearance = appearance,
            activeImage = activeImage,
            artworkUrl = artworkUrl,
            preloadedBitmap = preloadedBitmap,
            isThumbnail = isThumbnail,
        )
    val baseSurface = if (mode == BackgroundMode.SOLID_AMOLED && isDarkTheme) Color.Black else meloColors.surface0
    val scrimColor = if (isDarkTheme) Color.Black else Color(0xFFF5F7FA)
    val effectiveScrimOverlayAlpha =
        if (!isDarkTheme && mode == BackgroundMode.FIXED_GRADIENT) {
            val avgGradientLum =
                (Color(appearance.gradientStartArgb).luminance() + Color(appearance.gradientEndArgb).luminance()) * 0.5f
            if (avgGradientLum >= 0.45f) animatedScrim * 0.25f else animatedScrim * 0.45f
        } else {
            animatedScrim
        }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(baseSurface),
    ) {
        if (enabled && mode != BackgroundMode.SOLID_AMOLED) {
            BackgroundBaseLayer(
                mode = mode,
                appearance = appearance,
                activeImage = activeImage,
                bitmap = resolvedBitmap,
                guardedScrim = animatedScrim,
                isDarkTheme = isDarkTheme,
                scrimColor = scrimColor,
                isThumbnail = isThumbnail,
                instantTransition = instantTransition,
            )

            // Layer 3: Contrast-guarded theme-aware scrim veil
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(scrimColor.copy(alpha = effectiveScrimOverlayAlpha)),
            )

            // Layer 4: Subtle 8% accent tint radial wash
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .accentTintOverlay(animatedAccent),
            )

            // Layer 5: Optional ambient orbs
            if (appearance.orbsOverBackground) {
                val sharedTime = rememberSharedAnimationTime(enabled = shouldAnimateOrbs)
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .ambientOrbsOverlay(
                                animatedAccent = animatedAccent,
                                isDark = meloColors.isDark,
                                elapsedSeconds = if (shouldAnimateOrbs) sharedTime else null,
                            ),
                )
            }
        }
    }
}

@Composable
private fun rememberBackgroundBitmap(
    mode: BackgroundMode,
    appearance: AppearanceState,
    activeImage: BackgroundImageConfig,
    artworkUrl: String?,
    preloadedBitmap: ImageBitmap?,
    isThumbnail: Boolean,
): ImageBitmap? {
    val blurBucket = appearance.effectiveBlurPx.roundToInt().toFloat()
    val useBlur = !(isThumbnail && isThumbnailBlurCostly())

    return when (mode) {
        BackgroundMode.OWN_IMAGE ->
            preloadedBitmap ?: rememberOwnImageBitmap(
                fileName = activeImage.storedPath,
                blurPx = if (useBlur) blurBucket else 0f,
                decodeMaxPx = if (isThumbnail) 64 else LIVE_BG_DECODE_MAX_PX,
            )

        BackgroundMode.BLURRED_COVER ->
            rememberBlurredCoverBitmap(
                artworkUrl = artworkUrl,
                blurSigma = if (useBlur) blurBucket.coerceAtLeast(4f) else 0f,
                decodeMaxPx = if (isThumbnail) 64 else LIVE_BG_DECODE_MAX_PX,
            )

        else -> null
    }
}

@Composable
private fun rememberOwnImageBitmap(
    fileName: String?,
    blurPx: Float,
    decodeMaxPx: Int,
): ImageBitmap? {
    val loaded by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = fileName,
        key2 = blurPx,
        key3 = decodeMaxPx,
    ) {
        value =
            if (!fileName.isNullOrBlank()) {
                loadStoredBackgroundBitmap(
                    fileName = fileName,
                    maxLongSidePx = decodeMaxPx,
                    blurPx = blurPx,
                )
            } else {
                null
            }
    }
    return loaded
}

@Composable
private fun rememberBlurredCoverBitmap(
    artworkUrl: String?,
    blurSigma: Float,
    decodeMaxPx: Int,
): ImageBitmap? {
    val normalizedUrl =
        remember(artworkUrl) {
            artworkUrl?.let { normalizeArtworkUrl(it, COVER_BG_URL_SIZE_PX) ?: it }
        }
    val loaded by produceState<ImageBitmap?>(
        initialValue =
            normalizedUrl?.let {
                getCachedBlurredArtwork(url = it, blurSigmaPx = blurSigma, targetSizePx = decodeMaxPx)
            },
        key1 = normalizedUrl,
        key2 = blurSigma,
        key3 = decodeMaxPx,
    ) {
        if (normalizedUrl == null) {
            value = null
        } else {
            val cached =
                getCachedBlurredArtwork(
                    url = normalizedUrl,
                    blurSigmaPx = blurSigma,
                    targetSizePx = decodeMaxPx,
                )
            if (cached != null) {
                value = cached
            } else {
                val nextBitmap =
                    getOrLoadBlurredArtworkBitmap(
                        url = normalizedUrl,
                        targetSizePx = decodeMaxPx,
                        blurSigmaPx = blurSigma,
                    )
                if (nextBitmap != null) {
                    value = nextBitmap
                }
            }
        }
    }
    return loaded
}

@Composable
private fun BackgroundBaseLayer(
    mode: BackgroundMode,
    appearance: AppearanceState,
    activeImage: BackgroundImageConfig,
    bitmap: ImageBitmap?,
    guardedScrim: Float,
    isDarkTheme: Boolean,
    scrimColor: Color,
    isThumbnail: Boolean,
    instantTransition: Boolean,
) {
    when (mode) {
        BackgroundMode.FIXED_GRADIENT -> {
            val (startColor, endColor) =
                remember(appearance.gradientStartArgb, appearance.gradientEndArgb, isDarkTheme) {
                    val rawStart = Color(appearance.gradientStartArgb)
                    val rawEnd = Color(appearance.gradientEndArgb)
                    if (!isDarkTheme && (rawStart.luminance() + rawEnd.luminance()) * 0.5f < 0.45f) {
                        lerp(rawStart, Color(0xFFF4F6FA), 0.72f) to lerp(rawEnd, Color(0xFFF4F6FA), 0.72f)
                    } else {
                        rawStart to rawEnd
                    }
                }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(colors = listOf(startColor, endColor))),
            )
        }

        BackgroundMode.OWN_IMAGE -> {
            if (bitmap != null) {
                val biasX = (activeImage.clampedCropX * 2f - 1f).coerceIn(-1f, 1f)
                val biasY = (activeImage.clampedCropY * 2f - 1f).coerceIn(-1f, 1f)
                val zoom = activeImage.clampedZoom
                val costlyFallbackFilter =
                    if (isThumbnail && isThumbnailBlurCostly()) {
                        ColorFilter.tint(scrimColor.copy(alpha = guardedScrim * 0.45f), BlendMode.SrcOver)
                    } else {
                        null
                    }
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                transformOrigin = TransformOrigin(activeImage.clampedCropX, activeImage.clampedCropY)
                            },
                    alignment = BiasAlignment(biasX, biasY),
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Medium,
                    colorFilter = costlyFallbackFilter,
                )
            } else {
                val fallbackColors =
                    if (isDarkTheme) {
                        listOf(Color(0xFF4B1E3E), Color(0xFF1F1633), Color(0xFF0E1320))
                    } else {
                        listOf(Color(0xFFF5E1EE), Color(0xFFE8E4F7), Color(0xFFF1F4F9))
                    }
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(colors = fallbackColors)),
                )
            }
        }

        BackgroundMode.BLURRED_COVER -> {
            Crossfade(
                targetState = bitmap,
                animationSpec =
                    if (instantTransition) {
                        snap()
                    } else {
                        tween(BACKGROUND_ACCENT_ANIM_MS, easing = FastOutSlowInEasing)
                    },
                modifier = Modifier.fillMaxSize(),
                label = "BlurredCoverCrossfade",
            ) { currentBitmap ->
                if (currentBitmap != null) {
                    Image(
                        bitmap = currentBitmap,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.Medium,
                    )
                } else {
                    val fallbackColors =
                        if (isDarkTheme) {
                            listOf(Color(0xFF392B48), Color(0xFF172738))
                        } else {
                            listOf(Color(0xFFE8E3F2), Color(0xFFE4EEF6))
                        }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(colors = fallbackColors)),
                    )
                }
            }
        }

        BackgroundMode.DYNAMIC, BackgroundMode.SOLID_AMOLED -> Unit
    }
}

private fun Modifier.accentTintOverlay(accent: Color): Modifier =
    drawWithCache {
        val radius = max(size.width, size.height) * 0.85f
        val brush =
            Brush.radialGradient(
                colors =
                    listOf(
                        accent.copy(alpha = ACCENT_TINT_ALPHA),
                        Color.Transparent,
                    ),
                center = Offset(size.width * 0.5f, size.height * 0.35f),
                radius = radius,
            )
        onDrawBehind {
            drawRect(brush = brush)
        }
    }
