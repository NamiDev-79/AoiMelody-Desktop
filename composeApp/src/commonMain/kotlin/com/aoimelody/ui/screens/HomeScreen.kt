package com.aoimelody.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DoneAll
import com.aoimelody.core.Mission
import com.aoimelody.core.MissionKind
import com.aoimelody.ui.components.HeartButton
import com.aoimelody.ui.components.PetSprite
import com.aoimelody.ui.components.hasJapanese
import com.aoimelody.ui.theme.AoiLook
import androidx.compose.material.icons.rounded.Pets
import com.aoimelody.ui.components.PixelArtBadge
import com.aoimelody.ui.components.PetSlot
import com.aoimelody.ui.components.PetSize

import com.aoimelody.ui.components.glassSurface

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.Levels
import com.aoimelody.core.MissionProgress
import com.aoimelody.core.Pets
import com.aoimelody.core.Screen
import com.aoimelody.core.SmartList
import com.aoimelody.core.localDateTime
import com.aoimelody.core.nowMs
import com.aoimelody.model.Track
import com.aoimelody.ui.components.AoiIsotipo
import com.aoimelody.ui.components.Artwork
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.GlassCard
import com.aoimelody.ui.components.GradientButton
import com.aoimelody.ui.components.HoverBox
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.ProgressLine
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiText
import com.aoimelody.ui.theme.aoiShadow1
import com.aoimelody.ui.components.stateLayer
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.trackTitleStyle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.FolderOpen
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.LocalAoiFonts

@Composable
fun HomeScreen() {
    val ctl = LocalController.current
    val tracks = ctl.visibleTracks
    if (tracks.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp)) { EmptyLibraryCard() }
        return
    }
    val recent = ctl.smartTracks(SmartList.RECENT).take(14)
    val top = ctl.smartTracks(SmartList.MOST_PLAYED).take(9)
    val albums = remember(tracks) { tracks.groupBy { it.albumKey }.values.sortedByDescending { l -> l.maxOf { it.addedAt } }.take(14) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(32.dp), verticalArrangement = Arrangement.spacedBy(34.dp)) {
        item { HomeHero(ctl.current ?: recent.firstOrNull() ?: tracks.first()) }
        item { MixRow() }
        if (recent.size > 1) item {
            Shelf("Vuelve a ponerlas", "最近再生", { ctl.ui.go(Screen.SmartDetail(SmartList.RECENT)) }) { TrackCardRow(recent) }
        }
        if (top.size >= 3) item {
            Shelf("Tus más escuchadas", "ヘビロテ", { ctl.ui.go(Screen.SmartDetail(SmartList.MOST_PLAYED)) }) { RankRow(top) }
        }
        item {
            Shelf("Recién llegados", "新着アルバム", { ctl.ui.root(Screen.Albums) }) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(albums, key = { it.first().albumKey }) { list -> AlbumCard(list, 170.dp) }
                }
            }
        }
    }
}

/** Lo que suena (o lo último que sonó) en grande y, al lado, la mascota con las misiones del día. Sin tarjeta. */
@Composable
private fun HomeHero(track: Track) {
    val ctl = LocalController.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val tight = maxWidth < 900.dp
        val cover = if (tight) 180.dp else 228.dp
        Row(verticalAlignment = Alignment.CenterVertically) {
            HoverBox(onClick = { ctl.ui.go(Screen.AlbumDetail(track.albumKey)) }) {
                Artwork(track.artPath, track.albumKey, Modifier.size(cover), RoundedCornerShape(AoiRadius.lg), sizePx = 480, iconSize = 56.dp)
            }
            Spacer(Modifier.width(AoiSpace.s5))
            Column(Modifier.weight(1f)) {
                val size = if (tight) 26.sp else 34.sp
                Text(
                    track.title,
                    style = (if (track.title.hasJapanese()) AoiText.jaTitle else AoiText.titleLg).copy(fontSize = size, lineHeight = size * 1.2f),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text(track.artistName, style = AoiText.body.copy(color = LocalAoi.current.inkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(AoiSpace.s4))
                Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2), verticalAlignment = Alignment.CenterVertically) {
                    val playing = ctl.isPlaying && ctl.current != null
                    GradientButton(
                        if (playing) "Pausar" else "Reproducir",
                        { if (ctl.current != null) ctl.togglePlay() else ctl.playTrack(track.id, ctl.visibleTracks.map { it.id }) },
                        icon = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    )
                    HeartButton(track.id, 40.dp)
                }
            }
            Spacer(Modifier.width(AoiSpace.s4))
            if (ctl.petVisible) HoverBox { PetSprite(if (tight) PetSize.Small else PetSize.Medium) }
            Spacer(Modifier.width(AoiSpace.s3))
            DailyGoals(Modifier.width(148.dp))
        }
    }
}

