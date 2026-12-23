package com.aoimelody.ui

import androidx.compose.material.icons.rounded.Pets
import com.aoimelody.ui.components.PixelArtBadge
import com.aoimelody.ui.components.PixelImage
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import com.aoimelody.ui.components.AoiSlider
import kotlin.math.roundToInt
import com.aoimelody.ui.components.PetSlot
import com.aoimelody.ui.components.PetSize

import com.aoimelody.ui.components.PlaylistIcons

import com.aoimelody.ui.components.PlaylistCover

import com.aoimelody.ui.components.glassSurface

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.AppController
import com.aoimelody.core.DialogState
import com.aoimelody.core.ImageSearchSource
import com.aoimelody.core.EqPresets
import com.aoimelody.core.Pets
import com.aoimelody.core.Screen
import com.aoimelody.core.formatSize
import com.aoimelody.core.formatTime
import com.aoimelody.core.localDateTime
import com.aoimelody.core.nowMs
import com.aoimelody.ui.components.AoiIsotipo
import com.aoimelody.ui.components.AoiSwitch
import com.aoimelody.ui.components.AoiTextField
import com.aoimelody.ui.components.AoiWordmark
import com.aoimelody.ui.components.Artwork
import com.aoimelody.ui.components.Chip
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.GradientButton
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.MiniSpectrum
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.aoiShadow2
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.components.cleanCopy
import com.aoimelody.ui.components.trackTitleStyle
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.LocalAoiFonts
import com.aoimelody.ui.theme.Themes

@Composable
fun Modal(onDismiss: () -> Unit, width: Dp = 440.dp, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalAoi.current
    val shape = RoundedCornerShape(AoiRadius.lg)
    Box(
        Modifier.fillMaxSize().background(c.night.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .padding(AoiSpace.s4),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = width).fillMaxWidth()
                .aoiShadow2(shape, c.dark)
                // Base opaca: con el vidrio muy transparente se leería lo de detrás
                .background(c.surfaceBase, shape)
                .glassSurface(shape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                // Si la ventana es más baja que el diálogo, se desplaza en vez de cortarse
                .verticalScroll(rememberScrollState())
                .padding(AoiSpace.s5),
            content = content,
        )
    }
}

@Composable
internal fun ModalTitle(title: String, jp: String) {
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    @Suppress("UNUSED_VARIABLE") val unused = fonts to c
    Row(verticalAlignment = Alignment.Bottom) {
        Text(title, style = AoiText.title)
        Spacer(Modifier.width(AoiSpace.s2))
        if (com.aoimelody.ui.theme.AoiLook.showJapanese) Text(jp, style = AoiText.jaCaption, modifier = Modifier.padding(bottom = 3.dp))
    }
    Spacer(Modifier.height(AoiSpace.s4))
}


