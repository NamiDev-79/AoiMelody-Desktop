@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.aoimelody.ui.screens

import com.aoimelody.ui.components.IconTile
import androidx.compose.material.icons.rounded.Explore
import com.aoimelody.ui.components.glassSurface
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import com.aoimelody.model.Settings
import com.aoimelody.ui.components.ProgressLine
import com.aoimelody.ui.components.SectionTitle
import com.aoimelody.ui.theme.AoiRatio
import com.aoimelody.ui.theme.aoiShadow1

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
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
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
import com.aoimelody.core.DialogState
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
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.rounded.CalendarMonth
import com.aoimelody.ui.theme.LocalAoi
import com.aoimelody.ui.theme.LocalAoiFonts
import com.aoimelody.ui.theme.Themes


/** Un estilo predefinido: aplica de golpe todas las opciones visuales. */
private class LookPreset(val name: String, val apply: (Settings) -> Settings)

private val lookPresets = listOf(
    LookPreset("iPhone") {
        it.copy(cardStyle = 0, glassOpacity = 0.78f, contrastGuard = true, glassSheen = true, glassEdge = true, cornerScale = 1f,
            cornerSmooth = true, shadowStrength = 1f, spacing = 1, washStrength = 1f, floatingPlayerBar = true, navStyle = 0)
    },
    LookPreset("Vidrio intenso") {
        it.copy(cardStyle = 0, glassOpacity = 0.6f, contrastGuard = true, glassSheen = true, glassEdge = true, cornerScale = 1.2f,
            cornerSmooth = true, shadowStrength = 1.4f, spacing = 1, washStrength = 1.4f, floatingPlayerBar = true, navStyle = 0)
    },
    LookPreset("Sólido") {
        it.copy(cardStyle = 1, cornerScale = 0.8f, cornerSmooth = true, shadowStrength = 1f, spacing = 1, washStrength = 1f,
            floatingPlayerBar = true, navStyle = 0)
    },
    LookPreset("Clásico AoiMelody") {
        it.copy(cardStyle = 2, cornerScale = 0.62f, cornerSmooth = true, shadowStrength = 0f, spacing = 1, washStrength = 1f,
            floatingPlayerBar = true, navStyle = 1)
    },
    LookPreset("Minimal") {
        it.copy(cardStyle = 2, cornerScale = 0.3f, cornerSmooth = false, shadowStrength = 0f, spacing = 0, washStrength = 0f,
            floatingPlayerBar = false, navStyle = 2, showJapanese = false)
    },
)

/**
 * Personalización: todo el sistema visual en un sitio (tema, color, vidrio, esquinas, sombras,
 * distribución, movimiento y fondo). Composición áurea: controles 61,8 % · vista previa 38,2 %.
 */
