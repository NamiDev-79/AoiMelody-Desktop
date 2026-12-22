package com.aoimelody.ui

import com.aoimelody.ui.components.frameDelta
import com.aoimelody.ui.components.animationLoop
import com.aoimelody.ui.components.LocalUiActive
import com.aoimelody.ui.components.BlurredImage
import androidx.compose.runtime.State
import com.aoimelody.ui.components.Chip
import androidx.compose.material.icons.rounded.MotionPhotosOn
import androidx.compose.material.icons.rounded.MotionPhotosPaused
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.DialogState
import com.aoimelody.core.RightPanel
import com.aoimelody.core.Screen
import com.aoimelody.core.WindowChrome
import com.aoimelody.model.Settings
import com.aoimelody.model.Track
import com.aoimelody.ui.components.AoiSlider
import com.aoimelody.ui.components.AoiTab
import com.aoimelody.ui.components.Artwork
import com.aoimelody.ui.components.EmptyState
import com.aoimelody.ui.components.HeartButton
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.SpectrumCanvas
import com.aoimelody.ui.components.SpectrumData
import com.aoimelody.ui.components.Stars
import com.aoimelody.ui.components.TrackMenu
import com.aoimelody.ui.components.VisualizerStyles
import com.aoimelody.ui.components.glassSurface
import com.aoimelody.ui.components.cardBorder
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.hasJapanese
import com.aoimelody.ui.components.lerpColor
import com.aoimelody.ui.components.rememberArtwork
import com.aoimelody.ui.components.MarqueeText
import com.aoimelody.ui.components.rememberSpectrum
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.theme.AoiLook
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.LocalAoiFonts
import com.aoimelody.ui.theme.aoiShadow2
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape

/** Plantillas de la pantalla «Reproduciendo» (Settings.nowPlayingTemplate). */
object NowPlayingTemplates {
    data class Info(val name: String, val jp: String, val desc: String)

    const val AOI = 0
    const val IMMERSIVE = 1
    const val POSTER = 2
    const val STAGE = 3
    const val MINIMAL = 4

    val all = listOf(
        Info("Aoi", "青", "Portada al centro sobre su propio color difuminado."),
        Info("Inmersivo", "没入", "La portada llena el fondo y los controles flotan encima."),
        Info("Póster", "ポスター", "Título gigante tras la portada, como un cartel de concierto."),
        Info("Escenario", "ステージ", "Fondo oscuro con un halo de espectro que late con la música."),
        Info("Minimal", "ミニマル", "Solo lo esencial: sin fondo ni visualizador."),
    )
}

/** Estilos de portada (Settings.nowPlayingStyle). */
object CoverStyles {
    val names = listOf("Vinilo", "Portada", "Círculo", "Polaroid", "Pulso", "Aura")
    /** Estilos que se mueven (y a los que afecta «detener movimiento»). */
    val animated = setOf(0, 2, 4, 5)
}

// ───────────────────────── Pantalla ─────────────────────────

