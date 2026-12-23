package com.aoimelody

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Image
import java.awt.MouseInfo
import java.awt.Point
import java.awt.Rectangle
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.WindowEvent
import java.awt.event.WindowFocusListener
import javax.imageio.ImageIO

/**
 * Icono de la app en los tamaños que usa Windows según la escala de la pantalla. Son dibujos hechos a su medida
 * (tools/marca/generar.py): con uno solo, el sistema lo encoge o lo agranda y se ve borroso.
 */
object AppIcons {
    private val sizes = listOf(16, 20, 24, 28, 32, 40, 48, 64, 128, 256)

    val all: List<Image> by lazy { sizes.map(::load) }

    /** El de la bandeja: 16 puntos a la escala de la pantalla principal. */
    fun tray(scale: Double): Image = load(sizeFor(16 * scale))

    /** El menor tamaño que no haya que agrandar. */
    internal fun sizeFor(px: Double): Int = sizes.firstOrNull { it >= px - 0.5 } ?: sizes.last()

    private fun load(size: Int): Image = ImageIO.read(AppIcons::class.java.getResource("/icono/$size.png")!!)
}

class AoiTrayState {
    internal var icon: TrayIcon? = null

    fun notify(title: String, message: String) { icon?.displayMessage(title, message, TrayIcon.MessageType.NONE) }
}

/** Icono junto al reloj. Doble clic: [onOpen]. Clic derecho: [onMenu], con el punto de la pantalla donde se pulsó. */
@Composable
fun AoiTray(state: AoiTrayState, tooltip: String, onOpen: () -> Unit, onMenu: (Point) -> Unit) {
    val open = rememberUpdatedState(onOpen)
    val menu = rememberUpdatedState(onMenu)
    DisposableEffect(Unit) {
        if (!SystemTray.isSupported()) return@DisposableEffect onDispose { }
        val scale = GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration.defaultTransform.scaleX
        val icon = TrayIcon(AppIcons.tray(scale)).apply {
            isImageAutoSize = true
            addActionListener { open.value() }
            addMouseListener(object : MouseAdapter() {
                override fun mouseReleased(e: MouseEvent) {
                    // La posición del evento no tiene en cuenta la escala de la pantalla; la del ratón sí
                    if (e.button == MouseEvent.BUTTON3) menu.value(MouseInfo.getPointerInfo()?.location ?: e.locationOnScreen)
                }
            })
        }
        val added = runCatching { SystemTray.getSystemTray().add(icon) }.isSuccess
        if (added) state.icon = icon
        onDispose {
            state.icon = null
            if (added) SystemTray.getSystemTray().remove(icon)
        }
    }
    // El sistema recorta los textos largos
    LaunchedEffect(tooltip) { state.icon?.toolTip = tooltip.take(120) }
}

/** Dónde abrir un menú de [size] pulsado en [at]: centrado sobre el puntero (o debajo) y entero dentro de [work]. */
internal fun trayMenuPlace(at: Point, size: Dimension, work: Rectangle): Point {
    val gap = 10
    val above = at.y >= work.y + work.height / 2
    val y = if (above) at.y - gap - size.height else at.y + gap
    val inside = keepInside(Rectangle(at.x - size.width / 2, y, size.width, size.height), work)
    return inside.location
}

/** Ventana del menú de la bandeja: se cierra al pulsar fuera o con Escape, como cualquier menú. */
@Composable
fun TrayMenuWindow(at: Point, size: DpSize, onClose: () -> Unit, content: @Composable () -> Unit) {
    val place = remember(at) {
        val gc = GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.map { it.defaultConfiguration }.firstOrNull { it.bounds.contains(at) }
        trayMenuPlace(at, Dimension(size.width.value.toInt(), size.height.value.toInt()), workArea(gc))
    }
    // Es pequeño y dura un momento: dibujado por la CPU se abre antes y no reserva memoria gráfica
    DisposableEffect(Unit) {
        val before = System.getProperty("skiko.renderApi")
        System.setProperty("skiko.renderApi", "SOFTWARE_FAST")
        onDispose { if (before == null) System.clearProperty("skiko.renderApi") else System.setProperty("skiko.renderApi", before) }
    }
    // Un diálogo, y no una ventana, para que no aparezca en la barra de tareas
    DialogWindow(
        onCloseRequest = onClose,
        state = rememberDialogState(WindowPosition(place.x.dp, place.y.dp), size),
        title = "AoiMelody",
        undecorated = true,
        transparent = true,
        resizable = false,
        alwaysOnTop = true,
        onPreviewKeyEvent = { if (it.key == Key.Escape && it.type == KeyEventType.KeyDown) { onClose(); true } else false },
    ) {
        DisposableEffect(Unit) {
            val outside = object : WindowFocusListener {
                override fun windowGainedFocus(e: WindowEvent) = Unit
                override fun windowLostFocus(e: WindowEvent) = onClose()
            }
            window.addWindowFocusListener(outside)
            onDispose { window.removeWindowFocusListener(outside) }
        }
        LaunchedEffect(Unit) { window.toFront(); window.requestFocus() }
        content()
    }
}
