package com.github.adriianh.core.domain.model.shortcuts

import kotlinx.serialization.Serializable

const val MOBILE_GESTURES_SCHEMA_VERSION: Int = 1

@Serializable
enum class GestureSurface {
    MINI_PLAYER,
    NOW_PLAYING,
    TRACK_LIST,
}

@Serializable
enum class MobileGestureSlot(
    val surface: GestureSurface,
    val defaultActionId: String?,
) {
    MINI_PLAYER_SWIPE_LEFT(GestureSurface.MINI_PLAYER, "player.next"),
    MINI_PLAYER_SWIPE_RIGHT(GestureSurface.MINI_PLAYER, "player.previous"),
    MINI_PLAYER_SWIPE_UP(GestureSurface.MINI_PLAYER, "player.openNowPlaying"),
    NOW_PLAYING_ARTWORK_SWIPE_LEFT(GestureSurface.NOW_PLAYING, "player.next"),
    NOW_PLAYING_ARTWORK_SWIPE_RIGHT(GestureSurface.NOW_PLAYING, "player.previous"),
    NOW_PLAYING_ARTWORK_SWIPE_UP(GestureSurface.NOW_PLAYING, "player.toggleLyrics"),
    NOW_PLAYING_ARTWORK_DOUBLE_TAP(GestureSurface.NOW_PLAYING, "player.toggleFavorite"),
    NOW_PLAYING_ARTWORK_DOUBLE_TAP_LEFT(GestureSurface.NOW_PLAYING, "player.seekBackward"),
    NOW_PLAYING_ARTWORK_DOUBLE_TAP_RIGHT(GestureSurface.NOW_PLAYING, "player.seekForward"),
    TRACK_ROW_SWIPE_RIGHT(GestureSurface.TRACK_LIST, "player.toggleFavorite"),
    TRACK_ROW_SWIPE_LEFT_PRIMARY(GestureSurface.TRACK_LIST, "queue.playNext"),
    TRACK_ROW_SWIPE_LEFT_SECONDARY(GestureSurface.TRACK_LIST, "queue.addToQueue"),
}

@Serializable
data class MobileGestureOverrides(
    val schemaVersion: Int = MOBILE_GESTURES_SCHEMA_VERSION,
    val enabled: Boolean = true,
    val hapticFeedback: Boolean = true,
    /** Diff-only: slot absent => defaultActionId; slot mapped to "" => disabled/unassigned. */
    val overrides: Map<MobileGestureSlot, String> = emptyMap(),
)

object MobileGestureResolver {
    fun resolveActionId(
        slot: MobileGestureSlot,
        overrides: MobileGestureOverrides?,
    ): String? {
        if (overrides != null && !overrides.enabled) return null
        val map = overrides?.overrides.orEmpty()
        return if (slot in map) {
            map[slot]?.takeIf { it.isNotBlank() }
        } else {
            slot.defaultActionId
        }
    }

    fun isCustomized(
        slot: MobileGestureSlot,
        overrides: MobileGestureOverrides?,
    ): Boolean {
        val map = overrides?.overrides ?: return false
        return slot in map && map[slot]?.takeIf { it.isNotBlank() } != slot.defaultActionId
    }

    fun withOverride(
        current: MobileGestureOverrides?,
        slot: MobileGestureSlot,
        actionId: String?,
    ): MobileGestureOverrides {
        val base = current ?: MobileGestureOverrides()
        val updated = base.overrides.toMutableMap()
        if (actionId == slot.defaultActionId) {
            updated.remove(slot)
        } else {
            updated[slot] = actionId.orEmpty()
        }
        return base.copy(overrides = updated)
    }
}