@Composable
fun NowPlayingScreen(chrome: WindowChrome) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val t = ctl.current
    val s = ctl.settings
    val template = s.nowPlayingTemplate.coerceIn(0, NowPlayingTemplates.all.lastIndex)
    val scope = rememberCoroutineScope()
    val dragY = remember { Animatable(0f) }
    val closeAt = with(LocalDensity.current) { 140.dp.toPx() }
    var picker by remember { mutableStateOf(-1) }
    // El analizador solo corre si algo en pantalla lo dibuja (halo, portadas Pulso/Aura, franja o selector)
    val spectrum = rememberSpectrum(
        64, ctl.isPlaying,
        needed = picker >= 0 || showsSpectrum(s),
        fps = SPECTRUM_FPS,
    )
    // Conserva el último panel para que el contenido no desaparezca mientras se cierra
    var lastPanel by remember { mutableStateOf(RightPanel.Lyrics) }
    if (ctl.ui.nowPanel != RightPanel.None) lastPanel = ctl.ui.nowPanel

    // Arrastrar hacia abajo con el ratón cierra la pantalla
    val dragToClose = Modifier.pointerInput(Unit) {
        detectVerticalDragGestures(
            onDragEnd = { scope.launch { if (dragY.value > closeAt) ctl.ui.nowPlayingOpen = false else dragY.animateTo(0f, tween(220)) } },
            onDragCancel = { scope.launch { dragY.animateTo(0f, tween(220)) } },
        ) { change, dy ->
            change.consume()
            scope.launch { dragY.snapTo((dragY.value + dy).coerceAtLeast(0f)) }
        }
    }

    Box(Modifier.fillMaxSize().background(c.surfaceBase)) {
        TemplateBackground(template, t)
        Column(
            Modifier.fillMaxSize().graphicsLayer {
                translationY = dragY.value
                alpha = 1f - (dragY.value / (closeAt * 5)).coerceIn(0f, 0.35f)
            },
        ) {
            TopBar(chrome, t, picker) { picker = it }
            if (t == null) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyState("", "Nada sonando", "Elige una canción en tu biblioteca para empezar.")
                }
            } else {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = AoiSpace.s7, vertical = AoiSpace.s2)) {
                    val panelW = (maxWidth * 0.5f).coerceIn(360.dp, 760.dp)
                    Row(Modifier.fillMaxSize()) {
                        // La portada se centra en el espacio libre: al abrir un panel se desplaza a la izquierda
                        Box(Modifier.weight(1f).fillMaxHeight().then(dragToClose), contentAlignment = Alignment.Center) {
                            CoverBlock(t, template, spectrum)
                        }
                        AnimatedVisibility(
                            ctl.ui.nowPanel != RightPanel.None,
                            enter = expandHorizontally(tween(320)) + fadeIn(tween(320)),
                            exit = shrinkHorizontally(tween(260)) + fadeOut(tween(200)),
                        ) {
                            Box(Modifier.width(panelW).fillMaxHeight().padding(start = AoiSpace.s6, top = AoiSpace.s1, bottom = AoiSpace.s1)) {
                                NowPanel(lastPanel, Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
            VisualizerStrip(template, s.visualizerStyle, spectrum)
            BottomControls()
        }
        if (picker >= 0) DesignPicker(picker, { picker = it }, { picker = -1 }, spectrum)
    }
}

@Composable
private fun TopBar(chrome: WindowChrome, t: Track?, picker: Int, onPicker: (Int) -> Unit) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    var menu by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().height(58.dp)) {
        chrome.dragArea(Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize()) }
        Row(Modifier.fillMaxSize().padding(start = 16.dp, end = AoiSpace.s7), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Icons.Rounded.KeyboardArrowDown, { ctl.ui.nowPlayingOpen = false }, size = 40.dp, iconSize = 28.dp, description = "Cerrar (Esc)")
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Reproduciendo", style = AoiText.label)
                if (com.aoimelody.ui.theme.AoiLook.showJapanese) Text("再生中", style = AoiText.jaCaption)
            }
            Spacer(Modifier.weight(1f))
            IconBtn(Icons.Rounded.Dashboard, { onPicker(0) }, active = picker == 0, size = 38.dp, iconSize = 20.dp, description = "Plantilla del reproductor")
            Spacer(Modifier.width(AoiSpace.s2))
            Row(
                Modifier.clip(RoundedCornerShape(AoiRadius.md)).background(c.glassFill).border(1.dp, c.glassBorder, RoundedCornerShape(AoiRadius.md)).padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBtn(Icons.Rounded.Album, { onPicker(1) }, active = picker == 1, size = 36.dp, iconSize = 20.dp, description = "Estilo de portada")
                val motion = ctl.settings.coverMotion
                if (ctl.settings.nowPlayingStyle in CoverStyles.animated) IconBtn(
                    if (motion) Icons.Rounded.MotionPhotosPaused else Icons.Rounded.MotionPhotosOn,
                    { ctl.updateSettings { it.copy(coverMotion = !motion) } },
                    active = !motion, size = 36.dp, iconSize = 20.dp,
                    description = if (motion) "Detener el movimiento de la portada" else "Reanudar el movimiento de la portada",
                )
                IconBtn(Icons.Rounded.GraphicEq, { onPicker(2) }, active = picker == 2, size = 36.dp, iconSize = 20.dp, description = "Visualizador")
                IconBtn(Icons.Rounded.Equalizer, { ctl.ui.eqOpen = true }, active = ctl.settings.eqEnabled, size = 36.dp, iconSize = 20.dp, description = "Ecualizador (Ctrl+E)")
            }
            Spacer(Modifier.width(AoiSpace.s2))
            IconBtn(Icons.Rounded.Share, { t?.let { ctl.ui.dialog = com.aoimelody.core.DialogState.Share(it.id) } }, enabled = t != null, size = 38.dp, iconSize = 19.dp, description = "Compartir canción")
            Box {
                IconBtn(Icons.Rounded.MoreVert, { menu = true }, enabled = t != null, size = 38.dp, iconSize = 20.dp, description = "Opciones de la canción")
                if (t != null) TrackMenu(t, menu, onDismiss = { menu = false }, onPlay = { if (!ctl.isPlaying) ctl.togglePlay() })
            }
        }
    }
}

