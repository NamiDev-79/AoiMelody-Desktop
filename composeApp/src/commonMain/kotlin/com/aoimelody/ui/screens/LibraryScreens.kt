package com.aoimelody.ui.screens

import com.aoimelody.ui.components.GenreCover
import com.aoimelody.ui.components.glassSurface
import com.aoimelody.ui.components.cardBorder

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.DialogState
import com.aoimelody.core.Screen
import com.aoimelody.core.formatListen
import com.aoimelody.core.stableHue
import com.aoimelody.model.Track
import com.aoimelody.ui.components.Artwork
import com.aoimelody.ui.components.EmptyState
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.GradientButton
import com.aoimelody.ui.components.HoverBox
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.PageHeader
import com.aoimelody.ui.components.SectionTitle
import com.aoimelody.ui.components.SortKey
import com.aoimelody.ui.components.TrackList
import com.aoimelody.ui.theme.LocalAoi

private fun List<Track>.totalDuration() = sumOf { it.durationMs }

private val songSortKeys = listOf(
    SortKey.TITLE,
    SortKey.ARTIST,
    SortKey.ALBUM,
    SortKey.FOLDER,
    SortKey.ADDED,
    SortKey.DURATION,
    SortKey.SIZE,
)

@Composable
fun SongsScreen() {
    val ctl = LocalController.current
    if (ctl.visibleTracks.isEmpty()) { LibraryEmpty(); return }
    var sort by remember { mutableStateOf(SortKey.ADDED) }
    var ascending by remember { mutableStateOf(false) }
    TrackList(
        ctl.visibleTracks,
        Modifier.fillMaxSize(),
        sortKey = sort,
        ascending = ascending,
        onSortChange = { key, direction -> sort = key; ascending = direction },
    ) { ids ->
        item {
            Column(Modifier.fillMaxWidth()) {
                PageHeader("Canciones", "曲 · SONGS", "${ctl.visibleTracks.size} canciones · ${formatListen(ctl.visibleTracks.totalDuration())}") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton("Reproducir", { ctl.playTracks(ids, 0, shuffle = false) }, icon = Icons.Rounded.PlayArrow)
                        GradientButton("Aleatorio", { ctl.playTracks(ids, shuffle = true) }, icon = Icons.Rounded.Shuffle)
                    }
                }
                LibrarySortControls(
                    options = songSortKeys.map { it.label },
                    selectedIndex = songSortKeys.indexOf(sort),
                    ascending = ascending,
                    onOptionSelected = { sort = songSortKeys[it] },
                    onDirectionToggle = { ascending = !ascending },
                )
            }
        }
    }
}

@Composable
private fun LibrarySortControls(
    options: List<String>,
    selectedIndex: Int,
    ascending: Boolean,
    onOptionSelected: (Int) -> Unit,
    onDirectionToggle: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            GhostButton(
                "Ordenar por: ${options[selectedIndex]}",
                { expanded = true },
                icon = Icons.AutoMirrored.Rounded.Sort,
                small = true,
            )
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEachIndexed { index, option ->
                    DropdownMenuItem(
                        text = { Text(option, fontSize = 13.sp) },
                        onClick = {
                            onOptionSelected(index)
                            expanded = false
                        },
                    )
                }
            }
        }
        IconBtn(
            if (ascending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
            onDirectionToggle,
            size = 32.dp,
            iconSize = 17.dp,
            description = if (ascending) "Orden ascendente" else "Orden descendente",
        )
    }
}

@Composable
fun LibraryEmpty() {
    val ctl = LocalController.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        EmptyState("", "Aún no hay música", "Añade una carpeta o arrastra archivos a la ventana.") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GradientButton("Añadir carpeta", { ctl.addFolder() }, icon = Icons.Rounded.CreateNewFolder)
                GhostButton("Abrir archivos…", { ctl.addFilesDialog() })
            }
        }
    }
}