@Composable
fun CustomizeScreen() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val s = ctl.settings
    val level = ctl.levelInfo.level
    val defaults = remember { Settings() }

    Row(Modifier.fillMaxSize().padding(horizontal = AoiSpace.s6), horizontalArrangement = Arrangement.spacedBy(AoiSpace.s5)) {
        LazyColumn(
            Modifier.weight(AoiRatio.phi).fillMaxHeight(),
            contentPadding = PaddingValues(top = AoiSpace.s6, bottom = AoiSpace.s6),
            verticalArrangement = Arrangement.spacedBy(AoiSpace.s4),
        ) {
            item { PageHeader("Personalización", "カスタマイズ", "Ajusta el aspecto de toda la app. Los cambios se ven al momento.") }

            // ── Estilos predefinidos
            item {
                Section("Estilos predefinidos", "スタイル", Icons.Rounded.Style) {
                    Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                        lookPresets.forEach { p ->
                            val active = p.apply(s) == s
                            Chip(p.name, active, { ctl.updateSettings(p.apply) })
                        }
                    }
                    Spacer(Modifier.height(AoiSpace.s3))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        GhostButton("Restablecer todo lo visual", {
                            ctl.updateSettings {
                                it.copy(
                                    cardStyle = defaults.cardStyle, glassOpacity = defaults.glassOpacity, contrastGuard = defaults.contrastGuard,
                                    glassSheen = defaults.glassSheen, glassEdge = defaults.glassEdge, cornerScale = defaults.cornerScale,
                                    cornerSmooth = defaults.cornerSmooth, shadowStrength = defaults.shadowStrength, spacing = defaults.spacing,
                                    reduceMotion = defaults.reduceMotion, showJapanese = defaults.showJapanese, washStrength = defaults.washStrength,
                                    floatingPlayerBar = defaults.floatingPlayerBar, navStyle = defaults.navStyle, uiScale = defaults.uiScale,
                                    accentHue = defaults.accentHue,
                                )
                            }
                        }, icon = Icons.Rounded.Refresh, small = true)
                    }
                }
            }

            // ── Superficies
            item {
                Section("Superficies y transparencia", "ガラス", Icons.Rounded.Layers) {
                    SettingRow("Estilo de las tarjetas", when (s.cardStyle) { 0 -> "Vidrio translúcido"; 1 -> "Sólidas, con sombra"; else -> "Planas, sin sombra ni reflejo" }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                            listOf("Vidrio", "Sólido", "Plano").forEachIndexed { i, l -> Chip(l, s.cardStyle == i, { ctl.updateSettings { it.copy(cardStyle = i) } }) }
                        }
                    }
                    if (s.cardStyle == 0) {
                        val floor = if (!s.contrastGuard) 0f else if (s.customBgPath.isNotBlank()) 0.90f else 0.72f
                        val effective = s.glassOpacity.coerceAtLeast(floor)
                        SettingRow(
                            "Opacidad del vidrio",
                            "${(effective * 100).toInt()} %" + if (effective > s.glassOpacity) " · limitada para que el texto se lea" else "",
                        ) {
                            AoiSlider(((s.glassOpacity - 0.4f) / 0.6f).coerceIn(0f, 1f), Modifier.width(220.dp)) { v ->
                                ctl.updateSettings { it.copy(glassOpacity = 0.4f + v * 0.6f) }
                            }
                        }
                        ToggleRow(
                            "Proteger la legibilidad",
                            "Mantiene el vidrio por encima del 72 % (90 % con imagen de fondo propia)",
                            s.contrastGuard,
                        ) { v -> ctl.updateSettings { it.copy(contrastGuard = v) } }
                        ToggleRow("Reflejo superior", "Brillo suave en la parte de arriba del vidrio", s.glassSheen) { v -> ctl.updateSettings { it.copy(glassSheen = v) } }
                        ToggleRow("Canto iluminado", "Borde claro, como el canto de un cristal", s.glassEdge) { v -> ctl.updateSettings { it.copy(glassEdge = v) } }
                    }
                    if (s.cardStyle != 2) {
                        SettingRow("Intensidad de las sombras", if (s.shadowStrength <= 0f) "Sin sombras" else "${(s.shadowStrength * 100).toInt()} %") {
                            AoiSlider((s.shadowStrength / 2f).coerceIn(0f, 1f), Modifier.width(220.dp)) { v -> ctl.updateSettings { it.copy(shadowStrength = v * 2f) } }
                        }
                    }
                }
            }

            // ── Esquinas
            item {
                Section("Esquinas", "角丸", Icons.Rounded.RoundedCorner) {
                    SettingRow("Redondeo", "Tarjetas ${AoiRadius.lg.value.toInt()} px · botones ${AoiRadius.sm.value.toInt()} px") {
                        AoiSlider((s.cornerScale / 1.6f).coerceIn(0f, 1f), Modifier.width(220.dp)) { v -> ctl.updateSettings { it.copy(cornerScale = v * 1.6f) } }
                    }
                    SettingRow("Forma de la esquina", if (s.cornerSmooth) "Continua, como en iPhone" else "Arco circular") {
                        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                            Chip("Continua", s.cornerSmooth, { ctl.updateSettings { it.copy(cornerSmooth = true) } })
                            Chip("Circular", !s.cornerSmooth, { ctl.updateSettings { it.copy(cornerSmooth = false) } })
                        }
                    }
                    Spacer(Modifier.height(AoiSpace.s2))
                    Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3), verticalAlignment = Alignment.Bottom) {
                        listOf("xs" to AoiRadius.xs, "sm" to AoiRadius.sm, "md" to AoiRadius.md, "lg" to AoiRadius.lg, "xl" to AoiRadius.xl).forEach { (n, r) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(64.dp).glassSurface(RoundedCornerShape(r), fill = c.surfaceSunken, edge = c.lineStrong))
                                Spacer(Modifier.height(AoiSpace.s1))
                                Text("$n · ${r.value.toInt()}", style = AoiText.numeric.copy(fontSize = 12.sp))
                            }
                        }
                    }
                }
            }

            // ── Navegación
            item {
                Section("Navegación", "ナビ", Icons.Rounded.Explore) {
                    Text("Cómo te mueves por la app", style = AoiText.meta)
                    Spacer(Modifier.height(AoiSpace.s3))
                    Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3)) {
                        navOptions.forEachIndexed { i, (name, hint) ->
                            NavOptionCard(i, name, hint, s.navStyle == i, Modifier.weight(1f)) { ctl.updateSettings { it.copy(navStyle = i) } }
                        }
                    }
                }
            }

            // ── Distribución
            item {
                Section("Distribución", "レイアウト", Icons.Rounded.Dashboard) {
                    SettingRow("Espaciado", "Aire entre elementos") {
                        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                            listOf("Compacto", "Normal", "Amplio").forEachIndexed { i, l -> Chip(l, s.spacing == i, { ctl.updateSettings { it.copy(spacing = i) } }) }
                        }
                    }
                    SettingRow("Escala de la interfaz", "Tamaño de textos y controles: ${(s.uiScale * 100).toInt()} %") {
                        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                            listOf(0.85f, 0.9f, 1f, 1.1f, 1.2f).forEach { v ->
                                Chip("${(v * 100).toInt()}%", kotlin.math.abs(s.uiScale - v) < 0.01f, { ctl.updateSettings { it.copy(uiScale = v) } })
                            }
                        }
                    }
                    SettingRow("Barra del reproductor", if (s.floatingPlayerBar) "Flota sobre el fondo con esquinas redondeadas" else "Fija al borde inferior") {
                        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
                            Chip("Flotante", s.floatingPlayerBar, { ctl.updateSettings { it.copy(floatingPlayerBar = true) } })
                            Chip("Fija", !s.floatingPlayerBar, { ctl.updateSettings { it.copy(floatingPlayerBar = false) } })
                        }
                    }

                    ToggleRow("Textos en japonés", "Muestra los subtítulos en japonés junto a títulos y menús", s.showJapanese) { v -> ctl.updateSettings { it.copy(showJapanese = v) } }
                }
            }

            // ── Movimiento
            item {
                Section("Movimiento", "アニメーション", Icons.Rounded.Speed) {
                    ToggleRow("Reducir movimiento", "Quita transiciones y deja quietos el fondo y la mascota", s.reduceMotion) { v -> ctl.updateSettings { it.copy(reduceMotion = v) } }
                }
            }

        // ── Apariencia
        item {
            Section("Tema y color", "テーマ", Icons.Rounded.Palette) {
                val fonts = LocalAoiFonts.current
                Text("Tema", color = c.ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Themes.all.forEach { th ->
                        val locked = level < th.unlockLevel
                        val sel = s.themeId == th.id
                        val shape = RoundedCornerShape(AoiRadius.lg)
                        Column(
                            Modifier.weight(1f).clip(shape)
                                .border(if (sel) 2.dp else 1.dp, if (sel) th.aoiInk else c.line, shape)
                                .clickable(enabled = !locked) { ctl.setTheme(th.id) }.handCursor(),
                        ) {
                            Box(
                                Modifier.fillMaxWidth().height(56.dp)
                                    .background(th.surfaceBase),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(th.aoi, th.aoiCyan, th.aoiAzure).forEach { col ->
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(col))
                                    }
                                }
                                if (locked) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.58f)), contentAlignment = Alignment.Center) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.Lock, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        Text("Nv ${th.unlockLevel}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Column(Modifier.fillMaxWidth().background(c.surfaceSunken).padding(8.dp)) {
                                Text(th.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(th.jp, fontFamily = fonts.jp, fontSize = 10.sp, color = c.inkMuted, maxLines = 1)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                SettingRow("Color de acento", "Cambia el tono principal del tema") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.width(220.dp).height(10.dp).clip(CircleShape)
                                .background(Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f % 360f, 0.7f, 1f) })),
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AoiSlider(
                        if (s.accentHue < 0f) 0f else s.accentHue / 360f, Modifier.weight(1f), live = true,
                    ) { v -> ctl.updateSettings { it.copy(accentHue = v * 359f) } }
                    Spacer(Modifier.width(12.dp))
                    GhostButton("Por defecto", { ctl.updateSettings { it.copy(accentHue = -1f) } }, small = true)
                }
                Spacer(Modifier.height(10.dp))
                SettingRow("Escala de la interfaz", "Tamaño de textos y controles: ${(s.uiScale * 100).toInt()}%") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.85f, 0.9f, 1f, 1.1f, 1.2f).forEach { v ->
                            Chip("${(v * 100).toInt()}%", kotlin.math.abs(s.uiScale - v) < 0.01f, { ctl.updateSettings { it.copy(uiScale = v) } })
                        }
                    }
                }
                SettingRow("Plantilla de «Reproduciendo»", "Distribución y fondo de la pantalla completa") {
                    androidx.compose.foundation.layout.FlowRow(Modifier.widthIn(max = 440.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.aoimelody.ui.NowPlayingTemplates.all.forEachIndexed { i, tpl -> Chip(tpl.name, s.nowPlayingTemplate == i, { ctl.updateSettings { it.copy(nowPlayingTemplate = i) } }) }
                    }
                }
                SettingRow("Portada en «Reproduciendo»", "Cómo se muestra la portada a pantalla completa") {
                    androidx.compose.foundation.layout.FlowRow(Modifier.widthIn(max = 440.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.aoimelody.ui.CoverStyles.names.forEachIndexed { i, l -> Chip(l, s.nowPlayingStyle == i, { ctl.updateSettings { it.copy(nowPlayingStyle = i) } }) }
                    }
                }
                SettingRow("Visualizador", "Estilo del espectro de audio") {
                    androidx.compose.foundation.layout.FlowRow(Modifier.widthIn(max = 440.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.aoimelody.ui.components.VisualizerStyles.names.forEachIndexed { i, l -> Chip(l, s.visualizerStyle == i, { ctl.updateSettings { it.copy(visualizerStyle = i) } }) }
                    }
                }
            }
        }

        // ── Mini reproductor
        item {
            Section("Mini reproductor", "ミニプレーヤー", Icons.Rounded.PictureInPictureAlt) {
                Text("La ventana pequeña que queda siempre encima de las demás. Elige su plantilla:", style = AoiText.meta)
                Spacer(Modifier.height(AoiSpace.s3))
                androidx.compose.foundation.layout.FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AoiSpace.s3),
                    verticalArrangement = Arrangement.spacedBy(AoiSpace.s3),
                ) {
                    com.aoimelody.ui.MiniStyles.names.indices.forEach { i ->
                        MiniStyleCard(i, s.miniPlayerStyle == i) { ctl.updateSettings { it.copy(miniPlayerStyle = i) } }
                    }
                }
                Spacer(Modifier.height(AoiSpace.s3))
                ToggleRow(
                    "Movimiento de la portada",
                    "Giro de la portada, del disco y de las bobinas del casete (también en «Reproduciendo»)",
                    s.coverMotion,
                ) { v -> ctl.updateSettings { it.copy(coverMotion = v) } }
                Spacer(Modifier.height(AoiSpace.s2))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (s.miniPlayerStyle == 0) "La mascota aparece al lado si está visible." else "La mascota solo aparece en la plantilla Clásico.",
                        style = AoiText.caption, modifier = Modifier.weight(1f),
                    )
                    GradientButton("Abrir mini reproductor", { ctl.miniMode = true }, icon = Icons.Rounded.PictureInPictureAlt, small = true)
                }
            }
        }

        // ── Efectos
        item {
            Section("Fondo", "背景", Icons.Rounded.Wallpaper) {
                SettingRow("Estilo de las manchas", com.aoimelody.ui.components.WashStyles.descriptions.getOrElse(s.washStyle) { "" }) {
                    androidx.compose.foundation.layout.FlowRow(Modifier.widthIn(max = 440.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.aoimelody.ui.components.WashStyles.names.forEachIndexed { i, l -> Chip(l, s.washStyle == i, { ctl.updateSettings { it.copy(washStyle = i) } }) }
                    }
                }
                SettingRow("Intensidad de la acuarela", if (s.washStrength <= 0f) "Sin manchas" else "${(s.washStrength * 100).toInt()} %") {
                    AoiSlider((s.washStrength / 2f).coerceIn(0f, 1f), Modifier.width(220.dp)) { v -> ctl.updateSettings { it.copy(washStrength = v * 2f) } }
                }
                ToggleRow("Acuarela en movimiento", "Las manchas de acuarela del fondo se desplazan muy despacio", s.animatedBackground) { v -> ctl.updateSettings { it.copy(animatedBackground = v) } }
                ToggleRow("Portada como fondo", "Usa la carátula difuminada de la canción actual (si no hay imagen propia)", s.artBackdrop) { v -> ctl.updateSettings { it.copy(artBackdrop = v) } }
                ToggleRow("Visualizador en la barra", "Muestra el mini espectro en la barra de reproducción", s.showVisualizerInBar) { v -> ctl.updateSettings { it.copy(showVisualizerInBar = v) } }

                Spacer(Modifier.height(14.dp))
                SettingRow("Imagen de fondo propia", if (s.customBgPath.isBlank()) "Ninguna seleccionada" else s.customBgPath.substringAfterLast('\\').substringAfterLast('/')) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (s.customBgPath.isNotBlank()) {
                            GhostButton("Quitar", { ctl.updateSettings { it.copy(customBgPath = "") } }, icon = Icons.Rounded.Close, small = true)
                        }
                        GradientButton("Elegir imagen…", {
                            ctl.platform.pickImageFile()?.let { path ->
                                ctl.updateSettings { it.copy(customBgPath = path) }
                            }
                        }, icon = Icons.Rounded.Image, small = true)
                    }
                }
                if (s.customBgPath.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    val previewShape = RoundedCornerShape(AoiRadius.lg)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.width(180.dp).height(104.dp).clip(previewShape)
                                .background(c.surfaceBase)
                                .border(1.dp, c.line, previewShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            CustomBackgroundLayer(
                                s.customBgPath,
                                s.customBgOpacity,
                                s.customBgBlur * 0.4f,
                                s.customBgDim,
                                s.customBgTint,
                                s.customBgScale,
                                maxSizePx = 360,
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Vista previa", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.ink)
                                Text("Contraste del texto", fontSize = 10.sp, color = c.inkMuted)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SettingRow("Opacidad", "${(s.customBgOpacity * 100).toInt()}%") {
                                AoiSlider(((s.customBgOpacity - 0.05f) / 0.95f).coerceIn(0f, 1f), Modifier.width(200.dp)) { v ->
                                    ctl.updateSettings { it.copy(customBgOpacity = 0.05f + v * 0.95f) }
                                }
                            }
                            SettingRow("Desenfoque", "${s.customBgBlur.toInt()} dp") {
                                AoiSlider((s.customBgBlur / 80f).coerceIn(0f, 1f), Modifier.width(200.dp)) { v ->
                                    ctl.updateSettings { it.copy(customBgBlur = v * 80f) }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    SettingRow("Velo del tema", "${(s.customBgDim * 100).toInt()}% · mantiene la legibilidad del texto") {
                        AoiSlider((s.customBgDim / 0.85f).coerceIn(0f, 1f), Modifier.width(200.dp)) { v ->
                            ctl.updateSettings { it.copy(customBgDim = v * 0.85f) }
                        }
                    }
                    SettingRow("Tinte del tema", "${(s.customBgTint * 100).toInt()}% · armoniza los colores con tu tema") {
                        AoiSlider((s.customBgTint / 0.70f).coerceIn(0f, 1f), Modifier.width(200.dp)) { v ->
                            ctl.updateSettings { it.copy(customBgTint = v * 0.70f) }
                        }
                    }
                    SettingRow("Ajuste de imagen", "Cómo se adapta la imagen a la ventana") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Rellenar", "Ajustar").forEachIndexed { i, l ->
                                Chip(l, s.customBgScale == i, { ctl.updateSettings { it.copy(customBgScale = i) } })
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.End) {
                        GhostButton("Restablecer propiedades", {
                            ctl.updateSettings {
                                it.copy(
                                    customBgOpacity = 0.35f,
                                    customBgBlur = 18f,
                                    customBgDim = 0.40f,
                                    customBgTint = 0.15f,
                                    customBgScale = 0,
                                )
                            }
                        }, small = true)
                    }
                }
            }
        }


        }

        // Vista previa fija
        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(top = AoiSpace.s6, bottom = AoiSpace.s6),
            verticalArrangement = Arrangement.spacedBy(AoiSpace.s4),
        ) {
            SectionTitle("Vista previa", "プレビュー")
            LookPreview()
        }
    }
}

