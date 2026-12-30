package com.github.adriianh.melo

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.github.adriianh.core.domain.player.DiscordRpcManager
import com.github.adriianh.core.domain.player.InstanceIdentity
import com.github.adriianh.core.domain.player.MediaSessionManager
import com.github.adriianh.core.domain.player.MeloPlayer
import com.github.adriianh.core.domain.player.PlaybackManager
import com.github.adriianh.data.provider.audio.StreamSolverLifecycle
import com.github.adriianh.melo.di.initKoin
import com.github.adriianh.melo.ui.LocalInstanceLabel
import com.github.adriianh.melo.ui.titlebar.DesktopWindowManager
import com.github.adriianh.melo.ui.titlebar.MeloTitleBar
import com.github.adriianh.melo.ui.titlebar.WindowResizer
import com.github.adriianh.melo.util.LocalWindowActivity
import com.github.adriianh.melo.util.WindowActivityState
import com.github.adriianh.melo.util.isCommandPaletteToggleKey
import com.github.adriianh.melo.util.isSidebarToggleKey
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Taskbar
import java.awt.Toolkit
import java.awt.image.BufferedImage
import java.util.concurrent.atomic.AtomicReference
import javax.imageio.ImageIO
import java.awt.Window as AwtWindow

private const val DESKTOP_ICON_RESOURCE = "icons/icon.png"

private fun loadDesktopAppIcon(): Pair<BufferedImage, BitmapPainter>? =
    runCatching {
        val stream =
            Thread.currentThread().contextClassLoader?.getResourceAsStream(DESKTOP_ICON_RESOURCE)
                ?: return null
        stream.use { input ->
            val buffered = ImageIO.read(input) ?: return null
            buffered to BitmapPainter(buffered.toComposeImageBitmap())
        }
    }.getOrNull()

private fun applyDesktopTaskbarIcon(image: BufferedImage) {
    runCatching {
        if (Taskbar.isTaskbarSupported()) {
            val taskbar = Taskbar.getTaskbar()
            if (taskbar.isSupported(Taskbar.Feature.ICON_IMAGE)) {
                taskbar.iconImage = image
            }
        }
    }
}

private fun configureDesktopRenderApi() {
    val isWindows = System.getProperty("os.name")?.contains("win", ignoreCase = true) == true
    if (isWindows &&
        System.getProperty("skiko.renderApi").isNullOrBlank() &&
        System.getenv("SKIKO_RENDER_API").isNullOrBlank()
    ) {
        System.setProperty("skiko.renderApi", "OPENGL")
    }
}

