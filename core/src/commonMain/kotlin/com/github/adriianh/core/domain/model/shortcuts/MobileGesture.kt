package com.github.adriianh.core.domain.model.shortcuts

import kotlinx.serialization.Serializable

const val MOBILE_GESTURES_SCHEMA_VERSION: Int = 1

@Serializable
enum class GestureSurface {
    MINI_PLAYER,
    NOW_PLAYING,
    TRACK_LIST,
    COLLECTION_LIST,
    HARDWARE_SENSORS,
}

@Serializable
enum class ShakeSensitivity(
    val thresholdG: Float,
) {
    LOW(thresholdG = 2.8f),
    MEDIUM(thresholdG = 2.2f),
    HIGH(thresholdG = 1.65f),
}

@Serializable
enum class MobileGestureSlot(
    val surface: GestureSurface,
    val defaultActionId: String?,
) {
    MINI_PLAYER_SWIPE_LEFT(GestureSurface.MINI_PLAYER, "player.next"),
    MINI_PLAYER_SWIPE_RIGHT(GestureSurface.MINI_PLAYER, "player.previous"),
    MINI_PLAYER_SWIPE_UP(GestureSurface.MINI_PLAYER, "player.openNowPlaying"),
    MINI_PLAYER_SWIPE_DOWN(GestureSurface.MINI_PLAYER, null),
    MINI_PLAYER_LONG_PRESS(GestureSurface.MINI_PLAYER, null),
    NOW_PLAYING_ARTWORK_SWIPE_LEFT(GestureSurface.NOW_PLAYING, "player.next"),
    NOW_PLAYING_ARTWORK_SWIPE_RIGHT(GestureSurface.NOW_PLAYING, "player.previous"),
    NOW_PLAYING_ARTWORK_SWIPE_UP(GestureSurface.NOW_PLAYING, "player.toggleLyrics"),
    NOW_PLAYING_ARTWORK_SWIPE_DOWN(GestureSurface.NOW_PLAYING, null),
    NOW_PLAYING_ARTWORK_DOUBLE_TAP(GestureSurface.NOW_PLAYING, "player.toggleFavorite"),
    NOW_PLAYING_ARTWORK_DOUBLE_TAP_LEFT(GestureSurface.NOW_PLAYING, "player.seekBackward"),
    NOW_PLAYING_ARTWORK_DOUBLE_TAP_RIGHT(GestureSurface.NOW_PLAYING, "player.seekForward"),
    NOW_PLAYING_ARTWORK_LONG_PRESS(GestureSurface.NOW_PLAYING, null),
    TRACK_ROW_SWIPE_RIGHT(GestureSurface.TRACK_LIST, "player.toggleFavorite"),
    TRACK_ROW_SWIPE_LEFT_PRIMARY(GestureSurface.TRACK_LIST, "queue.playNext"),
    TRACK_ROW_SWIPE_LEFT_SECONDARY(GestureSurface.TRACK_LIST, "queue.addToQueue"),
    COLLECTION_ROW_SWIPE_RIGHT(GestureSurface.COLLECTION_LIST, "collection.playShuffled"),
    COLLECTION_ROW_SWIPE_LEFT_PRIMARY(GestureSurface.COLLECTION_LIST, "collection.playNext"),
    COLLECTION_ROW_SWIPE_LEFT_SECONDARY(GestureSurface.COLLECTION_LIST, "collection.addToQueue"),
    SENSOR_SHAKE(GestureSurface.HARDWARE_SENSORS, null),
    SENSOR_FLIP_FACE_DOWN(GestureSurface.HARDWARE_SENSORS, null),
    HARDWARE_VOLUME_UP_LONG_PRESS(GestureSurface.HARDWARE_SENSORS, null),
    HARDWARE_VOLUME_DOWN_LONG_PRESS(GestureSurface.HARDWARE_SENSORS, null),
}

@Serializable
data class MobileGestureOverrides(
    val schemaVersion: Int = MOBILE_GESTURES_SCHEMA_VERSION,
    val enabled: Boolean = true,
    val hapticFeedback: Boolean = true,
    val shakeSensitivity: ShakeSensitivity = ShakeSensitivity.MEDIUM,
    /** Diff-only: slot absent => defaultActionId; slot mapped to "" => disabled/unassigned. */
    val overrides: Map<MobileGestureSlot, String> = emptyMap(),
)

object MobileGestureResolver {
    fun resolveActionId(
        slot: MobileGestureSlot,
        overrides: MobileGestureOverrides?,
    ): String? {
        if (overrides != null && !overrides.enabled) return null
        return resolveConfiguredActionId(slot, overrides)
    }

    fun resolveConfiguredActionId(
        slot: MobileGestureSlot,
        overrides: MobileGestureOverrides?,
    ): String? {
        val map = overrides?.overrides.orEmpty()
        return if (slot in map) {
            map[slot]?.takeIf { it.isNotBlank() }
        } else {
            slot.defaultActionId
        }
    }

    fun slotsForAction(
        actionId: String,
        overrides: MobileGestureOverrides?,
    ): List<MobileGestureSlot> =
        MobileGestureSlot.entries.filter { slot ->
            resolveConfiguredActionId(slot, overrides) == actionId
        }

    fun availableSlotsForAction(
        action: AppAction,
        overrides: MobileGestureOverrides?,
    ): List<MobileGestureSlot> =
        action.supportedGestureSlots.filter { slot ->
            resolveConfiguredActionId(slot, overrides) == null
        }

    fun inUseSlotsForAction(
        action: AppAction,
        overrides: MobileGestureOverrides?,
    ): List<Pair<MobileGestureSlot, String>> =
        action.supportedGestureSlots.mapNotNull { slot ->
            val owner = resolveConfiguredActionId(slot, overrides)
            if (owner != null && owner != action.id) slot to owner else null
        }

    fun isCustomized(
        slot: MobileGestureSlot,
        overrides: MobileGestureOverrides?,
    ): Boolean {
        val map = overrides?.overrides ?: return false
        return slot in map && map[slot]?.takeIf { it.isNotBlank() } != slot.defaultActionId
    }

    fun isActionCustomized(
        action: AppAction,
        overrides: MobileGestureOverrides?,
    ): Boolean {
        val currentSlots = slotsForAction(action.id, overrides).toSet()
        val defaultSlots = MobileGestureSlot.entries.filter { it.defaultActionId == action.id }.toSet()
        return currentSlots != defaultSlots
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

    fun resetAction(
        current: MobileGestureOverrides?,
        actionId: String,
    ): MobileGestureOverrides {
        var result = current ?: MobileGestureOverrides()
        MobileGestureSlot.entries.forEach { slot ->
            val assignedNow = resolveConfiguredActionId(slot, result)
            if (assignedNow == actionId || slot.defaultActionId == actionId) {
                result = withOverride(result, slot, slot.defaultActionId)
            }
        }
        return result
    }
}