@Composable
private fun BottomControls() {
    val ctl = LocalController.current
    val panel = ctl.ui.nowPanel
    Column(Modifier.fillMaxWidth().padding(start = 48.dp, end = 48.dp, top = 6.dp, bottom = 16.dp)) {
        SeekRow(Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                val vol = ctl.settings.volume
                IconBtn(
                    when {
                        ctl.muted || vol == 0f -> Icons.AutoMirrored.Rounded.VolumeOff
                        vol < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                        else -> Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    { ctl.toggleMute() }, size = 40.dp, iconSize = 22.dp, description = if (ctl.muted) "Activar sonido" else "Silenciar",
                )
                AoiSlider(if (ctl.muted) 0f else vol, Modifier.width(110.dp)) { ctl.setVolume(it) }
            }
            TransportControls(big = true)
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                IconBtn(
                    Icons.Rounded.Lyrics, { ctl.ui.toggleNowPanel(RightPanel.Lyrics); ctl.noteLyricsViewed() },
                    active = panel == RightPanel.Lyrics, size = 40.dp, iconSize = 22.dp, description = "Letra (Ctrl+L)",
                )
                IconBtn(
                    Icons.AutoMirrored.Rounded.QueueMusic, { ctl.ui.toggleNowPanel(RightPanel.Queue) },
                    active = panel == RightPanel.Queue, size = 40.dp, iconSize = 22.dp, description = "Cola (Ctrl+Q)",
                )
                IconBtn(
                    Icons.Rounded.PictureInPictureAlt, { ctl.miniMode = true; ctl.noteMiniUsed() },
                    size = 40.dp, iconSize = 22.dp, description = "Mini reproductor (Ctrl+M)",
                )
            }
        }
    }
}

/** Panel de letra o cola dentro de «Reproduciendo»: se cierra con la X o con su botón de abajo. */
@Composable
private fun NowPanel(panel: RightPanel, modifier: Modifier) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val shape = RoundedCornerShape(AoiRadius.lg)
    // Vidrio sobre la carátula difuminada: glass-fill ≥ 0.86 con texto ink
    Column(
        modifier.aoiShadow2(shape, c.dark).clip(shape).background(c.glassFill).cardBorder(c.glassBorder, shape)
            .padding(horizontal = AoiSpace.s3, vertical = AoiSpace.s2),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AoiTab("Letra", "歌詞", panel == RightPanel.Lyrics, { ctl.ui.nowPanel = RightPanel.Lyrics; ctl.noteLyricsViewed() })
            AoiTab("Cola", "次の曲", panel == RightPanel.Queue, { ctl.ui.nowPanel = RightPanel.Queue })
            Spacer(Modifier.weight(1f))
            IconBtn(Icons.Rounded.Close, { ctl.ui.nowPanel = RightPanel.None }, size = 32.dp, iconSize = 18.dp, description = "Cerrar panel")
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.glassBorder))
        Spacer(Modifier.height(AoiSpace.s3))
        if (panel == RightPanel.Lyrics) {
            LyricsToolbar()
            Spacer(Modifier.height(AoiSpace.s2))
            LyricsView(Modifier.fillMaxSize(), big = true)
        } else {
            QueueView(Modifier.fillMaxSize())
        }
    }
}

/** Cuadros por segundo del visualizador grande. */
private const val SPECTRUM_FPS = 30

/** ¿Dibuja el espectro la plantilla, la portada o la franja elegidas? */
private fun showsSpectrum(s: Settings): Boolean {
    val template = s.nowPlayingTemplate.coerceIn(0, NowPlayingTemplates.all.lastIndex)
    return template == NowPlayingTemplates.STAGE || s.nowPlayingStyle in 4..5 ||
        (template != NowPlayingTemplates.MINIMAL && s.visualizerStyle != VisualizerStyles.NONE)
}

@Composable
private fun VisualizerStrip(template: Int, style: Int, d: SpectrumData) {
    if (template == NowPlayingTemplates.MINIMAL || style == VisualizerStyles.NONE) return
    if (template == NowPlayingTemplates.STAGE && style == VisualizerStyles.CIRCULAR) return
    // El circular va alrededor de la portada (Aura/Escenario); en la franja se dibuja en espejo
    val strip = if (style == VisualizerStyles.CIRCULAR) 1 else style
    val h = if (template == NowPlayingTemplates.IMMERSIVE) 56.dp else 70.dp
    SpectrumCanvas(
        strip, d,
        Modifier.fillMaxWidth().height(h).padding(horizontal = 48.dp).alpha(if (template == NowPlayingTemplates.IMMERSIVE) 0.8f else 1f),
    )
}

