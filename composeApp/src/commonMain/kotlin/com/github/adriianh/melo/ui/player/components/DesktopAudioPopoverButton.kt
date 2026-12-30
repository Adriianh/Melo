@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress("FunctionNaming", "LongMethod", "LongParameterList", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.player.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SpeakerGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.github.adriianh.core.domain.player.AudioOutputDevice
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_mute
import com.github.adriianh.melo.resources.a11y_refresh_audio_outputs
import com.github.adriianh.melo.resources.a11y_unmute
import com.github.adriianh.melo.resources.a11y_volume
import com.github.adriianh.melo.resources.player_audio_output_active
import com.github.adriianh.melo.resources.player_audio_output_default
import com.github.adriianh.melo.resources.player_audio_output_default_hint
import com.github.adriianh.melo.resources.player_audio_output_title
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.ui.components.MeloShortcutTooltip
import com.github.adriianh.melo.ui.components.controls.MeloSlider
import com.github.adriianh.melo.ui.components.meloFocusRing
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private const val POPOVER_CLOSE_DELAY_MS = 260L
private const val VOLUME_SCROLL_STEP = 0.05f
private const val PLAYER_BAR_REVEAL_ANIM_MS = 200
private const val PLAYER_BAR_FADE_OUT_MS = 140
private val AudioPopoverWidth = 264.dp
private val AudioPopoverCompactWidth = 228.dp
private val AudioPopoverMargin = 10.dp

internal fun playerBarHorizontalEnter(
    reduceMotion: Boolean,
    expandFrom: Alignment.Horizontal = Alignment.Start,
): EnterTransition =
    if (reduceMotion) {
        EnterTransition.None
    } else {
        fadeIn(tween(PLAYER_BAR_REVEAL_ANIM_MS)) +
            expandHorizontally(
                expandFrom = expandFrom,
                animationSpec = tween(PLAYER_BAR_REVEAL_ANIM_MS, easing = FastOutSlowInEasing),
            )
    }

internal fun playerBarHorizontalExit(
    reduceMotion: Boolean,
    shrinkTowards: Alignment.Horizontal = Alignment.Start,
): ExitTransition =
    if (reduceMotion) {
        ExitTransition.None
    } else {
        fadeOut(tween(PLAYER_BAR_FADE_OUT_MS)) +
            shrinkHorizontally(
                shrinkTowards = shrinkTowards,
                animationSpec = tween(PLAYER_BAR_REVEAL_ANIM_MS, easing = FastOutSlowInEasing),
            )
    }

private fun resolveVolumeIcon(volume: Float): ImageVector =
    when {
        volume <= 0.01f -> Icons.AutoMirrored.Filled.VolumeOff
        volume < 0.5f -> Icons.AutoMirrored.Filled.VolumeDown
        else -> Icons.AutoMirrored.Filled.VolumeUp
    }

@Composable
private fun resolveVolumeIconTint(
    volume: Float,
    hasCustomOutput: Boolean,
    activeAccent: Color,
): Color =
    when {
        volume <= 0.01f -> MeloColors.textMuted
        hasCustomOutput -> activeAccent
        else -> MeloColors.textPrimary
    }

private fun Modifier.trackPointerHover(onHoverChanged: (Boolean) -> Unit): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                when (event.type) {
                    PointerEventType.Enter, PointerEventType.Move -> onHoverChanged(true)
                    PointerEventType.Exit -> onHoverChanged(false)
                }
            }
        }
    }

private fun Modifier.scrollVolumeWheel(onScrollDelta: (Float) -> Unit): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Scroll) {
                    val deltaY =
                        event.changes
                            .firstOrNull()
                            ?.scrollDelta
                            ?.y
                            ?: 0f
                    if (deltaY != 0f) {
                        onScrollDelta(deltaY)
                        event.changes.forEach { it.consume() }
                    }
                }
            }
        }
    }

private class AudioPopoverHoverController(
    private val scope: CoroutineScope,
    private val onOpen: () -> Unit,
) {
    var isVisible by mutableStateOf(false)
        private set
    private var anchorHovered = false
    private var popupHovered = false
    private var sliderDragging = false
    private var closeJob: Job? = null

    fun setAnchorHovered(hovered: Boolean) {
        anchorHovered = hovered
        if (hovered) open() else scheduleClose()
    }

    fun setPopupHovered(hovered: Boolean) {
        popupHovered = hovered
        if (hovered) closeJob?.cancel() else scheduleClose()
    }

    fun setSliderDragging(dragging: Boolean) {
        sliderDragging = dragging
        if (!dragging) scheduleClose()
    }

    fun dismiss() {
        closeJob?.cancel()
        anchorHovered = false
        popupHovered = false
        sliderDragging = false
        isVisible = false
    }

    private fun open() {
        closeJob?.cancel()
        if (!isVisible) {
            onOpen()
        }
        isVisible = true
    }

    private fun scheduleClose() {
        closeJob?.cancel()
        closeJob =
            scope.launch {
                delay(POPOVER_CLOSE_DELAY_MS.milliseconds)
                if (!anchorHovered && !popupHovered && !sliderDragging) {
                    isVisible = false
                }
            }
    }
}