@Composable
private fun LookPreview() {
    val ctl = LocalController.current
    val c = LocalAoi.current
    val t = ctl.current
    GlassCard(Modifier.fillMaxWidth(), corner = AoiRadius.lg, padding = AoiSpace.s5) {
        Text("Tarjeta", style = AoiText.title)
        Text("Así se ven el texto y los controles sobre tu fondo.", style = AoiText.meta)
        Spacer(Modifier.height(AoiSpace.s4))
        val rowShape = RoundedCornerShape(AoiRadius.md)
        Row(
            Modifier.fillMaxWidth().glassSurface(rowShape).padding(AoiSpace.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Artwork(t?.artPath, t?.albumKey ?: "preview", Modifier.size(48.dp), RoundedCornerShape(AoiRadius.xs), sizePx = 112, iconSize = 18.dp)
            Spacer(Modifier.width(AoiSpace.s3))
            Column(Modifier.weight(1f)) {
                Text(t?.title ?: "青い旋律", style = trackTitleStyle(t?.title ?: "青い旋律"), maxLines = 1, color = c.aoiInk)
                Text(t?.artistName ?: "AoiMelody", style = AoiText.meta, maxLines = 1)
            }
            Text("3:42", style = AoiText.numeric)
        }
        Spacer(Modifier.height(AoiSpace.s3))
        ProgressLine(0.42f, Modifier.fillMaxWidth(), 4.dp)
        Spacer(Modifier.height(AoiSpace.s4))
        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
            GradientButton("Reproducir", {}, icon = Icons.Rounded.PlayArrow, small = true)
            GhostButton("Aleatorio", {}, icon = Icons.Rounded.Shuffle, small = true)
        }
        Spacer(Modifier.height(AoiSpace.s3))
        Row(horizontalArrangement = Arrangement.spacedBy(AoiSpace.s2)) {
            Chip("J-pop", true, {})
            Chip("City pop", false, {})
        }
    }
    GlassCard(Modifier.fillMaxWidth(), corner = AoiRadius.lg, padding = AoiSpace.s4, floating = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(Icons.Rounded.AutoAwesome, size = 44.dp)
            Spacer(Modifier.width(AoiSpace.s3))
            Column(Modifier.weight(1f)) {
                Text("Elemento flotante", style = AoiText.bodyStrong)
                Text("Menús, paneles y avisos", style = AoiText.meta)
            }
        }
    }
}