// ───────────────────────── Fondo de cada plantilla ─────────────────────────

@Composable
private fun TemplateBackground(template: Int, t: Track?) {
    val c = LocalAoi.current
    val bmp = rememberArtwork(t?.artPath, if (template == NowPlayingTemplates.IMMERSIVE) 512 else 256)
    when (template) {
        NowPlayingTemplates.IMMERSIVE -> {
            if (bmp != null) BlurredImage(bmp, 26.dp, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(c.surfaceBase.copy(alpha = 0.42f), c.surfaceBase.copy(alpha = 0.66f), c.surfaceBase.copy(alpha = 0.94f)))))
        }
        NowPlayingTemplates.POSTER -> {
            if (bmp != null) BlurredImage(bmp, 140.dp, Modifier.fillMaxSize(), 0.16f)
            if (t != null) {
                // Título gigante de fondo, recortado como un cartel
                Text(
                    t.title.uppercase(),
                    style = AoiText.titleLg.copy(fontSize = 190.sp, lineHeight = 170.sp, fontWeight = FontWeight.Black, color = c.aoiInk.copy(alpha = 0.09f)),
                    maxLines = 3, overflow = TextOverflow.Clip, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxSize().padding(top = 70.dp, start = 24.dp, end = 24.dp),
                )
                Text(
                    t.artistName.uppercase(),
                    style = AoiText.label.copy(fontSize = 13.sp, letterSpacing = 6.sp, color = c.inkMuted),
                    maxLines = 1,
                    modifier = Modifier.padding(start = 40.dp, top = 74.dp),
                )
            }
        }
        NowPlayingTemplates.STAGE -> {
            Box(Modifier.fillMaxSize().background(c.night.copy(alpha = if (c.dark) 0.55f else 0.12f)))
            if (bmp != null) BlurredImage(bmp, 120.dp, Modifier.fillMaxSize(), 0.22f)
        }
        NowPlayingTemplates.MINIMAL -> Unit
        else -> {
            if (bmp != null) BlurredImage(bmp, 110.dp, Modifier.fillMaxSize(), if (c.dark) 0.42f else 0.28f)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(c.surfaceBase.copy(alpha = 0.28f), c.surfaceBase.copy(alpha = 0.65f), c.surfaceBase.copy(alpha = 0.96f)))))
        }
    }
}

// ───────────────────────── Portada y título ─────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CoverBlock(t: Track, template: Int, d: SpectrumData) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val minimal = template == NowPlayingTemplates.MINIMAL
        val textH = if (minimal) 100f else 170f
        val factor = when (template) {
            NowPlayingTemplates.IMMERSIVE -> 1.06f
            NowPlayingTemplates.MINIMAL -> 0.7f
            NowPlayingTemplates.POSTER -> 0.9f
            else -> 1f
        }
        val art = (min(maxWidth.value * 0.8f, maxHeight.value - textH) * factor).coerceIn(140f, 560f).dp
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                if (template == NowPlayingTemplates.STAGE) StageHalo(d, art)
                Cover(t, ctl.settings.nowPlayingStyle, art, d)
            }
            Spacer(Modifier.height(if (minimal) AoiSpace.s4 else AoiSpace.s5))
            MarqueeText(
                t.title, modifier = Modifier.widthIn(max = art + 160.dp),
                style = when {
                    t.title.hasJapanese() -> AoiText.jaTitle
                    minimal -> AoiText.title
                    else -> AoiText.titleLg
                },
            )
            Row(Modifier.widthIn(max = art + 160.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    t.artistName, style = AoiText.body.copy(color = c.inkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).clickable { ctl.ui.go(Screen.ArtistDetail(t.artistName)) }.handCursor(),
                )
                Text(
                    "  ·  " + t.albumName + if (t.year > 0) "  ·  ${t.year}" else "",
                    style = AoiText.body.copy(color = c.inkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            if (!minimal) {
                Spacer(Modifier.height(AoiSpace.s3))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                    Badge(t.format.ifBlank { "Audio" })
                    if (t.sampleRate > 0) Badge("${t.sampleRate / 1000.0} kHz")
                    if (t.bitrate > 0) Badge("${t.bitrate} kbps")
                    HeartButton(t.id, 34.dp)
                    Stars(ctl.user[t.id]?.rating ?: 0, { ctl.setRating(t.id, it) }, 18.dp)
                    IconBtn(Icons.Rounded.AddCircleOutline, { ctl.ui.dialog = DialogState.AddToPlaylist(listOf(t.id)) }, size = 32.dp, iconSize = 18.dp, description = "Añadir a una playlist")
                }
            }
        }
    }
}

