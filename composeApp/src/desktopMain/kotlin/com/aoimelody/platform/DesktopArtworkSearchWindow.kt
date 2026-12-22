package com.aoimelody.platform

import com.aoimelody.core.ImageSearchSource
import com.aoimelody.model.Track
import org.eclipse.swt.SWT
import org.eclipse.swt.SWTError
import org.eclipse.swt.SWTException
import org.eclipse.swt.browser.Browser
import org.eclipse.swt.browser.BrowserFunction
import org.eclipse.swt.browser.LocationAdapter
import org.eclipse.swt.browser.LocationEvent
import org.eclipse.swt.browser.ProgressEvent
import org.eclipse.swt.browser.ProgressListener
import org.eclipse.swt.graphics.Color
import org.eclipse.swt.graphics.Font
import org.eclipse.swt.graphics.GC
import org.eclipse.swt.graphics.Image
import org.eclipse.swt.graphics.ImageData
import org.eclipse.swt.graphics.Point
import org.eclipse.swt.graphics.RGB
import org.eclipse.swt.layout.GridData
import org.eclipse.swt.layout.GridLayout
import org.eclipse.swt.widgets.Canvas
import org.eclipse.swt.widgets.Composite
import org.eclipse.swt.widgets.Display
import org.eclipse.swt.widgets.Shell
import java.io.ByteArrayInputStream
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * Ventana WebView2 (SWT + Edge) para elegir una portada en Google Imágenes o Pinterest.
 * La barra superior se dibuja a mano sobre Canvas (pastillas, aviso con miniatura y barra de
 * carga) para que encaje con el estilo de AoiMelody sin coste apreciable: solo se repinta al
 * cambiar de estado o al pasar el ratón.
 */
internal object DesktopArtworkSearchWindow {
    fun open(
        track: Track,
        source: ImageSearchSource,
        onImageSelected: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        val query = URLEncoder.encode("${track.title} ${track.artistName}".trim(), Charsets.UTF_8)
        val url = if (source == ImageSearchSource.GOOGLE) {
            "https://www.google.com/search?tbm=isch&q=$query"
        } else {
            "https://www.pinterest.com/search/pins/?q=$query"
        }
        val provider = if (source == ImageSearchSource.GOOGLE) "Google Imágenes" else "Pinterest"

        Thread(
            { show(url, provider, track, onImageSelected, onError) },
            "aoi-webview2-image-search",
        ).apply {
            isDaemon = true
            start()
        }
    }

