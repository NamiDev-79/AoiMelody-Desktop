package com.aoimelody.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.AppController
import com.aoimelody.core.EqPresets
import com.aoimelody.core.Lrc
import com.aoimelody.core.LyricsState
import com.aoimelody.core.formatTime
import com.aoimelody.core.nowMs
import com.aoimelody.model.RepeatMode
import com.aoimelody.ui.components.AoiSlider
import com.aoimelody.ui.components.Artwork
import com.aoimelody.ui.components.Chip
import com.aoimelody.ui.components.HeartButton
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.rememberQuiet
import com.aoimelody.ui.components.rememberUiPosition
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.components.trackTitleStyle
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import kotlinx.coroutines.delay

// ═══════════════════════════════════════════════════════════════════════════
//  Modo Gaming: una barra mínima encima del juego que se abre al pasar el ratón.
//  Sin sombras, giros, espectro ni mascota: solo se redibuja una vez por segundo, por la barra de progreso.
// ═══════════════════════════════════════════════════════════════════════════

/** Tamaños de la ventana del modo Gaming: en reposo, con los controles y con un panel abierto. */
object GamingSize {
    val Bar = DpSize(232.dp, 40.dp)
    val Controls = DpSize(336.dp, 168.dp)
    val Panel = DpSize(336.dp, 366.dp)
    val ShortPanel = DpSize(336.dp, 288.dp)
}

private enum class GamingPanel(val size: DpSize) {
    LYRICS(GamingSize.Panel), QUEUE(GamingSize.Panel), EQ(GamingSize.Panel), SLEEP(GamingSize.ShortPanel), SPEED(GamingSize.ShortPanel)
}

/** [onSize] avisa del tamaño que necesita la ventana; [onOpen] vuelve a la app y [onClose] sale del modo. */
@Composable
fun GamingPlayer(
    ctl: AppController,
    dragArea: @Composable (Modifier, @Composable () -> Unit) -> Unit,
    onSize: (DpSize) -> Unit,
    onOpen: () -> Unit,
    onClose: () -> Unit,
) = AoiProviders(ctl, scale = 1f) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    var open by remember { mutableStateOf(false) }
    var pinned by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf<GamingPanel?>(null) }
    LaunchedEffect(hovered, pinned) {
        if (hovered || pinned) { open = true; return@LaunchedEffect }
        delay(500)
        open = false
        panel = null
    }
    val size = if (!open) GamingSize.Bar else panel?.size ?: GamingSize.Controls
    LaunchedEffect(size) { onSize(size) }
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier.fillMaxSize().alpha(if (hovered) 1f else ctl.settings.gamingOpacity).clip(shape)
            // Sin transparencia propia: detrás está el juego, no el fondo de la app
            .background(c.surfaceRaised.compositeOver(c.surface.copy(alpha = 1f))).border(1.dp, c.lineStrong, shape).hoverable(src),
    ) {
        dragArea(Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize()) }
        if (!open) GamingBar(ctl)
        else Column(Modifier.fillMaxSize().padding(10.dp)) {
            GamingControls(ctl, pinned, panel, { pinned = !pinned }, { panel = if (panel == it) null else it }, onOpen, onClose)
            if (panel != null) {
                Box(Modifier.padding(vertical = 8.dp).fillMaxWidth().height(1.dp).background(c.line))
                when (panel) {
                    GamingPanel.LYRICS -> GamingLyrics(ctl)
                    GamingPanel.QUEUE -> GamingQueue(ctl)
                    GamingPanel.EQ -> GamingEq(ctl)
                    GamingPanel.SLEEP -> GamingSleep(ctl)
                    GamingPanel.SPEED -> GamingSpeed(ctl)
                    null -> {}
                }
            }
        }
    }
}

