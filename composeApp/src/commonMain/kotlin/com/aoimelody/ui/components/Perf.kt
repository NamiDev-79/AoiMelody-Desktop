package com.aoimelody.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import com.aoimelody.core.LocalPlatform
import com.aoimelody.core.SharedClock
import com.aoimelody.ui.theme.AoiLook
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

// ═══════════════════════════════════════════════════════════════════════════
//  Ahorro de recursos. En Compose de escritorio, cualquier cambio visible redibuja
//  la ventana entera: cada animación pide solo los cuadros que necesita y se detiene
//  si nadie la ve.
// ═══════════════════════════════════════════════════════════════════════════

/** ¿Se ve esta parte de la interfaz? Falso con la ventana minimizada, oculta o tapada por «Reproduciendo». */
val LocalUiActive = staticCompositionLocalOf<() -> Boolean> { { true } }

/** Cuadros por segundo de cualquier animación mientras se juega a pantalla completa. */
private const val LOW_POWER_FPS = 8

/**
 * Llama a [onFrame] como mucho [fps] veces por segundo y se duerme mientras [active] sea falso.
 * Hasta 30 fps los cuadros caen en una rejilla común de reloj (igual que la mascota y la posición):
 * las animaciones lentas coinciden en el mismo redibujado en vez de pedir uno cada una.
 */
suspend fun animationLoop(fps: Int, active: () -> Boolean, onFrame: (nowNanos: Long) -> Unit) {
    while (true) {
        if (!active()) snapshotFlow(active).first { it }
        animationFrame(fps, onFrame)
    }
}

/** Espera al cuadro que toca a [fps] y llama a [onFrame]. */
private suspend fun animationFrame(wanted: Int, onFrame: (nowNanos: Long) -> Unit) {
    val fps = if (AoiLook.lowPower) minOf(wanted, LOW_POWER_FPS) else wanted
    if (fps <= 30) {
        SharedClock.awaitFrame(fps)
        withFrameNanos(onFrame)
        return
    }
    withFrameNanos(onFrame)
    val hz = AoiLook.displayHz
    // Un cuadro de pantalla de margen: withFrameNanos ya espera al siguiente refresco
    if (fps * 1.25f < hz) delay((1000L / fps - 1000L / hz).coerceAtLeast(1))
}

/**
 * Valor calculado que solo despierta a la interfaz cuando cambia. `derivedStateOf` pide un cuadro cada vez
 * que cambia algo que lee, aunque el resultado sea el mismo, y cada cuadro redibuja la ventana.
 */
@Composable
fun <T> rememberQuiet(vararg keys: Any?, calc: () -> T): State<T> {
    val state = remember(*keys) { mutableStateOf(calc()) }
    LaunchedEffect(*keys) { snapshotFlow(calc).collect { state.value = it } }
    return state
}

/** Una línea de texto que, si no cabe, se desliza tres veces y se queda quieta. Como `basicMarquee`, a 30 cuadros. */
@Composable
fun MarqueeText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    val active = LocalUiActive.current
    val shift = remember(text) { mutableFloatStateOf(0f) }
    var room by remember { mutableIntStateOf(0) }
    var width by remember(text) { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val gap = with(density) { 40.dp.toPx() }
    val moves = width > room && room > 0 && !AoiLook.reduceMotion
    LaunchedEffect(text, moves, active) {
        shift.floatValue = 0f
        if (!moves) return@LaunchedEffect
        val speed = with(density) { 30.dp.toPx() }
        repeat(3) {
            delay(1500)
            var last = 0L
            while (shift.floatValue < width + gap) {
                if (!active()) snapshotFlow(active).first { it }
                animationFrame(30) { now -> shift.floatValue += speed * frameDelta(now, last); last = now }
            }
            shift.floatValue = 0f
        }
    }
    Box(modifier.clipToBounds().onSizeChanged { room = it.width }) {
        Text(
            text, style = style, maxLines = 1, softWrap = false, onTextLayout = { width = it.size.width },
            modifier = Modifier.wrapContentWidth(Alignment.Start, unbounded = true).drawWithContent {
                val dx = shift.floatValue
                translate(left = -dx) { this@drawWithContent.drawContent() }
                if (dx > 0f) translate(left = size.width + gap - dx) { this@drawWithContent.drawContent() }
            },
        )
    }
}

/** Segundos entre dos cuadros, sin saltos al volver de una pausa. */
fun frameDelta(now: Long, last: Long): Float = if (last == 0L) 0f else ((now - last) / 1e9f).coerceIn(0f, 0.25f)