fun main() {
    configureDesktopRenderApi()
    val koinApp = initKoin()
    val instanceIdentity = koinApp.koin.getOrNull<InstanceIdentity>()
    val instanceKey = instanceIdentity?.instanceKey
    val windowTitle =
        instanceIdentity
            ?.takeUnless { it.isPrimary }
            ?.let { "Melo — ${it.instanceKey}" }
            ?: "Melo"

    val warmupScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    warmupScope.launch {
        koinApp.koin.getOrNull<MeloPlayer>()
        koinApp.koin.getOrNull<MediaSessionManager>()
        koinApp.koin.getOrNull<DiscordRpcManager>()
    }
    warmupScope.launch {
        StreamSolverLifecycle.prewarm()
    }

    application {
        val activeWindowRef = remember { AtomicReference<AwtWindow?>(null) }
        val shutdownCoordinator =
            remember {
                DesktopShutdownCoordinator(
                    cleanupTasks =
                        listOf(
                            { warmupScope.cancel() },
                            { StreamSolverLifecycle.shutdown() },
                            { koinApp.koin.getOrNull<PlaybackManager>()?.flushActivePlayEvent() },
                            { koinApp.koin.getOrNull<PlaybackManager>()?.release() },
                            { koinApp.koin.getOrNull<MediaSessionManager>()?.release() },
                            { koinApp.koin.getOrNull<DiscordRpcManager>()?.release() },
                            { koinApp.koin.getOrNull<HttpClient>()?.close() },
                        ),
                    onAfterWait = { koinApp.close() },
                    onExit = ::exitApplication,
                )
            }
        val requestClose: () -> Unit = {
            shutdownCoordinator.requestClose {
                activeWindowRef.get()?.isVisible = false
            }
        }
        val ge = GraphicsEnvironment.getLocalGraphicsEnvironment()
        val defaultDevice = ge.defaultScreenDevice
        val gc =
            defaultDevice?.defaultConfiguration
                ?: ge.screenDevices.firstOrNull()?.defaultConfiguration

        val (initialWidthDp, initialHeightDp) =
            if (gc != null) {
                val insets = Toolkit.getDefaultToolkit().getScreenInsets(gc)
                val screenBounds = gc.bounds

                val scaleX =
                    gc.defaultTransform
                        .scaleX
                        .toFloat()
                        .coerceAtLeast(1f)
                val scaleY =
                    gc.defaultTransform
                        .scaleY
                        .toFloat()
                        .coerceAtLeast(1f)

                val usableWidthPx = screenBounds.width - insets.left - insets.right
                val usableHeightPx = screenBounds.height - insets.top - insets.bottom

                val initialWidthPx =
                    (usableWidthPx * 0.85f).toInt().coerceIn(900.coerceAtMost(usableWidthPx), 1200)
                val initialHeightPx =
                    (usableHeightPx * 0.85f).toInt().coerceIn(580.coerceAtMost(usableHeightPx), 750)

                Pair((initialWidthPx / scaleX).dp, (initialHeightPx / scaleY).dp)
            } else {
                Pair(1080.dp, 680.dp)
            }

        val windowState =
            rememberWindowState(
                size = DpSize(initialWidthDp, initialHeightDp),
                position = WindowPosition.Aligned(Alignment.Center),
            )

        var paletteToggleTick by remember { mutableIntStateOf(0) }
        var sidebarToggleTick by remember { mutableIntStateOf(0) }
        val keyEventHandlerRef = remember { mutableStateOf<((KeyEvent) -> Boolean)?>(null) }
        val desktopIcon =
            remember {
                loadDesktopAppIcon()?.also { (image, _) -> applyDesktopTaskbarIcon(image) }
            }

        Window(
            onCloseRequest = requestClose,
            state = windowState,
            title = windowTitle,
            icon = desktopIcon?.second,
            undecorated = true,
            onPreviewKeyEvent = { event ->
                val handler = keyEventHandlerRef.value
                when {
                    handler != null -> handler(event)
                    isCommandPaletteToggleKey(event) -> {
                        paletteToggleTick++
                        true
                    }
                    isSidebarToggleKey(event) -> {
                        sidebarToggleTick++
                        true
                    }
                    else -> false
                }
            },
        ) {
            val windowManager = remember(window) { DesktopWindowManager(window) }

            DisposableEffect(window) {
                activeWindowRef.set(window)
                window.minimumSize = Dimension(420, 540)
                windowManager.attach()
                val resizer = WindowResizer(window, isMaximized = { windowManager.isMaximized })
                window.addMouseListener(resizer)
                window.addMouseMotionListener(resizer)
                onDispose {
                    activeWindowRef.compareAndSet(window, null)
                    window.removeMouseListener(resizer)
                    window.removeMouseMotionListener(resizer)
                    windowManager.detach()
                }
            }

            val windowActivity =
                when {
                    windowManager.isMinimized -> WindowActivityState.MINIMIZED
                    windowManager.isFocused -> WindowActivityState.ACTIVE
                    else -> WindowActivityState.UNFOCUSED
                }

            CompositionLocalProvider(
                LocalInstanceLabel provides instanceKey,
                LocalWindowActivity provides windowActivity,
            ) {
                App(
                    titleBar = {
                        MeloTitleBar(
                            windowManager = windowManager,
                            onClose = requestClose,
                        )
                    },
                    paletteToggleTick = paletteToggleTick,
                    sidebarToggleTick = sidebarToggleTick,
                    onRegisterWindowKeyHandler = { handler -> keyEventHandlerRef.value = handler },
                    onToggleFullscreen = {
                        windowState.placement =
                            if (windowState.placement == WindowPlacement.Fullscreen) {
                                WindowPlacement.Floating
                            } else {
                                WindowPlacement.Fullscreen
                            }
                    },
                )
            }
        }
    }
}