/** Misiones del día como tres anillos: cuánto llevas y qué ganas, sin frases. Pulsarlas lleva a Logros. */
@Composable
private fun DailyGoals(modifier: Modifier) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val missions = remember(ctl.events.size, ctl.profile.counters, ctl.liveListenedStep / 3) { ctl.missions() }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AoiSpace.s1)) {
        missions.forEach { mp ->
            val src = remember { MutableInteractionSource() }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.sm)).hoverable(src).stateLayer(src)
                    .clickable(interactionSource = src, indication = null) { ctl.ui.root(Screen.Achievements) }.handCursor()
                    .semantics { contentDescription = mp.mission.text }.padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val w = 4.dp.toPx()
                        val box = Size(size.width - w, size.height - w)
                        drawArc(c.ink.copy(alpha = 0.12f), 0f, 360f, false, Offset(w / 2, w / 2), box, style = Stroke(w))
                        if (mp.fraction > 0f) drawArc(c.aoiInk, -90f, 360f * mp.fraction, false, Offset(w / 2, w / 2), box, style = Stroke(w, cap = StrokeCap.Round))
                    }
                    Icon(if (mp.done) Icons.Rounded.Check else missionIcon(mp.mission.kind), null, tint = if (mp.done) c.aoiInk else c.ink, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(AoiSpace.s2))
                Column {
                    Text(missionShort(mp.mission), style = AoiText.label, maxLines = 1)
                    Text(if (mp.done) "Hecho" else "+${mp.mission.xp} XP", style = AoiText.caption.copy(color = c.aoiInk), maxLines = 1)
                }
            }
        }
    }
}

private fun missionIcon(k: MissionKind): ImageVector = when (k) {
    MissionKind.MINUTES -> Icons.Rounded.Schedule
    MissionKind.TRACKS -> Icons.Rounded.MusicNote
    MissionKind.ARTISTS -> Icons.Rounded.Mic
    MissionKind.NEW_TRACKS -> Icons.Rounded.Explore
    MissionKind.FAVORITES -> Icons.Rounded.Favorite
    MissionKind.GENRES -> Icons.Rounded.Category
    MissionKind.COMPLETE -> Icons.Rounded.DoneAll
}

private fun missionShort(m: Mission): String = "${m.target} " + when (m.kind) {
    MissionKind.MINUTES -> "minutos"
    MissionKind.TRACKS -> "canciones"
    MissionKind.ARTISTS -> "artistas"
    MissionKind.NEW_TRACKS -> "nuevas"
    MissionKind.FAVORITES -> "favoritas"
    MissionKind.GENRES -> "géneros"
    MissionKind.COMPLETE -> "completas"
}

/** Mezclas de un toque: cada una enseña tres carátulas de lo que va a sonar. Las vacías no aparecen. */
@Composable
private fun MixRow() {
    val ctl = LocalController.current
    val mixes = listOf(
        "Aleatorio" to ctl.visibleTracks,
        "Sin estrenar" to ctl.smartTracks(SmartList.NEVER),
        "Favoritas" to ctl.smartTracks(SmartList.FAVORITES),
        "Las mejores" to ctl.smartTracks(SmartList.TOP_RATED),
    ).filter { it.second.isNotEmpty() }
    Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
        mixes.forEach { (name, list) -> MixPill(name, list, Modifier.weight(1f)) { ctl.playTracks(list.map { it.id }, shuffle = true) } }
    }
}

