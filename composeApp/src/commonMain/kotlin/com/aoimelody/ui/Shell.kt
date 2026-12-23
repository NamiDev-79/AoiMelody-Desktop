package com.aoimelody.ui

import com.aoimelody.ui.components.PixelArtBadge
import com.aoimelody.ui.components.PetSlot
import com.aoimelody.ui.components.PetSize

import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets

import com.aoimelody.ui.theme.AoiLook

import com.aoimelody.ui.components.glassSurface
import com.aoimelody.ui.theme.aoiShadow1

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.DialogState
import com.aoimelody.core.Levels
import com.aoimelody.core.Pets
import com.aoimelody.core.Screen
import com.aoimelody.core.SmartList
import com.aoimelody.core.StatsEngine
import com.aoimelody.core.WindowChrome
import com.aoimelody.ui.components.AoiIsotipo
import com.aoimelody.ui.components.AoiTextField
import com.aoimelody.ui.components.AoiWordmark
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.ProgressLine
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.LocalAoiFonts

@Composable
fun TitleBar(chrome: WindowChrome) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    Box(Modifier.fillMaxWidth().height(54.dp)) {
        chrome.dragArea(Modifier.fillMaxSize()) { Box(Modifier.fillMaxSize()) }
        Row(Modifier.fillMaxSize().padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(if (AoiLook.narrow) 200.dp else 236.dp), contentAlignment = Alignment.CenterStart) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AoiIsotipo(Modifier.size(30.dp), compact = true)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        AoiWordmark(fontSize = 20.sp)
                        Text("青い旋律", style = AoiText.jaCaption.copy(fontSize = 10.sp, lineHeight = 12.sp))
                    }
                }
            }
            IconBtn(Icons.AutoMirrored.Rounded.ArrowBack, { ctl.ui.back() }, enabled = ctl.ui.backStack.size > 1 || ctl.ui.nowPlayingOpen, size = 36.dp, iconSize = 20.dp, description = "Volver")
            Spacer(Modifier.width(10.dp))
            // Este grupo cede sitio: los botones de la ventana tienen que verse siempre, pegados al borde
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                AoiTextField(
                    value = ctl.search,
                    onChange = {
                        ctl.search = it
                        if (it.isNotBlank() && ctl.ui.screen != Screen.Search) ctl.ui.go(Screen.Search)
                    },
                    placeholder = if (AoiLook.narrow) "Buscar (Ctrl+F)" else "Buscar canciones, artistas, álbumes (Ctrl+F)",
                    modifier = Modifier.weight(1f, fill = false).widthIn(max = 400.dp).fillMaxWidth().focusRequester(ctl.ui.searchFocus),
                    leading = { Icon(Icons.Rounded.Search, null, tint = c.inkMuted, modifier = Modifier.size(18.dp)) },
                )
                Spacer(Modifier.width(8.dp))
                if (AoiLook.narrow) IconBtn(Icons.Rounded.Refresh, { ctl.rescan() }, enabled = !ctl.scanning, size = 36.dp, iconSize = 20.dp, description = if (ctl.scanning) "Escaneando…" else "Re-escanear")
                else GhostButton(
                    text = if (ctl.scanning) "Escaneando…" else "Re-escanear",
                    onClick = { ctl.rescan() },
                    icon = Icons.Rounded.Refresh,
                    small = true,
                )
            }
            Spacer(Modifier.width(AoiSpace.s2))
            val streak = remember(ctl.events.size) { StatsEngine.streaks(ctl.events).first }
            if (streak > 0) {
                HeaderChip(onClick = { ctl.ui.go(Screen.Stats) }) {
                    Text(
                        "$streak ${if (streak == 1) "día" else "días"} seguidos",
                        style = AoiText.label.copy(fontFeatureSettings = "tnum"),
                    )
                }
                Spacer(Modifier.width(AoiSpace.s2))
            }
            val li = ctl.levelInfo
            val title = Levels.title(li.level)
            HeaderChip(onClick = { ctl.ui.go(Screen.Achievements) }) {
                Text("Nivel ${li.level}", style = AoiText.label.copy(color = c.aoiInk, fontFeatureSettings = "tnum"))
                if (com.aoimelody.ui.theme.AoiLook.showJapanese) Text(title.jp, style = AoiText.jaCaption, modifier = Modifier.padding(start = AoiSpace.s2))
            }
            Spacer(Modifier.width(AoiSpace.s3))
            WindowButton(Icons.Rounded.Remove, onClick = chrome.minimize)
            WindowButton(if (chrome.isMaximized()) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare, onClick = chrome.toggleMaximize)
            WindowButton(Icons.Rounded.Close, onClick = chrome.close, danger = true)
        }
    }
}

