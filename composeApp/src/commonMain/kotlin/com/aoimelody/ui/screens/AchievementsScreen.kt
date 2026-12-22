package com.aoimelody.ui.screens

import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.GTranslate
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPicture
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Looks
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.ui.graphics.vector.ImageVector
import com.aoimelody.ui.components.PixelArtBadge
import androidx.compose.runtime.LaunchedEffect

import com.aoimelody.ui.components.glassSurface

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.Achievement
import com.aoimelody.core.Achievements
import com.aoimelody.core.Levels
import com.aoimelody.core.Tier
import com.aoimelody.core.formatListen
import com.aoimelody.ui.components.Chip
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.PageHeader
import com.aoimelody.ui.components.ProgressLine
import com.aoimelody.ui.components.SectionTitle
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
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.CalendarMonth
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.LocalAoiFonts
import com.aoimelody.ui.theme.Themes

@Composable
fun AchievementsScreen() {
    val ctl = LocalController.current
    // Abrir Logros es una interacción en primer plano: momento para mostrar una evolución pendiente
    LaunchedEffect(Unit) { if (ctl.petEvolutionPending) ctl.startPetEvolution() }
    val c = LocalAoi.current
    var filter by remember { mutableStateOf(0) } // 0 todos, 1 desbloqueados, 2 pendientes
    val ctx = remember(ctl.events, ctl.user.size, ctl.playlists.size, ctl.tracks.size, ctl.profile) {
        Achievements.build(ctl.events, ctl.user, ctl.playlists.size, ctl.tracks.size, ctl.profile)
    }
    val unlocked = ctl.profile.unlocked
    val list = Achievements.all.filter {
        when (filter) { 1 -> it.id in unlocked; 2 -> it.id !in unlocked; else -> true }
    }.sortedWith(compareBy({ it.id !in unlocked }, { -(it.progress(ctx).toFloat() / it.target) }))
    val li = ctl.levelInfo

    LazyVerticalGrid(
        GridCells.Adaptive(270.dp), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(32.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            PageHeader("Logros", "実績", "${unlocked.size}/${Achievements.all.size} desbloqueados · ${ctl.profile.xp} XP totales")
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                PetCard(Modifier.weight(1f).height(if (ctl.petVisible) 300.dp else 230.dp), ctl.todayListenedMs(), large = true)
                Column(Modifier.weight(1.4f)) { MissionsCard() }
            }
        }
        // Ruta de niveles
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Spacer(Modifier.height(8.dp))
                SectionTitle("Camino al estrellato", "スターへの道")
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(Levels.titles) { t ->
                        val fonts = LocalAoiFonts.current
                        val reached = li.level >= t.minLevel
                        val themesHere = Themes.all.filter { it.unlockLevel in t.minLevel until (Levels.titles.firstOrNull { n -> n.minLevel > t.minLevel }?.minLevel ?: 999) && it.unlockLevel > 1 }
                        val shape = RoundedCornerShape(AoiRadius.md)
                        @Suppress("UNUSED_VARIABLE") val unusedFonts = fonts
                        // Rango: tarjeta estática con sello; alcanzado = contorno aoi-ink
                        Column(
                            Modifier.width(150.dp).glassSurface(shape, fill = if (reached) c.surfaceRaised else c.surfaceSunken, edge = if (reached) c.aoiInk else null)
                                .padding(AoiSpace.s3),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (reached) {
                                PixelArtBadge("rank/${t.minLevel}", rankIcon(t.minLevel), true, size = BADGE)
                            } else {
                                Box(Modifier.size(BADGE), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Lock, "Bloqueado", tint = c.inkMuted, modifier = Modifier.size(22.dp))
                                }
                            }
                            Spacer(Modifier.height(AoiSpace.s2))
                            Text(t.jp, style = AoiText.jaBody.copy(fontWeight = FontWeight.Bold, color = if (reached) c.ink else c.inkMuted))
                            Text(t.es, style = AoiText.meta)
                            Text("Nivel ${t.minLevel}", style = AoiText.label.copy(fontSize = 12.sp, color = if (reached) c.aoiInk else c.inkMuted, fontFeatureSettings = "tnum"))
                            themesHere.forEach { th -> Text("Tema ${th.name}", style = AoiText.caption, textAlign = TextAlign.Center) }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Logros", "トロフィー", Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Todos", "Desbloqueados", "Pendientes").forEachIndexed { i, l -> Chip(l, filter == i, { filter = i }) }
                    }
                }
            }
        }
        items(list, key = { it.id }) { a -> AchievementCard(a, a.progress(ctx), unlocked[a.id]) }
    }
}

/** Hueco de las insignias: caben dibujos de 32 px al doble (o al triple en pantallas densas) con un pequeño margen. */
private val BADGE = 68.dp