@Composable
private fun MixPill(name: String, list: List<Track>, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAoi.current
    val covers = remember(list.size, list.first().id) { list.distinctBy { it.albumKey }.take(3) }
    val src = remember { MutableInteractionSource() }
    val hovered by src.collectIsHoveredAsState()
    Row(
        modifier.height(60.dp).clip(CircleShape).background(c.ink.copy(alpha = 0.07f)).hoverable(src).stateLayer(src)
            .clickable(interactionSource = src, indication = null, onClick = onClick).handCursor().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width((44 + 18 * (covers.size - 1)).dp)) {
            covers.indices.reversed().forEach { i ->
                Artwork(covers[i].artPath, covers[i].albumKey, Modifier.offset(x = (18 * i).dp).size(44.dp), CircleShape, sizePx = 96, iconSize = 16.dp)
            }
        }
        Spacer(Modifier.width(AoiSpace.s3))
        Text(name, style = AoiText.label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Icon(Icons.Rounded.PlayArrow, null, tint = if (hovered) c.aoiInk else c.inkMuted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(4.dp))
    }
}

/** Estante: el propio título lleva a la lista completa. */
@Composable
private fun Shelf(title: String, jp: String, onMore: () -> Unit, content: @Composable () -> Unit) {
    val c = LocalAoi.current
    Column {
        HoverBox(onClick = onMore) { hovered ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = AoiText.title)
                Icon(Icons.Rounded.ChevronRight, "Ver todo", tint = if (hovered) c.aoiInk else c.inkMuted, modifier = Modifier.size(26.dp))
                if (AoiLook.showJapanese) Text(jp, style = AoiText.jaCaption)
            }
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

/** Las más escuchadas con su puesto en grande, medio tapado por la carátula. */
@Composable
private fun RankRow(tracks: List<Track>) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val ids = remember(tracks) { tracks.map { it.id } }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(tracks, key = { _, t -> t.id }) { i, t ->
            Box {
                Text(
                    "${i + 1}",
                    style = AoiText.stat.copy(fontSize = 120.sp, lineHeight = 120.sp, fontWeight = FontWeight.Black, color = if (i == 0) c.aoiInk else c.ink.copy(alpha = 0.22f)),
                    modifier = Modifier.padding(top = 22.dp),
                )
                Box(Modifier.padding(start = 54.dp)) {
                    MediaCard(t.artPath, t.albumKey, t.title, t.artistName, 140.dp, onPlay = { ctl.playTrack(t.id, ids) }) { ctl.playTrack(t.id, ids) }
                }
            }
        }
    }
}

