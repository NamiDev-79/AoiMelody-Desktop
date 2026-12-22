package com.aoimelody.ui

import androidx.compose.material.icons.rounded.Person
import com.aoimelody.ui.components.IconTile
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.AppController
import com.aoimelody.core.Screen
import com.aoimelody.core.SmartList
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.PetSlot
import com.aoimelody.ui.components.PlaylistCover
import com.aoimelody.ui.components.SmartCover
import com.aoimelody.ui.components.glassSurface
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.theme.AoiLook
import com.aoimelody.ui.theme.AoiMotion
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.aoiShadow1
import com.aoimelody.ui.theme.aoiShadow2
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape

/** Estilos de navegación (Settings.navStyle). */
object NavStyle {
    const val PANEL = 0
    const val SIDEBAR = 1
    const val RAIL = 2
    const val ISLAND = 3
    const val MOSAIC = 4
}

/** Un destino principal de la app, compartido por todos los estilos de navegación. */
class NavDest(
    val icon: ImageVector,
    val label: String,
    val jp: String,
    val group: String,
    val active: (Screen) -> Boolean,
    val target: Screen,
)

val navDestinations: List<NavDest> = listOf(
    NavDest(Icons.Rounded.Home, "Inicio", "ホーム", "", { it == Screen.Home }, Screen.Home),
    NavDest(Icons.Rounded.MusicNote, "Canciones", "曲", "Biblioteca", { it == Screen.Songs }, Screen.Songs),
    NavDest(Icons.Rounded.Album, "Álbumes", "アルバム", "Biblioteca", { it == Screen.Albums || it is Screen.AlbumDetail }, Screen.Albums),
    NavDest(Icons.Rounded.Mic, "Artistas", "アーティスト", "Biblioteca", { it == Screen.Artists || it is Screen.ArtistDetail }, Screen.Artists),
    NavDest(Icons.Rounded.Category, "Géneros", "ジャンル", "Biblioteca", { it == Screen.Genres || it is Screen.GenreDetail }, Screen.Genres),
    NavDest(Icons.Rounded.Folder, "Carpetas", "フォルダ", "Biblioteca", { it == Screen.Folders || it is Screen.FolderDetail }, Screen.Folders),
    NavDest(Icons.Rounded.Download, "Descargas", "ダウンロード", "Biblioteca", { it == Screen.Downloads }, Screen.Downloads),
    NavDest(Icons.AutoMirrored.Rounded.QueueMusic, "Playlists", "プレイリスト", "Biblioteca",
        { it == Screen.Playlists || it is Screen.PlaylistDetail || it is Screen.SmartDetail }, Screen.Playlists),
    NavDest(Icons.Rounded.BarChart, "Estadísticas", "統計", "Tú", { it == Screen.Stats || it is Screen.Recap }, Screen.Stats),
    NavDest(Icons.Rounded.EmojiEvents, "Logros", "実績", "Tú", { it == Screen.Achievements }, Screen.Achievements),
    NavDest(Icons.Rounded.Pets, "Mascota", "ペット", "Tú", { it == Screen.Pet }, Screen.Pet),
    NavDest(Icons.Rounded.Palette, "Personalización", "カスタマイズ", "Tú", { it == Screen.Customize }, Screen.Customize),
    NavDest(Icons.Rounded.Settings, "Ajustes", "設定", "Tú", { it == Screen.Settings }, Screen.Settings),
)

/** Estado del lanzador del estilo Mosaico. */
object NavUi {
    var launcherOpen by mutableStateOf(false)
}

private fun AppController.navigate(d: NavDest) {
    ui.root(d.target)
    NavUi.launcherOpen = false
}

// ───────────────────────── Riel ─────────────────────────

/**
 * Riel: columna estrecha de vidrio con iconos y una etiqueta diminuta debajo. El activo lleva
 * una pastilla de color tras el icono (como en iPadOS/Material You).
 */