@Composable
private fun GamingBar(ctl: AppController) {
    val c = LocalAoi.current
    val t = ctl.current
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize().padding(start = 5.dp, end = 10.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Artwork(t?.artPath, t?.albumKey ?: "x", Modifier.size(28.dp), RoundedCornerShape(7.dp), sizePx = 64, iconSize = 14.dp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(t?.title ?: "AoiMelody", style = trackTitleStyle(t?.title ?: "").copy(fontSize = 12.sp, lineHeight = 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (t == null) "Nada sonando" else if (ctl.isPlaying) t.artistName else "En pausa",
                    style = AoiText.caption.copy(fontSize = 10.sp, lineHeight = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val position = rememberUiPosition(1000)
        Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp)) {
            val d = ctl.durationMs
            if (d > 0) drawRect(c.aoi, size = Size(size.width * (position.value.toFloat() / d).coerceIn(0f, 1f), size.height))
        }
    }
}

@Composable
private fun GamingControls(
    ctl: AppController, pinned: Boolean, panel: GamingPanel?, onPin: () -> Unit, onPanel: (GamingPanel) -> Unit, onOpen: () -> Unit, onClose: () -> Unit,
) {
    val c = LocalAoi.current
    val t = ctl.current
    val s = ctl.settings
    val has = t != null
    Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
        Artwork(t?.artPath, t?.albumKey ?: "x", Modifier.size(36.dp), RoundedCornerShape(7.dp), sizePx = 80, iconSize = 16.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(t?.title ?: "AoiMelody", style = trackTitleStyle(t?.title ?: "").copy(fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(t?.artistName ?: "Nada sonando", style = AoiText.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (t != null) HeartButton(t.id, 28.dp)
        IconBtn(Icons.Rounded.OpenInFull, onOpen, size = 26.dp, iconSize = 14.dp, description = "Abrir AoiMelody")
        IconBtn(Icons.Rounded.Close, onClose, size = 26.dp, iconSize = 16.dp, description = "Salir del modo Gaming")
    }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp).height(40.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        IconBtn(Icons.Rounded.Shuffle, { ctl.toggleShuffle() }, active = s.shuffle, size = 30.dp, iconSize = 17.dp, description = "Aleatorio")
        IconBtn(Icons.Rounded.SkipPrevious, { ctl.previous() }, enabled = has, size = 32.dp, iconSize = 22.dp, description = "Anterior")
        PlayButton(36.dp)
        IconBtn(Icons.Rounded.SkipNext, { ctl.next() }, enabled = has, size = 32.dp, iconSize = 22.dp, description = "Siguiente")
        IconBtn(
            if (s.repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, { ctl.cycleRepeat() },
            active = s.repeat != RepeatMode.OFF, size = 30.dp, iconSize = 17.dp, description = "Repetir",
        )
        MiniVolume()
    }
    Row(Modifier.fillMaxWidth().padding(top = 2.dp).height(28.dp), verticalAlignment = Alignment.CenterVertically) {
        val position by rememberUiPosition(1000)
        val d = ctl.durationMs
        val time = AoiText.caption.copy(fontSize = 10.sp, fontFeatureSettings = "tnum")
        Text(formatTime(position), style = time)
        Spacer(Modifier.width(8.dp))
        AoiSlider(if (d > 0) (position.toFloat() / d).coerceIn(0f, 1f) else 0f, Modifier.weight(1f), live = false, trackHeight = 3.dp) { if (d > 0) ctl.seek((it * d).toLong()) }
        Spacer(Modifier.width(8.dp))
        Text(formatTime(d), style = time)
    }
    Row(Modifier.fillMaxWidth().padding(top = 2.dp).height(32.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        @Composable
        fun tab(p: GamingPanel, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean = false) =
            IconBtn(icon, { onPanel(p) }, Modifier.clip(RoundedCornerShape(8.dp)).background(if (panel == p) c.aoi.copy(alpha = 0.22f) else c.surfaceSunken), active = panel == p || on, size = 32.dp, iconSize = 18.dp, description = label)
        tab(GamingPanel.LYRICS, Icons.Rounded.Lyrics, "Letra")
        tab(GamingPanel.QUEUE, Icons.AutoMirrored.Rounded.QueueMusic, "Cola")
        tab(GamingPanel.EQ, Icons.Rounded.Equalizer, "Ecualizador", s.eqEnabled)
        tab(GamingPanel.SLEEP, Icons.Rounded.Bedtime, "Temporizador", ctl.sleepAt != null || ctl.sleepAfterTrack)
        tab(GamingPanel.SPEED, Icons.Rounded.Speed, "Velocidad", s.playbackRate != 1f)
        IconBtn(Icons.Rounded.PushPin, onPin, active = pinned, size = 32.dp, iconSize = 17.dp, description = if (pinned) "Dejar que se cierre sola" else "Dejar abierta")
    }
}

/** La línea que suena y las de alrededor. Cambia de golpe, sin desplazamiento animado. */
@Composable
private fun GamingLyrics(ctl: AppController) {
    val c = LocalAoi.current
    LaunchedEffect(ctl.current?.id) { ctl.noteLyricsViewed() }
    when (val l = ctl.lyrics) {
        is LyricsState.Synced -> {
            val now by rememberQuiet(l) { Lrc.currentIndex(l.lines, ctl.positionMs + 250) }
            val from = (now - 2).coerceIn(0, (l.lines.size - 7).coerceAtLeast(0))
            Column(Modifier.fillMaxSize(), Arrangement.SpaceEvenly) {
                for (i in from until minOf(from + 7, l.lines.size)) {
                    val text = l.lines[i].text.ifBlank { "♪" }
                    Text(
                        text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = trackTitleStyle(text).copy(fontSize = if (i == now) 14.sp else 12.sp, color = if (i == now) c.aoiInk else c.inkMuted),
                        modifier = Modifier.fillMaxWidth().clickable(remember { MutableInteractionSource() }, null) { ctl.seek(l.lines[i].timeMs) }.handCursor(),
                    )
                }
            }
        }
        is LyricsState.Plain -> Text(l.text, style = AoiText.meta.copy(color = c.ink), modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()))
        LyricsState.Loading -> Text("Buscando la letra…", style = AoiText.meta)
        else -> Text(if (ctl.current == null) "Nada sonando" else "Sin letra para esta canción", style = AoiText.meta)
    }
}

@Composable
private fun GamingQueue(ctl: AppController) {
    val c = LocalAoi.current
    if (ctl.queue.isEmpty()) { Text("La cola está vacía", style = AoiText.meta); return }
    val list = rememberLazyListState((ctl.queueIndex - 1).coerceAtLeast(0))
    LazyColumn(Modifier.fillMaxSize(), list) {
        items(ctl.queue.size) { i ->
            val t = ctl.trackById[ctl.queue.getOrNull(i)] ?: return@items
            val now = i == ctl.queueIndex
            Row(
                Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(7.dp)).background(if (now) c.aoi.copy(alpha = 0.18f) else androidx.compose.ui.graphics.Color.Transparent)
                    .stateLayer().clickable { ctl.playQueueIndex(i) }.handCursor().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t.title, style = trackTitleStyle(t.title).copy(fontSize = 12.sp, color = if (now) c.aoiInk else c.ink), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1.4f))
                Spacer(Modifier.width(8.dp))
                Text(t.artistName, style = AoiText.caption, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Las diez bandas en un solo dibujo (se arrastra por encima) y los preajustes debajo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GamingEq(ctl: AppController) {
    val c = LocalAoi.current
    val s = ctl.settings
    Column(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxWidth().weight(1f).semantics { contentDescription = "Bandas del ecualizador" }.pointerInput(Unit) {
                fun set(p: Offset) {
                    val band = (p.x / size.width * 10).toInt().coerceIn(0, 9)
                    ctl.setEqBand(band, ((0.5f - p.y / size.height) * 24f).let { if (kotlin.math.abs(it) < 0.8f) 0f else it })
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    set(down.position)
                    drag(down.id) { it.consume(); set(it.position) }
                }
            },
        ) {
            val w = size.width / 10
            val mid = size.height / 2
            drawLine(c.line, Offset(0f, mid), Offset(size.width, mid), 1.dp.toPx())
            val color = if (s.eqEnabled) c.aoi else c.inkMuted.copy(alpha = 0.5f)
            for (i in 0 until 10) {
                val x = w * (i + 0.5f)
                val y = mid - (s.eqGains.getOrElse(i) { 0f } / 12f).coerceIn(-1f, 1f) * (mid - 6.dp.toPx())
                drawLine(c.line, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
                drawLine(color, Offset(x, mid), Offset(x, y), 4.dp.toPx())
                drawCircle(color, 5.dp.toPx(), Offset(x, y))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            EqPresets.bands.forEach { Text(it, style = AoiText.caption.copy(fontSize = 9.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center), maxLines = 1, modifier = Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp), Arrangement.spacedBy(5.dp)) {
            SmallChip(if (s.eqEnabled) "Activado" else "Desactivado", s.eqEnabled) { ctl.setEqEnabled(!s.eqEnabled) }
            EqPresets.presets.forEach { (name, _) -> SmallChip(name, s.eqEnabled && s.eqPreset == name) { ctl.applyEqPreset(name) } }
        }
    }
}

@Composable
private fun SmallChip(text: String, on: Boolean, onClick: () -> Unit) {
    val c = LocalAoi.current
    val shape = RoundedCornerShape(8.dp)
    Text(
        text, style = AoiText.caption.copy(fontSize = 11.sp, lineHeight = 14.sp, color = if (on) c.onAoi else c.ink), maxLines = 1,
        modifier = Modifier.clip(shape).background(if (on) c.aoi else c.surfaceSunken).stateLayer().clickable(onClick = onClick).handCursor().padding(horizontal = 9.dp, vertical = 5.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GamingSleep(ctl: AppController) {
    val at = ctl.sleepAt
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(8.dp)) {
        listOf(5, 15, 30, 45, 60, 90).forEach { m -> Chip("$m min", false, { ctl.setSleepTimer(m) }) }
        Chip("Al terminar la canción", ctl.sleepAfterTrack, { ctl.sleepAtEndOfTrack() })
        if (at != null || ctl.sleepAfterTrack) Chip("Desactivar", false, { ctl.setSleepTimer(null) })
        if (at != null) {
            // Se actualiza con el segundero de la canción
            rememberUiPosition(1000).value
            Text("Se pausará en ${((at - nowMs()) / 60_000).coerceAtLeast(0) + 1} min", style = AoiText.meta, modifier = Modifier.fillMaxWidth())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GamingSpeed(ctl: AppController) {
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(8.dp)) {
        playbackRates.forEach { r -> Chip(if (r == 1f) "Normal" else playbackRateLabel(r), ctl.settings.playbackRate == r, { ctl.setPlaybackRate(r) }) }
    }
}