    private fun show(
        url: String,
        provider: String,
        track: Track,
        onImageSelected: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        var display: Display? = null
        try {
            display = Display()
            val ui = Ui(display)
            val shell = Shell(display)
            shell.text = "Buscar portada · ${track.title}"
            shell.setSize(1120, 800)
            shell.background = ui.bg
            shell.layout = GridLayout(1, false).apply {
                marginWidth = 0; marginHeight = 0; verticalSpacing = 0
            }
            shell.addListener(SWT.Dispose) { ui.dispose() }

            // ── Barra superior ──
            val bar = Composite(shell, SWT.NONE).apply {
                background = ui.bg
                layoutData = GridData(SWT.FILL, SWT.CENTER, true, false)
                layout = GridLayout(7, false).apply {
                    marginWidth = 12; marginHeight = 10; horizontalSpacing = 6
                }
            }
            val back = PillButton(bar, ui, ui.glyphBack, null, PillStyle.Ghost, "Atrás")
            val forward = PillButton(bar, ui, ui.glyphForward, null, PillStyle.Ghost, "Adelante")
            val reload = PillButton(bar, ui, ui.glyphReload, null, PillStyle.Ghost, "Recargar")
            val status = StatusChip(bar, ui).apply {
                layoutData = GridData(SWT.FILL, SWT.CENTER, true, false).apply { horizontalIndent = 6 }
            }
            Composite(bar, SWT.NONE).apply { background = ui.bg; layoutData = GridData(2, 1) }
            val cancel = PillButton(bar, ui, null, "Cancelar", PillStyle.Outline)
            val use = PillButton(bar, ui, ui.glyphCheck, "Usar portada", PillStyle.Primary).apply { isEnabled = false }

            val progress = ProgressLine(shell, ui).apply {
                layoutData = GridData(SWT.FILL, SWT.TOP, true, false).apply { heightHint = 2 }
            }

            val browser = Browser(shell, SWT.EDGE)
            browser.layoutData = GridData(SWT.FILL, SWT.FILL, true, true)
            check(browser.browserType.equals("edge", ignoreCase = true)) {
                "SWT no está usando el motor Microsoft Edge WebView2"
            }

            back.isEnabled = false
            forward.isEnabled = false
            status.set(StatusKind.Loading, "Cargando $provider…")

            var selectedImageUrl: String? = null
            var thumbToken = 0
            object : BrowserFunction(browser, "aoiSelectImage") {
                override fun function(arguments: Array<Any?>): Any? {
                    val imageUrl = arguments.firstOrNull()?.toString()
                    val uri = imageUrl?.let { value -> runCatching { URI(value) }.getOrNull() }
                    if (uri?.scheme !in setOf("http", "https")) {
                        selectedImageUrl = null
                        use.isEnabled = false
                        status.set(StatusKind.Warning, "Esa imagen no se puede usar. Prueba con otra.")
                        return false
                    }
                    selectedImageUrl = imageUrl
                    use.isEnabled = true
                    status.set(StatusKind.Selected, "Imagen seleccionada · pulsa «Usar portada» para aplicarla")
                    // Miniatura en segundo plano: una petición pequeña, sin bloquear la ventana.
                    val token = ++thumbToken
                    loadThumbnail(imageUrl!!) { data ->
                        if (!display.isDisposed) display.asyncExec {
                            if (token == thumbToken && !status.isDisposed) status.setThumbnail(data)
                        }
                    }
                    return true
                }
            }

            back.onClick = { if (browser.isBackEnabled) browser.back() }
            forward.onClick = { if (browser.isForwardEnabled) browser.forward() }
            reload.onClick = { browser.refresh() }
            cancel.onClick = { shell.close() }
            use.onClick = {
                selectedImageUrl?.let(onImageSelected)
                shell.close()
            }

            browser.addLocationListener(object : LocationAdapter() {
                override fun changed(event: LocationEvent) {
                    if (!event.top) return
                    back.isEnabled = browser.isBackEnabled
                    forward.isEnabled = browser.isForwardEnabled
                }
            })
            browser.addProgressListener(object : ProgressListener {
                override fun changed(event: ProgressEvent) {
                    progress.set(if (event.total > 0) event.current.toFloat() / event.total else -1f)
                    if (selectedImageUrl == null && status.kind != StatusKind.Loading) {
                        status.set(StatusKind.Loading, "Cargando…")
                    }
                }

                override fun completed(event: ProgressEvent) {
                    progress.set(null)
                    back.isEnabled = browser.isBackEnabled
                    forward.isEnabled = browser.isForwardEnabled
                    if (selectedImageUrl == null) {
                        status.set(StatusKind.Idle, "Haz clic en una imagen para elegirla como portada")
                    }
                    browser.execute(PICKER_SCRIPT)
                }
            })

            shell.open()
            browser.setUrl(url)
            while (!shell.isDisposed) {
                if (!display.readAndDispatch()) display.sleep()
            }
            display.dispose()
        } catch (error: SWTError) {
            display?.dispose()
            onError(
                "No se pudo iniciar el control WebView2. Comprueba que Microsoft Edge WebView2 Runtime esté instalado. " +
                    (error.message ?: ""),
            )
        } catch (error: SWTException) {
            display?.dispose()
            onError(error.message ?: "No se pudo iniciar WebView2")
        } catch (error: IllegalStateException) {
            display?.dispose()
            onError(error.message ?: "WebView2 no está disponible en este equipo")
        }
    }