@Composable
fun NavRail(modifier: Modifier = Modifier) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val screen = ctl.ui.screen
    val shape = RoundedCornerShape(AoiRadius.xl)
    BoxWithConstraints(
        modifier.padding(start = AoiSpace.s3, top = AoiSpace.s1, bottom = AoiSpace.s3).width(84.dp)
            .aoiShadow1(shape, c.dark).glassSurface(shape, fill = c.glassFill),
    ) {
        // Elige la densidad según la altura: holgado → compacto → solo iconos. Si ni así cabe,
        // la lista se desplaza con un difuminado en los bordes en vez de cortarse en seco.
        val groups = navDestinations.zipWithNext().count { (a, b) -> a.group != b.group }
        val n = navDestinations.size
        fun need(item: Dp, divider: Dp, footer: Dp): Dp =
            item * n + divider * groups + 2.dp * (n + groups) + footer + AoiSpace.s3 * 2
        val pet = ctl.petVisible
        val density = when {
            maxHeight >= need(59.dp, AoiSpace.s2 * 2 + 1.dp, if (pet) 102.dp else 72.dp) -> RailDensity.Comfortable
            maxHeight >= need(47.dp, 9.dp, if (pet) 78.dp else 58.dp) -> RailDensity.Compact
            else -> RailDensity.Icons
        }
        Column(
            Modifier.fillMaxSize().padding(vertical = if (density == RailDensity.Comfortable) AoiSpace.s3 else AoiSpace.s2),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val scroll = rememberScrollState()
            Column(
                Modifier.weight(1f).fillMaxWidth().fadingEdges(scroll).verticalScroll(scroll),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                navDestinations.forEachIndexed { i, d ->
                    if (i > 0 && d.group != navDestinations[i - 1].group) {
                        val pad = if (density == RailDensity.Comfortable) AoiSpace.s2 else 4.dp
                        Box(Modifier.padding(vertical = pad).width(28.dp).height(1.dp).background(c.line))
                    }
                    RailItem(d, d.active(screen), density) { ctl.navigate(d) }
                }
            }
            Spacer(Modifier.height(if (density == RailDensity.Comfortable) AoiSpace.s2 else 6.dp))
            val li = ctl.levelInfo
            if (pet) {
                // La mascota activa vive al pie del riel; tocarla la despierta, el nivel abre su sección.
                val target = when (density) { RailDensity.Comfortable -> 72.dp; RailDensity.Compact -> 56.dp; RailDensity.Icons -> 48.dp }
                PetSlot(target, Modifier.padding(2.dp)) {}
            } else {
                val seal = if (density == RailDensity.Comfortable) 44.dp else 36.dp
                Box(Modifier.clip(CircleShape).stateLayer().clickable { ctl.ui.root(Screen.Achievements) }.handCursor()) {
                    IconTile(Icons.Rounded.Person, size = seal, shape = CircleShape)
                }
            }
            Text(
                "Nv ${li.level}", style = AoiText.caption.copy(fontSize = 10.sp),
                modifier = Modifier.padding(top = 2.dp).clip(RoundedCornerShape(AoiRadius.xs))
                    .clickable { ctl.ui.root(if (pet) Screen.Pet else Screen.Achievements) }.handCursor()
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
    }
}

private enum class RailDensity { Comfortable, Compact, Icons }

/** Difumina el contenido arriba/abajo solo cuando hay más por desplazar en esa dirección. */
private fun Modifier.fadingEdges(scroll: ScrollState, edge: Dp = 18.dp): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val e = edge.toPx()
        val top = (scroll.value / e).coerceIn(0f, 1f)
        val bottom = ((scroll.maxValue - scroll.value) / e).coerceIn(0f, 1f)
        if (top > 0f) drawRect(
            Brush.verticalGradient(0f to Color.Black.copy(alpha = top), 1f to Color.Transparent, endY = e),
            size = Size(size.width, e), blendMode = BlendMode.DstOut,
        )
        if (bottom > 0f) drawRect(
            Brush.verticalGradient(
                0f to Color.Transparent, 1f to Color.Black.copy(alpha = bottom),
                startY = size.height - e, endY = size.height,
            ),
            topLeft = Offset(0f, size.height - e), size = Size(size.width, e), blendMode = BlendMode.DstOut,
        )
    }

@Composable
private fun RailItem(d: NavDest, selected: Boolean, density: RailDensity, onClick: () -> Unit) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val pill = when (density) { RailDensity.Comfortable -> 30.dp; RailDensity.Compact -> 26.dp; RailDensity.Icons -> 32.dp }
    Column(
        Modifier.width(72.dp).clip(RoundedCornerShape(AoiRadius.md))
            .hoverable(src).clickable(interactionSource = src, indication = null, onClick = onClick).handCursor()
            .padding(vertical = if (density == RailDensity.Comfortable) 6.dp else 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.width(52.dp).height(pill).clip(CircleShape)
                .then(if (selected) Modifier.background(c.aoi.copy(alpha = 0.22f)) else Modifier)
                .stateLayer(src),
            contentAlignment = Alignment.Center,
        ) {
            Icon(d.icon, d.label, tint = if (selected) c.aoiInk else c.inkMuted, modifier = Modifier.size(20.dp))
        }
        // En modo solo iconos solo el activo conserva su nombre (sin saltos de altura al pasar el ratón).
        if (density != RailDensity.Icons || selected) {
            Text(
                d.label, style = AoiText.caption.copy(fontSize = if (density == RailDensity.Comfortable) 10.5.sp else 10.sp,
                    color = if (selected) c.aoiInk else c.text2),
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = if (density == RailDensity.Comfortable) 3.dp else 2.dp),
            )
        }
    }
}