@Composable
fun DialogHost() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val d = ctl.ui.dialog ?: return
    val close = { ctl.ui.dialog = null }
    when (d) {
        is DialogState.NewPlaylist, is DialogState.RenamePlaylist -> {
            val existing = (d as? DialogState.RenamePlaylist)?.let { r -> ctl.playlists.firstOrNull { it.id == r.id } }
            var name by remember { mutableStateOf(existing?.name ?: "") }
            var coverPath by remember { mutableStateOf(existing?.coverPath ?: "") }
            var coverIcon by remember { mutableStateOf(existing?.coverIcon ?: "") }
            // El emoji ya no se elige (el sistema no usa emojis): se conserva el valor guardado.
            val emoji = existing?.emoji ?: ""
            val preview = existing ?: remember { com.aoimelody.model.Playlist("nueva-" + (0..99999).random(), "") }
            val previewTracks = existing?.trackIds?.mapNotNull { ctl.trackById[it] } ?: emptyList()
            Modal(close) {
                ModalTitle(if (existing == null) "Nueva playlist" else "Editar playlist", "プレイリスト")
                Row(verticalAlignment = Alignment.Top) {
                    PlaylistCover(preview, previewTracks, Modifier.size(132.dp), coverPath = coverPath, coverIcon = coverIcon, iconSize = 40.dp)
                    Spacer(Modifier.width(AoiSpace.s4))
                    Column(Modifier.weight(1f)) {
                        AoiTextField(name, { name = it }, "Nombre de la playlist", Modifier.fillMaxWidth())
                        Spacer(Modifier.height(AoiSpace.s3))
                        Text("Portada", style = AoiText.overline)
                        Spacer(Modifier.height(AoiSpace.s2))
                        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                            Chip("Automática", coverPath.isBlank() && coverIcon.isBlank(), { coverPath = ""; coverIcon = "" })
                            Chip("Imagen…", coverPath.isNotBlank(), {
                                ctl.platform.pickArtworkFile()?.let { coverPath = it; coverIcon = "" }
                            })
                            Chip("Icono", coverPath.isBlank() && coverIcon.isNotBlank(), {
                                coverPath = ""
                                if (coverIcon.isBlank()) coverIcon = PlaylistIcons.all.first().first
                            })
                        }
                    }
                }
                if (coverPath.isBlank() && coverIcon.isNotBlank()) {
                    Spacer(Modifier.height(AoiSpace.s4))
                    PlaylistIcons.all.chunked(10).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s1), modifier = Modifier.padding(bottom = AoiSpace.s1)) {
                            row.forEach { (key, icon) ->
                                val sel = key == coverIcon
                                val shape = RoundedCornerShape(AoiRadius.sm)
                                Box(
                                    Modifier.size(40.dp).clip(shape)
                                        .background(if (sel) c.aoi else c.surfaceSunken)
                                        .stateLayer().clickable { coverIcon = key }.handCursor(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(icon, key, tint = if (sel) c.onAoi else c.text2, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(AoiSpace.s5))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                    GhostButton("Cancelar", close)
                    GradientButton(if (existing == null) "Crear" else "Guardar", {
                        if (existing == null) {
                            val ids = (d as? DialogState.NewPlaylist)?.addIds ?: emptyList()
                            val p = ctl.createPlaylist(name, emoji, ids, coverPath, coverIcon)
                            ctl.ui.go(Screen.PlaylistDetail(p.id))
                        } else ctl.renamePlaylist(existing.id, name.ifBlank { existing.name }, emoji, coverPath, coverIcon)
                        close()
                    })
                }
            }
        }
        is DialogState.AddToPlaylist -> Modal(close) {
            ModalTitle("Añadir a playlist", "追加")
            LazyColumn(Modifier.heightIn(max = 320.dp)) {
                item {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.md)).stateLayer().clickable { ctl.ui.dialog = DialogState.NewPlaylist(d.ids) }.handCursor().padding(AoiSpace.s2),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(AoiRadius.sm)).background(c.aoi), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, null, tint = c.onAoi) }
                        Spacer(Modifier.width(AoiSpace.s3))
                        Text("Nueva playlist…", style = AoiText.bodyStrong.copy(color = c.aoiInk))
                    }
                }
                items(ctl.playlists, key = { it.id }) { p ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.md)).stateLayer().clickable { ctl.addToPlaylist(p.id, d.ids); close() }.handCursor().padding(AoiSpace.s2),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(AoiRadius.sm)).background(c.surfaceSunken).border(1.dp, c.line, RoundedCornerShape(AoiRadius.sm)), contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = c.inkMuted, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(AoiSpace.s3))
                        Column {
                            Text(p.name, style = AoiText.bodyStrong)
                            Text("${p.trackIds.size} canciones", style = AoiText.meta.copy(fontFeatureSettings = "tnum"))
                        }
                    }
                }
            }
        }
        is DialogState.Share -> ctl.trackById[d.id]?.let { ShareDialog(it, close) }
        is DialogState.ConfirmDeletePlaylist -> {
            val p = ctl.playlists.firstOrNull { it.id == d.id }
            Modal(close) {
                ModalTitle("¿Eliminar playlist?", "削除")
                Text("Se eliminará «${p?.name ?: ""}». Las canciones no se borran de tu biblioteca.", style = AoiText.body.copy(color = c.inkMuted))
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                    GhostButton("Cancelar", close)
                    GhostButton("Eliminar", { ctl.deletePlaylist(d.id); ctl.ui.root(Screen.Playlists); close() }, danger = true)
                }
            }
        }
        DialogState.ResetStats -> Modal(close) {
            ModalTitle("¿Reiniciar estadísticas?", "リセット")
            Text("Se borrará el historial de escucha y los contadores de reproducción. Tu nivel, XP y logros se mantienen.", style = AoiText.body.copy(color = c.inkMuted))
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                GhostButton("Cancelar", close)
                GhostButton("Reiniciar", { ctl.resetStats(); close() }, danger = true)
            }
        }
        DialogState.SleepTimer -> Modal(close, 400.dp) {
            ModalTitle("Temporizador de apagado", "おやすみタイマー")
            val remaining = ctl.sleepAt?.let { ((it - nowMs()) / 60_000).coerceAtLeast(0) }
            if (remaining != null) Text("Activo: se pausará en $remaining min", style = AoiText.label.copy(color = c.aoiInk, fontFeatureSettings = "tnum"), modifier = Modifier.padding(bottom = AoiSpace.s3))
            if (ctl.sleepAfterTrack) Text("Activo: al terminar la canción actual", style = AoiText.label.copy(color = c.aoiInk), modifier = Modifier.padding(bottom = AoiSpace.s3))
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 15, 30, 45, 60, 90).forEach { m -> Chip("$m min", false, { ctl.setSleepTimer(m); close() }) }
            }
            Spacer(Modifier.height(10.dp))
            Chip("Al terminar la canción", ctl.sleepAfterTrack, { ctl.sleepAtEndOfTrack(); close() })
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                if (remaining != null || ctl.sleepAfterTrack) GhostButton("Desactivar", { ctl.setSleepTimer(null); close() })
                GradientButton("Cerrar", close)
            }
        }
        is DialogState.ConfirmDeleteTrack -> {
            val track = ctl.trackById[d.id]
            if (track == null) { close(); return }
            Modal(close) {
                ModalTitle("¿Eliminar del dispositivo?", "削除")
                Text(
                    "Se eliminará «${track.title}» del dispositivo y de tus playlists. Esta acción no se puede deshacer.",
                    color = c.text2,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                    GhostButton("Cancelar", close)
                    GhostButton("Eliminar", { ctl.deleteTrackFromDevice(track.id) }, danger = true)
                }
            }
        }
        is DialogState.EditTrack -> {
            val track = ctl.trackById[d.id]
            if (track == null) { close(); return }
            var title by remember(d.id) { mutableStateOf(track.title) }
            var artist by remember(d.id) { mutableStateOf(track.artist) }
            var album by remember(d.id) { mutableStateOf(track.album) }
            var albumArtist by remember(d.id) { mutableStateOf(track.albumArtist) }
            var genre by remember(d.id) { mutableStateOf(track.genre) }
            var year by remember(d.id) { mutableStateOf(track.year.takeIf { it > 0 }?.toString().orEmpty()) }
            var trackNo by remember(d.id) { mutableStateOf(track.trackNo.takeIf { it > 0 }?.toString().orEmpty()) }
            var discNo by remember(d.id) { mutableStateOf(track.discNo.takeIf { it > 0 }?.toString().orEmpty()) }
            Modal(close, 540.dp) {
                ModalTitle("Editar etiquetas", "タグ編集")
                Column(
                    Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AoiTextField(title, { title = it }, "Título", Modifier.fillMaxWidth())
                    AoiTextField(artist, { artist = it }, "Artista", Modifier.fillMaxWidth())
                    AoiTextField(album, { album = it }, "Álbum", Modifier.fillMaxWidth())
                    AoiTextField(albumArtist, { albumArtist = it }, "Artista del álbum", Modifier.fillMaxWidth())
                    AoiTextField(genre, { genre = it }, "Género", Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AoiTextField(year, { year = it.filter(Char::isDigit).take(4) }, "Año", Modifier.weight(1f))
                        AoiTextField(trackNo, { trackNo = it.filter(Char::isDigit).take(3) }, "Número de pista", Modifier.weight(1f))
                        AoiTextField(discNo, { discNo = it.filter(Char::isDigit).take(3) }, "Disco", Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                    GhostButton("Cancelar", close)
                    GradientButton("Guardar", {
                        ctl.saveTrackMetadata(
                            track.copy(
                                title = title.trim().ifBlank { track.title },
                                artist = artist.trim(),
                                album = album.trim(),
                                albumArtist = albumArtist.trim(),
                                genre = genre.trim(),
                                year = year.toIntOrNull() ?: 0,
                                trackNo = trackNo.toIntOrNull() ?: 0,
                                discNo = discNo.toIntOrNull() ?: 0,
                            ),
                        )
                    })
                }
            }
        }
        is DialogState.ChangeArtwork -> {
            val track = ctl.trackById[d.id]
            if (track == null) { close(); return }
            Modal(close) {
                ModalTitle("Cambiar portada", "アートワーク")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Artwork(track.artPath, track.albumKey, Modifier.size(72.dp), RoundedCornerShape(AoiRadius.sm), sizePx = 192)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(track.title, fontWeight = FontWeight.Bold, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artistName, fontSize = 12.sp, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GradientButton("Subir imagen", {
                        ctl.platform.pickArtworkFile()?.let { ctl.setTrackArtwork(track.id, it) }
                    }, modifier = Modifier.fillMaxWidth())
                    GhostButton("Buscar en Pinterest", {
                        close()
                        ctl.searchTrackArtwork(track.id, ImageSearchSource.PINTEREST)
                    }, modifier = Modifier.fillMaxWidth())
                    GhostButton("Buscar en la web", {
                        close()
                        ctl.searchTrackArtwork(track.id, ImageSearchSource.GOOGLE)
                    }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        is DialogState.PasteArtworkUrl -> {
            val track = ctl.trackById[d.id]
            if (track == null) { close(); return }
            var imageUrl by remember(d.id) { mutableStateOf("") }
            val provider = if (d.source == ImageSearchSource.GOOGLE) "Google Imágenes" else "Pinterest"
            Modal(close, 520.dp) {
                ModalTitle("Seleccionar portada", "画像URL")
                Text(
                    "En la ventana WebView2 de $provider, haz clic en una imagen y pulsa «Usar portada». También puedes pegar aquí una URL directa.",
                    color = c.text2,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.height(14.dp))
                AoiTextField(imageUrl, { imageUrl = it }, "https://…", Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton("Pegar del portapapeles", {
                        try {
                            val copied = ctl.platform.readClipboardText()?.trim().orEmpty()
                            if (copied.isBlank()) {
                                ctl.toastError("", "El portapapeles está vacío", "Copia la dirección directa de una imagen")
                            } else {
                                imageUrl = copied
                            }
                        } catch (e: Exception) {
                            ctl.toastError("", "No se pudo leer el portapapeles", e.message ?: "Pega la dirección manualmente", 2)
                        }
                    }, small = true)
                    GhostButton("Abrir WebView2", { ctl.searchTrackArtwork(track.id, d.source) }, small = true)
                }
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                    GhostButton("Cancelar", close)
                    GradientButton("Usar portada", {
                        if (imageUrl.isBlank()) {
                            ctl.toastError("", "Falta la dirección de la imagen", "Pega una URL directa de imagen")
                        } else {
                            ctl.setTrackArtwork(track.id, imageUrl.trim(), isUrl = true)
                        }
                    })
                }
            }
        }
        DialogState.EditLyrics -> EditLyricsDialog(close)
        is DialogState.SearchLyrics -> SearchLyricsDialog(d.versions, close)
        is DialogState.TrackInfo -> {
            val t = ctl.trackById[d.id]
            if (t == null) { close(); return }
            val u = ctl.user[t.id]
            Modal(close, 520.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Artwork(t.artPath, t.albumKey, Modifier.size(84.dp), RoundedCornerShape(AoiRadius.lg), sizePx = 256)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(t.title, fontSize = 20.sp, fontWeight = FontWeight.Black, color = c.text, maxLines = 2)
                        Text(t.artistName, color = c.text2)
                    }
                }
                Spacer(Modifier.height(16.dp))
                @Composable
                fun Line(k: String, v: String) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text(k, fontSize = 12.sp, color = c.text3, modifier = Modifier.width(130.dp))
                        Text(v, fontSize = 12.sp, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                Line("Álbum", t.albumName)
                Line("Artista del álbum", t.albumArtistName)
                Line("Género", t.genreName)
                Line("Año", if (t.year > 0) t.year.toString() else "—")
                Line("Pista / disco", "${t.trackNo.takeIf { it > 0 } ?: "—"} / ${t.discNo.takeIf { it > 0 } ?: "—"}")
                Line("Duración", formatTime(t.durationMs))
                Line("Formato", "${t.format} · ${t.bitrate} kbps · ${t.sampleRate} Hz")
                Line("Tamaño", formatSize(t.fileSize))
                Line("Reproducciones", "${u?.playCount ?: 0} (saltada ${u?.skipCount ?: 0} veces)")
                Line("Última escucha", u?.lastPlayed?.takeIf { it > 0 }?.let { localDateTime(it).toString().replace('T', ' ').take(16) } ?: "Nunca")
                Line("Ruta", t.path)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                    GhostButton("Mostrar en el Explorador", { ctl.platform.revealInExplorer(t.path) })
                    GradientButton("Cerrar", close)
                }
            }
        }
    }
}

// ───────────────────────── Ecualizador ─────────────────────────

@Composable
fun EqualizerDialog() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val s = ctl.settings
    Modal({ ctl.ui.eqOpen = false }, 820.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Ecualizador de 10 bandas", style = AoiText.title)
                    Spacer(Modifier.width(AoiSpace.s2))
                    if (com.aoimelody.ui.theme.AoiLook.showJapanese) Text("イコライザー", style = AoiText.jaCaption, modifier = Modifier.padding(bottom = 3.dp))
                }
            }
            Text(if (s.eqEnabled) "Activado" else "Desactivado", style = AoiText.meta)
            Spacer(Modifier.width(AoiSpace.s2))
            AoiSwitch(s.eqEnabled) { ctl.setEqEnabled(it) }
            Spacer(Modifier.width(AoiSpace.s2))
            IconBtn(Icons.Rounded.Close, { ctl.ui.eqOpen = false }, description = "Cerrar ecualizador")
        }
        Spacer(Modifier.height(AoiSpace.s4))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
            EqPresets.presets.forEach { (name, _) -> Chip(name, s.eqPreset == name, { ctl.applyEqPreset(name) }) }
        }
        Spacer(Modifier.height(AoiSpace.s4))
        Box(
            Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(AoiRadius.md)).background(c.surfaceSunken)
                .border(1.dp, c.line, RoundedCornerShape(AoiRadius.md)).padding(horizontal = AoiSpace.s4, vertical = AoiSpace.s3)
                .alpha(if (s.eqEnabled) 1f else 0.55f),
        ) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                EqBand("Pre", s.eqPreamp, accent = true) { ctl.setPreamp(it) }
                Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 20.dp).background(c.line))
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    // Curva de respuesta
                    Canvas(Modifier.fillMaxSize().padding(top = 26.dp, bottom = 26.dp)) {
                        val n = s.eqGains.size
                        val step = size.width / n
                        val pts = s.eqGains.mapIndexed { i, g -> Offset(step * i + step / 2, size.height / 2 - g / 12f * (size.height / 2)) }
                        drawLine(c.line, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1f)
                        val path = Path()
                        path.moveTo(pts.first().x, pts.first().y)
                        for (i in 1 until pts.size) {
                            val p0 = pts[i - 1]; val p1 = pts[i]
                            path.cubicTo((p0.x + p1.x) / 2, p0.y, (p0.x + p1.x) / 2, p1.y, p1.x, p1.y)
                        }
                        drawPath(path, c.aoiInk, style = Stroke(2.dp.toPx()))
                        val fill = Path().apply { addPath(path); lineTo(pts.last().x, size.height / 2); lineTo(pts.first().x, size.height / 2); close() }
                        drawPath(fill, c.aoi.copy(alpha = 0.10f))
                    }
                    Row(Modifier.fillMaxSize()) {
                        s.eqGains.forEachIndexed { i, g ->
                            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                EqBand(EqPresets.bands[i], g) { ctl.setEqBand(i, it) }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Arrastra las bandas o elige un preset. Ctrl+E abre y cierra el ecualizador.", style = AoiText.caption, modifier = Modifier.weight(1f))
            GhostButton("Restablecer", { ctl.applyEqPreset("Plano") }, icon = Icons.Rounded.Refresh, small = true)
        }
    }
}

