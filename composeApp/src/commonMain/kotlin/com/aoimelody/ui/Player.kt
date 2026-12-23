package com.aoimelody.ui

import androidx.compose.material.icons.rounded.SportsEsports
import com.aoimelody.ui.components.rememberUiPosition
import com.aoimelody.ui.components.MarqueeText
import com.aoimelody.ui.theme.AoiLook
import androidx.compose.ui.graphics.RectangleShape

import com.aoimelody.ui.components.glassSurface

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.DialogState
import com.aoimelody.core.LyricsState
import com.aoimelody.core.RightPanel
import com.aoimelody.core.Screen
import com.aoimelody.core.WindowChrome
import com.aoimelody.core.formatTime
import com.aoimelody.model.RepeatMode as Rep
import com.aoimelody.model.Track
import com.aoimelody.ui.components.AoiSlider
import com.aoimelody.ui.components.Artwork
import com.aoimelody.ui.components.Chip
import com.aoimelody.ui.components.HeartButton
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.MiniSpectrum
import com.aoimelody.ui.components.SpectrumVisualizer
import com.aoimelody.ui.components.Stars
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.AoiTab
import com.aoimelody.ui.components.EmptyState
import com.aoimelody.ui.components.hasJapanese
import com.aoimelody.ui.components.trackTitleStyle
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.components.rememberArtwork
import com.aoimelody.ui.theme.AoiMotion
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiRatio
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.aoiShadow2
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.LocalAoiFonts
import kotlin.math.min

@Composable
fun PlayButton(size: Dp = 46.dp) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    Box(
        Modifier.size(size)
            .clip(CircleShape).background(c.aoi)
            .hoverable(src).stateLayer(src)
            .clickable(interactionSource = src, indication = null) { ctl.togglePlay() }.handCursor(),
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (ctl.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (ctl.isPlaying) "Pausa" else "Reproducir", tint = c.onAoi, modifier = Modifier.size(size * 0.55f))
    }
}

@Composable
fun TransportControls(big: Boolean = false) {
    val ctl = LocalController.current
    val s = ctl.settings
    val sz = if (big) 48.dp else 40.dp
    val isz = if (big) 28.dp else 22.dp
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (big) AoiSpace.s4 else AoiSpace.s2)) {
        IconBtn(Icons.Rounded.Shuffle, { ctl.toggleShuffle() }, active = s.shuffle, size = sz, iconSize = isz * 0.85f, description = "Aleatorio")
        IconBtn(Icons.Rounded.SkipPrevious, { ctl.previous() }, size = sz, iconSize = isz, description = "Anterior")
        PlayButton(if (big) 68.dp else 44.dp)
        IconBtn(Icons.Rounded.SkipNext, { ctl.next() }, size = sz, iconSize = isz, description = "Siguiente")
        IconBtn(
            if (s.repeat == Rep.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            { ctl.cycleRepeat() }, active = s.repeat != Rep.OFF, size = sz, iconSize = isz * 0.85f, description = "Repetir",
        )
        PlaybackSpeedControl()
    }
}

internal val playbackRates = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

@Composable
fun PlaybackSpeedControl() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val selectedRate = ctl.settings.playbackRate
    var expanded by remember { mutableStateOf(false) }
    Box {
        GhostButton(
            text = playbackRateLabel(selectedRate),
            onClick = { expanded = true },
            icon = Icons.Rounded.Speed,
            small = true,
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            playbackRates.forEach { rate ->
                DropdownMenuItem(
                    text = {
                        Text(
                            if (rate == 1f) "${playbackRateLabel(rate)} · Normal" else playbackRateLabel(rate),
                            fontSize = 13.sp,
                        )
                    },
                    leadingIcon = {
                        if (rate == selectedRate) Icon(Icons.Rounded.Check, null, tint = c.aoiInk, modifier = Modifier.size(18.dp))
                    },
                    onClick = {
                        ctl.setPlaybackRate(rate)
                        expanded = false
                    },
                )
            }
        }
    }
}

internal fun playbackRateLabel(rate: Float): String =
    if (rate % 1f == 0f) "${rate.toInt()}.0×" else "${rate}×"