// ───────────────────────── Isla superior ─────────────────────────

/**
 * Isla: cápsula flotante centrada sobre el contenido. Solo el destino activo muestra su nombre
 * (la pastilla se expande con animación); el resto son iconos con tooltip.
 */
@Composable
fun NavIsland(modifier: Modifier = Modifier) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val screen = ctl.ui.screen
    val shape = CircleShape
    Box(modifier.fillMaxWidth().padding(top = AoiSpace.s1, bottom = AoiSpace.s2), contentAlignment = Alignment.Center) {
        Row(
            Modifier.aoiShadow2(shape, c.dark).glassSurface(shape, fill = c.glassFill).padding(6.dp)
                .animateContentSize(tween(AoiMotion.durationMs * 2)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            navDestinations.forEachIndexed { i, d ->
                if (i > 0 && d.group != navDestinations[i - 1].group) {
                    Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(20.dp).background(c.line))
                }
                IslandItem(d, d.active(screen)) { ctl.navigate(d) }
            }
        }
    }
}

@Composable
private fun IslandItem(d: NavDest, selected: Boolean, onClick: () -> Unit) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    // Activo: pastilla aoi con nombre. Al pasar el ratón por otro, se despliega su nombre en tinta.
    val showLabel = selected || hovered
    Row(
        Modifier.height(40.dp).clip(CircleShape)
            .background(if (selected) c.aoi else androidx.compose.ui.graphics.Color.Transparent)
            .hoverable(src).stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick).handCursor()
            .padding(horizontal = if (showLabel) AoiSpace.s4 else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(d.icon, d.label, tint = if (selected) c.onAoi else if (hovered) c.aoiInk else c.inkMuted, modifier = Modifier.size(20.dp))
        if (showLabel) {
            Text(
                d.label, style = AoiText.bodyStrong.copy(color = if (selected) c.onAoi else c.aoiInk), maxLines = 1,
                modifier = Modifier.padding(start = AoiSpace.s2),
            )
        }
    }
}

// ───────────────────────── Mosaico ─────────────────────────

/** Mosaico: sin menú fijo. Una ficha arriba a la izquierda dice dónde estás y abre el tablero. */
@Composable
fun NavMosaicChip(modifier: Modifier = Modifier) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val current = navDestinations.firstOrNull { it.active(ctl.ui.screen) }
    val shape = CircleShape
    val src = remember { MutableInteractionSource() }
    Row(modifier.fillMaxWidth().padding(start = AoiSpace.s6, top = AoiSpace.s1, bottom = AoiSpace.s1)) {
        Row(
            Modifier.height(44.dp).aoiShadow1(shape, c.dark).glassSurface(shape, fill = c.glassFill)
                .hoverable(src).stateLayer(src)
                .clickable(interactionSource = src, indication = null) { NavUi.launcherOpen = true }.handCursor()
                .padding(start = 6.dp, end = AoiSpace.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(c.aoi), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Apps, "Abrir el tablero", tint = c.onAoi, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(AoiSpace.s3))
            if (current != null) {
                Icon(current.icon, null, tint = c.aoiInk, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(AoiSpace.s2))
                Text(current.label, style = AoiText.bodyStrong.copy(color = c.aoiInk))
                if (AoiLook.showJapanese) {
                    Spacer(Modifier.width(AoiSpace.s2))
                    Text(current.jp, style = AoiText.jaCaption.copy(fontSize = 10.sp))
                }
            } else {
                Text("Menú", style = AoiText.bodyStrong)
            }
        }
    }
}

/**
 * Tablero del Mosaico: capa a pantalla completa con fichas grandes de vidrio agrupadas
 * (Biblioteca · Tú) y una fila con tus playlists. Se cierra al elegir o al pulsar fuera.
 */
