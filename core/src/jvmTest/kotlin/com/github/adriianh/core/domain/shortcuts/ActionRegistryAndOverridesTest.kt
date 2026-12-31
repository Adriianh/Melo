package com.github.adriianh.core.domain.shortcuts

import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.shortcuts.KEYBINDS_EXPORT_FORMAT
import com.github.adriianh.core.domain.model.shortcuts.KEYBINDS_SCHEMA_VERSION
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.KeybindOverrides
import com.github.adriianh.core.domain.model.shortcuts.KeybindSerializer
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureOverrides
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureResolver
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot
import com.github.adriianh.core.domain.model.shortcuts.NamedKey
import com.github.adriianh.core.domain.model.shortcuts.ShortcutContext
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActionRegistryAndOverridesTest {
    @Test
    fun registryContainsAllExpectedActionIdsSmokeTest() {
        val expectedIds =
            setOf(
                ActionIds.PLAYER_PLAY_PAUSE,
                ActionIds.PLAYER_NEXT,
                ActionIds.PLAYER_PREVIOUS,
                ActionIds.PLAYER_SEEK_FORWARD,
                ActionIds.PLAYER_SEEK_BACKWARD,
                ActionIds.PLAYER_VOLUME_UP,
                ActionIds.PLAYER_VOLUME_DOWN,
                ActionIds.PLAYER_MUTE,
                ActionIds.PLAYER_SHUFFLE,
                ActionIds.PLAYER_REPEAT,
                ActionIds.PLAYER_TOGGLE_FAVORITE,
                ActionIds.PLAYER_OPEN_NOW_PLAYING,
                ActionIds.PLAYER_TOGGLE_LYRICS,
                ActionIds.PLAYER_TOGGLE_LYRICS_TRANSLATION,
                ActionIds.PLAYER_START_RADIO,
                ActionIds.NAV_COMMAND_PALETTE,
                ActionIds.NAV_HOME,
                ActionIds.NAV_EXPLORE,
                ActionIds.NAV_LIBRARY,
                ActionIds.NAV_STATISTICS,
                ActionIds.NAV_BACK,
                ActionIds.NAV_FOCUS_SEARCH,
                ActionIds.NAV_LIKED_MUSIC,
                ActionIds.LIBRARY_NEW_PLAYLIST,
                ActionIds.LIBRARY_TOGGLE_OFFLINE,
                ActionIds.LIBRARY_SHARE_CURRENT,
                ActionIds.LIBRARY_ADD_TO_PLAYLIST,
                ActionIds.LIBRARY_DOWNLOAD_TRACK,
                ActionIds.COLLECTION_PLAY,
                ActionIds.COLLECTION_PLAY_SHUFFLED,
                ActionIds.COLLECTION_PLAY_NEXT,
                ActionIds.COLLECTION_ADD_TO_QUEUE,
                ActionIds.COLLECTION_ADD_TO_PLAYLIST,
                ActionIds.COLLECTION_SELECT_FOR_MERGE,
                ActionIds.QUEUE_TOGGLE,
                ActionIds.QUEUE_PLAY_NEXT,
                ActionIds.QUEUE_ADD_TO_QUEUE,
                ActionIds.QUEUE_CLEAR,
                ActionIds.WINDOW_TOGGLE_SIDEBAR,
                ActionIds.WINDOW_SETTINGS,
                ActionIds.WINDOW_SHORTCUTS_HELP,
                ActionIds.WINDOW_FULLSCREEN,
                ActionIds.WINDOW_TOGGLE_THEME,
                ActionIds.WINDOW_CHECK_UPDATES,
                ActionIds.WINDOW_REFRESH,
            )

        val actualIds = ActionRegistry.actions.map { it.id }.toSet()
        assertEquals(expectedIds.size, ActionRegistry.actions.size, "Duplicate action IDs found in ActionRegistry")
        assertEquals(expectedIds, actualIds)
    }

    @Test
    fun overridesMergePreservesCustomAndExplicitUnassignedWhilePropagatingNewDefaults() {
        val customMute = KeyBinding.char("m", mod = true, shift = true)
        val overrides =
            KeybindOverrides(
                overrides =
                    mapOf(
                        ActionIds.PLAYER_MUTE to listOf(customMute),
                        ActionIds.PLAYER_REPEAT to emptyList(),
                    ),
            )

        val resolved = KeymapResolver.resolveAll(overrides)

        assertEquals(listOf(customMute), resolved[ActionIds.PLAYER_MUTE])
        assertTrue(KeymapResolver.isCustomized(ActionIds.PLAYER_MUTE, overrides))

        assertEquals(emptyList(), resolved[ActionIds.PLAYER_REPEAT])
        assertFalse(KeymapResolver.isCustomized(ActionIds.PLAYER_REPEAT, overrides))
        assertTrue(KeymapResolver.isModifiedFromDefault(ActionIds.PLAYER_REPEAT, overrides))

        // Untouched actions continue receiving ActionRegistry defaults automatically.
        assertEquals(
            listOf(KeyBinding.named(NamedKey.SPACE), KeyBinding.char("k")),
            resolved[ActionIds.PLAYER_PLAY_PAUSE],
        )
        assertFalse(KeymapResolver.isModifiedFromDefault(ActionIds.PLAYER_PLAY_PAUSE, overrides))
    }

    @Test
    fun withOverrideRemovesEntryWhenMatchingDefault() {
        val customMute = KeyBinding.char("m", mod = true, shift = true)
        val customized = KeymapResolver.withOverride(null, ActionIds.PLAYER_MUTE, listOf(customMute))
        assertTrue(ActionIds.PLAYER_MUTE in customized.overrides)

        val reset =
            KeymapResolver.withOverride(
                customized,
                ActionIds.PLAYER_MUTE,
                ActionRegistry.defaultBindingsFor(ActionIds.PLAYER_MUTE),
            )
        assertFalse(ActionIds.PLAYER_MUTE in reset.overrides)
    }

    @Test
    fun schemaVersionMigrationFromFreshAndLegacyShapes() {
        val json = Json { ignoreUnknownKeys = true }

        // Legacy settings JSON without keybinds or mobileGestures deserializes cleanly.
        val legacySettings = json.decodeFromString(Settings.serializer(), """{"volume": 80}""")
        assertNull(legacySettings.keybinds)
        assertNull(legacySettings.mobileGestures)

        val customOverrides =
            KeybindOverrides(
                schemaVersion = KEYBINDS_SCHEMA_VERSION,
                overrides =
                    mapOf(
                        ActionIds.PLAYER_MUTE to listOf(KeyBinding.char("m", mod = true, shift = true)),
                        ActionIds.PLAYER_REPEAT to emptyList(),
                    ),
            )
        val encoded = KeybindSerializer.encodeExport(customOverrides, exportedAtIso = "2026-12-24T04:00:00Z")
        val decoded = KeybindSerializer.decodeExport(encoded).getOrThrow()

        assertEquals(KEYBINDS_EXPORT_FORMAT, decoded.format)
        assertEquals(KEYBINDS_SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals("2026-12-24T04:00:00Z", decoded.exportedAtIso)
        assertEquals(customOverrides.overrides, decoded.overrides)

        // Future schema version fails validation cleanly.
        val futureJson =
            """{"format":"melo-keybinds","schemaVersion":99,"exportedAtIso":"2026-12-24T04:00:00Z","overrides":{}}"""
        assertTrue(KeybindSerializer.decodeExport(futureJson).isFailure)
    }

    @Test
    fun mobileGestureOverridesMergeAndDisableSlot() {
        // Default matches existing swipe-to-like and swipe-up-to-lyrics behavior.
        assertEquals(
            ActionIds.PLAYER_TOGGLE_FAVORITE,
            MobileGestureResolver.resolveActionId(MobileGestureSlot.TRACK_ROW_SWIPE_RIGHT, null),
        )
        assertEquals(
            ActionIds.PLAYER_TOGGLE_LYRICS,
            MobileGestureResolver.resolveActionId(MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_UP, null),
        )

        // Disabling a single slot via "" returns null while preserving others.
        val disabledSwipeUp =
            MobileGestureResolver.withOverride(
                current = null,
                slot = MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_UP,
                actionId = null,
            )
        assertNull(
            MobileGestureResolver.resolveActionId(
                MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_UP,
                disabledSwipeUp,
            ),
        )
        assertEquals(
            ActionIds.PLAYER_NEXT,
            MobileGestureResolver.resolveActionId(
                MobileGestureSlot.MINI_PLAYER_SWIPE_LEFT,
                disabledSwipeUp,
            ),
        )

        // Master toggle disables all gestures.
        val masterOff = MobileGestureOverrides(enabled = false)
        assertNull(MobileGestureResolver.resolveActionId(MobileGestureSlot.MINI_PLAYER_SWIPE_LEFT, masterOff))
    }

    @Test
    fun mobileGestureActionFirstQueriesReturnAvailableAndInUseSlots() {
        val nextAction = requireNotNull(ActionRegistry.findById(ActionIds.PLAYER_NEXT))
        val assigned = MobileGestureResolver.slotsForAction(ActionIds.PLAYER_NEXT, null)
        assertTrue(MobileGestureSlot.MINI_PLAYER_SWIPE_LEFT in assigned)
        assertTrue(MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_LEFT in assigned)

        val available = MobileGestureResolver.availableSlotsForAction(nextAction, null)
        assertTrue(MobileGestureSlot.SENSOR_SHAKE in available)
        assertTrue(MobileGestureSlot.HARDWARE_VOLUME_UP_LONG_PRESS in available)
        assertFalse(MobileGestureSlot.MINI_PLAYER_SWIPE_LEFT in available)

        val inUse = MobileGestureResolver.inUseSlotsForAction(nextAction, null).toMap()
        assertEquals(ActionIds.PLAYER_PREVIOUS, inUse[MobileGestureSlot.MINI_PLAYER_SWIPE_RIGHT])

        val withShake =
            MobileGestureResolver.withOverride(null, MobileGestureSlot.SENSOR_SHAKE, ActionIds.PLAYER_NEXT)
        assertTrue(MobileGestureSlot.SENSOR_SHAKE in MobileGestureResolver.slotsForAction(ActionIds.PLAYER_NEXT, withShake))
        assertTrue(MobileGestureResolver.isActionCustomized(nextAction, withShake))

        val reset = MobileGestureResolver.resetAction(withShake, ActionIds.PLAYER_NEXT)
        assertFalse(MobileGestureSlot.SENSOR_SHAKE in MobileGestureResolver.slotsForAction(ActionIds.PLAYER_NEXT, reset))
        assertFalse(MobileGestureResolver.isActionCustomized(nextAction, reset))
    }

    @Test
    fun conflictDetectionRespectsContextOverlapMatrix() {
        assertTrue(ShortcutConflictDetector.contextsOverlap(ShortcutContext.APP_WIDE, ShortcutContext.NOW_PLAYING))
        assertTrue(ShortcutConflictDetector.contextsOverlap(ShortcutContext.APP_WIDE, ShortcutContext.APP_WIDE))
        assertFalse(ShortcutConflictDetector.contextsOverlap(ShortcutContext.NOW_PLAYING, ShortcutContext.QUEUE_PANE))
        assertFalse(ShortcutConflictDetector.contextsOverlap(ShortcutContext.DIALOG_SHEET, ShortcutContext.NOW_PLAYING))

        val resolved = KeymapResolver.resolveAll(null)
        // Binding 'm' (currently APP_WIDE player.mute) onto NOW_PLAYING player.toggleLyrics conflicts.
        val conflict =
            ShortcutConflictDetector.findConflict(
                actionId = ActionIds.PLAYER_TOGGLE_LYRICS,
                candidate = KeyBinding.char("m"),
                resolvedKeymap = resolved,
            )
        assertNotNull(conflict)
        assertEquals(ActionIds.PLAYER_MUTE, conflict.conflictingActionId)

        // Binding 'y' (currently NOW_PLAYING player.toggleLyrics) onto QUEUE_PANE queue.playNext does NOT conflict.
        val nonConflict =
            ShortcutConflictDetector.findConflict(
                actionId = ActionIds.QUEUE_PLAY_NEXT,
                candidate = KeyBinding.char("y"),
                resolvedKeymap = resolved,
            )
        assertNull(nonConflict)
    }

    @Test
    fun reservedListRejectsEveryCategoryPerPlatform() {
        assertEquals(
            ReservedReason.FOCUS_NAVIGATION,
            ReservedShortcuts.check(KeyBinding.named(NamedKey.TAB), DesktopOs.WINDOWS),
        )
        assertEquals(
            ReservedReason.DISMISS_CANCEL,
            ReservedShortcuts.check(KeyBinding.named(NamedKey.ESCAPE), DesktopOs.LINUX),
        )
        assertEquals(
            ReservedReason.CONFIRM_ACTION,
            ReservedShortcuts.check(KeyBinding.named(NamedKey.ENTER), DesktopOs.WINDOWS),
        )
        assertEquals(
            ReservedReason.TEXT_EDITING,
            ReservedShortcuts.check(KeyBinding.char("c", mod = true), DesktopOs.WINDOWS),
        )
        assertEquals(
            ReservedReason.OS_WINDOWS_LINUX,
            ReservedShortcuts.check(KeyBinding.named(NamedKey.F4, alt = true), DesktopOs.WINDOWS),
        )
        assertEquals(
            ReservedReason.OS_MACOS,
            ReservedShortcuts.check(KeyBinding.char("q", mod = true), DesktopOs.MACOS),
        )
        assertEquals(
            ReservedReason.OS_MACOS,
            ReservedShortcuts.check(KeyBinding.named(NamedKey.SPACE, mod = true), DesktopOs.MACOS),
        )
        assertEquals(
            ReservedReason.OS_ANDROID,
            ReservedShortcuts.check(KeyBinding.named(NamedKey.TAB, alt = true), DesktopOs.ANDROID),
        )
        // Normal user combo is allowed.
        assertNull(ReservedShortcuts.check(KeyBinding.char("m", mod = true, shift = true), DesktopOs.WINDOWS))
    }

    @Test
    fun importValidationHandlesUnknownIdsReservedCombosAndImportedWinsConflicts() {
        val raw =
            KeybindSerializer.encodeExport(
                overrides =
                    KeybindOverrides(
                        overrides =
                            mapOf(
                                "unknown.action.v99" to listOf(KeyBinding.char("x")),
                                // Reserved combo dropped
                                ActionIds.PLAYER_SHUFFLE to listOf(KeyBinding.named(NamedKey.TAB)),
                                // Valid combo conflicting with player.next (Mod+Right) => imported wins
                                ActionIds.PLAYER_MUTE to listOf(KeyBinding.named(NamedKey.ARROW_RIGHT, mod = true)),
                                // Explicit unassigned preserved
                                ActionIds.PLAYER_REPEAT to emptyList(),
                            ),
                    ),
                exportedAtIso = "2026-12-24T04:00:00Z",
            )
        val envelope = KeybindSerializer.decodeExport(raw).getOrThrow()
        val preview = ShortcutConflictDetector.validateImport(envelope, currentOverrides = null, os = DesktopOs.WINDOWS)

        assertEquals(listOf("unknown.action.v99"), preview.ignoredUnknownIds)
        assertEquals(1, preview.droppedReservedCount)
        assertEquals(1, preview.overwrittenConflictsCount)
        assertEquals(2, preview.appliedCount)

        val resolved = KeymapResolver.resolveAll(preview.mergedOverrides)
        assertEquals(listOf(KeyBinding.named(NamedKey.ARROW_RIGHT, mod = true)), resolved[ActionIds.PLAYER_MUTE])
        assertEquals(emptyList(), resolved[ActionIds.PLAYER_NEXT])
        assertEquals(emptyList(), resolved[ActionIds.PLAYER_REPEAT])
        // Shuffle remained default because its only imported binding was reserved.
        assertEquals(
            listOf(KeyBinding.char("s", mod = true), KeyBinding.char("s")),
            resolved[ActionIds.PLAYER_SHUFFLE],
        )
    }

    @Test
    fun collectionSwipeSlotsHaveIndependentDefaultsAndGestureOnlyFlag() {
        assertEquals(
            ActionIds.COLLECTION_PLAY_SHUFFLED,
            MobileGestureResolver.resolveActionId(MobileGestureSlot.COLLECTION_ROW_SWIPE_RIGHT, null),
        )
        assertEquals(
            ActionIds.COLLECTION_PLAY_NEXT,
            MobileGestureResolver.resolveActionId(MobileGestureSlot.COLLECTION_ROW_SWIPE_LEFT_PRIMARY, null),
        )
        assertEquals(
            ActionIds.COLLECTION_ADD_TO_QUEUE,
            MobileGestureResolver.resolveActionId(MobileGestureSlot.COLLECTION_ROW_SWIPE_LEFT_SECONDARY, null),
        )

        val playAction = ActionRegistry.actions.firstOrNull { it.id == ActionIds.COLLECTION_PLAY }
        assertNotNull(playAction)
        assertTrue(playAction.gestureOnly)

        val custom =
            MobileGestureResolver.withOverride(
                current = null,
                slot = MobileGestureSlot.COLLECTION_ROW_SWIPE_RIGHT,
                actionId = ActionIds.COLLECTION_ADD_TO_PLAYLIST,
            )
        assertEquals(
            ActionIds.COLLECTION_ADD_TO_PLAYLIST,
            MobileGestureResolver.resolveActionId(MobileGestureSlot.COLLECTION_ROW_SWIPE_RIGHT, custom),
        )
        val disabled =
            MobileGestureResolver.withOverride(
                current = custom,
                slot = MobileGestureSlot.COLLECTION_ROW_SWIPE_LEFT_SECONDARY,
                actionId = null,
            )
        assertNull(MobileGestureResolver.resolveActionId(MobileGestureSlot.COLLECTION_ROW_SWIPE_LEFT_SECONDARY, disabled))
    }
}
