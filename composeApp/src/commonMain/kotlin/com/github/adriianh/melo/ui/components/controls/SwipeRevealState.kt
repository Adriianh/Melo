@file:Suppress("FunctionNaming", "TooManyFunctions", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.controls

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.swipe_action_download
import com.github.adriianh.melo.resources.swipe_action_like
import com.github.adriianh.melo.resources.swipe_action_merge
import com.github.adriianh.melo.resources.swipe_action_play
import com.github.adriianh.melo.resources.swipe_action_play_next
import com.github.adriianh.melo.resources.swipe_action_playlist
import com.github.adriianh.melo.resources.swipe_action_queue
import com.github.adriianh.melo.resources.swipe_action_radio
import com.github.adriianh.melo.resources.swipe_action_remove
import com.github.adriianh.melo.resources.swipe_action_share
import com.github.adriianh.melo.resources.swipe_action_shuffle
import com.github.adriianh.melo.resources.swipe_action_unlike
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

@Immutable
data class SwipeAction(
    val icon: ImageVector,
    val label: String,
    val containerColor: Color,
    val contentColor: Color,
    val commitColor: Color,
    val onCommitColor: Color = Color.White,
)

object MeloSwipeActions {
    private val LikeContainer = Color(0xFF4A2236)
    private val LikeContent = Color(0xFFFFA8C9)
    private val LikeCommit = Color(0xFFD6336C)

    private val QueueContainer = Color(0xFF1F3A5A)
    private val QueueContent = Color(0xFF9FC9F5)
    private val QueueCommit = Color(0xFF2B6CB0)

    private val RemoveContainer = Color(0xFF55231F)
    private val RemoveContent = Color(0xFFFFB4A8)
    private val RemoveCommit = Color(0xFFC0392B)

    private val PlayNextContainer = Color(0xFF1F473E)
    private val PlayNextContent = Color(0xFF9DEBD5)
    private val PlayNextCommit = Color(0xFF1B8A6B)

    private val RadioContainer = Color(0xFF3E2C59)
    private val RadioContent = Color(0xFFD6B8FF)
    private val RadioCommit = Color(0xFF7B4CD4)

    private val PlaylistContainer = Color(0xFF4A3720)
    private val PlaylistContent = Color(0xFFFFD8A8)
    private val PlaylistCommit = Color(0xFFD97706)

    private val DownloadContainer = Color(0xFF1F4247)
    private val DownloadContent = Color(0xFF9DE6F2)
    private val DownloadCommit = Color(0xFF0E7490)

    private val ShareContainer = Color(0xFF2E384D)
    private val ShareContent = Color(0xFFBBD1FF)
    private val ShareCommit = Color(0xFF3B66B8)

    private val PlayContainer = Color(0xFF20452C)
    private val PlayContent = Color(0xFFA7F3C0)
    private val PlayCommit = Color(0xFF16A34A)

    @Composable
    fun like(isLiked: Boolean = false): SwipeAction =
        SwipeAction(
            icon = if (isLiked) Icons.Default.HeartBroken else Icons.Default.Favorite,
            label =
                stringResource(
                    if (isLiked) Res.string.swipe_action_unlike else Res.string.swipe_action_like,
                ),
            containerColor = LikeContainer,
            contentColor = LikeContent,
            commitColor = LikeCommit,
        )

    @Composable
    fun queue(): SwipeAction =
        SwipeAction(
            icon = Icons.AutoMirrored.Filled.QueueMusic,
            label = stringResource(Res.string.swipe_action_queue),
            containerColor = QueueContainer,
            contentColor = QueueContent,
            commitColor = QueueCommit,
        )

    @Composable
    fun remove(): SwipeAction =
        SwipeAction(
            icon = Icons.Default.Delete,
            label = stringResource(Res.string.swipe_action_remove),
            containerColor = RemoveContainer,
            contentColor = RemoveContent,
            commitColor = RemoveCommit,
        )

    @Composable
    fun playNext(): SwipeAction =
        SwipeAction(
            icon = Icons.AutoMirrored.Filled.PlaylistPlay,
            label = stringResource(Res.string.swipe_action_play_next),
            containerColor = PlayNextContainer,
            contentColor = PlayNextContent,
            commitColor = PlayNextCommit,
        )

    @Composable
    fun radio(): SwipeAction =
        SwipeAction(
            icon = Icons.Default.Radio,
            label = stringResource(Res.string.swipe_action_radio),
            containerColor = RadioContainer,
            contentColor = RadioContent,
            commitColor = RadioCommit,
        )

    @Composable
    fun addToPlaylist(): SwipeAction =
        SwipeAction(
            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
            label = stringResource(Res.string.swipe_action_playlist),
            containerColor = PlaylistContainer,
            contentColor = PlaylistContent,
            commitColor = PlaylistCommit,
        )

    @Composable
    fun download(): SwipeAction =
        SwipeAction(
            icon = Icons.Default.Download,
            label = stringResource(Res.string.swipe_action_download),
            containerColor = DownloadContainer,
            contentColor = DownloadContent,
            commitColor = DownloadCommit,
        )

    @Composable
    fun share(): SwipeAction =
        SwipeAction(
            icon = Icons.Default.Share,
            label = stringResource(Res.string.swipe_action_share),
            containerColor = ShareContainer,
            contentColor = ShareContent,
            commitColor = ShareCommit,
        )

    @Composable
    fun play(): SwipeAction =
        SwipeAction(
            icon = Icons.Default.PlayArrow,
            label = stringResource(Res.string.swipe_action_play),
            containerColor = PlayContainer,
            contentColor = PlayContent,
            commitColor = PlayCommit,
        )

    @Composable
    fun shuffle(): SwipeAction =
        SwipeAction(
            icon = Icons.Default.Shuffle,
            label = stringResource(Res.string.swipe_action_shuffle),
            containerColor = PlayContainer,
            contentColor = PlayContent,
            commitColor = PlayCommit,
        )

    @Composable
    fun selectForMerge(): SwipeAction =
        SwipeAction(
            icon = Icons.Default.Checklist,
            label = stringResource(Res.string.swipe_action_merge),
            containerColor = RadioContainer,
            contentColor = RadioContent,
            commitColor = RadioCommit,
        )

    @Composable
    fun forActionId(
        actionId: String,
        fallback: SwipeAction,
        isLiked: Boolean = false,
    ): SwipeAction =
        when (actionId) {
            ActionIds.PLAYER_TOGGLE_FAVORITE -> like(isLiked)
            ActionIds.QUEUE_PLAY_NEXT,
            ActionIds.COLLECTION_PLAY_NEXT,
            -> playNext()
            ActionIds.QUEUE_ADD_TO_QUEUE,
            ActionIds.COLLECTION_ADD_TO_QUEUE,
            -> queue()
            ActionIds.PLAYER_START_RADIO -> radio()
            ActionIds.LIBRARY_ADD_TO_PLAYLIST,
            ActionIds.COLLECTION_ADD_TO_PLAYLIST,
            -> addToPlaylist()
            ActionIds.LIBRARY_DOWNLOAD_TRACK -> download()
            ActionIds.LIBRARY_SHARE_CURRENT -> share()
            ActionIds.COLLECTION_PLAY -> play()
            ActionIds.COLLECTION_PLAY_SHUFFLED -> shuffle()
            ActionIds.COLLECTION_SELECT_FOR_MERGE -> selectForMerge()
            else -> fallback
        }

    @Composable
    fun queueTrailingActions(
        isQueued: Boolean,
        onQueue: () -> Unit,
        onRemove: (() -> Unit)? = null,
    ): List<Pair<SwipeAction, () -> Unit>> =
        buildList {
            add(queue() to onQueue)
            if (isQueued && onRemove != null) {
                add(remove() to onRemove)
            }
        }

    @Composable
    fun queueTrailingActions(
        track: Track,
        onQueue: () -> Unit,
    ): List<Pair<SwipeAction, () -> Unit>> {
        val queueContext = LocalQueueSwipeContext.current
        val onRemove = queueContext.onRemoveFromQueue
        return queueTrailingActions(
            isQueued = track.id in queueContext.queuedTrackIds,
            onQueue = onQueue,
            onRemove = onRemove?.let { remove -> { remove(track) } },
        )
    }
}

@Immutable
data class QueueSwipeContext(
    val queuedTrackIds: Set<String> = emptySet(),
    val onRemoveFromQueue: ((Track) -> Unit)? = null,
)

val LocalQueueSwipeContext = compositionLocalOf { QueueSwipeContext() }

@Stable
class SwipeRevealGroup {
    private var openState: SwipeRevealState? by mutableStateOf(null)

    fun registerOpen(state: SwipeRevealState) {
        val current = openState
        if (current != null && current !== state) {
            current.close()
        }
        openState = state
    }

    fun clearIfCurrent(state: SwipeRevealState) {
        if (openState === state) {
            openState = null
        }
    }

    fun closeAll() {
        openState?.close()
        openState = null
    }
}

val LocalSwipeRevealGroup = compositionLocalOf<SwipeRevealGroup?> { null }

@Stable
class SwipeDragCoordinator {
    var isSwipeCapable: Boolean = false
        internal set

    private var escalationRequested: Boolean = false

    fun requestEscalation() {
        escalationRequested = true
    }

    fun consumeEscalation(): Boolean {
        val pending = escalationRequested
        escalationRequested = false
        return pending
    }

    fun reset() {
        escalationRequested = false
    }
}

val LocalSwipeDragCoordinator = compositionLocalOf<SwipeDragCoordinator?> { null }

internal enum class SwipeMotionOutcome {
    CONTINUE,
    CANCEL,
    ESCALATE_TO_DRAG,
}

internal data class SwipeMotionBounds(
    val dragStartY: Float,
    val rowSize: IntSize,
    val verticalCancelThresholdPx: Float,
    val isRtl: Boolean = false,
)

internal fun resolveSwipeMotionOutcome(
    position: Offset,
    bounds: SwipeMotionBounds,
    logicalOffset: Float,
    canEscalateMouseDrag: Boolean,
): SwipeMotionOutcome {
    val crossedSidebarEdge =
        logicalOffset < 0f &&
            if (bounds.isRtl) {
                bounds.rowSize.width > 0 && position.x > bounds.rowSize.width
            } else {
                position.x < 0f
            }
    val exitedRowVertically =
        bounds.rowSize.height > 0 && (position.y < 0f || position.y > bounds.rowSize.height)
    val driftedVertically = abs(position.y - bounds.dragStartY) >= bounds.verticalCancelThresholdPx
    val leftRowOrAxis = crossedSidebarEdge || exitedRowVertically || driftedVertically
    return when {
        canEscalateMouseDrag && leftRowOrAxis -> SwipeMotionOutcome.ESCALATE_TO_DRAG
        driftedVertically -> SwipeMotionOutcome.CANCEL
        else -> SwipeMotionOutcome.CONTINUE
    }
}

@Suppress("LongParameterList")
internal fun computeNextSwipeOffset(
    current: Float,
    rawDeltaX: Float,
    isRtl: Boolean,
    resistanceStartPx: Float,
    trailingLongPx: Float,
    trailingMaxDragPx: Float,
    maxLeadingPx: Float,
    midDragResistance: Float,
): Float {
    val logicalDelta = if (isRtl) -rawDeltaX else rawDeltaX
    val inMidZone = -current > resistanceStartPx && -current < trailingLongPx
    val applyResistance = trailingLongPx > 0f && logicalDelta < 0f && inMidZone
    val adjustedDelta = if (applyResistance) logicalDelta * midDragResistance else logicalDelta
    return (current + adjustedDelta).coerceIn(-trailingMaxDragPx, maxLeadingPx)
}

@Composable
fun rememberSwipeRevealGroup(): SwipeRevealGroup = remember { SwipeRevealGroup() }

@Stable
class SwipeRevealState internal constructor(
    initialOffsetPx: Float,
    internal val group: SwipeRevealGroup?,
) {
    internal val offsetX = Animatable(initialOffsetPx)
    internal var scope: CoroutineScope? = null
    internal var maxRevealPx: Float = 0f

    var isOpen by mutableStateOf(initialOffsetPx < -1f)
        internal set

    fun open() {
        val target = -maxRevealPx
        if (target >= 0f) return
        group?.registerOpen(this)
        isOpen = true
        scope?.launch {
            offsetX.animateTo(
                targetValue = target,
                animationSpec =
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
            )
        }
    }

    fun close() {
        isOpen = false
        group?.clearIfCurrent(this)
        scope?.launch {
            offsetX.animateTo(
                targetValue = 0f,
                animationSpec =
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
            )
        }
    }
}

@Composable
fun rememberSwipeRevealState(
    initialOffsetDp: Float = 0f,
    group: SwipeRevealGroup? = LocalSwipeRevealGroup.current,
): SwipeRevealState {
    val initialOffsetPx = with(LocalDensity.current) { initialOffsetDp.dp.toPx() }
    return remember(initialOffsetPx, group) {
        SwipeRevealState(initialOffsetPx = initialOffsetPx, group = group)
    }
}

@Composable
internal fun resolveSwipeState(
    state: SwipeRevealState,
    initialOffsetDp: Float,
    coroutineScope: CoroutineScope,
    maxRevealPx: Float,
): SwipeRevealState {
    val initialOffsetPx = with(LocalDensity.current) { initialOffsetDp.dp.toPx() }
    val resolved =
        if (initialOffsetDp != 0f && state.offsetX.value == 0f && !state.isOpen) {
            remember(initialOffsetPx, state.group) {
                SwipeRevealState(initialOffsetPx = initialOffsetPx, group = state.group)
            }
        } else {
            state
        }
    resolved.scope = coroutineScope
    resolved.maxRevealPx = maxRevealPx
    return resolved
}

@Composable
internal fun rememberSwipeNestedScrollConnection(state: SwipeRevealState): NestedScrollConnection =
    remember(state) {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if ((state.isOpen || abs(state.offsetX.value) > 0.5f) && abs(available.y) > 0.5f) {
                    state.close()
                }
                return Offset.Zero
            }
        }
    }