@Composable
fun NavLauncher() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val screen = ctl.ui.screen
    AnimatedVisibility(
        NavUi.launcherOpen,
        enter = fadeIn(tween(AoiMotion.durationMs * 2)) + scaleIn(tween(AoiMotion.durationMs * 2), initialScale = 0.96f),
        exit = fadeOut(tween(AoiMotion.durationMs)) + scaleOut(tween(AoiMotion.durationMs), targetScale = 0.98f),
    ) {
        Box(
            Modifier.fillMaxSize().background(c.night.copy(alpha = if (c.dark) 0.55f else 0.28f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { NavUi.launcherOpen = false },
            contentAlignment = Alignment.Center,
        ) {
            val shape = RoundedCornerShape(AoiRadius.xl)
            Column(
                Modifier.widthIn(max = 880.dp).padding(AoiSpace.s6)
                    .aoiShadow2(shape, c.dark).glassSurface(shape, fill = c.surfaceRaised)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(AoiSpace.s5),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("¿A dónde vamos?", style = AoiText.title)
                        if (AoiLook.showJapanese) Text("どこへ行く？", style = AoiText.jaCaption)
                    }
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).stateLayer().clickable { NavUi.launcherOpen = false }.handCursor(),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Close, "Cerrar", tint = c.text2) }
                }
                Spacer(Modifier.height(AoiSpace.s4))
                val home = navDestinations.first()
                val lib = navDestinations.filter { it.group == "Biblioteca" }
                val you = navDestinations.filter { it.group == "Tú" }
                Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                    MosaicTile(home, home.active(screen), Modifier.weight(1.618f).height(196.dp), big = true) { ctl.navigate(home) }
                    Column(Modifier.weight(2f), verticalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                        lib.chunked(4).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                                row.forEach { d -> MosaicTile(d, d.active(screen), Modifier.weight(1f).height(92.dp)) { ctl.navigate(d) } }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(AoiSpace.s3))
                Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                    you.forEach { d -> MosaicTile(d, d.active(screen), Modifier.weight(1f).height(72.dp), wide = true) { ctl.navigate(d) } }
                }
                Spacer(Modifier.height(AoiSpace.s4))
                Text("PLAYLISTS", style = AoiText.overline)
                Spacer(Modifier.height(AoiSpace.s2))
                Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                    QuickList("Favoritas", { SmartCover(SmartList.FAVORITES, it, RoundedCornerShape(AoiRadius.sm)) }) {
                        ctl.ui.go(Screen.SmartDetail(SmartList.FAVORITES)); NavUi.launcherOpen = false
                    }
                    ctl.playlists.take(6).forEach { p ->
                        val tracks = p.trackIds.mapNotNull { ctl.trackById[it] }
                        QuickList(p.name, { PlaylistCover(p, tracks, it, RoundedCornerShape(AoiRadius.sm), iconSize = 20.dp) }) {
                            ctl.ui.go(Screen.PlaylistDetail(p.id)); NavUi.launcherOpen = false
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MosaicTile(d: NavDest, selected: Boolean, modifier: Modifier, big: Boolean = false, wide: Boolean = false, onClick: () -> Unit) {
    val c = LocalAoi.current
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    val shape = RoundedCornerShape(AoiRadius.lg)
    Box(
        modifier.clip(shape)
            .then(
                if (selected) Modifier.glassSurface(shape, fill = c.aoi.copy(alpha = 0.18f), edge = c.aoi)
                else Modifier.glassSurface(shape, fill = c.surfaceSunken),
            )
            .hoverable(src).stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick).handCursor()
            .padding(if (big) AoiSpace.s5 else AoiSpace.s3),
    ) {
        if (wide) {
            Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
                Icon(d.icon, null, tint = if (selected || hovered) c.aoiInk else c.inkMuted, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(AoiSpace.s3))
                Text(d.label, style = AoiText.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Icon(
                d.icon, null, tint = if (selected || hovered) c.aoiInk else c.inkMuted,
                modifier = Modifier.align(Alignment.TopStart).size(if (big) 40.dp else 22.dp),
            )
            Column(Modifier.align(Alignment.BottomStart)) {
                if (big && AoiLook.showJapanese) Text(d.jp, style = AoiText.jaHeading)
                Text(d.label, style = if (big) AoiText.titleLg else AoiText.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun QuickList(name: String, cover: @Composable (Modifier) -> Unit, onClick: () -> Unit) {
    Column(
        Modifier.width(84.dp).clip(RoundedCornerShape(AoiRadius.sm)).stateLayer().clickable(onClick = onClick).handCursor().padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        cover(Modifier.size(64.dp))
        Spacer(Modifier.height(4.dp))
        Text(name, style = AoiText.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