@Composable
private fun Cover(t: Track, style: Int, art: Dp, d: SpectrumData) {
    val ctl = LocalController.current
    val playing = ctl.isPlaying
    val motion = ctl.settings.coverMotion
    val spin = playing && motion
    // Con el visualizador a la vista la portada gira en sus mismos cuadros: a otro ritmo anularía el ahorro
    val fps = if (showsSpectrum(ctl.settings)) SPECTRUM_FPS else 60
    when (style) {
        0 -> Vinyl(t, playing, Modifier.size(art), spin = spin && !AoiLook.reduceMotion, maxFps = fps)
        2 -> CircleCover(t, spin, fps, Modifier.size(art))
        3 -> Polaroid(t, art)
        4 -> PulseCover(t, d, Modifier.size(art), still = !motion)
        5 -> AuraCover(t, spin, fps, d, Modifier.size(art))
        else -> CoverArt(t, playing, Modifier.size(art))
    }
}

/** Ángulo que gira mientras suena (quieto con «Reducir movimiento»). Leerlo en `graphicsLayer`: así no recompone. */
@Composable
internal fun rememberSpin(playing: Boolean, degPerSec: Float, maxFps: Int = 60): State<Float> {
    val angle = remember { mutableFloatStateOf(0f) }
    val active = LocalUiActive.current
    LaunchedEffect(playing, AoiLook.reduceMotion, active, maxFps) {
        if (!playing || AoiLook.reduceMotion) return@LaunchedEffect
        var last = 0L
        // Los giros lentos se ven continuos con 30 cuadros por segundo
        animationLoop(minOf(if (degPerSec > 20f) 60 else 30, maxFps), active) { now ->
            angle.floatValue = (angle.floatValue + frameDelta(now, last) * degPerSec) % 360f
            last = now
        }
    }
    return angle
}

/** Portada recortada en un círculo simple que gira despacio mientras suena. */
@Composable
private fun CircleCover(t: Track, spinning: Boolean, maxFps: Int, modifier: Modifier) {
    val c = LocalAoi.current
    val angle = rememberSpin(spinning, 10f, maxFps)
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Artwork(
            t.artPath, t.albumKey,
            Modifier.fillMaxSize(0.9f).aoiShadow2(CircleShape, c.dark),
            CircleShape, sizePx = 900, iconSize = 80.dp, spin = angle,
        )
    }
}

/** Foto instantánea con el título escrito a mano. */
@Composable
private fun Polaroid(t: Track, art: Dp) {
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    val w = art * 0.86f
    val pad = w * 0.06f
    val shape = RoundedCornerShape(AoiRadius.xs)
    Column(
        Modifier.graphicsLayer { rotationZ = -2.5f }.width(w).aoiShadow2(shape, c.dark).clip(shape)
            .background(Color(0xFFFBFAF6)).padding(start = pad, end = pad, top = pad),
    ) {
        Artwork(t.artPath, t.albumKey, Modifier.fillMaxWidth().aspectRatio(1f), RectangleShape, sizePx = 800, iconSize = 64.dp)
        Box(Modifier.fillMaxWidth().height(art - pad - (w - pad * 2)), contentAlignment = Alignment.Center) {
            Text(
                t.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = AoiText.title.copy(fontFamily = fonts.script, color = Color(0xFF2C2B33), fontSize = (art.value / 16).coerceIn(16f, 30f).sp),
            )
        }
    }
}

/** Portada que late con los graves y lanza anillos. */
@Composable
private fun PulseCover(t: Track, d: SpectrumData, modifier: Modifier, still: Boolean = false) {
    val c = LocalAoi.current
    val still = still || AoiLook.reduceMotion
    val shape = RoundedCornerShape(AoiRadius.lg)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            if (d.frame < 0) return@Canvas
            val b = d.bass.coerceIn(0f, 1f)
            val base = 24.dp.toPx()
            for (k in 0 until 6) {
                val inflate = (k + 1) * 7.dp.toPx() * (0.35f + b * 1.8f)
                val a = 0.22f * (1f - k / 6f) * (0.25f + b * 1.4f)
                drawRoundRect(
                    lerpColor(c.primary, c.secondary, k / 5f).copy(alpha = a.coerceIn(0f, 1f)),
                    Offset(-inflate, -inflate), Size(size.width + inflate * 2, size.height + inflate * 2),
                    CornerRadius(base + inflate), style = Stroke(2.5.dp.toPx()),
                )
            }
        }
        Artwork(
            t.artPath, t.albumKey,
            Modifier.fillMaxSize().graphicsLayer {
                val k = if (still || d.frame < 0) 1f else 1f + d.bass.coerceIn(0f, 1f) * 0.07f
                scaleX = k; scaleY = k
            }.aoiShadow2(shape, c.dark),
            shape, sizePx = 900, iconSize = 80.dp,
        )
    }
}