/** Cabecera grande para álbum / artista / playlist / género. */
@Composable
fun DetailHeader(
    artPath: String?,
    seed: String,
    kind: String,
    title: String,
    subtitle: String,
    ids: List<String>,
    roundArt: Boolean = false,
    emoji: String? = null,
    cover: (@Composable (Modifier, androidx.compose.ui.graphics.Shape) -> Unit)? = null,
    extra: @Composable (() -> Unit)? = null,
) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    @Suppress("UNUSED_VARIABLE") val unusedEmoji = emoji
    Row(Modifier.fillMaxWidth().padding(bottom = AoiSpace.s5), verticalAlignment = Alignment.Bottom) {
        val shape = if (roundArt) CircleShape else RoundedCornerShape(AoiRadius.lg)
        // Sin emoji ni brillo de color: carátula (o 青) con shadow-2
        val artMod = Modifier.size(200.dp).aoiShadow2(shape, c.dark)
        if (cover != null) cover(artMod, shape) else Artwork(artPath, seed, artMod, shape, sizePx = 512, iconSize = 64.dp)
        Spacer(Modifier.width(AoiSpace.s5))
        Column(Modifier.weight(1f)) {
            Text(kind.uppercase(), style = AoiText.overline)
            Text(
                title, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = if (title.hasJapanese()) AoiText.jaTitle.copy(fontSize = 34.sp, lineHeight = 44.sp) else AoiText.titleLg.copy(fontSize = 34.sp, lineHeight = 42.sp),
            )
            Text(subtitle, style = AoiText.body.copy(color = c.inkMuted, fontFeatureSettings = "tnum"))
            Spacer(Modifier.height(AoiSpace.s4))
            Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2), verticalAlignment = Alignment.CenterVertically) {
                GradientButton("Reproducir", { ctl.playTracks(ids, 0, shuffle = false) }, icon = Icons.Rounded.PlayArrow)
                GhostButton("Aleatorio", { ctl.playTracks(ids, shuffle = true) }, icon = Icons.Rounded.Shuffle)
                IconBtn(Icons.AutoMirrored.Rounded.QueueMusic, { ctl.addToQueue(ids) }, description = "Añadir a la cola")
                IconBtn(Icons.Rounded.AddCircleOutline, { ctl.ui.dialog = DialogState.AddToPlaylist(ids) }, description = "Añadir a playlist")
                extra?.invoke()
            }
        }
    }
}

// ───────────── Álbumes ─────────────

@Composable
fun AlbumsScreen() {
    val ctl = LocalController.current
    if (ctl.visibleTracks.isEmpty()) { LibraryEmpty(); return }
    var sort by remember { mutableStateOf(0) }
    var ascending by remember { mutableStateOf(false) }
    val albums = remember(ctl.visibleTracks, sort, ascending) {
        val groups = ctl.visibleTracks.groupBy { it.albumKey }.values.toList()
        val ordered = when (sort) {
            1 -> groups.sortedBy { it.first().albumArtistName.lowercase() }
            2 -> groups.sortedBy { it.size }
            else -> groups.sortedBy { it.first().albumName.lowercase() }
        }
        if (ascending) ordered else ordered.reversed()
    }
    LazyVerticalGrid(
        GridCells.Adaptive(184.dp), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(32.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.fillMaxWidth()) {
                PageHeader("Álbumes", "アルバム", "${albums.size} álbumes")
                LibrarySortControls(
                    options = listOf("Nombre", "Artista", "Canciones"),
                    selectedIndex = sort,
                    ascending = ascending,
                    onOptionSelected = { sort = it },
                    onDirectionToggle = { ascending = !ascending },
                )
            }
        }
        items(albums, key = { it.first().albumKey }) { list -> AlbumCard(list, 184.dp) }
    }
}

@Composable
fun AlbumDetailScreen(key: String) {
    val ctl = LocalController.current
    val list = remember(ctl.visibleTracks, key) { ctl.visibleTracks.filter { it.albumKey == key }.sortedWith(compareBy({ it.discNo }, { it.trackNo }, { it.title })) }
    if (list.isEmpty()) { EmptyState("", "Álbum no encontrado", "Puede que lo hayas quitado de tu biblioteca."); return }
    val f = list.first()
    TrackList(list, Modifier.fillMaxSize(), showAlbum = false, numbered = true) { ids ->
        item {
            DetailHeader(
                f.artPath, f.albumKey, "Álbum", f.albumName,
                listOfNotNull(f.albumArtistName, f.year.takeIf { it > 0 }?.toString(), "${list.size} canciones", formatListen(list.totalDuration()), f.genre.ifBlank { null }).joinToString("  ·  "),
                ids,
            )
        }
    }
}

// ───────────── Artistas ─────────────

@Composable
fun ArtistsScreen() {
    val ctl = LocalController.current
    if (ctl.visibleTracks.isEmpty()) { LibraryEmpty(); return }
    var sort by remember { mutableStateOf(0) }
    var ascending by remember { mutableStateOf(false) }
    val artists = remember(ctl.visibleTracks, sort, ascending) {
        val groups = ctl.visibleTracks.groupBy { it.artistName }.toList()
        val ordered = when (sort) {
            1 -> groups.sortedBy { it.second.size }
            2 -> groups.sortedBy { group -> group.second.map { it.albumKey }.distinct().size }
            else -> groups.sortedBy { it.first.lowercase() }
        }
        if (ascending) ordered else ordered.reversed()
    }
    LazyVerticalGrid(
        GridCells.Adaptive(170.dp), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(32.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.fillMaxWidth()) {
                PageHeader("Artistas", "アーティスト", "${artists.size} artistas")
                LibrarySortControls(
                    options = listOf("Nombre", "Canciones", "Álbumes"),
                    selectedIndex = sort,
                    ascending = ascending,
                    onOptionSelected = { sort = it },
                    onDirectionToggle = { ascending = !ascending },
                )
            }
        }
        items(artists, key = { it.first }) { (name, list) ->
            val art = list.firstOrNull { it.artPath != null }
            MediaCard(
                art?.artPath, name, name, "${list.size} canciones · ${list.map { it.albumKey }.distinct().size} álbumes", 170.dp, round = true,
                onPlay = { ctl.playTracks(list.map { it.id }, shuffle = true) },
            ) { ctl.ui.go(Screen.ArtistDetail(name)) }
        }
    }
}