private val navOptions = listOf(
    "Panel" to "Menú lateral en tarjeta de vidrio",
    "Lateral" to "Menú lateral sin tarjeta",
    "Riel" to "Columna estrecha de iconos",
    "Isla" to "Cápsula flotante arriba",
    "Mosaico" to "Tablero a pantalla completa",
)

/** Ficha del selector de navegación con un esquema dibujado de cada estilo. */
@Composable
private fun NavOptionCard(style: Int, name: String, hint: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAoi.current
    val shape = RoundedCornerShape(AoiRadius.md)
    Column(
        modifier.clip(shape)
            .then(if (selected) Modifier.glassSurface(shape, fill = c.aoi.copy(alpha = 0.14f), edge = c.aoi) else Modifier.glassSurface(shape, fill = c.surfaceSunken))
            .stateLayer().clickable(onClick = onClick).handCursor().padding(AoiSpace.s2),
    ) {
        val ink = if (selected) c.aoi else c.inkMuted
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(64.dp)) {
            val w = size.width; val h = size.height
            val r = androidx.compose.ui.geometry.CornerRadius(6f)
            val faint = ink.copy(alpha = 0.18f)
            val strong = ink.copy(alpha = 0.7f)
            fun rr(x: Float, y: Float, ww: Float, hh: Float, col: androidx.compose.ui.graphics.Color) =
                drawRoundRect(col, androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(ww, hh), r)
            when (style) {
                0 -> { rr(0f, 0f, w * 0.28f, h, strong.copy(alpha = 0.35f)); rr(w * 0.32f, 0f, w * 0.68f, h, faint) }
                1 -> { for (i in 0..4) rr(w * 0.03f, h * (0.08f + i * 0.18f), w * 0.2f, h * 0.08f, strong); rr(w * 0.32f, 0f, w * 0.68f, h, faint) }
                2 -> { rr(0f, 0f, w * 0.12f, h, strong.copy(alpha = 0.35f)); for (i in 0..4) drawCircle(strong, w * 0.025f, androidx.compose.ui.geometry.Offset(w * 0.06f, h * (0.14f + i * 0.18f))); rr(w * 0.16f, 0f, w * 0.84f, h, faint) }
                3 -> { rr(w * 0.2f, 0f, w * 0.6f, h * 0.18f, strong.copy(alpha = 0.45f)); rr(w * 0.24f, h * 0.03f, w * 0.14f, h * 0.12f, strong); rr(0f, h * 0.26f, w, h * 0.74f, faint) }
                else -> { rr(0f, 0f, w, h, faint); for (iy in 0..1) for (ix in 0..2) rr(w * (0.12f + ix * 0.27f), h * (0.12f + iy * 0.42f), w * 0.22f, h * 0.34f, strong.copy(alpha = 0.45f)) }
            }
        }
        Spacer(Modifier.height(AoiSpace.s2))
        Text(name, style = AoiText.bodyStrong.copy(color = if (selected) c.aoiInk else c.ink))
        Text(hint, style = AoiText.caption, maxLines = 2)
    }
}