@Composable
internal fun DesktopAudioPopoverButton(
    volume: Float,
    devices: List<AudioOutputDevice>,
    selectedDeviceId: String?,
    activeAccent: Color,
    buttonSize: Dp,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onRefreshOutputs: () -> Unit,
    onSelectOutput: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val volumeIcon = resolveVolumeIcon(volume)
    val latestVolume by rememberUpdatedState(volume)
    val latestOnVolumeChange by rememberUpdatedState(onVolumeChange)
    val latestOnRefreshOutputs by rememberUpdatedState(onRefreshOutputs)
    val scope = rememberCoroutineScope()
    val controller = remember(scope) { AudioPopoverHoverController(scope) { latestOnRefreshOutputs() } }

    fun applyScrollDelta(deltaY: Float) {
        val step = if (deltaY < 0f) VOLUME_SCROLL_STEP else -VOLUME_SCROLL_STEP
        latestOnVolumeChange((latestVolume + step).coerceIn(0f, 1f))
    }

    val density = LocalDensity.current
    val marginPx = with(density) { AudioPopoverMargin.roundToPx() }
    val positionProvider = remember(marginPx) { AudioPopoverPositionProvider(marginPx) }
    val hasCustomOutput = selectedDeviceId != null && devices.any { it.id == selectedDeviceId }
    val iconTint = resolveVolumeIconTint(volume, hasCustomOutput, activeAccent)

    Box(
        modifier =
            modifier
                .size(buttonSize)
                .trackPointerHover(controller::setAnchorHovered)
                .scrollVolumeWheel(::applyScrollDelta),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            onClick = onToggleMute,
            modifier = Modifier.size(buttonSize).meloFocusRing(CircleShape),
        ) {
            Icon(
                imageVector = volumeIcon,
                contentDescription =
                    stringResource(if (volume <= 0.01f) Res.string.a11y_unmute else Res.string.a11y_mute),
                tint = iconTint,
                modifier = Modifier.size(19.dp),
            )
        }

        if (hasCustomOutput) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(activeAccent),
            )
        }

        if (controller.isVisible) {
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = controller::dismiss,
                properties =
                    PopupProperties(
                        focusable = false,
                        dismissOnBackPress = true,
                        dismissOnClickOutside = true,
                    ),
            ) {
                AudioPopoverCard(
                    volume = volume,
                    volumeIcon = volumeIcon,
                    devices = devices,
                    selectedDeviceId = selectedDeviceId,
                    activeAccent = activeAccent,
                    onVolumeChange = {
                        controller.setSliderDragging(true)
                        onVolumeChange(it)
                    },
                    onVolumeChangeFinished = { controller.setSliderDragging(false) },
                    onToggleMute = onToggleMute,
                    onRefreshOutputs = onRefreshOutputs,
                    onSelectOutput = { id ->
                        onSelectOutput(id)
                        controller.dismiss()
                    },
                    onHoverChanged = controller::setPopupHovered,
                    onVolumeScrollDelta = ::applyScrollDelta,
                )
            }
        }
    }
}

@Composable
private fun AudioPopoverCard(
    volume: Float,
    volumeIcon: ImageVector,
    devices: List<AudioOutputDevice>,
    selectedDeviceId: String?,
    activeAccent: Color,
    onVolumeChange: (Float) -> Unit,
    onVolumeChangeFinished: () -> Unit,
    onToggleMute: () -> Unit,
    onRefreshOutputs: () -> Unit,
    onSelectOutput: (String?) -> Unit,
    onHoverChanged: (Boolean) -> Unit,
    onVolumeScrollDelta: (Float) -> Unit,
) {
    val volumePercent = "${(volume.coerceIn(0f, 1f) * 100f).roundToInt()}%"
    val cardWidth = if (devices.isNotEmpty()) AudioPopoverWidth else AudioPopoverCompactWidth

    Surface(
        modifier =
            Modifier
                .width(cardWidth)
                .trackPointerHover(onHoverChanged),
        shape = RoundedCornerShape(16.dp),
        color = MeloColors.popupSurface,
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.popupBorder),
        shadowElevation = 16.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .scrollVolumeWheel(onVolumeScrollDelta),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = onToggleMute,
                            modifier = Modifier.size(28.dp).meloFocusRing(CircleShape),
                        ) {
                            Icon(
                                imageVector = volumeIcon,
                                contentDescription =
                                    stringResource(
                                        if (volume <= 0.01f) Res.string.a11y_unmute else Res.string.a11y_mute,
                                    ),
                                tint = if (volume <= 0.01f) MeloColors.textMuted else MeloColors.textPrimary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        Text(
                            text = stringResource(Res.string.a11y_volume),
                            style = MeloType.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MeloColors.textPrimary,
                        )
                    }
                    Text(
                        text = volumePercent,
                        style = MeloType.labelSmall,
                        color = MeloColors.textSecondary,
                    )
                }

                MeloSlider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    onValueChangeFinished = onVolumeChangeFinished,
                    valueRange = 0f..1f,
                    activeColor = activeAccent,
                    inactiveColor = MeloColors.borderStrong,
                    a11yLabel = stringResource(Res.string.a11y_volume),
                    a11yValueDescription = volumePercent,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                )
            }

            if (devices.isNotEmpty()) {
                AudioOutputsPopoverSection(
                    devices = devices,
                    selectedDeviceId = selectedDeviceId,
                    activeAccent = activeAccent,
                    onRefreshOutputs = onRefreshOutputs,
                    onSelectOutput = onSelectOutput,
                )
            }
        }
    }
}

