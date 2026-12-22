package com.aoimelody.ui.components

import com.aoimelody.ui.theme.AoiRadius
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.DialogState
import com.aoimelody.core.Screen
import com.aoimelody.core.formatTime
import com.aoimelody.model.Track
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import androidx.compose.foundation.border

enum class SortKey(val label: String) {
    DEFAULT("Predeterminado"),
    TITLE("Título"),
    ARTIST("Artista"),
    ALBUM("Álbum"),
    FOLDER("Carpeta"),
    PLAYS("Reproducciones"),
    DURATION("Duración"),
    ADDED("Fecha de adición"),
    SIZE("Tamaño"),
}

/** Lista de pistas con cabecera ordenable, menú contextual y doble clic para reproducir. */
@Composable
fun TrackList(
    tracks: List<Track>,
    modifier: Modifier = Modifier,
    showAlbum: Boolean = true,
    numbered: Boolean = false,
    playlistId: String? = null,
    sortable: Boolean = true,
    sortKey: SortKey? = null,
    ascending: Boolean? = null,
    onSortChange: ((SortKey, Boolean) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(start = 32.dp, end = 32.dp, top = 24.dp, bottom = 32.dp),
    header: LazyListScope.(sortedIds: List<String>) -> Unit = {},
) {
    val ctl = LocalController.current
    var localSort by remember { mutableStateOf(SortKey.DEFAULT) }
    var localAscending by remember { mutableStateOf(true) }
    val activeSort = sortKey ?: localSort
    val activeAscending = ascending ?: localAscending
    fun updateSort(key: SortKey, isAscending: Boolean) {
        if (onSortChange != null) {
            onSortChange(key, isAscending)
        } else {
            localSort = key
            localAscending = isAscending
        }
    }
    val sorted = remember(tracks, activeSort, activeAscending, ctl.user) {
        val base = when (activeSort) {
            SortKey.DEFAULT -> tracks
            SortKey.TITLE -> tracks.sortedBy { it.title.lowercase() }
            SortKey.ARTIST -> tracks.sortedBy { it.artistName.lowercase() }
            SortKey.ALBUM -> tracks.sortedWith(compareBy({ it.albumName.lowercase() }, { it.discNo }, { it.trackNo }))
            SortKey.FOLDER -> tracks.sortedBy { it.folder.lowercase() }
            SortKey.PLAYS -> tracks.sortedBy { ctl.user[it.id]?.playCount ?: 0 }
            SortKey.DURATION -> tracks.sortedBy { it.durationMs }
            SortKey.ADDED -> tracks.sortedBy { it.addedAt }
            SortKey.SIZE -> tracks.sortedBy { it.fileSize }
        }
        if (activeAscending || activeSort == SortKey.DEFAULT) base else base.reversed()
    }
    val ids = remember(sorted) { sorted.map { it.id } }
    val state = rememberLazyListState()
    LazyColumn(modifier, state = state, contentPadding = contentPadding) {
        header(ids)
        item {
            TrackHeaderRow(showAlbum, sortable, activeSort, activeAscending) { key ->
                updateSort(key, if (activeSort == key) !activeAscending else activeAscending)
            }
        }
        itemsIndexed(sorted, key = { i, t -> t.id + "#" + i }) { i, t ->
            TrackRow(
                t, index = i, showAlbum = showAlbum, number = if (numbered && t.trackNo > 0) t.trackNo else i + 1,
                onPlay = { ctl.playTrack(t.id, ids) }, playlistId = playlistId, playlistSize = sorted.size,
            )
        }
    }
}

@Composable
private fun TrackHeaderRow(showAlbum: Boolean, sortable: Boolean, sort: SortKey, asc: Boolean, onSort: (SortKey) -> Unit) {
    val c = LocalAoi.current
    @Composable
    fun H(text: String, key: SortKey?, modifier: Modifier, align: TextAlign = TextAlign.Start) {
        Row(
            modifier.then(if (sortable && key != null) Modifier.clickable { onSort(key) }.handCursor() else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (align == TextAlign.End) androidx.compose.foundation.layout.Arrangement.End else androidx.compose.foundation.layout.Arrangement.Start,
        ) {
            Text(text.uppercase(), style = AoiText.overline.copy(color = if (key != null && sort == key) c.aoiInk else c.inkMuted))
            if (key != null && sort == key) Icon(if (asc) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward, null, tint = c.aoiInk, modifier = Modifier.size(12.dp))
        }
    }
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = AoiSpace.s3, vertical = AoiSpace.s2), verticalAlignment = Alignment.CenterVertically) {
            H("#", null, Modifier.width(36.dp))
            Spacer(Modifier.width(60.dp))
            H("Título", SortKey.TITLE, Modifier.weight(3f))
            H("Artista", SortKey.ARTIST, Modifier.weight(2f))
            if (showAlbum) H("Álbum", SortKey.ALBUM, Modifier.weight(2f))
            H("Plays", SortKey.PLAYS, Modifier.width(64.dp), TextAlign.End)
            Spacer(Modifier.width(44.dp))
            H("Duración", SortKey.DURATION, Modifier.width(64.dp), TextAlign.End)
            Spacer(Modifier.width(40.dp))
        }
        HorizontalDivider(color = c.line)
        Spacer(Modifier.height(AoiSpace.s1))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    t: Track,
    index: Int,
    showAlbum: Boolean,
    number: Int,
    onPlay: () -> Unit,
    playlistId: String? = null,
    playlistSize: Int = 0,
) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    var menu by remember { mutableStateOf(false) }
    val isCurrent = ctl.current?.id == t.id
    val u = ctl.user[t.id]
    val shape = RoundedCornerShape(AoiRadius.md)
    // TrackRow del sistema: actual = surface-raised + line; hover con capa de estado
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 1.dp)
                .height(64.dp)
                .clip(shape)
                .then(if (isCurrent) Modifier.glassSurface(shape) else Modifier)
                .hoverable(src)
                .stateLayer(src)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent()
                            if (e.type == PointerEventType.Press && e.buttons.isSecondaryPressed) menu = true
                        }
                    }
                }
                .combinedClickable(interactionSource = src, indication = null, onClick = {}, onDoubleClick = onPlay)
                .padding(horizontal = AoiSpace.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(36.dp), contentAlignment = Alignment.CenterStart) {
                when {
                    hovered -> Icon(Icons.Rounded.PlayArrow, "Reproducir", tint = c.aoiInk, modifier = Modifier.size(22.dp).clickable(onClick = onPlay).handCursor())
                    isCurrent -> PlayingBars(ctl.isPlaying)
                    else -> Text("$number", style = AoiText.numeric)
                }
            }
            Artwork(t.artPath, t.albumKey, Modifier.size(48.dp), RoundedCornerShape(AoiRadius.xs), sizePx = 112, iconSize = 18.dp)
            Spacer(Modifier.width(AoiSpace.s3))
            Column(Modifier.weight(3f)) {
                Text(t.title, style = trackTitleStyle(t.title), color = if (isCurrent) c.aoiInk else c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (t.format.isNotBlank()) Text(t.format + if (t.bitrate > 0) " · ${t.bitrate} kbps" else "", style = AoiText.caption.copy(fontFeatureSettings = "tnum"), maxLines = 1)
            }
            Text(
                t.artistName, style = AoiText.meta, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(2f).padding(end = AoiSpace.s2).clickable { ctl.ui.go(Screen.ArtistDetail(t.artistName)) }.handCursor(),
            )
            if (showAlbum) Text(
                t.albumName, style = AoiText.meta, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(2f).padding(end = AoiSpace.s2).clickable { ctl.ui.go(Screen.AlbumDetail(t.albumKey)) }.handCursor(),
            )
            Text("${u?.playCount ?: 0}", style = AoiText.numeric, textAlign = TextAlign.End, modifier = Modifier.width(64.dp))
            Box(Modifier.width(44.dp), contentAlignment = Alignment.Center) {
                if (hovered || u?.favorite == true) HeartButton(t.id, 32.dp)
            }
            Text(formatTime(t.durationMs), style = AoiText.numeric, textAlign = TextAlign.End, modifier = Modifier.width(56.dp))
            Box(Modifier.width(40.dp), contentAlignment = Alignment.CenterEnd) {
                if (hovered || menu) IconBtn(Icons.Rounded.MoreHoriz, { menu = true }, size = 32.dp, iconSize = 18.dp, description = "Más opciones")
            }
        }
        TrackMenu(t, menu, onDismiss = { menu = false }, onPlay = onPlay, playlistId = playlistId, index = index, playlistSize = playlistSize)
    }
}

