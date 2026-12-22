package com.aoimelody.ui.screens

import com.aoimelody.ui.components.PlaylistCover

import com.aoimelody.ui.components.SmartCover

import com.aoimelody.ui.components.glassSurface

import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.aoiShadow2
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.cleanCopy
import com.aoimelody.ui.components.hasJapanese
import com.aoimelody.ui.components.trackTitleStyle
import com.aoimelody.ui.components.Artwork
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.DialogState
import com.aoimelody.core.Screen
import com.aoimelody.core.SmartList
import com.aoimelody.core.formatListen
import com.aoimelody.core.stableHue
import com.aoimelody.model.Track
import com.aoimelody.ui.components.Artwork
import com.aoimelody.ui.components.EmptyState
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.HoverBox
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.PageHeader
import com.aoimelody.ui.components.SectionTitle
import com.aoimelody.ui.components.TrackList
import com.aoimelody.ui.theme.LocalAoi

@Composable
fun PlaylistsScreen() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    LazyVerticalGrid(
        GridCells.Adaptive(190.dp), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(32.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            PageHeader("Playlists", "プレイリスト", "${ctl.playlists.size} playlists propias · ${SmartList.listedEntries.size} inteligentes") {
                Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                    GhostButton("Importar M3U", { ctl.importPlaylist() }, icon = Icons.Rounded.FileDownload)
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { SectionTitle("Inteligentes", "スマート") }
        items(SmartList.listedEntries, key = { it.name }) { s ->
            val n = ctl.smartTracks(s).size
            PlaylistTile(s.title, "$n canciones", cover = { SmartCover(s, Modifier.fillMaxSize()) }) { ctl.ui.go(Screen.SmartDetail(s)) }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(6.dp)); SectionTitle("Tus playlists", "マイリスト") }
        item {
            val src = remember { MutableInteractionSource() }
            val shape = RoundedCornerShape(AoiRadius.lg)
            Column(
                Modifier.fillMaxWidth().aspectRatio(1f).clip(shape)
                    .glassSurface(shape, edge = c.lineStrong)
                    .hoverable(src).stateLayer(src)
                    .clickable(interactionSource = src, indication = null) { ctl.ui.dialog = DialogState.NewPlaylist() }.handCursor(),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.Add, null, tint = c.aoiInk, modifier = Modifier.padding(bottom = AoiSpace.s2))
                Text("Nueva playlist", style = AoiText.bodyStrong)
                Text("Ctrl+Shift+N", style = AoiText.meta)
            }
        }
        items(ctl.playlists, key = { it.id }) { p ->
            val tracks = p.trackIds.mapNotNull { ctl.trackById[it] }
            PlaylistTile(p.name, "${tracks.size} canciones · ${formatListen(tracks.sumOf { it.durationMs })}", cover = { PlaylistCover(p, tracks, Modifier.fillMaxSize()) }) {
                ctl.ui.go(Screen.PlaylistDetail(p.id))
            }
        }
    }
}

@Composable
private fun PlaylistTile(title: String, subtitle: String, cover: @Composable () -> Unit, onClick: () -> Unit) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    // Sin emoji, sin escala ni brillo de color: mosaico de carátulas o el glifo 青
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.md))
            .hoverable(src).clickable(interactionSource = src, indication = null, onClick = onClick).handCursor(),
    ) {
        Column {
            Box(
                Modifier.fillMaxWidth().aspectRatio(1f)
                    .clip(RoundedCornerShape(AoiRadius.lg))
                    .border(1.dp, c.line, RoundedCornerShape(AoiRadius.lg))
                    .stateLayer(src),
            ) { cover() }
            Spacer(Modifier.height(AoiSpace.s2))
            Text(title, style = trackTitleStyle(title), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = AoiText.meta.copy(fontFeatureSettings = "tnum"), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun PlaylistDetailScreen(id: String) {
    val ctl = LocalController.current
    val p = ctl.playlists.firstOrNull { it.id == id }
    if (p == null) { EmptyState("", "Playlist no encontrada", "Puede que la hayas eliminado."); return }
    val tracks = p.trackIds.mapNotNull { ctl.trackById[it] }
    TrackList(tracks, Modifier.fillMaxSize(), playlistId = p.id, sortable = false) { ids ->
        item {
            DetailHeader(
                null, p.id, "Playlist", p.name,
                "${tracks.size} canciones · ${formatListen(tracks.sumOf { it.durationMs })}", ids,
                cover = { m, sh -> PlaylistCover(p, tracks, m, sh, iconSize = 64.dp) },
            ) {
                IconBtn(Icons.Rounded.Edit, { ctl.ui.dialog = DialogState.RenamePlaylist(p.id) }, description = "Editar")
                IconBtn(Icons.Rounded.FileUpload, { ctl.exportPlaylist(p.name, p.trackIds) }, description = "Exportar M3U")
                IconBtn(Icons.Rounded.Delete, { ctl.ui.dialog = DialogState.ConfirmDeletePlaylist(p.id) }, description = "Eliminar")
            }
        }
        if (tracks.isEmpty()) item {
            EmptyState("", "Playlist vacía", "Haz clic derecho en una canción y elige «Añadir a playlist…».")
        }
    }
}

@Composable
fun SmartDetailScreen(list: SmartList) {
    val ctl = LocalController.current
    val tracks = ctl.smartTracks(list)
    TrackList(tracks, Modifier.fillMaxSize()) { ids ->
        item {
            DetailHeader(
                null, list.name, "Playlist inteligente", list.title, "${tracks.size} canciones · ${formatListen(tracks.sumOf { it.durationMs })}", ids,
                cover = { m, sh -> SmartCover(list, m, sh) },
            ) {
                IconBtn(Icons.Rounded.FileUpload, { ctl.exportPlaylist(list.title, ids) }, description = "Exportar M3U")
            }
        }
        if (tracks.isEmpty()) item { EmptyState("", "Nada por aquí todavía", "Escucha, valora y marca favoritas para llenar esta lista.") }
    }
}
