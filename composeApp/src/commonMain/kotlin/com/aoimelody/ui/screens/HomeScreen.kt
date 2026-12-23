package com.aoimelody.ui.screens

import androidx.compose.material.icons.rounded.Pets
import com.aoimelody.ui.components.PixelArtBadge
import com.aoimelody.ui.components.PetSlot
import com.aoimelody.ui.components.PetSize

import com.aoimelody.ui.components.glassSurface

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FiberNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.aoimelody.core.StatsEngine
import com.aoimelody.core.formatListen
import com.aoimelody.core.greeting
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
import com.aoimelody.ui.components.SectionTitle
import com.aoimelody.ui.theme.AoiRadius
import com.aoimelody.ui.theme.AoiSpace
import com.aoimelody.ui.theme.AoiRatio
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
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(32.dp)) {
        item { HeroRow() }
        if (ctl.visibleTracks.isEmpty()) {
            item { EmptyLibraryCard() }
            return@LazyColumn
        }
        item {
            Spacer(Modifier.height(26.dp))
            MissionsCard()
        }
        val recent = ctl.smartTracks(SmartList.RECENT).take(14)
        if (recent.isNotEmpty()) item {
            Spacer(Modifier.height(30.dp))
            SectionTitle("Continuar escuchando", "最近再生") {
                GhostButton("Ver todo", { ctl.ui.go(Screen.SmartDetail(SmartList.RECENT)) }, small = true)
            }
            Spacer(Modifier.height(12.dp))
            TrackCardRow(recent)
        }
        item {
            val albums = ctl.visibleTracks.groupBy { it.albumKey }.values.sortedByDescending { l -> l.maxOf { it.addedAt } }.take(14)
            Spacer(Modifier.height(30.dp))
            SectionTitle("Añadidos recientemente", "新着アルバム") {
                GhostButton("Álbumes", { ctl.ui.root(Screen.Albums) }, small = true)
            }
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                items(albums, key = { it.first().albumKey }) { list -> AlbumCard(list, 170.dp) }
            }
        }
        val top = ctl.smartTracks(SmartList.MOST_PLAYED).take(14)
        if (top.isNotEmpty()) item {
            Spacer(Modifier.height(30.dp))
            SectionTitle("Tu rotación pesada", "ヘビロテ") {
                GhostButton("Ver todo", { ctl.ui.go(Screen.SmartDetail(SmartList.MOST_PLAYED)) }, small = true)
            }
            Spacer(Modifier.height(12.dp))
            TrackCardRow(top)
        }
        item {
            Spacer(Modifier.height(30.dp))
            SectionTitle("Descubre", "発見")
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s4)) {
                MixTile(Icons.Rounded.Shuffle, "Mix aleatorio", "Toda tu biblioteca", Modifier.weight(1f)) { ctl.playTracks(ctl.visibleTracks.map { it.id }, shuffle = true) }
                MixTile(Icons.Rounded.FiberNew, "Sin escuchar", "Canciones nuevas para ti", Modifier.weight(1f)) {
                    ctl.playTracks(ctl.smartTracks(SmartList.NEVER).map { it.id }, shuffle = true)
                }
                MixTile(Icons.Rounded.Favorite, "Favoritas", "Tus canciones con corazón", Modifier.weight(1f)) {
                    ctl.playTracks(ctl.smartTracks(SmartList.FAVORITES).map { it.id }, shuffle = true)
                }
                MixTile(Icons.Rounded.Star, "Mejor valoradas", "4 y 5 estrellas", Modifier.weight(1f)) {
                    ctl.playTracks(ctl.smartTracks(SmartList.TOP_RATED).map { it.id }, shuffle = true)
                }
            }
        }
    }
}

@Composable
private fun HeroRow() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val fonts = LocalAoiFonts.current
    val hour = localDateTime(nowMs()).hour
    val (jp, es) = greeting(hour)
    val todayMs = ctl.todayListenedMs()
    val streak = remember(ctl.events.size) { StatsEngine.streaks(ctl.events).first }
    val shape = RoundedCornerShape(AoiRadius.lg)
    Row(Modifier.fillMaxWidth().height(220.dp), horizontalArrangement = Arrangement.spacedBy(AoiSpace.s4)) {
        Box(
            Modifier.weight(AoiRatio.phi).fillMaxSize()
                .clip(shape)
                .glassSurface(shape, c.gradientTint),
        ) {
            Column(Modifier.fillMaxSize().padding(AoiSpace.s5)) {
                if (com.aoimelody.ui.theme.AoiLook.showJapanese) Text(jp, style = AoiText.jaHeading.copy(color = c.aoiInk))
                Text("$es, ${ctl.profile.name.ifBlank { "oyente" }}", style = AoiText.titleLg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(AoiSpace.s1))
                Text(
                    "Hoy: ${formatListen(todayMs)} escuchados · Racha de $streak ${if (streak == 1) "día" else "días"} · ${ctl.visibleTracks.size} canciones",
                    style = TextStyle(fontFamily = fonts.sans, fontSize = 13.sp, color = c.inkMuted, fontFeatureSettings = "tnum"),
                )
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                    GradientButton("Reproducir todo", { ctl.playTracks(ctl.visibleTracks.map { it.id }, shuffle = true) }, icon = Icons.Rounded.Shuffle)
                    GhostButton("Favoritas", { ctl.ui.go(Screen.SmartDetail(SmartList.FAVORITES)) }, icon = Icons.Rounded.Favorite)
                    // En una ventana estrecha no caben tres botones; Estadísticas ya está en el menú
                    if (!com.aoimelody.ui.theme.AoiLook.narrow) GhostButton("Estadísticas", { ctl.ui.root(Screen.Stats) }, icon = Icons.Rounded.Explore)
                }
            }
        }
        PetCard(Modifier.weight(1f).fillMaxSize(), todayMs)
    }
}

@Composable
private fun HeroButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    val c = LocalAoi.current
    @Suppress("UNUSED_VARIABLE") val unused = c
    GhostButton(text, onClick, icon = icon)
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
private fun MixTile(icon: ImageVector, title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAoi.current
    val shape = RoundedCornerShape(AoiRadius.md)
    val src = remember { MutableInteractionSource() }
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().clip(shape)
                .glassSurface(shape, edge = c.lineStrong)
                .hoverable(src).stateLayer(src)
                .clickable(interactionSource = src, indication = null, onClick = onClick).handCursor()
                .padding(AoiSpace.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(AoiRadius.sm)).background(c.surfaceSunken).border(1.dp, c.line, RoundedCornerShape(AoiRadius.sm)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = c.aoiInk, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(AoiSpace.s3))
            Column {
                Text(title, style = AoiText.bodyStrong)
                Text(subtitle, style = AoiText.meta)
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