    /** Captura clics en imágenes y marca la elegida con un contorno del color de la app. */
    private val PICKER_SCRIPT = """
        (() => {
          if (window.__aoiImagePickerInstalled) return;
          window.__aoiImagePickerInstalled = true;
          const style = document.createElement('style');
          style.textContent =
            'img[data-aoi-picked]{outline:3px solid #22B0F5 !important;outline-offset:-3px !important;' +
            'box-shadow:0 0 0 6px rgba(34,176,245,.28) !important;transition:outline-color .15s, box-shadow .15s;}';
          (document.head || document.documentElement).appendChild(style);
          document.addEventListener('click', event => {
            const path = event.composedPath ? event.composedPath() : [event.target];
            const image = path.find(node =>
              node instanceof HTMLImageElement && (node.currentSrc || node.src)
            );
            const url = image && (image.currentSrc || image.src);
            if (!url || !/^https?:\/\//i.test(url)) return;
            document.querySelectorAll('img[data-aoi-picked]').forEach(n => n.removeAttribute('data-aoi-picked'));
            if (window.aoiSelectImage(url)) image.setAttribute('data-aoi-picked', '');
          }, true);
        })();
    """.trimIndent()

    private val http: HttpClient by lazy {
        HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(6)).build()
    }

    private fun loadThumbnail(url: String, done: (ImageData?) -> Unit) {
        Thread({
            val data = runCatching {
                val req = HttpRequest.newBuilder(URI(url)).timeout(Duration.ofSeconds(8)).GET().build()
                val res = http.send(req, HttpResponse.BodyHandlers.ofByteArray())
                if (res.statusCode() !in 200..299 || res.body().size > 12_000_000) null
                else ImageData(ByteArrayInputStream(res.body()))
            }.getOrNull()
            done(data)
        }, "aoi-artwork-thumb").apply { isDaemon = true; start() }
    }
}

// ═══════════════════════════ Recursos de dibujo ═══════════════════════════

/** Paleta y fuentes de la barra (tonos del tema oscuro de AoiMelody). */
private class Ui(val display: Display) {
    private val owned = mutableListOf<org.eclipse.swt.graphics.Resource>()
    private fun c(hex: Int) = Color(display, RGB(hex shr 16 and 0xFF, hex shr 8 and 0xFF, hex and 0xFF)).also { owned += it }

    val bg = c(0x121B30)
    val surface = c(0x1C2742)
    val surfaceHover = c(0x26345A)
    val surfacePressed = c(0x2F4070)
    val line = c(0x34446C)
    val text = c(0xE8EEFA)
    val muted = c(0x9AA9C8)
    val accent = c(0x22B0F5)
    val accentHover = c(0x4CC2FA)
    val accentPressed = c(0x0E95D8)
    val onAccent = c(0x08121F)
    val ok = c(0x34D399)
    val warn = c(0xFBBF24)

    private val baseHeight = display.systemFont.fontData.first().height.toInt().coerceAtLeast(9)
    val font = Font(display, "Segoe UI", baseHeight, SWT.NORMAL).also { owned += it }
    val fontBold = Font(display, "Segoe UI Semibold", baseHeight, SWT.NORMAL).also { owned += it }

    /** Iconos Fluent (Windows 11) o MDL2 (Windows 10); si no hay ninguna, flechas Unicode. */
    private val iconFamily = listOf("Segoe Fluent Icons", "Segoe MDL2 Assets")
        .firstOrNull { display.getFontList(it, true).isNotEmpty() }
    val iconFont: Font = Font(display, iconFamily ?: "Segoe UI Symbol", baseHeight, SWT.NORMAL).also { owned += it }
    val glyphBack = if (iconFamily != null) "\uE72B" else "←"
    val glyphForward = if (iconFamily != null) "\uE72A" else "→"
    val glyphReload = if (iconFamily != null) "\uE72C" else "↻"
    val glyphCheck = if (iconFamily != null) "\uE73E" else "✓"

    fun dispose() = owned.forEach { if (!it.isDisposed) it.dispose() }
}

/** SWT declara Point como clase sellada y Kotlin no permite construirla: se reutiliza la de super. */
private fun Canvas.sizedPoint(base: Point, w: Int, h: Int): Point = base.apply { x = w; y = h }

private fun GC.smooth() {
    antialias = SWT.ON
    textAntialias = SWT.ON
    interpolation = SWT.HIGH
}

private enum class PillStyle { Ghost, Outline, Primary }