/** Portada circular rodeada por un anillo de espectro. */
@Composable
private fun AuraCover(t: Track, playing: Boolean, maxFps: Int, d: SpectrumData, modifier: Modifier) {
    val c = LocalAoi.current
    val angle = rememberSpin(playing, 12f, maxFps)
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            if (d.frame < 0) return@Canvas
            drawSpectrumRing(d, size.minDimension * 0.39f, size.minDimension * 0.11f, c.primary, c.secondary, 3.dp.toPx())
        }
        Artwork(
            t.artPath, t.albumKey,
            Modifier.fillMaxSize(0.74f).aoiShadow2(CircleShape, c.dark),
            CircleShape, sizePx = 700, iconSize = 64.dp, spin = angle,
        )
    }
}

/** Halo de la plantilla Escenario: luz que respira con los graves y anillo de espectro grande. */
@Composable
private fun StageHalo(d: SpectrumData, art: Dp) {
    val c = LocalAoi.current
    val showRing = LocalController.current.settings.visualizerStyle != VisualizerStyles.NONE
    Canvas(Modifier.size(art)) {
        if (d.frame < 0) return@Canvas
        val center = Offset(size.width / 2, size.height / 2)
        val b = d.bass.coerceIn(0f, 1f)
        val r = size.minDimension * (0.95f + b * 0.35f)
        drawCircle(Brush.radialGradient(listOf(c.primary.copy(alpha = 0.30f + b * 0.35f), c.secondary.copy(alpha = 0.10f), Color.Transparent), center, r), r, center)
        if (showRing) drawSpectrumRing(d, size.minDimension * 0.62f, size.minDimension * 0.22f, c.primary, c.secondary, 4.dp.toPx())
    }
}

private fun DrawScope.drawSpectrumRing(d: SpectrumData, r0: Float, maxLen: Float, a: Color, b: Color, stroke: Float) {
    val cx = size.width / 2
    val cy = size.height / 2
    val n = d.bands * 2
    for (k in 0 until n) {
        val i = if (k < d.bands) k else n - 1 - k
        val ang = (k.toFloat() / n) * 2f * PI.toFloat() + d.time * 0.12f
        val len = 2f + d.shown[i] * maxLen
        drawLine(
            lerpColor(a, b, k.toFloat() / n),
            Offset(cx + cos(ang) * r0, cy + sin(ang) * r0), Offset(cx + cos(ang) * (r0 + len), cy + sin(ang) * (r0 + len)),
            strokeWidth = stroke, cap = StrokeCap.Round,
        )
    }
}

@Composable
internal fun Badge(text: String) {
    val c = LocalAoi.current
    // Etiqueta estática: contorno line, sin hover
    Text(
        text, style = AoiText.label.copy(color = c.inkMuted, fontSize = 12.sp),
        modifier = Modifier.clip(RoundedCornerShape(AoiRadius.xs)).border(1.dp, c.line, RoundedCornerShape(AoiRadius.xs)).padding(horizontal = AoiSpace.s2, vertical = 3.dp),
    )
}