/** Chip pulsable de la barra de título: píldora de 32dp con borde line-strong. */
@Composable
private fun HeaderChip(onClick: () -> Unit, content: @Composable () -> Unit) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    Row(
        Modifier.height(32.dp).clip(CircleShape)
            .border(1.dp, c.lineStrong, CircleShape)
            .hoverable(src).stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick).handCursor()
            .padding(horizontal = AoiSpace.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun WindowButton(icon: ImageVector, onClick: () -> Unit, danger: Boolean = false) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    Box(
        Modifier.width(48.dp).fillMaxHeight()
            .background(if (hovered) (if (danger) Color(0xFFE81123) else c.text.copy(alpha = 0.08f)) else Color.Transparent)
            .hoverable(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (hovered && danger) Color.White else c.text2, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun Sidebar(modifier: Modifier) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val screen = ctl.ui.screen
    // Panel de vidrio: el menú queda legible aunque el fondo sea una imagen con mucho contraste
    val panel = RoundedCornerShape(AoiRadius.lg)
    Column(
        modifier.padding(start = AoiSpace.s3, end = AoiSpace.s2, top = AoiSpace.s1, bottom = AoiSpace.s3)
            .then(
                if (AoiLook.sidebarPanel) Modifier.aoiShadow1(panel, c.dark).glassSurface(panel, fill = c.glassFill).padding(AoiSpace.s2)
                else Modifier,
            ),
    ) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            item {
                NavItem(Icons.Rounded.Home, "Inicio", "ホーム", screen == Screen.Home) { ctl.ui.root(Screen.Home) }
                SideLabel("Biblioteca", "ライブラリ")
                NavItem(Icons.Rounded.MusicNote, "Canciones", "曲", screen == Screen.Songs, badge = ctl.visibleTracks.size.takeIf { it > 0 }?.toString()) { ctl.ui.root(Screen.Songs) }
                NavItem(Icons.Rounded.Album, "Álbumes", "アルバム", screen == Screen.Albums || screen is Screen.AlbumDetail) { ctl.ui.root(Screen.Albums) }
                NavItem(Icons.Rounded.Mic, "Artistas", "アーティスト", screen == Screen.Artists || screen is Screen.ArtistDetail) { ctl.ui.root(Screen.Artists) }
                NavItem(Icons.Rounded.Category, "Géneros", "ジャンル", screen == Screen.Genres || screen is Screen.GenreDetail) { ctl.ui.root(Screen.Genres) }
                NavItem(Icons.Rounded.Folder, "Carpetas", "フォルダ", screen == Screen.Folders || screen is Screen.FolderDetail) { ctl.ui.root(Screen.Folders) }
                val activeDownloads = ctl.downloads.count { it.active }
                NavItem(Icons.Rounded.Download, "Descargas", "ダウンロード", screen == Screen.Downloads, badge = activeDownloads.takeIf { it > 0 }?.toString()) { ctl.ui.root(Screen.Downloads) }
                SideLabel("Tú", "あなた")
                NavItem(Icons.Rounded.BarChart, "Estadísticas", "統計", screen == Screen.Stats || screen is Screen.Recap) { ctl.ui.root(Screen.Stats) }
                NavItem(Icons.Rounded.EmojiEvents, "Logros", "実績", screen == Screen.Achievements) { ctl.ui.root(Screen.Achievements) }
                NavItem(Icons.Rounded.Pets, "Mascota", "ペット", screen == Screen.Pet) { ctl.ui.root(Screen.Pet) }
                NavItem(Icons.Rounded.Palette, "Personalización", "カスタマイズ", screen == Screen.Customize) { ctl.ui.root(Screen.Customize) }
                NavItem(Icons.Rounded.Settings, "Ajustes", "設定", screen == Screen.Settings) { ctl.ui.root(Screen.Settings) }
                Row(Modifier.fillMaxWidth().padding(top = AoiSpace.s4, bottom = AoiSpace.s1, start = AoiSpace.s3), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).clickable { ctl.ui.root(Screen.Playlists) }.handCursor(), verticalAlignment = Alignment.Bottom) {
                        Text("PLAYLISTS", style = AoiText.overline)
                        Spacer(Modifier.width(AoiSpace.s2))
                        if (com.aoimelody.ui.theme.AoiLook.showJapanese) Text("プレイリスト", style = AoiText.jaCaption.copy(fontSize = 10.sp, lineHeight = 14.sp))
                    }
                    IconBtn(Icons.Rounded.Add, { ctl.ui.dialog = DialogState.NewPlaylist() }, size = 28.dp, iconSize = 16.dp, description = "Nueva playlist")
                }
            }
            item {
                PlaylistNav(null, "Favoritas", screen == Screen.SmartDetail(SmartList.FAVORITES), icon = Icons.Rounded.Favorite) { ctl.ui.go(Screen.SmartDetail(SmartList.FAVORITES)) }
            }
            items(ctl.playlists, key = { it.id }) { p ->
                PlaylistNav(null, p.name, screen == Screen.PlaylistDetail(p.id), icon = Icons.AutoMirrored.Rounded.QueueMusic) { ctl.ui.go(Screen.PlaylistDetail(p.id)) }
            }
        }
        if (ctl.scanning) {
            Column(Modifier.fillMaxWidth().padding(vertical = AoiSpace.s2, horizontal = AoiSpace.s2)) {
                Text("Escaneando ${ctl.scanDone} de ${ctl.scanTotal}", style = AoiText.numeric.copy(fontSize = 12.sp))
                Spacer(Modifier.height(AoiSpace.s1))
                ProgressLine(if (ctl.scanTotal == 0) 0f else ctl.scanDone.toFloat() / ctl.scanTotal, Modifier.fillMaxWidth(), 4.dp)
                Text(ctl.scanCurrent, style = AoiText.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        ProfileCard()
    }
}

@Composable
private fun SideLabel(text: String, jp: String) {
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    Row(Modifier.padding(start = AoiSpace.s3, top = AoiSpace.s4, bottom = AoiSpace.s1), verticalAlignment = Alignment.Bottom) {
        Text(text.uppercase(), style = AoiText.overline)
        Spacer(Modifier.width(AoiSpace.s2))
        if (AoiLook.showJapanese) Text(jp, style = AoiText.jaCaption.copy(fontSize = 10.sp, lineHeight = 14.sp))
    }
}

/**
 * Destino de navegación lateral (40dp, `radius-md`). Seleccionado: `surface-raised` + `line`,
 * icono y etiqueta en `aoi-ink`. Hover y pulsado con la capa de estado.
 */
@Composable
private fun NavItem(icon: ImageVector, label: String, jp: String, selected: Boolean, badge: String? = null, onClick: () -> Unit) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val shape = RoundedCornerShape(AoiRadius.md)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 1.dp).height(40.dp)
            .clip(shape)
            .then(if (selected) Modifier.glassSurface(shape) else Modifier)
            .hoverable(src).stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .handCursor()
            .padding(horizontal = AoiSpace.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (selected) c.aoiInk else c.inkMuted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(AoiSpace.s3))
        Text(
            label,
            style = (if (selected) AoiText.bodyStrong else AoiText.body).copy(color = if (selected) c.aoiInk else c.ink),
            modifier = Modifier.weight(1f), maxLines = 1,
        )
        if (badge != null) Text(badge, style = AoiText.numeric.copy(fontSize = 12.sp))
        else if ((hovered || selected) && AoiLook.showJapanese) Text(jp, style = AoiText.jaCaption.copy(fontSize = 10.sp))
    }
}