@Composable
private fun EqBand(label: String, value: Float, accent: Boolean = false, onChange: (Float) -> Unit) {
    val c = LocalAoi.current
    val cb by rememberUpdatedState(onChange)
    Column(Modifier.width(46.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text((if (value > 0) "+" else "") + ((value * 10).toInt() / 10f).toString(), style = AoiText.numeric.copy(fontSize = 12.sp, color = if (accent) c.ink else c.aoiInk, fontWeight = FontWeight.Bold))
        Canvas(
            Modifier.weight(1f).width(36.dp).padding(vertical = 8.dp).handCursor()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun valueAt(y: Float) = ((1f - (y / size.height)) * 24f - 12f).coerceIn(-12f, 12f).let { (it * 2).toInt() / 2f }
                        cb(valueAt(down.position.y)); down.consume()
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull() ?: break
                            if (!ch.pressed) break
                            cb(valueAt(ch.position.y)); ch.consume()
                        }
                    }
                },
        ) {
            val cx = size.width / 2
            val tw = 4.dp.toPx()
            drawRoundRect(c.line, Offset(cx - tw / 2, 0f), Size(tw, size.height), CornerRadius(tw / 2))
            val y = (1f - (value + 12f) / 24f) * size.height
            val mid = size.height / 2
            drawRoundRect(
                if (accent) c.ink else c.aoiInk,
                Offset(cx - tw / 2, minOf(y, mid)), Size(tw, kotlin.math.abs(mid - y)), CornerRadius(tw / 2),
            )
            // Tirador plano: relleno surface-raised con borde aoi-ink, sin halo
            drawCircle(c.surfaceRaised, 8.dp.toPx(), Offset(cx, y))
            drawCircle(if (accent) c.ink else c.aoiInk, 8.dp.toPx(), Offset(cx, y), style = Stroke(2.dp.toPx()))
        }
        Text(label, style = AoiText.caption.copy(fontFeatureSettings = "tnum"))
    }
}

