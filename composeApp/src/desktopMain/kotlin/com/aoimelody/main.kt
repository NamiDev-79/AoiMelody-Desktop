package com.aoimelody

import kotlinx.coroutines.withContext
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import com.aoimelody.ui.theme.AoiLook
import com.aoimelody.ui.components.LocalUiActive
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.aoimelody.core.AppController
import com.aoimelody.core.WindowChrome
import com.aoimelody.platform.DesktopPlatform
import com.aoimelody.ui.App
import com.aoimelody.ui.MiniPlayer
import com.aoimelody.ui.MiniStyles
import com.aoimelody.ui.TrayMenu
import com.aoimelody.ui.TrayMenuSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.awt.Cursor
import java.awt.GraphicsEnvironment
import java.awt.Point
import java.awt.datatransfer.DataFlavor
import java.io.File
import java.util.logging.Level
import java.util.logging.Logger
import javax.swing.SwingUtilities
import javax.swing.UIManager

// Referencia fuerte: si el logger se recolecta, vuelve a su nivel por defecto.
private val tagLogger: Logger = Logger.getLogger("org.jaudiotagger")

/** Espera antes de soltar la ventana principal oculta: volver enseguida es instantáneo. */
private const val MAIN_RELEASE_MS = 10_000L

/** En el modo Gaming se suelta casi al momento: la memoria es para el juego. */
private const val GAMING_RELEASE_MS = 1_500L

