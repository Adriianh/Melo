package com.github.adriianh.melo.shortcuts

import com.github.adriianh.core.domain.model.shortcuts.GestureSurface
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot
import com.github.adriianh.core.domain.model.shortcuts.ShakeSensitivity
import com.github.adriianh.core.domain.model.shortcuts.ShortcutCategory
import com.github.adriianh.core.domain.shortcuts.ReservedReason
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.allStringResources
import com.github.adriianh.melo.resources.gesture_slot_collection_swipe_left_primary
import com.github.adriianh.melo.resources.gesture_slot_collection_swipe_left_secondary
import com.github.adriianh.melo.resources.gesture_slot_collection_swipe_right
import com.github.adriianh.melo.resources.gesture_slot_mini_long_press
import com.github.adriianh.melo.resources.gesture_slot_mini_swipe_down
import com.github.adriianh.melo.resources.gesture_slot_mini_swipe_left
import com.github.adriianh.melo.resources.gesture_slot_mini_swipe_right
import com.github.adriianh.melo.resources.gesture_slot_mini_swipe_up
import com.github.adriianh.melo.resources.gesture_slot_np_double_tap
import com.github.adriianh.melo.resources.gesture_slot_np_double_tap_left
import com.github.adriianh.melo.resources.gesture_slot_np_double_tap_right
import com.github.adriianh.melo.resources.gesture_slot_np_long_press
import com.github.adriianh.melo.resources.gesture_slot_np_swipe_down
import com.github.adriianh.melo.resources.gesture_slot_np_swipe_left
import com.github.adriianh.melo.resources.gesture_slot_np_swipe_right
import com.github.adriianh.melo.resources.gesture_slot_np_swipe_up
import com.github.adriianh.melo.resources.gesture_slot_row_swipe_left_primary
import com.github.adriianh.melo.resources.gesture_slot_row_swipe_left_secondary
import com.github.adriianh.melo.resources.gesture_slot_row_swipe_right
import com.github.adriianh.melo.resources.gesture_slot_sensor_flip_face_down
import com.github.adriianh.melo.resources.gesture_slot_sensor_shake
import com.github.adriianh.melo.resources.gesture_slot_volume_down_long_press
import com.github.adriianh.melo.resources.gesture_slot_volume_up_long_press
import com.github.adriianh.melo.resources.gesture_surface_collection_list
import com.github.adriianh.melo.resources.gesture_surface_hardware_sensors
import com.github.adriianh.melo.resources.gesture_surface_mini_player
import com.github.adriianh.melo.resources.gesture_surface_now_playing
import com.github.adriianh.melo.resources.gesture_surface_track_list
import com.github.adriianh.melo.resources.gestures_shake_high
import com.github.adriianh.melo.resources.gestures_shake_low
import com.github.adriianh.melo.resources.gestures_shake_medium
import com.github.adriianh.melo.resources.shortcut_action_player_play_pause_desc
import com.github.adriianh.melo.resources.shortcut_action_player_play_pause_title
import com.github.adriianh.melo.resources.shortcuts_cat_library
import com.github.adriianh.melo.resources.shortcuts_cat_navigation
import com.github.adriianh.melo.resources.shortcuts_cat_playback
import com.github.adriianh.melo.resources.shortcuts_cat_queue
import com.github.adriianh.melo.resources.shortcuts_cat_window
import com.github.adriianh.melo.resources.shortcuts_reserved_confirm_action
import com.github.adriianh.melo.resources.shortcuts_reserved_dismiss_cancel
import com.github.adriianh.melo.resources.shortcuts_reserved_focus_navigation
import com.github.adriianh.melo.resources.shortcuts_reserved_modifier_only
import com.github.adriianh.melo.resources.shortcuts_reserved_os_android
import com.github.adriianh.melo.resources.shortcuts_reserved_os_macos
import com.github.adriianh.melo.resources.shortcuts_reserved_os_windows_linux
import com.github.adriianh.melo.resources.shortcuts_reserved_text_editing
import org.jetbrains.compose.resources.StringResource

data class ActionLabelResources(
    val title: StringResource,
    val description: StringResource,
)

object ActionStrings {
    private val camelCaseRegex = Regex("([a-z0-9])([A-Z])")
    private val defaultActionLabel =
        ActionLabelResources(
            Res.string.shortcut_action_player_play_pause_title,
            Res.string.shortcut_action_player_play_pause_desc,
        )

    fun resourceKeyPrefix(actionId: String): String =
        "shortcut_action_" +
            actionId
                .replace(camelCaseRegex, "$1_$2")
                .replace('.', '_')
                .lowercase()

    fun hasResourcesFor(actionId: String): Boolean {
        val prefix = resourceKeyPrefix(actionId)
        val all = Res.allStringResources
        return "${prefix}_title" in all && "${prefix}_desc" in all
    }

    fun resourcesFor(actionId: String): ActionLabelResources {
        val prefix = resourceKeyPrefix(actionId)
        val all = Res.allStringResources
        return ActionLabelResources(
            title = all["${prefix}_title"] ?: defaultActionLabel.title,
            description = all["${prefix}_desc"] ?: defaultActionLabel.description,
        )
    }