/** Botón en pastilla: icono opcional + texto opcional, con estados hover/pulsado/deshabilitado. */
private class PillButton(
    parent: Composite,
    private val ui: Ui,
    private val glyph: String?,
    private val label: String?,
    private val style: PillStyle,
    tooltip: String? = null,
) : Canvas(parent, SWT.DOUBLE_BUFFERED) {
    var onClick: () -> Unit = {}
    private var hover = false
    private var pressed = false

    init {
        background = ui.bg
        cursor = display.getSystemCursor(SWT.CURSOR_HAND)
        toolTipText = tooltip
        addListener(SWT.Paint) { paint(it.gc) }
        addListener(SWT.MouseEnter) { hover = true; redraw() }
        addListener(SWT.MouseExit) { hover = false; pressed = false; redraw() }
        addListener(SWT.MouseDown) { if (it.button == 1) { pressed = true; redraw() } }
        addListener(SWT.MouseUp) {
            val fire = pressed && it.button == 1 && it.x in 0 until size.x && it.y in 0 until size.y
            pressed = false; redraw()
            if (fire && isEnabled) onClick()
        }
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        cursor = if (enabled) display.getSystemCursor(SWT.CURSOR_HAND) else null
        redraw()
    }

    private val padX get() = if (label == null) 9 else 14

    override fun computeSize(wHint: Int, hHint: Int, changed: Boolean): Point {
        val gc = GC(this)
        try {
            var w = padX * 2
            if (glyph != null) { gc.font = ui.iconFont; w += gc.textExtent(glyph).x }
            if (glyph != null && label != null) w += 7
            if (label != null) { gc.font = ui.fontBold; w += gc.textExtent(label).x }
            gc.font = ui.font
            val h = gc.fontMetrics.height + 14
            return sizedPoint(super.computeSize(wHint, hHint, changed), if (label == null) maxOf(w, h) else w, h)
        } finally {
            gc.dispose()
        }
    }

    private fun paint(gc: GC) {
        gc.smooth()
        val s = size
        gc.background = ui.bg
        gc.fillRectangle(0, 0, s.x, s.y)
        val enabled = isEnabled
        val (fill, fg) = when (style) {
            PillStyle.Primary -> when {
                !enabled -> ui.surface to ui.muted
                pressed -> ui.accentPressed to ui.onAccent
                hover -> ui.accentHover to ui.onAccent
                else -> ui.accent to ui.onAccent
            }
            PillStyle.Outline, PillStyle.Ghost -> when {
                !enabled -> null to ui.muted
                pressed -> ui.surfacePressed to ui.text
                hover -> ui.surfaceHover to ui.text
                style == PillStyle.Outline -> ui.surface to ui.text
                else -> null to ui.text
            }
        }
        val r = s.y
        if (fill != null) {
            gc.background = fill
            gc.fillRoundRectangle(0, 0, s.x - 1, s.y - 1, r, r)
        }
        if (style == PillStyle.Outline) {
            gc.foreground = if (hover && enabled) ui.muted else ui.line
            gc.drawRoundRectangle(0, 0, s.x - 1, s.y - 1, r, r)
        }
        if (!enabled) gc.alpha = 150
        gc.foreground = fg
        var x: Int
        val gw = glyph?.let { gc.font = ui.iconFont; gc.textExtent(it).x } ?: 0
        val lw = label?.let { gc.font = ui.fontBold; gc.textExtent(it).x } ?: 0
        val content = gw + lw + if (glyph != null && label != null) 7 else 0
        x = (s.x - content) / 2
        if (glyph != null) {
            gc.font = ui.iconFont
            val e = gc.textExtent(glyph)
            gc.drawString(glyph, x, (s.y - e.y) / 2 + 1, true)
            x += gw + 7
        }
        if (label != null) {
            gc.font = ui.fontBold
            val e = gc.textExtent(label)
            gc.drawString(label, x, (s.y - e.y) / 2, true)
        }
        gc.alpha = 255
    }
}

private enum class StatusKind { Idle, Loading, Selected, Warning }

/** Aviso en cápsula: punto de estado (o miniatura de la imagen elegida) y mensaje recortado con «…». */
private class StatusChip(parent: Composite, private val ui: Ui) : Canvas(parent, SWT.DOUBLE_BUFFERED) {
    var kind = StatusKind.Idle
        private set
    private var message = ""
    private var thumb: Image? = null