/** Icono de recambio de cada logro, por si faltara su dibujo (`pixelart/achievement/<id>.png`). */
private fun achievementIcon(id: String): ImageVector = when (id) {
    "first_song" -> Icons.Rounded.MusicNote
    "plays_100" -> Icons.Rounded.Album
    "plays_500" -> Icons.Rounded.LibraryMusic
    "plays_2000" -> Icons.Rounded.EmojiEvents
    "hours_1" -> Icons.Rounded.Timer
    "hours_10" -> Icons.Rounded.Headphones
    "hours_50" -> Icons.Rounded.NightsStay
    "hours_200" -> Icons.Rounded.AutoAwesome
    "explorer_50" -> Icons.Rounded.Explore
    "explorer_300" -> Icons.Rounded.Map
    "streak_3" -> Icons.Rounded.LocalFireDepartment
    "streak_7" -> Icons.Rounded.Bolt
    "streak_30" -> Icons.Rounded.LocalFlorist
    "night_owl" -> Icons.Rounded.Bedtime
    "early_bird" -> Icons.Rounded.WbTwilight
    "fav_10" -> Icons.Rounded.Favorite
    "fav_50" -> Icons.Rounded.VolunteerActivism
    "curator" -> Icons.Rounded.EditNote
    "library_500" -> Icons.Rounded.LibraryBooks
    "critic" -> Icons.Rounded.Star
    "eq_master" -> Icons.Rounded.Equalizer
    "karaoke" -> Icons.Rounded.Mic
    "marathon" -> Icons.Rounded.DirectionsRun
    "rainbow" -> Icons.Rounded.Looks
    "kamioshi" -> Icons.Rounded.Repeat
    "mini" -> Icons.Rounded.PictureInPicture
    "stylist" -> Icons.Rounded.Palette
    "center" -> Icons.Rounded.WorkspacePremium
    "artists_100" -> Icons.Rounded.RecordVoiceOver
    "genres_15" -> Icons.Rounded.TravelExplore
    "oshi_50" -> Icons.Rounded.Favorite
    "album_day" -> Icons.Rounded.Album
    "discover_day" -> Icons.Rounded.Explore
    "no_skip" -> Icons.Rounded.TrackChanges
    "session_2h" -> Icons.Rounded.Waves
    "full_moon" -> Icons.Rounded.Brightness2
    "four_seasons" -> Icons.Rounded.Eco
    "nihongo" -> Icons.Rounded.Translate
    "new_year" -> Icons.Rounded.Celebration
    "midnight" -> Icons.Rounded.Schedule
    "weekend_3h" -> Icons.Rounded.Weekend
    "full_day" -> Icons.Rounded.Contrast
    "rewind" -> Icons.Rounded.History
    "translator" -> Icons.Rounded.GTranslate
    "pet_pal" -> Icons.Rounded.Pets
    "one_hit" -> Icons.Rounded.RepeatOne
    else -> Icons.Rounded.EmojiEvents
}

/** Icono de recambio de cada rango (`pixelart/rank/<nivel>.png`). */
private fun rankIcon(minLevel: Int): ImageVector = when (minLevel) {
    1 -> Icons.Rounded.Spa
    3 -> Icons.Rounded.Backpack
    5 -> Icons.Rounded.Mic
    8 -> Icons.Rounded.AutoAwesome
    12 -> Icons.Rounded.Star
    16 -> Icons.Rounded.Stars
    20 -> Icons.Rounded.WorkspacePremium
    else -> Icons.Rounded.Diamond
}

private fun tierColors(t: Tier): List<Color> = when (t) {
    Tier.BRONZE -> listOf(Color(0xFFE0A070), Color(0xFFB0683A))
    Tier.SILVER -> listOf(Color(0xFFE8EEF5), Color(0xFF9AA7B8))
    Tier.GOLD -> listOf(Color(0xFFFFE07A), Color(0xFFE0A21C))
    Tier.PLATINUM -> listOf(Color(0xFFB8F3FF), Color(0xFFC6A8FF), Color(0xFFFFB3E0))
}

@Composable
private fun AchievementCard(a: Achievement, progress: Long, unlockedAt: Long?) {
    val c = LocalAoi.current
    val done = unlockedAt != null
    val frac = (progress.toFloat() / a.target).coerceIn(0f, 1f)
    val shape = RoundedCornerShape(AoiRadius.md)
    Row(
        Modifier.fillMaxWidth().height(116.dp).glassSurface(shape, fill = if (done) c.surfaceRaised else c.surfaceSunken, edge = if (done) c.aoiInk else null)
            .padding(AoiSpace.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PixelArtBadge("achievement/${a.id}", achievementIcon(a.id), done, size = BADGE, accent = tierColors(a.tier))
            Text(a.tier.label, style = AoiText.caption.copy(fontWeight = FontWeight.Bold), maxLines = 1)
        }
        Spacer(Modifier.width(AoiSpace.s3))
        Column(Modifier.weight(1f)) {
            Text(a.title.cleanCopy(), style = AoiText.bodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(a.desc.cleanCopy(), style = AoiText.meta, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.weight(1f))
            if (done) {
                Text("Desbloqueado · +${a.xp} XP", style = AoiText.label.copy(fontSize = 12.sp, color = c.aoiInk, fontFeatureSettings = "tnum"))
            } else {
                ProgressLine(frac, Modifier.fillMaxWidth(), 4.dp)
                Spacer(Modifier.height(3.dp))
                Row {
                    val cur = if (a.isTime) formatListen(progress.coerceAtMost(a.target)) else progress.coerceAtMost(a.target).toString()
                    val tgt = if (a.isTime) formatListen(a.target) else a.target.toString()
                    Text("$cur / $tgt", style = AoiText.numeric.copy(fontSize = 12.sp), modifier = Modifier.weight(1f))
                    Text("+${a.xp} XP", style = AoiText.numeric.copy(fontSize = 12.sp, color = c.aoiInk, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