/** Ficha de una plantilla del mini reproductor, con la plantilla real dibujada en pequeño. */
@Composable
private fun MiniStyleCard(style: Int, selected: Boolean, onClick: () -> Unit) {
    val c = LocalAoi.current
    val ctl = LocalController.current
    val shape = RoundedCornerShape(AoiRadius.md)
    val real = com.aoimelody.ui.MiniStyles.size(style, ctl.petVisible)
    val boxW = 196.dp
    val boxH = 112.dp
    val k = minOf(boxW / real.width, boxH / real.height, 1f)
    Column(
        Modifier.width(212.dp).clip(shape)
            .then(if (selected) Modifier.glassSurface(shape, fill = c.aoi.copy(alpha = 0.14f), edge = c.aoi) else Modifier.glassSurface(shape, fill = c.surfaceSunken))
            .stateLayer().clickable(onClick = onClick).handCursor().padding(AoiSpace.s2),
    ) {
        Box(Modifier.width(boxW).height(boxH), contentAlignment = Alignment.Center) {
            Box(Modifier.requiredSize(real.width, real.height).graphicsLayer { scaleX = k; scaleY = k }) {
                com.aoimelody.ui.MiniStyleContent(style, com.aoimelody.ui.MiniWindow({ m, content -> Box(m) { content() } }, {}, {}))
            }
            // Capa que recoge el clic: en la vista previa los controles no se pulsan
            Box(Modifier.matchParentSize().clickable(onClick = onClick).handCursor())
        }
        Spacer(Modifier.height(AoiSpace.s2))
        Text(com.aoimelody.ui.MiniStyles.names[style], style = AoiText.bodyStrong.copy(color = if (selected) c.aoiInk else c.ink))
        Text(com.aoimelody.ui.MiniStyles.hints[style], style = AoiText.caption, maxLines = 2, minLines = 2)
    }
}
