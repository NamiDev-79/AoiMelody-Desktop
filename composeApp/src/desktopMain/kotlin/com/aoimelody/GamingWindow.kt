package com.aoimelody

import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import com.aoimelody.core.AppController
import com.aoimelody.ui.GamingPlayer
import com.aoimelody.ui.GamingSize
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import kotlinx.coroutines.delay

private const val MARGIN = 12

/** Pantalla en la que está [r], o la principal. Entera: a pantalla completa no hay barra de tareas. */
private fun screenOf(r: Rectangle?): Rectangle {
    val env = GraphicsEnvironment.getLocalGraphicsEnvironment()
    val all = env.screenDevices.map { it.defaultConfiguration.bounds }
    return all.firstOrNull { r != null && it.contains(r.centerX, r.centerY) } ?: env.defaultScreenDevice.defaultConfiguration.bounds
}

/** Ventana del modo Gaming: siempre encima, fuera de la barra de tareas y sin quitarle nunca el foco al juego. */
@Composable
fun GamingWindow(ctl: AppController, onOpen: () -> Unit) {
    val barW = GamingSize.Bar.width.value.toInt()
    val barH = GamingSize.Bar.height.value.toInt()
    var bar by remember {
        val s = ctl.settings
        val saved = s.gamingX?.let { x -> s.gamingY?.let { y -> Rectangle(x, y, barW, barH) } }
        val screen = screenOf(saved)
        mutableStateOf(keepInside(saved ?: Rectangle(screen.x + screen.width - barW - MARGIN, screen.y + MARGIN, barW, barH), screen))
    }
    // Dibujada por la CPU, como el mini: no reserva memoria gráfica ni usa la GPU del juego
    DisposableEffect(Unit) {
        val before = System.getProperty("skiko.renderApi")
        System.setProperty("skiko.renderApi", "SOFTWARE_FAST")
        onDispose { if (before == null) System.clearProperty("skiko.renderApi") else System.setProperty("skiko.renderApi", before) }
    }
    DialogWindow(
        onCloseRequest = { ctl.stopGaming() },
        state = rememberDialogState(WindowPosition(bar.x.dp, bar.y.dp), GamingSize.Bar),
        title = "AoiMelody Gaming",
        undecorated = true,
        transparent = true,
        resizable = false,
        focusable = false,
        alwaysOnTop = true,
    ) {
        var placed by remember { mutableStateOf(bar) }
        var size by remember { mutableStateOf(GamingSize.Bar) }
        var dragged by remember { mutableStateOf(false) }
        fun place() {
            val to = gamingPlace(bar, size.width.value.toInt(), size.height.value.toInt(), screenOf(bar))
            if (to == placed && window.bounds == to) return
            placed = to
            window.bounds = to
        }
        DisposableEffect(Unit) {
            val moved = object : ComponentAdapter() {
                override fun componentMoved(e: ComponentEvent) {
                    val now = window.bounds
                    // Los cambios de tamaño también mueven la ventana: solo cuenta si la arrastró el usuario
                    if (now.location == placed.location || now.size != placed.size) return
                    placed = now
                    dragged = true
                    bar = gamingBarAt(now, barW, barH, screenOf(now))
                }
            }
            window.addComponentListener(moved)
            onDispose { window.removeComponentListener(moved) }
        }
        LaunchedEffect(bar) {
            if (!dragged) return@LaunchedEffect
            delay(600)
            ctl.updateSettings { it.copy(gamingX = bar.x, gamingY = bar.y) }
        }
        // Hay juegos que cambian la resolución: la barra vuelve a entrar en la pantalla, y a su sitio al salir
        LaunchedEffect(Unit) { while (true) { delay(5_000); place() } }
        GamingPlayer(
            ctl,
            dragArea = { m, content -> WindowDraggableArea(m) { content() } },
            onSize = { size = it; place() },
            onOpen = onOpen,
            onClose = { ctl.stopGaming() },
        )
    }
}