@Composable
private fun AudioOutputsPopoverSection(
    devices: List<AudioOutputDevice>,
    selectedDeviceId: String?,
    activeAccent: Color,
    onRefreshOutputs: () -> Unit,
    onSelectOutput: (String?) -> Unit,
) {
    HorizontalDivider(color = MeloColors.border)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.player_audio_output_title),
            style = MeloType.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MeloColors.textSecondary,
        )
        IconButton(
            onClick = onRefreshOutputs,
            modifier = Modifier.size(26.dp).meloFocusRing(CircleShape),
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = stringResource(Res.string.a11y_refresh_audio_outputs),
                tint = MeloColors.textMuted,
                modifier = Modifier.size(15.dp),
            )
        }
    }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = 176.dp)
                .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AudioOutputCompactRow(
            label = stringResource(Res.string.player_audio_output_default),
            subtitle =
                stringResource(
                    if (selectedDeviceId == null) {
                        Res.string.player_audio_output_active
                    } else {
                        Res.string.player_audio_output_default_hint
                    },
                ),
            icon = Icons.Default.SpeakerGroup,
            selected = selectedDeviceId == null,
            activeAccent = activeAccent,
            onClick = { onSelectOutput(null) },
        )

        devices.forEach { device ->
            val isSelected = selectedDeviceId == device.id
            AudioOutputCompactRow(
                label = device.name,
                subtitle =
                    if (isSelected) {
                        stringResource(Res.string.player_audio_output_active)
                    } else {
                        stringResource(device.kind.labelRes())
                    },
                icon = audioOutputIcon(device.kind),
                selected = isSelected,
                activeAccent = activeAccent,
                onClick = { onSelectOutput(device.id) },
            )
        }
    }
}

@Composable
private fun AudioOutputCompactRow(
    label: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    activeAccent: Color,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    val bgColor = if (selected) activeAccent.copy(alpha = 0.14f) else Color.Transparent
    val borderColor = if (selected) activeAccent.copy(alpha = 0.35f) else Color.Transparent

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(bgColor)
                .border(1.dp, borderColor, shape)
                .meloFocusRing(shape)
                .clickable(role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) activeAccent else MeloColors.textSecondary,
            modifier = Modifier.size(16.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MeloType.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MeloType.labelSmall,
                color = if (selected) activeAccent else MeloColors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = activeAccent,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
internal fun PlayerBarTooltipIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionId: String? = null,
    buttonSize: Dp = 34.dp,
    iconSize: Dp = 19.dp,
    enabled: Boolean = true,
    isActive: Boolean = false,
    showActiveDot: Boolean = false,
    activeAccent: Color = tint,
) {
    val tooltipState = rememberTooltipState()
    val reduceMotion = LocalAppearanceState.current.isReducedMotion
    val dotProgress by animateFloatAsState(
        targetValue = if (showActiveDot && isActive) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(180, easing = FastOutSlowInEasing),
        label = "playerBarActiveDot",
    )

    MeloShortcutTooltip(
        label = contentDescription,
        actionId = actionId,
        anchor = TooltipAnchorPosition.Above,
        tooltipState = tooltipState,
    ) {
        Box(
            modifier = modifier.size(buttonSize),
            contentAlignment = Alignment.Center,
        ) {
            IconButton(
                onClick = {
                    tooltipState.dismiss()
                    onClick()
                },
                enabled = enabled,
                modifier =
                    Modifier
                        .size(buttonSize)
                        .meloFocusRing(CircleShape)
                        .semantics { if (isActive) selected = true },
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(iconSize),
                )
            }
            if (dotProgress > 0.01f) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 2.dp)
                            .size(4.dp)
                            .graphicsLayer {
                                alpha = dotProgress
                                scaleX = dotProgress
                                scaleY = dotProgress
                            }.clip(CircleShape)
                            .background(activeAccent),
                )
            }
        }
    }
}

private class AudioPopoverPositionProvider(
    private val marginPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val centeredX = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
        val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
        val x = centeredX.coerceIn(marginPx, maxX)
        val aboveY = anchorBounds.top - popupContentSize.height - marginPx
        val y =
            if (aboveY >= marginPx) {
                aboveY
            } else {
                (anchorBounds.bottom + marginPx).coerceIn(
                    marginPx,
                    (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx),
                )
            }
        return IntOffset(x, y)
    }
}