@Composable
fun ArtistDetailScreen(name: String) {
    val ctl = LocalController.current
    val list = remember(ctl.visibleTracks, name) { ctl.visibleTracks.filter { it.artistName == name || it.albumArtistName == name } }
    if (list.isEmpty()) { EmptyState("", "Artista no encontrado", "Puede que lo hayas quitado de tu biblioteca."); return }
    val albums = remember(list) { list.groupBy { it.albumKey }.values.sortedByDescending { it.first().year } }
    val top = remember(list, ctl.user.size) { list.sortedByDescending { ctl.user[it.id]?.playCount ?: 0 } }
    val listened = remember(list, ctl.events.size) { val ids = list.map { it.id }.toSet(); ctl.events.filter { it.trackId in ids }.sumOf { it.listenedMs } }
    TrackList(top, Modifier.fillMaxSize()) { ids ->
        item {
            DetailHeader(
                list.firstOrNull { it.artPath != null }?.artPath, name, "Artista", name,
                "${list.size} canciones  ·  ${albums.size} álbumes  ·  escuchado ${formatListen(listened)}",
                ids, roundArt = true,
            )
        }
        albumsRow(albums)
    }
}

private fun LazyListScope.albumsRow(albums: List<List<Track>>) {
    if (albums.isEmpty()) return
    item {
        SectionTitle("Álbumes", "アルバム")
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(albums, key = { it.first().albumKey }) { AlbumCard(it, 150.dp) }
        }
        Spacer(Modifier.height(26.dp))
        SectionTitle("Canciones", "曲")
        Spacer(Modifier.height(8.dp))
    }
}

// ───────────── Géneros ─────────────

@Composable
fun GenresScreen() {
    val ctl = LocalController.current
    if (ctl.visibleTracks.isEmpty()) { LibraryEmpty(); return }
    val genres = remember(ctl.visibleTracks) { ctl.visibleTracks.groupBy { it.genreName }.toList().sortedByDescending { it.second.size } }
    LazyVerticalGrid(
        GridCells.Adaptive(220.dp), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(32.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { PageHeader("Géneros", "ジャンル", "${genres.size} géneros") }
        items(genres, key = { it.first }) { (g, list) ->
            // Género: tarjeta pulsable (line-strong + capa de estado), sin colores por tono ni brillos
            val c = LocalAoi.current
            val src = remember { MutableInteractionSource() }
            val shape = RoundedCornerShape(AoiRadius.md)
            Box(
                Modifier.fillMaxWidth().height(104.dp)
                    .clip(shape)
                    .glassSurface(shape, edge = c.lineStrong)
                    .hoverable(src).stateLayer(src)
                    .clickable(interactionSource = src, indication = null) { ctl.ui.go(Screen.GenreDetail(g)) }.handCursor()
                    .padding(AoiSpace.s4),
            ) {
                Text(g, style = if (g.hasJapanese()) AoiText.jaHeading else AoiText.heading, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("${list.size} canciones", style = AoiText.meta.copy(fontFeatureSettings = "tnum"), modifier = Modifier.align(Alignment.BottomStart))
            }
        }
    }
}

@Composable
fun GenreDetailScreen(name: String) {
    val ctl = LocalController.current
    val list = remember(ctl.visibleTracks, name) { ctl.visibleTracks.filter { it.genreName == name } }
    TrackList(list, Modifier.fillMaxSize()) { ids ->
        item {
            DetailHeader(
                null, name, "Género", name, "${list.size} canciones · ${formatListen(list.totalDuration())}", ids,
                cover = { m, s -> GenreCover(name, list, m, s) },
            )
        }
    }
}

// ───────────── Carpetas ─────────────

@Composable
fun FoldersScreen() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    var sort by remember { mutableStateOf(0) }
    var ascending by remember { mutableStateOf(false) }
    val folders = remember(ctl.visibleTracks, sort, ascending) {
        val groups = ctl.visibleTracks.groupBy { it.folder }.toList()
        val ordered = when (sort) {
            1 -> groups.sortedBy { it.second.size }
            2 -> groups.sortedBy { folder -> folder.second.maxOfOrNull { it.lastModified } ?: 0L }
            else -> groups.sortedBy { (path, _) -> path.substringAfterLast('\\').substringAfterLast('/').lowercase() }
        }
        if (ascending) ordered else ordered.reversed()
    }
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(32.dp)) {
        item {
            Column(Modifier.fillMaxWidth()) {
                PageHeader("Carpetas", "フォルダ", "${ctl.settings.folders.size} carpetas raíz · ${folders.size} subcarpetas con música") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton("Re-escanear", { ctl.rescan() }, icon = Icons.Rounded.Refresh)
                        GradientButton("Añadir carpeta", { ctl.addFolder() }, icon = Icons.Rounded.CreateNewFolder)
                    }
                }
                LibrarySortControls(
                    options = listOf("Nombre", "Canciones", "Fecha de modificación"),
                    selectedIndex = sort,
                    ascending = ascending,
                    onOptionSelected = { sort = it },
                    onDirectionToggle = { ascending = !ascending },
                )
            }
        }
        if (folders.isEmpty()) item { LibraryEmpty() }
        items(folders, key = { it.first }) { (path, list) ->
            HoverBox(Modifier.fillMaxWidth().padding(vertical = 3.dp), onClick = { ctl.ui.go(Screen.FolderDetail(path)) }) { hovered ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.md))
                        .background(if (hovered) c.text.copy(alpha = 0.06f) else c.glass)
                        .cardBorder(c.borderSoft, RoundedCornerShape(AoiRadius.md))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Folder, null, tint = c.primary, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(path.substringAfterLast('\\').substringAfterLast('/'), fontWeight = FontWeight.Bold, color = c.text, fontSize = 14.sp)
                        Text(path, fontSize = 11.sp, color = c.text3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("${list.size} canciones", fontSize = 12.sp, color = c.text2)
                    Spacer(Modifier.width(8.dp))
                    IconBtn(Icons.Rounded.FolderOpen, { list.firstOrNull()?.let { ctl.platform.revealInExplorer(it.path) } }, size = 30.dp, iconSize = 17.dp)
                }
            }
        }
    }
}

