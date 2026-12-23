package com.aoimelody.ui.screens

import kotlin.math.roundToInt
import androidx.compose.material.icons.rounded.SportsEsports
import com.aoimelody.ui.components.ProgressLine
import com.aoimelody.ui.components.IconTile
import com.aoimelody.ui.components.PetSize
import com.aoimelody.ui.components.PetSlot
import com.aoimelody.ui.components.PetQuickPicker
import com.aoimelody.core.formatCount
import com.aoimelody.core.formatListen
import com.aoimelody.core.localDate
import com.aoimelody.core.MONTHS
import com.aoimelody.core.Achievements
import com.aoimelody.core.Levels
import com.aoimelody.ui.components.PixelArtBadge
import androidx.compose.material.icons.rounded.Pets
import com.aoimelody.ui.components.PetManager

import com.aoimelody.ui.components.glassSurface

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import com.aoimelody.ui.theme.AoiSquircleShape as RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoimelody.core.APP_VERSION
import com.aoimelody.core.DialogState
import com.aoimelody.core.SupportTopic
import com.aoimelody.core.LocalPlatform
import com.aoimelody.core.Screen
import com.aoimelody.core.Pets
import com.aoimelody.ui.components.AoiSwitch
import com.aoimelody.ui.components.AoiTextField
import com.aoimelody.ui.components.Chip
import com.aoimelody.ui.components.GhostButton
import com.aoimelody.ui.components.GlassCard
import com.aoimelody.ui.components.GradientButton
import com.aoimelody.ui.components.IconBtn
import com.aoimelody.ui.components.LocalController
import com.aoimelody.ui.components.PageHeader
import com.aoimelody.ui.components.handCursor
import com.aoimelody.ui.components.AoiSlider
import com.aoimelody.ui.components.CustomBackgroundLayer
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
fun SettingsScreen() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val s = ctl.settings
    val level = ctl.levelInfo.level

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(AoiSpace.s6), verticalArrangement = Arrangement.spacedBy(AoiSpace.s4)) {
        item { PageHeader("Ajustes", "設定", "Perfil, apariencia, reproducción y biblioteca") }

        // ── Perfil
        item {
            Section("Perfil", "プロフィール", Icons.Rounded.Person) {
                var name by remember { mutableStateOf(ctl.profile.name) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Nombre", color = c.ink, fontWeight = FontWeight.Bold, modifier = Modifier.width(160.dp))
                    AoiTextField(name, {
                        name = it.take(24)
                        ctl.updateProfile { p -> p.copy(name = name) }
                    }, "Tu nombre", Modifier.widthIn(max = 320.dp))
                }
                Spacer(Modifier.height(AoiSpace.s4))
                ProfileSummary()
                Spacer(Modifier.height(AoiSpace.s4))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tu mascota", style = AoiText.label)
                        Text("Evoluciona contigo y lleva los accesorios que desbloqueas.", style = AoiText.meta)
                    }
                    GhostButton("Accesorios y etapas", { ctl.ui.root(Screen.Pet) }, icon = Icons.Rounded.Pets, small = true)
                }
                Spacer(Modifier.height(AoiSpace.s2))
                PetQuickPicker()
            }
        }

        // ── Apariencia (ahora en Personalización)
        item {
            Section("Apariencia", "テーマ", Icons.Rounded.Palette) {
                SettingRow("Tema, colores, vidrio, esquinas y fondo", "Todo lo visual está ahora en su propia sección.") {
                    GradientButton("Abrir Personalización", { ctl.ui.root(Screen.Customize) }, icon = Icons.Rounded.Palette, small = true)
                }
            }
        }

        // ── Notificaciones
        item {
            Section("Notificaciones", "通知", Icons.Rounded.Notifications) {
                ToggleRow(
                    "Mostrar notificaciones",
                    if (s.notifications) "Avisos de la cola, playlists, descargas, logros, niveles y mascota" else "Desactivadas. Solo se avisa si algo falla",
                    s.notifications,
                ) { v -> ctl.setNotifications(v) }
            }
        }

        // ── Reproducción
        item {
            Section("Reproducción", "再生", Icons.Rounded.Headphones) {
                SettingRow("Ecualizador de 10 bandas", if (s.eqEnabled) "Activado · ${s.eqPreset}" else "Desactivado") {
                    GradientButton("Abrir ecualizador", { ctl.ui.eqOpen = true }, icon = Icons.Rounded.Equalizer, small = true)
                }
                SettingRow("Temporizador de apagado", ctl.sleepAt?.let { "Activo" } ?: if (ctl.sleepAfterTrack) "Al terminar la canción" else "Desactivado") {
                    GhostButton("Configurar…", { ctl.ui.dialog = DialogState.SleepTimer }, small = true)
                }
                ToggleRow("Cerrar a la bandeja", "Al cerrar la ventana, la música sigue sonando en la bandeja del sistema", s.closeToTray) { v -> ctl.updateSettings { it.copy(closeToTray = v) } }
            }
        }

        // ── Modo Gaming
        item {
            Section("Modo Gaming", "ゲーミング", Icons.Rounded.SportsEsports) {
                SettingRow("Barra para jugar", "Una barra pequeña encima del juego. Pasa el ratón por ella para ver todos los controles y arrástrala a donde quieras.") {
                    GradientButton("Abrir modo Gaming", { ctl.startGaming() }, icon = Icons.Rounded.SportsEsports, small = true)
                }
                ToggleRow("Abrirlo al empezar a jugar", "Aparece cuando un juego u otra app ocupa toda la pantalla y se cierra al terminar", s.gamingAuto) { v -> ctl.updateSettings { it.copy(gamingAuto = v) } }
                ToggleRow("Atajos dentro del juego", "Ctrl + Alt y: espacio para pausar, ← → para cambiar de canción, ↑ ↓ para el volumen, H para esconder la barra", s.gamingKeys) { v -> ctl.setGamingKeys(v) }
                SettingRow("Opacidad en reposo", "${(s.gamingOpacity * 100).roundToInt()} %") {
                    AoiSlider(((s.gamingOpacity - 0.3f) / 0.7f).coerceIn(0f, 1f), Modifier.width(220.dp)) { v -> ctl.updateSettings { it.copy(gamingOpacity = 0.3f + v * 0.7f) } }
                }
                ToggleRow("Ceder recursos al juego", "Con un juego a pantalla completa, AoiMelody baja su prioridad y sus animaciones aunque no uses la barra", s.gameMode) { v -> ctl.setGameMode(v) }
            }
        }

        // ── Discord
        item {
            Section("Discord", "ディスコード", Icons.Rounded.Forum) {
                val status = when {
                    !s.discord -> "Tu perfil enseña la canción, el artista y la portada mientras suena"
                    LocalPlatform.current.discordConnected -> "Conectado. En pausa no se muestra nada"
                    else -> "Esperando a Discord. Abre la app de escritorio; con la versión web no funciona"
                }
                ToggleRow("Mostrar lo que escucho", status, s.discord) { v -> ctl.setDiscord(v) }
                if (s.discord) ToggleRow("Botones en el perfil", "Enlaces para escuchar la canción y descargar AoiMelody", s.discordButtons) { v -> ctl.setDiscordButtons(v) }
            }
        }

        // ── Biblioteca
        item {
            Section("Biblioteca", "ライブラリ", Icons.Rounded.LibraryMusic) {
                Text("Carpetas vigiladas", color = c.ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                if (s.folders.isEmpty()) Text("Aún no has añadido carpetas.", fontSize = 13.sp, color = c.inkMuted)
                s.folders.forEach { f ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(AoiRadius.sm)).background(c.surfaceSunken).padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Folder, null, tint = c.aoiInk, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(f, fontSize = 13.sp, color = c.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconBtn(Icons.Rounded.Close, { ctl.removeFolder(f) }, size = 28.dp, iconSize = 16.dp, description = "Quitar")
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientButton("Añadir carpeta", { ctl.addFolder() }, icon = Icons.Rounded.CreateNewFolder, small = true)
                    GhostButton(if (ctl.scanning) "Escaneando…" else "Re-escanear", { ctl.rescan() }, icon = Icons.Rounded.Refresh, small = true)
                    GhostButton("Abrir archivos…", { ctl.addFilesDialog() }, icon = Icons.Rounded.LibraryMusic, small = true)
                    GhostButton("Importar M3U", { ctl.importPlaylist() }, icon = Icons.Rounded.FileDownload, small = true)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "${ctl.visibleTracks.size} canciones · Formatos: ${ctl.platform.supportedExtensions.joinToString(", ") { it.uppercase() }}",
                    fontSize = 12.sp, color = c.inkMuted,
                )
                val hiddenTracks = ctl.hiddenTrackIds.mapNotNull { ctl.trackById[it] }
                if (hiddenTracks.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text("Canciones ocultas", color = c.ink, fontWeight = FontWeight.Bold)
                    hiddenTracks.forEach { track ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(track.title, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artistName, color = c.inkMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconBtn(
                                Icons.Rounded.Visibility,
                                { ctl.setTrackHidden(track.id, false) },
                                size = 30.dp,
                                iconSize = 17.dp,
                                description = "Mostrar canción",
                            )
                        }
                    }
                }
            }
        }

        // ── Atajos
        item {
            Section("Atajos de teclado", "ショートカット", Icons.Rounded.Keyboard) {
                val keys = listOf(
                    "Espacio" to "Reproducir / pausar",
                    "← / →" to "Retroceder / avanzar 5 s",
                    "Ctrl + ← / →" to "Canción anterior / siguiente",
                    "Ctrl + ↑ / ↓" to "Subir / bajar volumen",
                    "Ctrl + M" to "Silenciar",
                    "Ctrl + S" to "Aleatorio",
                    "Ctrl + R" to "Modo repetición",
                    "Ctrl + F" to "Buscar",
                    "Ctrl + L" to "Letra",
                    "Ctrl + Q" to "Cola",
                    "Ctrl + E" to "Ecualizador",
                    "Ctrl + D" to "Favorito",
                    "Ctrl + O" to "Abrir archivos",
                    "Ctrl + Shift + N" to "Nueva playlist",
                    "F11" to "Pantalla «Reproduciendo»",
                    "Esc" to "Cerrar / volver",
                )
                keys.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        pair.forEach { (k, d) ->
                            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.clip(RoundedCornerShape(AoiRadius.sm)).background(c.text.copy(alpha = 0.07f))
                                        .border(1.dp, c.border, RoundedCornerShape(AoiRadius.sm)).padding(horizontal = 8.dp, vertical = 3.dp),
                                ) { Text(k, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.text) }
                                Spacer(Modifier.width(10.dp))
                                Text(d, fontSize = 13.sp, color = c.text2)
                            }
                        }
                    }
                }
            }
        }

        // ── Soporte
        item {
            Section("Ayuda y soporte", "サポート", Icons.Rounded.SupportAgent) {
                Text(
                    "Se abre un formulario en GitHub, donde hace falta una cuenta gratuita. El reporte es público: revísalo antes de enviarlo. Solo se adjuntan tu versión de AoiMelody y la de Windows.",
                    fontSize = 13.sp, color = c.inkMuted,
                )
                Spacer(Modifier.height(AoiSpace.s3))
                SupportTopic.entries.forEach { t ->
                    SettingRow(t.title, t.hint) { GhostButton("Escribir", { ctl.openSupport(t) }, small = true) }
                }
                SettingRow("Reportes anteriores", "Mira si alguien ya lo ha contado y qué se ha respondido") {
                    GhostButton("Ver reportes", { ctl.openSupport(null) }, small = true)
                }
            }
        }

        // ── Datos
        item {
            Section("Datos", "データ", Icons.Rounded.Storage) {
                SettingRow("Reiniciar estadísticas", "Borra el historial de escucha (tu nivel y logros se conservan)") {
                    GhostButton("Reiniciar…", { ctl.ui.dialog = DialogState.ResetStats }, small = true, danger = true)
                }
                Text("AoiMelody 青 · v$APP_VERSION · Hecho con Kotlin Multiplatform y Compose", fontSize = 11.sp, color = c.inkMuted)
            }
        }
    }
}