    fun categoryTitle(category: ShortcutCategory): StringResource =
        when (category) {
            ShortcutCategory.PLAYBACK -> Res.string.shortcuts_cat_playback
            ShortcutCategory.NAVIGATION -> Res.string.shortcuts_cat_navigation
            ShortcutCategory.LIBRARY -> Res.string.shortcuts_cat_library
            ShortcutCategory.QUEUE -> Res.string.shortcuts_cat_queue
            ShortcutCategory.WINDOW -> Res.string.shortcuts_cat_window
        }

    fun gestureSurfaceTitle(surface: GestureSurface): StringResource =
        when (surface) {
            GestureSurface.MINI_PLAYER -> Res.string.gesture_surface_mini_player
            GestureSurface.NOW_PLAYING -> Res.string.gesture_surface_now_playing
            GestureSurface.TRACK_LIST -> Res.string.gesture_surface_track_list
            GestureSurface.COLLECTION_LIST -> Res.string.gesture_surface_collection_list
            GestureSurface.HARDWARE_SENSORS -> Res.string.gesture_surface_hardware_sensors
        }

    fun shakeSensitivityTitle(sensitivity: ShakeSensitivity): StringResource =
        when (sensitivity) {
            ShakeSensitivity.LOW -> Res.string.gestures_shake_low
            ShakeSensitivity.MEDIUM -> Res.string.gestures_shake_medium
            ShakeSensitivity.HIGH -> Res.string.gestures_shake_high
        }

    private val gestureSlotTitles: Map<MobileGestureSlot, StringResource> =
        mapOf(
            MobileGestureSlot.MINI_PLAYER_SWIPE_LEFT to Res.string.gesture_slot_mini_swipe_left,
            MobileGestureSlot.MINI_PLAYER_SWIPE_RIGHT to Res.string.gesture_slot_mini_swipe_right,
            MobileGestureSlot.MINI_PLAYER_SWIPE_UP to Res.string.gesture_slot_mini_swipe_up,
            MobileGestureSlot.MINI_PLAYER_SWIPE_DOWN to Res.string.gesture_slot_mini_swipe_down,
            MobileGestureSlot.MINI_PLAYER_LONG_PRESS to Res.string.gesture_slot_mini_long_press,
            MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_LEFT to Res.string.gesture_slot_np_swipe_left,
            MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_RIGHT to Res.string.gesture_slot_np_swipe_right,
            MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_UP to Res.string.gesture_slot_np_swipe_up,
            MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_DOWN to Res.string.gesture_slot_np_swipe_down,
            MobileGestureSlot.NOW_PLAYING_ARTWORK_DOUBLE_TAP to Res.string.gesture_slot_np_double_tap,
            MobileGestureSlot.NOW_PLAYING_ARTWORK_DOUBLE_TAP_LEFT to Res.string.gesture_slot_np_double_tap_left,
            MobileGestureSlot.NOW_PLAYING_ARTWORK_DOUBLE_TAP_RIGHT to Res.string.gesture_slot_np_double_tap_right,
            MobileGestureSlot.NOW_PLAYING_ARTWORK_LONG_PRESS to Res.string.gesture_slot_np_long_press,
            MobileGestureSlot.TRACK_ROW_SWIPE_RIGHT to Res.string.gesture_slot_row_swipe_right,
            MobileGestureSlot.TRACK_ROW_SWIPE_LEFT_PRIMARY to Res.string.gesture_slot_row_swipe_left_primary,
            MobileGestureSlot.TRACK_ROW_SWIPE_LEFT_SECONDARY to Res.string.gesture_slot_row_swipe_left_secondary,
            MobileGestureSlot.COLLECTION_ROW_SWIPE_RIGHT to Res.string.gesture_slot_collection_swipe_right,
            MobileGestureSlot.COLLECTION_ROW_SWIPE_LEFT_PRIMARY to
                Res.string.gesture_slot_collection_swipe_left_primary,
            MobileGestureSlot.COLLECTION_ROW_SWIPE_LEFT_SECONDARY to
                Res.string.gesture_slot_collection_swipe_left_secondary,
            MobileGestureSlot.SENSOR_SHAKE to Res.string.gesture_slot_sensor_shake,
            MobileGestureSlot.SENSOR_FLIP_FACE_DOWN to Res.string.gesture_slot_sensor_flip_face_down,
            MobileGestureSlot.HARDWARE_VOLUME_UP_LONG_PRESS to Res.string.gesture_slot_volume_up_long_press,
            MobileGestureSlot.HARDWARE_VOLUME_DOWN_LONG_PRESS to Res.string.gesture_slot_volume_down_long_press,
        )

    fun gestureSlotTitle(slot: MobileGestureSlot): StringResource = gestureSlotTitles.getValue(slot)

    fun reservedReasonMessage(reason: ReservedReason): StringResource =
        when (reason) {
            ReservedReason.MODIFIER_ONLY -> Res.string.shortcuts_reserved_modifier_only
            ReservedReason.FOCUS_NAVIGATION -> Res.string.shortcuts_reserved_focus_navigation
            ReservedReason.DISMISS_CANCEL -> Res.string.shortcuts_reserved_dismiss_cancel
            ReservedReason.CONFIRM_ACTION -> Res.string.shortcuts_reserved_confirm_action
            ReservedReason.TEXT_EDITING -> Res.string.shortcuts_reserved_text_editing
            ReservedReason.OS_WINDOWS_LINUX -> Res.string.shortcuts_reserved_os_windows_linux
            ReservedReason.OS_MACOS -> Res.string.shortcuts_reserved_os_macos
            ReservedReason.OS_ANDROID -> Res.string.shortcuts_reserved_os_android
        }
}