// ───────────────────────── Selector de diseño ─────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesignPicker(tab: Int, onTab: (Int) -> Unit, onClose: () -> Unit, d: SpectrumData) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val s = ctl.settings
    val shape = RoundedCornerShape(AoiRadius.lg)
    Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose)) {
        Column(
            Modifier.align(Alignment.TopEnd).padding(top = 62.dp, end = 24.dp).width(620.dp)
                .aoiShadow2(shape, c.dark).glassSurface(shape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(AoiSpace.s4),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AoiTab("Plantilla", "テンプレート", tab == 0, { onTab(0) })
                AoiTab("Portada", "ジャケット", tab == 1, { onTab(1) })
                AoiTab("Visualizador", "スペクトル", tab == 2, { onTab(2) })
                Spacer(Modifier.weight(1f))
                IconBtn(Icons.Rounded.Close, onClose, size = 32.dp, iconSize = 18.dp, description = "Cerrar")
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
            Spacer(Modifier.height(AoiSpace.s3))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2), verticalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                when (tab) {
                    0 -> NowPlayingTemplates.all.forEachIndexed { i, info ->
                        DesignCard(info.name, info.desc, s.nowPlayingTemplate == i, 186.dp, { ctl.updateSettings { it.copy(nowPlayingTemplate = i) } }) {
                            Canvas(Modifier.fillMaxWidth().height(100.dp)) { drawTemplatePreview(i, c.primary, c.secondary, c.ink, c.surfaceRaised) }
                        }
                    }
                    1 -> CoverStyles.names.forEachIndexed { i, name ->
                        DesignCard(name, null, s.nowPlayingStyle == i, 186.dp, { ctl.updateSettings { it.copy(nowPlayingStyle = i) } }) {
                            Canvas(Modifier.fillMaxWidth().height(100.dp)) { drawCoverPreview(i, c.primary, c.secondary) }
                        }
                    }
                    else -> VisualizerStyles.names.forEachIndexed { i, name ->
                        DesignCard(name, null, s.visualizerStyle == i, 186.dp, { ctl.updateSettings { it.copy(visualizerStyle = i) } }) {
                            Box(Modifier.fillMaxWidth().height(64.dp).padding(6.dp), contentAlignment = Alignment.Center) {
                                if (i == VisualizerStyles.NONE) Text("Sin visualizador", style = AoiText.meta)
                                else SpectrumCanvas(i, d, Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
            if (tab == 1) {
                Spacer(Modifier.height(AoiSpace.s3))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Movimiento de la portada", style = AoiText.label)
                        Text("Giro del vinilo, del círculo y del aura, y el latido del pulso.", style = AoiText.caption)
                    }
                    Chip(if (s.coverMotion) "Activado" else "Detenido", s.coverMotion, { ctl.updateSettings { it.copy(coverMotion = !s.coverMotion) } })
                }
            }
            if (!ctl.isPlaying && tab == 2) {
                Spacer(Modifier.height(AoiSpace.s2))
                Text("Reproduce música para ver los visualizadores en movimiento.", style = AoiText.caption)
            }
        }
    }
}

@Composable
private fun DesignCard(title: String, desc: String?, selected: Boolean, width: Dp, onClick: () -> Unit, preview: @Composable () -> Unit) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(AoiRadius.md)
    Column(
        Modifier.width(width).clip(shape)
            .background(if (selected) c.surfaceRaised else Color.Transparent)
            .border(if (selected) 2.dp else 1.dp, if (selected) c.aoiInk else c.line, shape)
            .hoverable(src).stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick).handCursor()
            .padding(AoiSpace.s2),
    ) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.sm)).background(c.surfaceSunken)) { preview() }
        Spacer(Modifier.height(AoiSpace.s2))
        Text(title, style = AoiText.label.copy(color = if (selected) c.aoiInk else c.ink))
        if (desc != null) Text(desc, style = AoiText.caption, maxLines = 3)
    }
}

/** Esquema de cada plantilla para el selector. */
private fun DrawScope.drawTemplatePreview(i: Int, p: Color, s2: Color, ink: Color, raised: Color) {
    val w = size.width
    val h = size.height
    fun cover(x: Float, y: Float, side: Float, round: Float = side * 0.12f) =
        drawRoundRect(Brush.linearGradient(listOf(p, s2), Offset(x, y), Offset(x + side, y + side)), Offset(x, y), Size(side, side), CornerRadius(round))
    fun bar(x: Float, y: Float, bw: Float, a: Float = 0.35f) = drawRoundRect(ink.copy(alpha = a), Offset(x, y), Size(bw, 3f), CornerRadius(2f))
    when (i) {
        NowPlayingTemplates.IMMERSIVE -> {
            drawRect(Brush.linearGradient(listOf(p.copy(alpha = 0.85f), s2.copy(alpha = 0.85f)), Offset.Zero, Offset(w, h)))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, raised.copy(alpha = 0.85f)), 0f, h))
            cover(w / 2 - h * 0.3f, h * 0.1f, h * 0.6f)
            bar(w * 0.3f, h * 0.82f, w * 0.4f)
        }
        NowPlayingTemplates.POSTER -> {
            for (k in 0..2) drawRoundRect(p.copy(alpha = 0.16f), Offset(w * 0.06f, h * (0.12f + k * 0.27f)), Size(w * 0.88f, h * 0.2f), CornerRadius(3f))
            cover(w / 2 - h * 0.28f, h * 0.14f, h * 0.56f, 2f)
            bar(w * 0.32f, h * 0.82f, w * 0.36f)
        }
        NowPlayingTemplates.STAGE -> {
            drawRect(Color(0xFF14121E))
            val center = Offset(w / 2, h * 0.42f)
            drawCircle(Brush.radialGradient(listOf(p.copy(alpha = 0.6f), Color.Transparent), center, h * 0.55f), h * 0.55f, center)
            for (k in 0 until 40) {
                val a = k / 40f * 2f * PI.toFloat()
                val len = h * (0.04f + 0.08f * ((k * 7) % 5) / 4f)
                val r0 = h * 0.27f
                drawLine(lerpColor(p, s2, k / 40f), Offset(center.x + cos(a) * r0, center.y + sin(a) * r0), Offset(center.x + cos(a) * (r0 + len), center.y + sin(a) * (r0 + len)), 2f)
            }
            cover(center.x - h * 0.17f, center.y - h * 0.17f, h * 0.34f)
            drawRoundRect(Color.White.copy(alpha = 0.5f), Offset(w * 0.34f, h * 0.86f), Size(w * 0.32f, 3f), CornerRadius(2f))
        }
        NowPlayingTemplates.MINIMAL -> {
            cover(w / 2 - h * 0.2f, h * 0.16f, h * 0.4f)
            bar(w * 0.38f, h * 0.66f, w * 0.24f, 0.5f)
            bar(w * 0.42f, h * 0.74f, w * 0.16f)
        }
        else -> {
            drawRect(Brush.linearGradient(listOf(p.copy(alpha = 0.28f), s2.copy(alpha = 0.22f)), Offset.Zero, Offset(w, h)))
            cover(w / 2 - h * 0.25f, h * 0.08f, h * 0.5f)
            bar(w * 0.36f, h * 0.64f, w * 0.28f, 0.5f)
            val n = 22
            val gap = w * 0.8f / n
            for (k in 0 until n) {
                val bh = h * (0.04f + 0.1f * ((k * 5) % 7) / 6f)
                drawRoundRect(lerpColor(s2, p, 0.5f), Offset(w * 0.1f + k * gap, h * 0.86f - bh), Size(gap * 0.6f, bh), CornerRadius(2f))
            }
        }
    }
}

