package com.github.adriianh.melo.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AppUpdateEffectsTest {
    @Test
    fun `first launch initializes lastSeenVersion without showing changelog`() {
        val action =
            resolvePostUpdateAction(
                lastSeenVersion = null,
                pendingPostUpdateVersion = null,
                currentVersion = "2.7.0",
                isOfflineMode = false,
                isInitialCheck = true,
            )
        assertEquals(PostUpdateAction.INITIALIZE_VERSION, action)
    }

    @Test
    fun `mid-session pending update on same version is preserved for Android system installer`() {
        val action =
            resolvePostUpdateAction(
                lastSeenVersion = "2.6.0",
                pendingPostUpdateVersion = "2.7.0",
                currentVersion = "2.6.0",
                isOfflineMode = false,
                isInitialCheck = false,
            )
        assertEquals(PostUpdateAction.NONE, action)
    }

    @Test
    fun `startup with stale pending version on same version clears pending flag`() {
        val action =
            resolvePostUpdateAction(
                lastSeenVersion = "2.6.0",
                pendingPostUpdateVersion = "2.7.0",
                currentVersion = "2.6.0",
                isOfflineMode = false,
                isInitialCheck = true,
            )
        assertEquals(PostUpdateAction.CLEAR_STALE_PENDING, action)
    }

    @Test
    fun `new version with pending flag loads changelog when online and waits when offline`() {
        val offlineAction =
            resolvePostUpdateAction(
                lastSeenVersion = "2.6.0",
                pendingPostUpdateVersion = "2.7.0",
                currentVersion = "2.7.0",
                isOfflineMode = true,
                isInitialCheck = true,
            )
        assertEquals(PostUpdateAction.NONE, offlineAction)

        val onlineAction =
            resolvePostUpdateAction(
                lastSeenVersion = "2.6.0",
                pendingPostUpdateVersion = "2.7.0",
                currentVersion = "2.7.0",
                isOfflineMode = false,
                isInitialCheck = false,
            )
        assertEquals(PostUpdateAction.LOAD_CHANGELOG, onlineAction)
    }

    @Test
    fun `new version without pending flag syncs lastSeenVersion silently`() {
        val action =
            resolvePostUpdateAction(
                lastSeenVersion = "2.6.0",
                pendingPostUpdateVersion = null,
                currentVersion = "2.7.0",
                isOfflineMode = false,
                isInitialCheck = true,
            )
        assertEquals(PostUpdateAction.SYNC_LAST_SEEN_VERSION, action)
    }
}