@Composable
fun SeekRow(modifier: Modifier = Modifier) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    val dur = ctl.durationMs
    val position by rememberUiPosition()
    val timeStyle = TextStyle(fontFamily = fonts.sans, fontSize = 12.sp, color = c.inkMuted, fontFeatureSettings = "tnum")
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(formatTime(position), style = timeStyle, modifier = Modifier.width(48.dp))
        AoiSlider(
            value = if (dur > 0) position.toFloat() / dur else 0f,
            live = false,
            modifier = Modifier.weight(1f),
        ) { v -> if (dur > 0) ctl.seek((v * dur).toLong()) }
        Text(formatTime(dur), style = timeStyle, modifier = Modifier.width(48.dp).padding(start = 8.dp))
    }
}

/**
 * Barra de reproducción de escritorio: base flotante (`surface-raised`, `line`, `radius-lg`, `shadow-2`)
 * con tres zonas en proporción 1 : 1,618 : 1 (pista actual · transporte con progreso · volumen y cola).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerBar() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val t = ctl.current
    val floating = AoiLook.floatingBar
    val shape = if (floating) RoundedCornerShape(AoiRadius.lg) else RectangleShape
    Box(
        Modifier.fillMaxWidth()
            .then(if (floating) Modifier.padding(start = AoiSpace.s3, end = AoiSpace.s3, bottom = AoiSpace.s3) else Modifier)
            .height(88.dp)
            .then(if (floating) Modifier.aoiShadow2(shape, c.dark) else Modifier)
            .glassSurface(shape)
            // Pulsar en una zona libre de la barra abre «Reproduciendo»
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (t != null) ctl.ui.nowPlayingOpen = true },
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = AoiSpace.s4, vertical = AoiSpace.s3), verticalAlignment = Alignment.CenterVertically) {
            // Pista actual
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                if (t != null) {
                    val src = remember { MutableInteractionSource() }
                    val hovered by src.collectIsHoveredAsState()
                    // Mismo sistema de esquinas que el resto (radius-sm, continuo y escalable)
                    Box(
                        Modifier.size(56.dp)
                            .hoverable(src).clickable(interactionSource = src, indication = null) { ctl.ui.nowPlayingOpen = true }.handCursor(),
                    ) {
                        Artwork(t.artPath, t.albumKey, Modifier.fillMaxSize(), RoundedCornerShape(AoiRadius.sm), sizePx = 160)
                        if (hovered) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(AoiRadius.sm)).background(c.night.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.OpenInFull, "Abrir reproducción", tint = c.paper, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.width(AoiSpace.s3))
                    Column(Modifier.weight(1f, fill = false).widthIn(max = 260.dp)) {
                        MarqueeText(t.title, trackTitleStyle(t.title))
                        Text(
                            t.artistName, style = AoiText.meta, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { ctl.ui.go(Screen.ArtistDetail(t.artistName)) }.handCursor(),
                        )
                    }
                    Spacer(Modifier.width(AoiSpace.s1))
                    HeartButton(t.id, 36.dp)
                } else {
                    Artwork(null, "vacio", Modifier.size(56.dp), RoundedCornerShape(AoiRadius.sm), iconSize = 22.dp)
                    Spacer(Modifier.width(AoiSpace.s3))
                    Column {
                        Text("Nada sonando", style = AoiText.bodyStrong)
                        Text("Elige una canción para empezar.", style = AoiText.meta)
                    }
                }
            }
            // Transporte con progreso (zona mayor, φ)
            Column(Modifier.weight(AoiRatio.phi).padding(horizontal = AoiSpace.s3), horizontalAlignment = Alignment.CenterHorizontally) {
                TransportControls()
                SeekRow(Modifier.fillMaxWidth().widthIn(max = 640.dp))
            }
            // Volumen, cola y extras
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                if (ctl.settings.showVisualizerInBar) {
                    MiniSpectrum(
                        ctl.isPlaying,
                        Modifier.width(44.dp).height(24.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { ctl.ui.nowPlayingOpen = true }
                            .handCursor(),
                    )
                    Spacer(Modifier.width(AoiSpace.s1))
                }
                IconBtn(Icons.Rounded.Lyrics, { ctl.ui.togglePanel(RightPanel.Lyrics); ctl.noteLyricsViewed() }, active = ctl.ui.rightPanel == RightPanel.Lyrics, size = 36.dp, iconSize = 20.dp, description = "Letra (Ctrl+L)")
                IconBtn(Icons.AutoMirrored.Rounded.QueueMusic, { ctl.ui.togglePanel(RightPanel.Queue) }, active = ctl.ui.rightPanel == RightPanel.Queue, size = 36.dp, iconSize = 20.dp, description = "Cola (Ctrl+Q)")
                IconBtn(Icons.Rounded.Equalizer, { ctl.ui.eqOpen = true }, active = ctl.settings.eqEnabled, size = 36.dp, iconSize = 20.dp, description = "Ecualizador (Ctrl+E)")
                IconBtn(Icons.Rounded.Bedtime, { ctl.ui.dialog = DialogState.SleepTimer }, active = ctl.sleepAt != null || ctl.sleepAfterTrack, size = 36.dp, iconSize = 20.dp, description = "Temporizador")
                val vol = ctl.settings.volume
                IconBtn(
                    when {
                        ctl.muted || vol == 0f -> Icons.AutoMirrored.Rounded.VolumeOff
                        vol < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                        else -> Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    { ctl.toggleMute() }, size = 36.dp, iconSize = 20.dp, description = if (ctl.muted) "Activar sonido" else "Silenciar",
                )
                AoiSlider(if (ctl.muted) 0f else vol, Modifier.width(72.dp)) { ctl.setVolume(it) }
                Spacer(Modifier.width(AoiSpace.s1))
                IconBtn(Icons.Rounded.PictureInPictureAlt, { ctl.miniMode = true; ctl.noteMiniUsed() }, size = 36.dp, iconSize = 20.dp, description = "Mini reproductor (Ctrl+M)")
                if (!AoiLook.narrow) IconBtn(Icons.Rounded.SportsEsports, { ctl.startGaming() }, size = 36.dp, iconSize = 20.dp, description = "Modo Gaming (Ctrl+G)")
                IconBtn(Icons.Rounded.OpenInFull, { ctl.ui.nowPlayingOpen = true }, size = 36.dp, iconSize = 20.dp, description = "Pantalla completa (F11)")
            }
        }
    }
}

@Composable
fun CoverArt(t: Track, playing: Boolean, modifier: Modifier) {
    val c = LocalAoi.current
    // Sin animaciones decorativas: carátula quieta con shadow-2
    Box(modifier) {
        Artwork(
            t.artPath, t.albumKey,
            Modifier.fillMaxSize().aoiShadow2(RoundedCornerShape(AoiRadius.lg), c.dark),
            RoundedCornerShape(AoiRadius.lg), sizePx = 900, iconSize = 80.dp,
        )
    }
}

@Composable
fun Vinyl(t: Track, playing: Boolean, modifier: Modifier, spin: Boolean = playing, maxFps: Int = 60) {
    val c = LocalAoi.current
    // Los surcos son iguales en cualquier ángulo: basta con girar la etiqueta
    val angle = rememberSpin(spin, 45f, maxFps)
    val arm by animateFloatAsState(if (playing) 24f else 0f, tween(700, easing = FastOutSlowInEasing))
    Box(modifier.aspectRatio(1f)) {
        Box(Modifier.fillMaxSize().padding(10.dp).aoiShadow2(CircleShape, c.dark))
        Box(
            Modifier.fillMaxSize().padding(10.dp).drawBehind {
                val r = size.minDimension / 2
                val center = Offset(size.width / 2, size.height / 2)
                drawCircle(Brush.radialGradient(listOf(Color(0xFF1C1C24), Color(0xFF09090D)), center, r), r, center)
                var gr = r * 0.97f
                var i = 0
                while (gr > r * 0.4f) {
                    drawCircle(Color.White.copy(alpha = if (i % 3 == 0) 0.06f else 0.025f), gr, center, style = Stroke(1f))
                    gr -= r * 0.018f
                    i++
                }
                drawCircle(c.aoiInk, r * 0.395f, center, style = Stroke(2f))
            },
            contentAlignment = Alignment.Center,
        ) {
            Artwork(t.artPath, t.albumKey, Modifier.fillMaxSize(0.38f), CircleShape, sizePx = 400, iconSize = 40.dp, spin = angle)
            Box(Modifier.size(14.dp).clip(CircleShape).background(c.bg))
        }
        // Brazo
        Canvas(Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.97f, size.height * 0.04f)
            rotate(arm, pivot) {
                drawCircle(c.text2, size.width * 0.035f, pivot)
                drawLine(Color(0xFFCFD6E6), pivot, Offset(size.width * 0.83f, size.height * 0.62f), size.width * 0.014f, StrokeCap.Round)
                drawLine(Color(0xFFCFD6E6), Offset(size.width * 0.83f, size.height * 0.62f), Offset(size.width * 0.74f, size.height * 0.72f), size.width * 0.014f, StrokeCap.Round)
                drawCircle(c.aoi, size.width * 0.022f, Offset(size.width * 0.74f, size.height * 0.72f))
            }
        }
    }
}