/** Miniatura de cada estilo de portada. */
private fun DrawScope.drawCoverPreview(i: Int, p: Color, s2: Color) {
    val center = Offset(size.width / 2, size.height / 2)
    val side = size.height * 0.74f
    val art = Brush.linearGradient(listOf(p, s2), Offset(center.x - side / 2, center.y - side / 2), Offset(center.x + side / 2, center.y + side / 2))
    when (i) {
        0 -> {
            drawCircle(Color(0xFF111118), side / 2, center)
            var r = side / 2 * 0.95f
            while (r > side * 0.2f) { drawCircle(Color.White.copy(alpha = 0.07f), r, center, style = Stroke(1f)); r -= 3f }
            drawCircle(art, side * 0.19f, center)
            val pivot = Offset(center.x + side * 0.55f, center.y - side * 0.48f)
            drawLine(Color(0xFFCFD6E6), pivot, Offset(center.x + side * 0.30f, center.y + side * 0.24f), 3f, StrokeCap.Round)
        }
        2 -> drawCircle(art, side / 2, center)
        3 -> rotate(-4f, center) {
            val w = side * 0.86f
            drawRoundRect(Color(0xFFFBFAF6), Offset(center.x - w / 2, center.y - side / 2), Size(w, side), CornerRadius(3f))
            drawRect(art, Offset(center.x - w / 2 + w * 0.07f, center.y - side / 2 + w * 0.07f), Size(w * 0.86f, w * 0.86f))
            drawRoundRect(Color(0xFF2C2B33).copy(alpha = 0.6f), Offset(center.x - w * 0.25f, center.y + side * 0.36f), Size(w * 0.5f, 2.5f), CornerRadius(1f))
        }
        4 -> {
            for (k in 3 downTo 1) {
                val inf = k * 6f
                drawRoundRect(p.copy(alpha = 0.25f / k), Offset(center.x - side / 2 - inf, center.y - side / 2 - inf), Size(side + inf * 2, side + inf * 2), CornerRadius(10f + inf), style = Stroke(2f))
            }
            drawRoundRect(art, Offset(center.x - side / 2, center.y - side / 2), Size(side, side), CornerRadius(10f))
        }
        5 -> {
            for (k in 0 until 48) {
                val a = k / 48f * 2f * PI.toFloat()
                val len = side * (0.06f + 0.1f * ((k * 7) % 5) / 4f)
                val r0 = side * 0.42f
                drawLine(lerpColor(p, s2, k / 48f), Offset(center.x + cos(a) * r0, center.y + sin(a) * r0), Offset(center.x + cos(a) * (r0 + len), center.y + sin(a) * (r0 + len)), 2.5f, StrokeCap.Round)
            }
            drawCircle(art, side * 0.36f, center)
        }
        else -> drawRoundRect(art, Offset(center.x - side / 2, center.y - side / 2), Size(side, side), CornerRadius(10f))
    }
}