// ───────────────────────── Toasts ─────────────────────────

@Composable
fun ToastHost(modifier: Modifier) {
    val ctl = LocalController.current
    Column(modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ctl.toasts.forEach { t -> key(t.id) { ToastCard(t) } }
    }
}

@Composable
private fun ToastCard(t: com.aoimelody.core.Toast) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val anim = remember { Animatable(0f) }
    LaunchedEffect(Unit) { anim.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
    val shape = RoundedCornerShape(AoiRadius.lg)
    Row(
        Modifier.fillMaxWidth()
            .graphicsLayer { translationX = (1f - anim.value) * 48f; alpha = anim.value.coerceIn(0f, 1f) }
            .aoiShadow2(shape, c.dark)
            // Base opaca: el aviso cae sobre texto y tiene que leerse
            .background(c.surfaceBase, shape)
            .glassSurface(shape)
            .clickable { ctl.toasts.remove(t) }
            .padding(AoiSpace.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Logros, rangos y accesorios enseñan su dibujo; el resto, una barra aoi-ink de 4dp
        val art = remember(t.art) { t.art?.let { ctl.platform.pixelArt(it) } }
        if (art != null) PixelImage(art, Modifier.size(52.dp))
        else Box(Modifier.width(4.dp).height(32.dp).clip(CircleShape).background(c.aoiInk))
        Spacer(Modifier.width(AoiSpace.s3))
        Column {
            Text(t.title.cleanCopy(), style = AoiText.label)
            if (t.message.isNotBlank()) Text(t.message.cleanCopy(), style = AoiText.meta, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ───────────────────────── Bienvenida ─────────────────────────

@Composable
fun Onboarding() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    var step by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf(ctl.profile.name) }
    val shape = RoundedCornerShape(AoiRadius.lg)
    Box(
        Modifier.fillMaxSize().background(c.surfaceBase.copy(alpha = 0.92f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(AoiSpace.s4),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.widthIn(max = 620.dp).fillMaxWidth()
                .aoiShadow2(shape, c.dark)
                .glassSurface(shape).verticalScroll(rememberScrollState()).padding(AoiSpace.s6),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(4) { i -> Box(Modifier.width(36.dp).height(4.dp).clip(CircleShape).background(if (i <= step) c.aoiInk else c.surfaceSunken)) }
            }
            Spacer(Modifier.height(AoiSpace.s5))
            when (step) {
                0 -> {
                    AoiIsotipo(Modifier.size(96.dp))
                    Spacer(Modifier.height(AoiSpace.s4))
                    AoiWordmark(fontSize = 44.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("青い旋律", style = AoiText.jaBody.copy(color = c.inkMuted))
                        Text(" · Tu reproductor J-pop", style = AoiText.body.copy(color = c.inkMuted))
                    }
                    Spacer(Modifier.height(AoiSpace.s5))
                    Text("¿Cómo te llamamos?", style = AoiText.label, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    AoiTextField(name, { name = it.take(24) }, "Tu nombre o apodo", Modifier.fillMaxWidth())
                }
                1 -> {
                    Text("Elige tu mascota", style = AoiText.title)
                    Text("Evoluciona mientras escuchas música y desbloquea accesorios. Puedes cambiarla cuando quieras.", style = AoiText.meta, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(AoiSpace.s5))
                    com.aoimelody.ui.components.PetQuickPicker(large = true)
                    Spacer(Modifier.height(AoiSpace.s3))
                }
                2 -> {
                    Text("Elige tu tema", style = AoiText.title)
                    Text("Puedes cambiarlo cuando quieras en Ajustes.", style = AoiText.meta)
                    Spacer(Modifier.height(AoiSpace.s5))
                    Themes.all.filter { it.unlockLevel <= 1 }.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                            row.forEach { th ->
                                val sel = ctl.settings.themeId == th.id
                                Column(
                                    Modifier.width(160.dp).clip(RoundedCornerShape(AoiRadius.lg)).background(th.surfaceBase)
                                        .border(if (sel) 2.dp else 1.dp, if (sel) th.aoiInk else th.line, RoundedCornerShape(AoiRadius.lg))
                                        .clickable { ctl.updateSettings { it.copy(themeId = th.id, accentHue = -1f) } }.handCursor().padding(12.dp),
                                ) {
                                    Box(Modifier.fillMaxWidth().height(32.dp).clip(RoundedCornerShape(AoiRadius.sm)).background(th.gradientAoi))
                                    Spacer(Modifier.height(8.dp))
                                    Text(th.name, style = AoiText.label.copy(color = th.ink))
                                    Text(th.jp, style = AoiText.jaCaption.copy(color = th.inkMuted))
                                }
                            }
                        }
                    }
                }
                else -> {
                    Text("Tu música", style = AoiText.title)
                    Text("Elige la carpeta donde guardas tus canciones.", style = AoiText.meta, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(AoiSpace.s5))
                    if (ctl.settings.folders.isEmpty()) {
                        GradientButton("Elegir carpeta de música", { ctl.addFolder() }, icon = Icons.Rounded.CreateNewFolder)
                    } else {
                        ctl.settings.folders.forEach { Text(it, style = AoiText.body.copy(fontSize = 13.sp)) }
                        Spacer(Modifier.height(10.dp))
                        GhostButton("Añadir otra carpeta", { ctl.addFolder() }, icon = Icons.Rounded.Add, small = true)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Formatos: MP3, M4A/AAC, FLAC, OGG, Opus, WAV y WMA. También puedes arrastrar archivos a la ventana.", style = AoiText.caption, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(AoiSpace.s6))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (step > 0) GhostButton("Atrás", { step-- })
                Spacer(Modifier.weight(1f))
                if (step == 3) GhostButton("Omitir", { finishOnboarding(ctl, name) })
                Spacer(Modifier.width(10.dp))
                GradientButton(if (step == 3) "Empezar" else "Siguiente", {
                    if (step == 0) ctl.updateProfile { it.copy(name = name.trim()) }
                    if (step < 3) step++ else finishOnboarding(ctl, name)
                })
            }
        }
    }
}

private fun finishOnboarding(ctl: AppController, name: String) {
    ctl.updateProfile { it.copy(name = name.trim()) }
    ctl.updateSettings { it.copy(onboarded = true) }
    ctl.toast("青", "Te damos la bienvenida a AoiMelody", "Escucha música para ganar XP y subir de nivel.", 2)
}

// ───────────────────────── Mini reproductor ─────────────────────────

@Composable
fun MiniPlayer(
    ctl: AppController,
    dragArea: @Composable (Modifier, @Composable () -> Unit) -> Unit,
    onExpand: () -> Unit,
    onClose: () -> Unit,
) {
    AoiProviders(ctl) {
        MiniStyleContent(ctl.settings.miniPlayerStyle, MiniWindow(dragArea, onExpand, onClose))
    }
}

/**
 * Volumen del mini reproductor: el icono silencia y vuelve a activar el sonido, la barra
 * se arrastra y la rueda del ratón sube o baja de 5 en 5 % sobre todo el control.
 */
@Composable
internal fun MiniVolume() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val vol = if (ctl.muted) 0f else ctl.settings.volume
    Row(
        Modifier.clip(RoundedCornerShape(AoiRadius.md)).background(c.surfaceSunken).padding(end = AoiSpace.s2)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent()
                        if (e.type == androidx.compose.ui.input.pointer.PointerEventType.Scroll) {
                            val dy = e.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                            if (dy != 0f) {
                                val base = if (ctl.muted) 0f else ctl.settings.volume
                                ctl.setVolume(base - 0.05f * kotlin.math.sign(dy))
                                e.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBtn(
            when {
                vol == 0f -> Icons.AutoMirrored.Rounded.VolumeOff
                vol < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                else -> Icons.AutoMirrored.Rounded.VolumeUp
            },
            { ctl.toggleMute() }, size = 30.dp, iconSize = 18.dp,
            description = (if (ctl.muted) "Activar sonido" else "Silenciar") + " · volumen ${(vol * 100).roundToInt()} %",
        )
        AoiSlider(vol, Modifier.width(76.dp), trackHeight = 3.dp) { ctl.setVolume(it) }
    }
}

@Suppress("unused")
private val lockIcon = Icons.Rounded.Lock