@Composable
fun FolderDetailScreen(path: String) {
    val ctl = LocalController.current
    val list = remember(ctl.visibleTracks, path) { ctl.visibleTracks.filter { it.folder == path }.sortedWith(compareBy({ it.discNo }, { it.trackNo }, { it.title })) }
    TrackList(list, Modifier.fillMaxSize()) { ids ->
        item {
            DetailHeader(list.firstOrNull { it.artPath != null }?.artPath, path, "Carpeta", path.substringAfterLast('\\').substringAfterLast('/'), path, ids)
        }
    }
}

// ───────────── Búsqueda ─────────────

@Composable
fun SearchScreen() {
    val ctl = LocalController.current
    val q = ctl.search.trim().lowercase()
    if (q.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState("", "Busca en tu biblioteca", "Escribe en la barra superior un título, artista, álbum o género.")
        }
        return
    }
    val terms = q.split(' ').filter { it.isNotBlank() }
    val songs = remember(ctl.visibleTracks, q) {
        ctl.visibleTracks.filter { t ->
            val hay = (t.title + " " + t.artistName + " " + t.albumName + " " + t.genre).lowercase()
            terms.all { it in hay }
        }
    }
    val artists = remember(songs) { songs.groupBy { it.artistName }.filterKeys { k -> terms.all { it in k.lowercase() } }.toList().take(12) }
    val albums = remember(songs) { songs.groupBy { it.albumKey }.values.filter { l -> terms.all { it in l.first().albumName.lowercase() || it in l.first().albumArtistName.lowercase() } }.take(12) }
    if (songs.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { EmptyState("", "Sin resultados", "No hay nada que coincida con «${ctl.search}».") }
        return
    }
    TrackList(songs, Modifier.fillMaxSize()) { _ ->
        item { PageHeader("Resultados", "検索", "${songs.size} canciones para «${ctl.search}»") }
        if (artists.isNotEmpty()) item {
            SectionTitle("Artistas", "アーティスト")
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                items(artists, key = { it.first }) { (name, list) ->
                    MediaCard(list.firstOrNull { it.artPath != null }?.artPath, name, name, "${list.size} canciones", 130.dp, round = true) { ctl.ui.go(Screen.ArtistDetail(name)) }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        if (albums.isNotEmpty()) item {
            SectionTitle("Álbumes", "アルバム")
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                items(albums, key = { it.first().albumKey }) { AlbumCard(it, 140.dp) }
            }
            Spacer(Modifier.height(24.dp))
        }
        item { SectionTitle("Canciones", "曲") }
    }
}