/** Reloj en milisegundos que solo avanza con [running] y la interfaz a la vista. Leerlo en la fase de dibujo. */
@Composable
fun rememberLoopMillis(running: Boolean, fps: Int): LongState {
    val active = LocalUiActive.current
    val time = remember { mutableLongStateOf(0L) }
    LaunchedEffect(running, fps, active) {
        if (!running) return@LaunchedEffect
        var last = 0L
        var acc = time.longValue.toDouble()
        animationLoop(fps, active) { now ->
            acc += frameDelta(now, last) * 1000.0
            last = now
            time.longValue = acc.toLong()
        }
    }
    return time
}

/** Ida y vuelta 0→1→0 con [periodMs] por tramo. */
fun pingPong(ms: Long, periodMs: Int, eased: Boolean = true): Float {
    val u = (ms % (periodMs * 2L)) / periodMs.toFloat()
    val t = if (u <= 1f) u else 2f - u
    return if (eased) FastOutSlowInEasing.transform(t) else t
}

/** Posición de reproducción redondeada a [stepMs]: solo recompone cuando el cambio se nota. */
@Composable
fun rememberUiPosition(stepMs: Long = 250): State<Long> {
    val ctl = LocalController.current
    val active = LocalUiActive.current
    var last = remember(ctl, active, stepMs) { ctl.positionMs / stepMs * stepMs }
    return rememberQuiet(ctl, active, stepMs) {
        // Los pasos de 250 ms o más no necesitan oír cada avance del reloj
        if (active()) last = (if (stepMs % 250 == 0L) ctl.positionStepMs else ctl.positionMs) / stepMs * stepMs
        last
    }
}

/**
 * Decorado quieto (sombra, vidrio, borde) que se dibuja una vez y después se copia como imagen. Para las
 * ventanas pequeñas, que dibuja la CPU: una sombra difuminada con esquinas curvas cuesta más que todo lo demás.
 * Se repinta si cambia alguna de las [keys] o el tamaño.
 */
@Composable
fun Baked(vararg keys: Any?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val layer = rememberGraphicsLayer()
    var size by remember { mutableStateOf(IntSize.Zero) }
    var image by remember(*keys, size) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(*keys, size) {
        if (size == IntSize.Zero) return@LaunchedEffect
        repeat(2) { withFrameNanos { } } // ya dibujado con los valores nuevos
        image = layer.toImageBitmap()
    }
    Box(
        modifier.onSizeChanged { size = it }.drawWithContent {
            val done = image
            if (done != null) { drawImage(done); return@drawWithContent }
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        },
    ) { content() }
}

/** Lo que un [Frozen] sabe de su contenido: cuándo ha cambiado y cuántas imágenes le faltan por llegar. */
private class FrozenContent {
    val version = mutableIntStateOf(0)
    val pending = mutableIntStateOf(0)
}

private val LocalFrozenContent = staticCompositionLocalOf<FrozenContent?> { null }

/** Dentro de un [Frozen], pide repintarlo cuando llegue [value], que se carga en segundo plano; [loading] si aún falta. */
@Composable
fun FrozenDependency(value: Any?, loading: Boolean = value == null) {
    val content = LocalFrozenContent.current ?: return
    if (loading) DisposableEffect(content) {
        content.pending.intValue++
        onDispose { content.pending.intValue-- }
    }
    LaunchedEffect(value) { content.version.intValue++ }
}

/** Decorados ya pintados, para no repetirlos al volver a una pantalla. Solo se usa desde el hilo de la interfaz. */
private object FrozenCache {
    private const val MAX_BYTES = 12L * 1024 * 1024
    private val images = LinkedHashMap<Any, ImageBitmap>()
    private var bytes = 0L

    operator fun get(key: Any): ImageBitmap? = images.remove(key)?.also { images[key] = it }

    operator fun set(key: Any, image: ImageBitmap) {
        images.remove(key)?.let { bytes -= size(it) }
        images[key] = image
        bytes += size(image)
        while (bytes > MAX_BYTES && images.size > 1) images.remove(images.keys.first())?.let { bytes -= size(it) }
    }

    private fun size(i: ImageBitmap) = i.width * 4L * i.height
}

/** Una toma por cuadro: diez portadas a la vez serían un tirón. */
private val frozenTurn = Mutex()

/** Una imagen que no llega (archivo roto) no puede dejar el hueco vacío. */
private const val FROZEN_WAIT_MS = 1500L