@OptIn(ExperimentalComposeUiApi::class)
fun main(args: Array<String>) {
    // La red de Java abre un socket Unix en la carpeta temporal, y con algunas (acentos, carpetas virtualizadas) falla
    // y la app no arranca. Con una carpeta que no existe usa TCP local, que va en cualquier equipo.
    if (System.getProperty("jdk.net.unixdomain.tmpdir") == null) {
        System.setProperty("jdk.net.unixdomain.tmpdir", File(System.getProperty("java.home"), "sin-sockets-unix").path)
    }
    // La gráfica integrada basta para la interfaz y deja la dedicada libre para los juegos
    if (System.getProperty("skiko.gpu.priority") == null) System.setProperty("skiko.gpu.priority", "integrated")
    // Dos búferes de ventana en vez de tres: 10-15 MB menos
    if (System.getProperty("skiko.buffering") == null) System.setProperty("skiko.buffering", "DOUBLE")
    runCatching { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) }
    tagLogger.level = Level.OFF

    val platform = DesktopPlatform()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val ctl = AppController(platform, scope)
    if (args.isNotEmpty()) ctl.openPaths(args.toList(), play = true)

    application {
        var trayHidden by remember { mutableStateOf(false) }
        val quit = {
            ctl.shutdown()
            exitApplication()
        }

        // Compose cierra la app cuando no le quedan ventanas ni tareas: en la bandeja o con la barra escondida
        // no hay ninguna, y esta espera la mantiene viva hasta que se pide salir
        LaunchedEffect(Unit) { awaitCancellation() }
        LaunchedEffect(Unit) { QuitSignal.listen(platform.dataDir) { SwingUtilities.invokeLater { quit() } } }

        val trayState = remember { AoiTrayState() }
        LaunchedEffect(Unit) {
            // Aviso del sistema solo si la app no está a la vista (bandeja o mini reproductor).
            ctl.systemNotifier = { title, message ->
                // Jugando, sin avisos del sistema
                if (ctl.gaming) Unit else if (ctl.miniMode || trayHidden) trayState.notify(title, message)
            }
        }

        // ───────────── Ventana principal ─────────────
        val fit = remember { windowFit(workArea().size) }
        val state = rememberWindowState(size = DpSize(fit.size.width.dp, fit.size.height.dp), position = WindowPosition(Alignment.Center))
        var opened by remember { mutableStateOf(false) }

        // ───────────── Bandeja del sistema ─────────────
        var trayMenuAt by remember { mutableStateOf<Point?>(null) }
        var raise by remember { mutableStateOf(0) }
        val showMain = {
            trayMenuAt = null
            trayHidden = false
            ctl.miniMode = false
            ctl.stopGaming()
            state.isMinimized = false
            raise++
        }
        AoiTray(
            trayState,
            tooltip = "AoiMelody 青" + (ctl.current?.let { " — ${it.title}" } ?: ""),
            onOpen = { showMain() },
            onMenu = { trayMenuAt = it },
        )
        trayMenuAt?.let { at ->
            TrayMenuWindow(at, TrayMenuSize, onClose = { trayMenuAt = null }) {
                TrayMenu(
                    ctl,
                    onShow = { showMain() },
                    onMini = { trayMenuAt = null; trayHidden = false; ctl.stopGaming(); ctl.miniMode = true; ctl.noteMiniUsed() },
                    onGaming = { trayMenuAt = null; ctl.startGaming() },
                    onQuit = { trayMenuAt = null; quit() },
                )
            }
        }

        // El reloj de la mascota se detiene con la ventana minimizada u oculta
        LaunchedEffect(state.isMinimized, trayHidden, ctl.miniMode, ctl.gaming) {
            ctl.pet.paused = ctl.gaming || trayHidden || (!ctl.miniMode && state.isMinimized)
        }
        // Sin la ventana a la vista no se anima nada, y se devuelve la memoria que se puede recrear
        val mainActive = remember { { !ctl.miniMode && !ctl.gaming && !trayHidden && !state.isMinimized && !ctl.coveredByFullscreen } }
        val visibleNow = mainActive()
        LaunchedEffect(visibleNow) {
            if (visibleNow) return@LaunchedEffect
            delay(3000)
            withContext(Dispatchers.Default) { platform.trimMemory() }
        }
        // Lo que solo hizo falta para arrancar se devuelve a Windows
        LaunchedEffect(Unit) {
            delay(20_000)
            withContext(Dispatchers.Default) { platform.releaseUnusedMemory() }
        }
        // Oculta un rato (mini o bandeja), la ventana principal se cierra del todo para soltar la memoria
        // gráfica; al volver se crea otra vez en el mismo sitio y con el mismo desplazamiento de las listas.
        val mainHidden = ctl.miniMode || ctl.gaming || trayHidden
        var mainReleased by remember { mutableStateOf(false) }
        LaunchedEffect(mainHidden) {
            if (!mainHidden) { mainReleased = false; return@LaunchedEffect }
            delay(if (ctl.gaming) GAMING_RELEASE_MS else MAIN_RELEASE_MS)
            mainReleased = true
            delay(1500)
            withContext(Dispatchers.Default) { platform.trimMemory() }
        }
        // Al salir del modo Gaming la ventana vuelve minimizada, para no taparle el juego a nadie
        LaunchedEffect(ctl.gaming) { if (ctl.gaming) state.isMinimized = true }
        val mainState = rememberSaveableStateHolder()
        if (!mainHidden || !mainReleased) Window(
            onCloseRequest = { if (ctl.settings.closeToTray) trayHidden = true else quit() },
            state = state,
            visible = !ctl.miniMode && !ctl.gaming && !trayHidden,
            title = "AoiMelody 青",
            undecorated = true,
            onKeyEvent = { ctl.handleKey(it) },
        ) {
            // Pedida desde la bandeja, sale por delante de las demás
            LaunchedEffect(raise) { if (raise > 0) window.toFront() }
            LaunchedEffect(Unit) {
                window.iconImages = AppIcons.all
                window.minimumSize = fit.min
                AoiLook.softwareRender = window.renderApi.name.startsWith("SOFTWARE")
                window.maximizedBounds = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
                if (!opened && fit.maximized) {
                    // Con los límites ya puestos (sin ellos taparía la barra de tareas) y la ventana en pantalla:
                    // antes de mostrarse, el sistema la devuelve a su tamaño normal
                    while (!window.isShowing) delay(16)
                    delay(50)
                    state.placement = WindowPlacement.Maximized
                }
                opened = true
            }
            // Al pasar a una pantalla más pequeña (o cambiar su resolución o escala), la ventana se encoge para caber
            DisposableEffect(Unit) {
                val onScreen = java.beans.PropertyChangeListener {
                    val work = workArea(window.graphicsConfiguration)
                    window.minimumSize = windowFit(work.size).min
                    if (state.placement == WindowPlacement.Floating && (window.width > work.width || window.height > work.height)) {
                        window.bounds = keepInside(window.bounds, work)
                    }
                }
                window.addPropertyChangeListener("graphicsConfiguration", onScreen)
                onDispose { window.removePropertyChangeListener("graphicsConfiguration", onScreen) }
            }
            // Sin foco un rato, la memoria que no se está usando queda para las demás apps
            val focused = LocalWindowInfo.current.isWindowFocused
            LaunchedEffect(focused) {
                if (focused) return@LaunchedEffect
                delay(30_000)
                withContext(Dispatchers.Default) { platform.releaseUnusedMemory() }
            }
            LaunchedEffect(state.position) {
                AoiLook.displayHz = window.graphicsConfiguration?.device?.displayMode?.refreshRate?.takeIf { it > 1 } ?: 60
            }
            val chrome = remember {
                WindowChrome(
                    dragArea = { m, content -> WindowDraggableArea(m) { content() } },
                    minimize = { state.isMinimized = true },
                    toggleMaximize = {
                        state.placement = if (state.placement == WindowPlacement.Maximized) WindowPlacement.Floating else WindowPlacement.Maximized
                    },
                    close = { if (ctl.settings.closeToTray) trayHidden = true else quit() },
                    isMaximized = { state.placement == WindowPlacement.Maximized },
                )
            }
            val dropTarget = remember {
                object : DragAndDropTarget {
                    override fun onEntered(event: DragAndDropEvent) { ctl.dragHover = true }
                    override fun onExited(event: DragAndDropEvent) { ctl.dragHover = false }
                    override fun onEnded(event: DragAndDropEvent) { ctl.dragHover = false }
                    override fun onDrop(event: DragAndDropEvent): Boolean {
                        ctl.dragHover = false
                        val files = runCatching {
                            @Suppress("UNCHECKED_CAST")
                            (event.awtTransferable.getTransferData(DataFlavor.javaFileListFlavor) as List<File>).map { it.absolutePath }
                        }.getOrNull().orEmpty()
                        if (files.isEmpty()) return false
                        ctl.openPaths(files, play = true)
                        return true
                    }
                }
            }
            Box(Modifier.fillMaxSize().dragAndDropTarget(shouldStartDragAndDrop = { true }, target = dropTarget)) {
                CompositionLocalProvider(LocalUiActive provides mainActive) {
                    mainState.SaveableStateProvider("main") { App(ctl, chrome) }
                }
                if (state.placement != WindowPlacement.Maximized) {
                    // Bordes de redimensionado (ventana sin decoración)
                    fun Modifier.resizer(dx: Boolean, dy: Boolean) = pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val s = state.size
                            val w = if (dx) (s.width + drag.x.toDp()).coerceAtLeast(window.minimumSize.width.dp) else s.width
                            val h = if (dy) (s.height + drag.y.toDp()).coerceAtLeast(window.minimumSize.height.dp) else s.height
                            state.size = DpSize(w, h)
                        }
                    }
                    Box(
                        Modifier.align(Alignment.CenterEnd).width(6.dp).fillMaxHeight()
                            .pointerHoverIcon(PointerIcon(Cursor(Cursor.E_RESIZE_CURSOR))).resizer(dx = true, dy = false),
                    )
                    Box(
                        Modifier.align(Alignment.BottomCenter).height(6.dp).fillMaxWidth()
                            .pointerHoverIcon(PointerIcon(Cursor(Cursor.S_RESIZE_CURSOR))).resizer(dx = false, dy = true),
                    )
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(14.dp)
                            .pointerHoverIcon(PointerIcon(Cursor(Cursor.SE_RESIZE_CURSOR))).resizer(dx = true, dy = true),
                    )
                }
            }
        }

        // ───────────── Modo Gaming ─────────────
        if (ctl.gaming && !ctl.gamingBarHidden) GamingWindow(ctl, onOpen = { showMain() })

        // ───────────── Mini reproductor ─────────────
        if (ctl.miniMode && !trayHidden && !ctl.gaming) {
            val miniStyle = ctl.settings.miniPlayerStyle
            val miniState = rememberWindowState(size = MiniStyles.size(miniStyle, ctl.petVisible), position = WindowPosition(Alignment.BottomEnd))
            LaunchedEffect(ctl.petVisible, miniStyle) {
                // Cambia de tamaño sin moverse de la esquina inferior derecha en la que estaba
                val old = miniState.size
                val new = MiniStyles.size(miniStyle, ctl.petVisible)
                if (old != new) {
                    val pos = miniState.position
                    miniState.size = new
                    if (pos is WindowPosition.Absolute) miniState.position = WindowPosition(pos.x + (old.width - new.width), pos.y + (old.height - new.height))
                }
            }
            // Tan pequeño sale más barato dibujado por la CPU: ni reserva memoria gráfica ni usa la GPU del juego.
            // La ventana lee la propiedad al crearse, que es en el siguiente efecto.
            DisposableEffect(Unit) {
                val before = System.getProperty("skiko.renderApi")
                System.setProperty("skiko.renderApi", "SOFTWARE_FAST")
                onDispose { if (before == null) System.clearProperty("skiko.renderApi") else System.setProperty("skiko.renderApi", before) }
            }
            Window(
                onCloseRequest = { ctl.miniMode = false },
                state = miniState,
                title = "AoiMelody mini",
                undecorated = true,
                transparent = true,
                alwaysOnTop = true,
                resizable = false,
                onKeyEvent = { ctl.handleKey(it) },
            ) {
                LaunchedEffect(Unit) { window.iconImages = AppIcons.all }
                MiniPlayer(
                    ctl,
                    dragArea = { m, content -> WindowDraggableArea(m) { content() } },
                    onExpand = { ctl.miniMode = false },
                    onClose = { ctl.miniMode = false },
                )
            }
        }
    }
}