@Composable
internal fun Section(title: String, jp: String, icon: androidx.compose.ui.graphics.vector.ImageVector, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalAoi.current
    GlassCard(Modifier.fillMaxWidth(), corner = AoiRadius.lg, padding = AoiSpace.s5) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = c.aoiInk, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(AoiSpace.s3))
            Text(title, style = AoiText.heading)
            if (com.aoimelody.ui.theme.AoiLook.showJapanese) {
                Spacer(Modifier.width(AoiSpace.s2))
                Text(jp, style = AoiText.jaCaption)
            }
        }
        Spacer(Modifier.height(AoiSpace.s4))
        content()
    }
}

@Composable
internal fun SettingRow(title: String, subtitle: String?, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = AoiSpace.s2), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AoiText.bodyStrong)
            if (subtitle != null) Text(subtitle, style = AoiText.meta)
        }
        Spacer(Modifier.width(AoiSpace.s4))
        trailing()
    }
}

@Composable
internal fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    SettingRow(title, subtitle) { AoiSwitch(checked, onChange) }
}

/** Resumen del perfil: mascota con sus accesorios, nivel, XP y unos datos de un vistazo. */
@Composable
private fun ProfileSummary() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val info = ctl.levelInfo
    val rank = Levels.title(info.level)
    val next = Levels.nextTitle(info.level)
    val listened = remember(ctl.events.size) { ctl.events.sumOf { it.listenedMs } }
    val since = remember(ctl.profile.createdAt) {
        ctl.profile.createdAt.takeIf { it > 0 }?.let { val d = localDate(it); "${d.dayOfMonth} de ${MONTHS[d.monthNumber - 1]} de ${d.year}" }
    }
    val achDone = ctl.profile.unlocked.size
    val achTotal = Achievements.all.size
    val accOpen = ctl.accessoryCatalog.count { ctl.accessoryUnlocked(it) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(AoiRadius.md)).background(c.surfaceSunken).padding(AoiSpace.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PetSlot(PetSize.Small) { IconTile(Icons.Rounded.Person, size = 72.dp, shape = CircleShape) }
        Spacer(Modifier.width(AoiSpace.s4))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Nivel ${info.level}", style = AoiText.title)
                Spacer(Modifier.width(AoiSpace.s2))
                Text(if (com.aoimelody.ui.theme.AoiLook.showJapanese) "${rank.es} · ${rank.jp}" else rank.es, style = AoiText.meta.copy(color = c.aoiInk), modifier = Modifier.padding(bottom = 3.dp))
            }
            Spacer(Modifier.height(AoiSpace.s2))
            ProgressLine(info.progress, Modifier.fillMaxWidth(), 6.dp)
            Spacer(Modifier.height(AoiSpace.s1))
            Text(
                buildString {
                    append("${info.xpInLevel} / ${info.xpForNext} XP para el nivel ${info.level + 1}")
                    if (next != null) append(" · ${next.es} en el nivel ${next.minLevel}")
                },
                style = AoiText.caption,
            )
            Spacer(Modifier.height(AoiSpace.s3))
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s5), verticalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                ProfileFact("Logros", "$achDone / $achTotal") { ctl.ui.root(Screen.Achievements) }
                ProfileFact("Accesorios", "$accOpen / ${ctl.accessoryCatalog.size}") { ctl.ui.root(Screen.Pet) }
                ProfileFact("Escuchado", formatListen(listened)) { ctl.ui.root(Screen.Stats) }
                ProfileFact("Reproducciones", formatCount(ctl.events.size.toLong())) { ctl.ui.root(Screen.Stats) }
                if (since != null) ProfileFact("Desde", since, null)
            }
        }
    }
}

@Composable
private fun ProfileFact(label: String, value: String, onClick: (() -> Unit)?) {
    val c = LocalAoi.current
    Column(
        if (onClick != null) Modifier.clip(RoundedCornerShape(AoiRadius.xs)).clickable(onClick = onClick).handCursor() else Modifier,
    ) {
        Text(value, style = AoiText.bodyStrong.copy(color = c.ink))
        Text(label, style = AoiText.caption.copy(color = if (onClick != null) c.aoiInk else c.inkMuted))
    }
}