@Composable
fun PetCard(modifier: Modifier, todayMs: Long, large: Boolean = false) {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    val li = ctl.levelInfo
    val pet = Pets.byId(ctl.profile.petId)
    val (stage, _) = Pets.stage(li.level)
    val hour = localDateTime(nowMs()).hour
    val mood = remember(ctl.isPlaying, ctl.current?.id, hour, todayMs / 600_000) { Pets.mood(ctl.isPlaying, hour, todayMs) }
    val title = Levels.title(li.level)
    // Mascota pixel-art (si hay una activa) o el compañero como sello (hanko)
    val pixel = ctl.activePet?.takeIf { ctl.petVisible }
    GlassCard(modifier, corner = AoiRadius.lg, padding = AoiSpace.s5) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PetSlot(if (large && !com.aoimelody.ui.theme.AoiLook.narrow) PetSize.Medium else PetSize.Small) { PixelArtBadge("companion/${pet.id}", Icons.Rounded.Pets, ctl.isPlaying, size = 68.dp) }
            Spacer(Modifier.width(AoiSpace.s4))
            Column {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                    Text(pixel?.pack?.name ?: pet.name, style = AoiText.heading)
                    if (pixel == null) Text(pet.jp, style = AoiText.jaCaption.copy(fontSize = 13.sp))
                }
                if (pixel != null) {
                    // Toda la información de la mascota también existe como texto
                    val st = pixel.pack.stages.getOrNull(ctl.petStageIndex)
                    Text("Etapa: ${st?.name ?: "1"} · ${ctl.pet.state.label}", style = AoiText.meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    pixel.pack.stages.getOrNull(ctl.petStageIndex + 1)?.let { nx ->
                        if (!ctl.petEvolutionPending) Text("Evoluciona a ${nx.name} en el nivel ${nx.level}", style = AoiText.caption, maxLines = if (large) 2 else 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Text("Etapa: $stage", style = AoiText.meta)
                }
                Spacer(Modifier.height(AoiSpace.s1))
                Text(
                    (if (pixel != null) ctl.petLine else null) ?: mood.second.trimEnd('!', '~').trim(),
                    style = AoiText.body.copy(fontSize = 13.sp), maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "Nivel ${li.level}",
                style = TextStyle(fontFamily = fonts.sans, color = c.ink, fontSize = 21.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
            )
            Spacer(Modifier.width(AoiSpace.s2))
            if (com.aoimelody.ui.theme.AoiLook.showJapanese) Text(title.jp, style = AoiText.jaCaption, modifier = Modifier.padding(bottom = 3.dp))
            Text(if (com.aoimelody.ui.theme.AoiLook.showJapanese) " · ${title.es}" else title.es, style = AoiText.caption, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(bottom = 3.dp))
            Text(
                "${li.xpInLevel}/${li.xpForNext} XP",
                style = TextStyle(fontFamily = fonts.sans, fontSize = 11.sp, color = c.inkMuted, fontFeatureSettings = "tnum"), maxLines = 1,
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
        Spacer(Modifier.height(AoiSpace.s2))
        ProgressLine(li.progress, Modifier.fillMaxWidth(), 6.dp)
    }
}

@Composable
fun MissionsCard() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    val missions = remember(ctl.events.size, ctl.profile.counters, ctl.liveListenedStep / 3) { ctl.missions() }
    GlassCard(Modifier.fillMaxWidth(), corner = AoiRadius.lg, padding = AoiSpace.s5) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Misiones diarias", style = AoiText.title)
                    Spacer(Modifier.width(AoiSpace.s2))
                    if (com.aoimelody.ui.theme.AoiLook.showJapanese) Text("デイリーミッション", style = AoiText.jaCaption, modifier = Modifier.padding(bottom = 3.dp))
                }
            }
            val done = missions.count { it.done }
            Text(
                "$done/3 completadas",
                style = TextStyle(fontFamily = fonts.sans, fontSize = 12.sp, color = if (done == 3) c.aoiInk else c.inkMuted, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
            )
        }
        Spacer(Modifier.height(AoiSpace.s3))
        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
            missions.forEach { MissionItem(it, Modifier.weight(1f)) }
        }
    }
}

@Composable
fun MissionItem(mp: MissionProgress, modifier: Modifier) {
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    val shape = RoundedCornerShape(AoiRadius.md)
    Column(
        modifier.glassSurface(shape, fill = c.surfaceSunken, edge = if (mp.done) c.aoiInk else null)
            .padding(AoiSpace.s3),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (mp.done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                null,
                tint = if (mp.done) c.aoiInk else c.inkMuted,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(mp.mission.text.trimEnd('!').trim(), style = AoiText.label, maxLines = 2, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        ProgressLine(mp.fraction, Modifier.fillMaxWidth(), 6.dp)
        Spacer(Modifier.height(6.dp))
        Row {
            Text(
                "${mp.current}/${mp.mission.target}",
                style = TextStyle(fontFamily = fonts.sans, fontSize = 11.sp, color = c.inkMuted, fontFeatureSettings = "tnum"),
                modifier = Modifier.weight(1f),
            )
            Text(
                "+${mp.mission.xp} XP",
                style = TextStyle(fontFamily = fonts.sans, fontSize = 11.sp, color = c.aoiInk, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
            )
        }
    }
}

@Composable
private fun EmptyLibraryCard() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    Spacer(Modifier.height(AoiSpace.s5))
    GlassCard(Modifier.fillMaxWidth(), corner = AoiRadius.lg, padding = AoiSpace.s6) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AoiIsotipo(Modifier.size(64.dp))
            Spacer(Modifier.height(AoiSpace.s3))
            Text("Tu biblioteca está vacía", style = AoiText.title)
            Text("Añade la carpeta donde guardas tu música o arrastra archivos a la ventana.", style = AoiText.body.copy(color = c.inkMuted))
            Spacer(Modifier.height(AoiSpace.s4))
            Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                GradientButton("Añadir carpeta de música", { ctl.addFolder() }, icon = Icons.Rounded.CreateNewFolder)
                GhostButton("Abrir archivos…", { ctl.addFilesDialog() }, icon = Icons.Rounded.FolderOpen)
            }
        }
    }
}