@Composable
private fun PlaylistNav(@Suppress("UNUSED_PARAMETER") emoji: String?, name: String, selected: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(AoiRadius.md)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 1.dp).height(36.dp).clip(shape)
            .then(if (selected) Modifier.glassSurface(shape) else Modifier)
            .hoverable(src).stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick).handCursor()
            .padding(horizontal = AoiSpace.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon ?: Icons.AutoMirrored.Rounded.QueueMusic, null, tint = if (selected) c.aoiInk else c.inkMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(AoiSpace.s3))
        Text(
            name,
            style = (if (selected) AoiText.bodyStrong else AoiText.body).copy(fontSize = 14.sp, color = if (selected) c.aoiInk else c.ink),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ProfileCard() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    val li = ctl.levelInfo
    val pet = Pets.byId(ctl.profile.petId)
    val shape = RoundedCornerShape(AoiRadius.lg)
    val src = remember { MutableInteractionSource() }
    // Pulsable: borde line-strong y capa de estado
    Row(
        Modifier.fillMaxWidth().padding(top = AoiSpace.s2).clip(shape)
            .glassSurface(shape, edge = c.lineStrong)
            .hoverable(src).stateLayer(src)
            .clickable(interactionSource = src, indication = null) { ctl.ui.root(Screen.Achievements) }.handCursor()
            .padding(AoiSpace.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PetSlot(PetSize.Small) { PixelArtBadge("companion/${pet.id}", Icons.Rounded.Pets, true, size = 40.dp) }
        Spacer(Modifier.width(AoiSpace.s3))
        Column(Modifier.weight(1f)) {
            Text(ctl.profile.name.ifBlank { "Oyente" }, style = AoiText.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Nivel ${li.level} · ${Levels.title(li.level).es}", style = AoiText.caption.copy(fontFeatureSettings = "tnum"), maxLines = 1)
            Spacer(Modifier.height(AoiSpace.s1))
            ProgressLine(li.progress, Modifier.fillMaxWidth(), 4.dp)
        }
    }
}

@Suppress("unused")
@Composable
private fun unusedPainter() = rememberVectorPainter(Icons.Rounded.MusicNote)

@Suppress("unused")
private val spacing = Arrangement.spacedBy(4.dp)