    init {
        background = ui.bg
        addListener(SWT.Paint) { paint(it.gc) }
        addListener(SWT.Dispose) { thumb?.dispose() }
    }

    fun set(kind: StatusKind, message: String) {
        if (kind != StatusKind.Selected) { thumb?.dispose(); thumb = null }
        this.kind = kind
        this.message = message
        toolTipText = message
        redraw()
    }

    fun setThumbnail(data: ImageData?) {
        thumb?.dispose(); thumb = null
        if (data == null || kind != StatusKind.Selected) { redraw(); return }
        val side = size.y - 8
        if (side <= 0) return
        // Recorte cuadrado centrado y escalado una sola vez.
        val src = minOf(data.width, data.height)
        val full = Image(display, data)
        val img = Image(display, side, side)
        val gc = GC(img)
        try {
            gc.smooth()
            gc.drawImage(full, (data.width - src) / 2, (data.height - src) / 2, src, src, 0, 0, side, side)
        } finally {
            gc.dispose(); full.dispose()
        }
        thumb = img
        redraw()
    }

    override fun computeSize(wHint: Int, hHint: Int, changed: Boolean): Point {
        val gc = GC(this)
        try {
            gc.font = ui.font
            return sizedPoint(super.computeSize(wHint, hHint, changed), if (wHint == SWT.DEFAULT) 260 else wHint, gc.fontMetrics.height + 14)
        } finally {
            gc.dispose()
        }
    }

    private fun paint(gc: GC) {
        gc.smooth()
        val s = size
        gc.background = ui.bg
        gc.fillRectangle(0, 0, s.x, s.y)
        val r = s.y
        gc.background = ui.surface
        gc.fillRoundRectangle(0, 0, s.x - 1, s.y - 1, r, r)
        gc.foreground = if (kind == StatusKind.Selected) ui.ok else ui.line
        if (kind == StatusKind.Selected) gc.alpha = 140
        gc.drawRoundRectangle(0, 0, s.x - 1, s.y - 1, r, r)
        gc.alpha = 255

        var x = 12
        val t = thumb
        if (t != null && !t.isDisposed) {
            val side = t.bounds.width
            x = 4
            gc.drawImage(t, x, (s.y - side) / 2)
            x += side + 10
        } else {
            val d = 8
            gc.background = when (kind) {
                StatusKind.Idle -> ui.muted
                StatusKind.Loading -> ui.accent
                StatusKind.Selected -> ui.ok
                StatusKind.Warning -> ui.warn
            }
            gc.fillOval(x, (s.y - d) / 2, d, d)
            x += d + 9
        }
        gc.font = if (kind == StatusKind.Selected) ui.fontBold else ui.font
        gc.foreground = if (kind == StatusKind.Idle || kind == StatusKind.Loading) ui.muted else ui.text
        val avail = s.x - x - 14
        val text = ellipsize(gc, message, avail)
        gc.drawString(text, x, (s.y - gc.textExtent(text).y) / 2, true)
    }

    private fun ellipsize(gc: GC, s: String, max: Int): String {
        if (max <= 0) return ""
        if (gc.textExtent(s).x <= max) return s
        var lo = 0
        var hi = s.length
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (gc.textExtent(s.take(mid) + "…").x <= max) lo = mid else hi = mid - 1
        }
        return s.take(lo).trimEnd() + "…"
    }
}

/** Línea de progreso de 2 px bajo la barra; indeterminada con -1, oculta con null. */
private class ProgressLine(parent: Composite, private val ui: Ui) : Canvas(parent, SWT.DOUBLE_BUFFERED) {
    private var value: Float? = null

    init {
        background = ui.bg
        addListener(SWT.Paint) { e ->
            val s = size
            val gc = e.gc
            gc.background = ui.bg
            gc.fillRectangle(0, 0, s.x, s.y)
            val v = value ?: return@addListener
            gc.background = ui.accent
            val w = if (v < 0f) s.x / 3 else (s.x * v.coerceIn(0.05f, 1f)).toInt()
            gc.fillRectangle(0, 0, w, s.y)
        }
    }

    fun set(v: Float?) {
        if (v == value) return
        value = v
        redraw()
    }
}