@Composable
fun TrackCardRow(tracks: List<Track>) {
    val ctl = LocalController.current
    val ids = remember(tracks) { tracks.map { it.id } }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        items(tracks, key = { it.id }) { t ->
            MediaCard(t.artPath, t.albumKey, t.title, t.artistName, 160.dp, onPlay = { ctl.playTrack(t.id, ids) }) { ctl.playTrack(t.id, ids) }
        }
    }
}

@Composable
fun AlbumCard(list: List<Track>, size: Dp) {
    val ctl = LocalController.current
    val first = list.first()
    val c = LocalAoi.current
    val play = { ctl.playTracks(list.sortedWith(compareBy({ it.discNo }, { it.trackNo })).map { it.id }, 0, shuffle = false) }
    // Carátula apilada con vinilo; título centrado y artista en tinta aoi
    HoverBox(Modifier.width(size), onClick = { ctl.ui.go(Screen.AlbumDetail(first.albumKey)) }) { hovered ->
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box {
                com.aoimelody.ui.components.AlbumStack(first.artPath, first.albumKey, size, hovered)
                if (hovered) {
                    val side = size * 0.78f
                    HoverBox(
                        Modifier.padding(start = side - 44.dp - AoiSpace.s2, top = size * 0.84f - (size * 0.84f - side) / 2 - 44.dp - AoiSpace.s2).size(44.dp)
                            .aoiShadow1(CircleShape, c.dark).clip(CircleShape).background(c.aoi),
                        onClick = play,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, "Reproducir", tint = c.onAoi, modifier = Modifier.size(24.dp).align(Alignment.Center))
                    }
                }
            }
            Spacer(Modifier.height(AoiSpace.s2))
            Text(first.albumName, style = trackTitleStyle(first.albumName), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(
                first.albumArtistName + if (first.year > 0) " · ${first.year}" else "",
                style = AoiText.meta.copy(color = c.aoiInk, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
fun MediaCard(
    artPath: String?,
    seed: String,
    title: String,
    subtitle: String,
    size: Dp,
    round: Boolean = false,
    onPlay: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val c = LocalAoi.current
    HoverBox(Modifier.width(size), onClick = onClick) { hovered ->
        Column {
            Box(Modifier.size(size)) {
                val shape = if (round) CircleShape else RoundedCornerShape(AoiRadius.lg)
                Artwork(
                    artPath, seed,
                    Modifier.fillMaxSize().aspectRatio(1f),
                    shape, sizePx = 360, iconSize = 42.dp,
                )
                if (hovered && onPlay != null) {
                    HoverBox(
                        Modifier.align(Alignment.BottomEnd).padding(AoiSpace.s3).size(44.dp)
                            .aoiShadow1(CircleShape, c.dark)
                            .clip(CircleShape).background(c.aoi),
                        onClick = onPlay,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, "Reproducir", tint = c.onAoi, modifier = Modifier.size(24.dp).align(Alignment.Center))
                    }
                }
            }
            Spacer(Modifier.height(AoiSpace.s2))
            Text(title, style = trackTitleStyle(title), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = AoiText.meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