@Composable
fun TrackMenu(
    t: Track,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    playlistId: String? = null,
    index: Int = -1,
    playlistSize: Int = 0,
) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    DropdownMenu(expanded, onDismiss) {
        @Composable
        fun Item(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, danger: Boolean = false, action: () -> Unit) {
            DropdownMenuItem(
                text = { Text(text, style = AoiText.body.copy(fontSize = 14.sp, color = if (danger) c.danger else c.ink)) },
                leadingIcon = { Icon(icon, null, tint = if (danger) c.danger else c.inkMuted, modifier = Modifier.size(18.dp)) },
                onClick = { onDismiss(); action() },
            )
        }
        Item("Reproducir", Icons.Rounded.PlayArrow, action = onPlay)
        Item("Añadir a la cola", Icons.AutoMirrored.Rounded.QueueMusic) { ctl.addToQueue(listOf(t.id)) }
        if (ctl.queue.indices.any { it != ctl.queueIndex && ctl.queue[it] == t.id }) {
            Item("Quitar de la cola", Icons.Rounded.Delete) { ctl.removeTrackFromQueue(t.id) }
        }
        Item("Reproducir siguiente", Icons.Rounded.SkipNext) { ctl.playNext(listOf(t.id)) }
        Item("Añadir a lista de reproducción…", Icons.Rounded.AddCircleOutline) { ctl.ui.dialog = DialogState.AddToPlaylist(listOf(t.id)) }
        Item(if (ctl.isFavorite(t.id)) "Quitar de favoritas" else "Añadir a favoritas", Icons.Rounded.Favorite) { ctl.toggleFavorite(t.id) }
        HorizontalDivider(color = c.borderSoft)
        Item("Ir al álbum", Icons.Rounded.Album) { ctl.ui.go(Screen.AlbumDetail(t.albumKey)) }
        Item("Ir al artista", Icons.Rounded.Person) { ctl.ui.go(Screen.ArtistDetail(t.artistName)) }
        Item("Editar etiquetas…", Icons.Rounded.Edit) { ctl.ui.dialog = DialogState.EditTrack(t.id) }
        Item("Cambiar portada…", Icons.Rounded.Image) { ctl.ui.dialog = DialogState.ChangeArtwork(t.id) }
        Item(if (ctl.isHidden(t.id)) "Mostrar canción" else "Ocultar canción", Icons.Rounded.VisibilityOff) {
            ctl.setTrackHidden(t.id, !ctl.isHidden(t.id))
        }
        Item("Eliminar del dispositivo…", Icons.Rounded.DeleteForever, danger = true) {
            ctl.ui.dialog = DialogState.ConfirmDeleteTrack(t.id)
        }
        HorizontalDivider(color = c.borderSoft)
        Item("Compartir…", Icons.Rounded.Share) { ctl.ui.dialog = DialogState.Share(t.id) }
        Item("Buscar en YouTube", Icons.Rounded.Search) { ctl.searchYouTube(t) }
        Item("Propiedades", Icons.Rounded.Info) { ctl.ui.dialog = DialogState.TrackInfo(t.id) }
        Item("Mostrar en el Explorador", Icons.Rounded.FolderOpen) { ctl.platform.revealInExplorer(t.path) }
        if (playlistId != null && index >= 0) {
            HorizontalDivider(color = c.borderSoft)
            if (index > 0) Item("Subir", Icons.Rounded.KeyboardArrowUp) { ctl.movePlaylistItem(playlistId, index, index - 1) }
            if (index < playlistSize - 1) Item("Bajar", Icons.Rounded.KeyboardArrowDown) { ctl.movePlaylistItem(playlistId, index, index + 1) }
            Item("Quitar de la playlist", Icons.Rounded.Delete, danger = true) { ctl.removeFromPlaylist(playlistId, index) }
        }
    }
}