/**
 * Con [enabled], dibuja el contenido una vez y después solo copia la imagen resultante. Es lo que hace fluidos los
 * equipos sin buena gráfica: mezclar el fondo entero costaba más que todo lo demás junto en cada cuadro.
 * [keys] son los valores de los que depende el dibujo; lo que se carga solo avisa con [FrozenDependency].
 * [bleed] es lo que el dibujo (sombras) sobresale de sus límites. Con [shared], para elementos de una lista, la imagen
 * se guarda entre visitas; con [waitBlank] el hueco espera vacío hasta tenerla.
 */
@Composable
fun Frozen(enabled: Boolean, vararg keys: Any?, modifier: Modifier = Modifier, bleed: Dp = 0.dp, shared: Boolean = false, waitBlank: Boolean = shared, content: @Composable () -> Unit) {
    if (!enabled) { Box(modifier) { content() }; return }
    val density = LocalDensity.current
    val edge = with(density) { bleed.roundToPx() }
    val key = remember(*keys, density) { keys.toList() + density }
    val saved = remember(key) { if (shared) FrozenCache[key] else null }
    if (saved != null) {
        Box(modifier.drawBehind { drawImage(saved, Offset(-edge.toFloat(), -edge.toFloat())) })
        return
    }
    val layer = rememberGraphicsLayer()
    val inside = remember { FrozenContent() }
    val version = inside.version.intValue
    var size by remember { mutableStateOf(IntSize.Zero) }
    // Hasta volver a tomarla se enseña la imagen anterior: dibujar el contenido en vivo es justo lo caro
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    var fresh by remember(key, size, version) { mutableStateOf(false) }
    var recorded by remember(key, size, version) { mutableStateOf(false) }
    val platform = LocalPlatform.current
    LaunchedEffect(key, size, version) {
        if (size == IntSize.Zero) return@LaunchedEffect
        delay(30) // lo que llega casi junto comparte la misma toma
        val complete = withTimeoutOrNull(FROZEN_WAIT_MS) { snapshotFlow { inside.pending.intValue == 0 }.first { it } } != null
        snapshotFlow { recorded }.first { it } // las listas preparan elementos que aún no se ven ni se dibujan
        frozenTurn.withLock {
            withFrameNanos { }
            val taken = platform.freezeImage(layer.toImageBitmap())
            image = taken
            if (shared && complete) FrozenCache[key] = taken
        }
        fresh = true
    }
    Box(
        modifier.onSizeChanged { size = it }.drawWithContent {
            val done = image
            if (!fresh) {
                layer.record(size = IntSize(this.size.width.toInt() + edge * 2, this.size.height.toInt() + edge * 2)) {
                    this@drawWithContent.translate(edge.toFloat(), edge.toFloat()) { this@drawWithContent.drawContent() }
                }
                recorded = true
            }
            when {
                done != null -> drawImage(
                    done, dstOffset = IntOffset(-edge, -edge),
                    dstSize = IntSize(this.size.width.toInt() + edge * 2, this.size.height.toInt() + edge * 2),
                )
                !waitBlank -> translate(-edge.toFloat(), -edge.toFloat()) { drawLayer(layer) }
            }
        },
    ) { CompositionLocalProvider(LocalFrozenContent provides inside) { content() } }
}

/**
 * Imagen desenfocada una sola vez, a resolución reducida, y luego solo dibujada. Sustituye a `Modifier.blur`
 * en fondos: aquel repite el desenfoque a pantalla completa en cada cuadro.
 */
@Composable
fun BlurredImage(bmp: ImageBitmap, radius: Dp, modifier: Modifier = Modifier, alpha: Float = 1f, fit: Boolean = false) {
    val platform = LocalPlatform.current
    val sigma = with(LocalDensity.current) { radius.toPx() } * 0.57735f + 0.5f
    var box by remember { mutableStateOf(IntSize.Zero) }
    // Tamaño en pasos de 32 px para no recalcular con cada píxel al redimensionar
    val w = (box.width + 31) / 32 * 32
    val h = (box.height + 31) / 32 * 32
    val baked by produceState<ImageBitmap?>(null, bmp, w, h, sigma, fit) {
        if (w == 0 || h == 0) return@produceState
        if (value != null) delay(60)
        value = platform.blurImage(bmp, w, h, sigma, fit)
    }
    FrozenDependency(baked)
    Box(modifier.onSizeChanged { box = it }) {
        baked?.let { Image(it, null, Modifier.fillMaxSize().alpha(alpha), contentScale = ContentScale.FillBounds) }
    }
}
